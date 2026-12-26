package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.item.BatteryItem;
import com.felgyle.ir.ic2.item.MiningDrillItem;
import com.felgyle.ir.ic2.item.OreScannerItem;
import com.felgyle.ir.ic2.menu.Ic2MinerMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Classic IC2 Automated Vertical Miner:
 * - Slot 0: Drill (Mining Drill / Diamond Drill / Iridium Drill)
 * - Slot 1: Mining Pipes
 * - Slot 2: OD Scanner (5x5) or OV Scanner (9x9)
 * - Slot 3: Battery discharge slot
 * Extends Mining Pipes downward to bedrock, mines ores & shaft blocks, ejects drops into adjacent Chests,
 * and retracts Mining Pipes when Drill is removed!
 */
public class Ic2MinerBlockEntity extends BaseContainerBlockEntity implements IEuSink, IEuInspectable {
	public static final int SLOT_DRILL = 0;
	public static final int SLOT_PIPE = 1;
	public static final int SLOT_SCANNER = 2;
	public static final int SLOT_BATTERY = 3;
	public static final int CONTAINER_SIZE = 4;
	public static final int MAX_ENERGY = 20_000;

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int storedEu = 0;
	private int workCooldown = 0;
	private int soundTimer = 0;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> Ic2MinerBlockEntity.this.storedEu;
				case 1 -> MAX_ENERGY;
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
		}

		@Override
		public int getCount() {
			return 2;
		}
	};

	public Ic2MinerBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.MINER, pos, state);
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2MinerBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		boolean dirty = false;

		// Discharge battery slot
		if (be.storedEu < MAX_ENERGY) {
			ItemStack bat = be.items.get(SLOT_BATTERY);
			if (!bat.isEmpty() && bat.getItem() instanceof IElectricItem electric) {
				if (electric instanceof BatteryItem b && b.isSingleUse()) {
					int add = Math.min(b.getMaxEu(bat), MAX_ENERGY - be.storedEu);
					be.storedEu += add;
					bat.shrink(1);
					dirty = true;
				} else {
					int pulled = EuItemHelper.discharge(bat, Math.min(128, MAX_ENERGY - be.storedEu), EuTier.MV.level(), false);
					if (pulled > 0) {
						be.storedEu += pulled;
						dirty = true;
					}
				}
			}
		}

		boolean working = false;
		if (be.workCooldown > 0) {
			be.workCooldown--;
		} else {
			ItemStack drill = be.items.get(SLOT_DRILL);
			boolean hasDrill = drill.getItem() instanceof MiningDrillItem;
			int tipY = findPipeTipY(serverLevel, pos);

			if (!hasDrill) {
				// Retract mining pipes back up when drill is removed!
				if (tipY < pos.getY() && be.storedEu >= 20) {
					BlockPos tipPos = new BlockPos(pos.getX(), tipY, pos.getZ());
					if (serverLevel.getBlockState(tipPos).is(Ic2Blocks.MINING_PIPE)) {
						serverLevel.setBlock(tipPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
						be.storedEu -= 20;
						be.ejectOrStorePipe(serverLevel, pos);
						be.workCooldown = 10;
						working = true;
						dirty = true;
					}
				}
			} else if (be.storedEu >= 100) {
				MiningDrillItem drillItem = (MiningDrillItem) drill.getItem();
				boolean diamondTier = drillItem.getDrillTier() != MiningDrillItem.DrillTier.MINING;
				int euCost = diamondTier ? 150 : 80;
				int tickDelay = diamondTier ? 10 : 20;
				ItemStack scanner = be.items.get(SLOT_SCANNER);
				int scanRadius = scanner.is(Ic2Items.OV_SCANNER) ? 4 : (scanner.is(Ic2Items.OD_SCANNER) ? 2 : 0);

				// 1. Mine any ores on the current pipe tip's horizontal scan slice!
				BlockPos oreTarget = (scanRadius > 0 && tipY < pos.getY())
					? findNearestOreOnLayer(serverLevel, pos.getX(), tipY, pos.getZ(), scanRadius, diamondTier)
					: null;
				if (oreTarget != null && be.storedEu >= euCost) {
					be.mineAndEject(serverLevel, pos, oreTarget, drill);
					be.storedEu -= euCost;
					be.workCooldown = tickDelay;
					working = true;
					dirty = true;
				} else {
					// 2. Otherwise drill 1 block deeper and extend Mining Pipe!
					int nextY = tipY - 1;
					ItemStack pipeStack = be.items.get(SLOT_PIPE);
					if (nextY >= serverLevel.getMinY() && !pipeStack.isEmpty() && pipeStack.is(Ic2Items.MINING_PIPE)) {
						BlockPos nextPos = new BlockPos(pos.getX(), nextY, pos.getZ());
						BlockState nextState = serverLevel.getBlockState(nextPos);
						float hardness = nextState.getDestroySpeed(serverLevel, nextPos);
						boolean canBreak = nextState.isAir()
							|| (!nextState.is(Blocks.BEDROCK) && hardness >= 0.0F && (diamondTier || hardness < 40.0F));
						if (canBreak && be.storedEu >= euCost) {
							if (!nextState.isAir() && nextState.getFluidState().isEmpty()) {
								be.mineAndEject(serverLevel, pos, nextPos, drill);
							}
							serverLevel.setBlock(nextPos, Ic2Blocks.MINING_PIPE.defaultBlockState(), Block.UPDATE_ALL);
							pipeStack.shrink(1);
							be.storedEu -= euCost;
							be.workCooldown = tickDelay;
							working = true;
							dirty = true;
						}
					}
				}
			}
		}

		if (state.getValue(Ic2MinerBlock.ACTIVE) != working) {
			serverLevel.setBlock(pos, state.setValue(Ic2MinerBlock.ACTIVE, working), Block.UPDATE_ALL);
		}
		if (working) {
			if (be.soundTimer <= 0) {
				serverLevel.playSound(null, pos, Ic2Sounds.MINER, SoundSource.BLOCKS, 0.45F, 1.0F);
				be.soundTimer = 45;
			} else {
				be.soundTimer--;
			}
		} else {
			be.soundTimer = 0;
		}
		if (dirty) {
			be.setChanged();
		}
	}

	private static int findPipeTipY(final ServerLevel level, final BlockPos minerPos) {
		int y = minerPos.getY();
		while (y - 1 >= level.getMinY() && level.getBlockState(new BlockPos(minerPos.getX(), y - 1, minerPos.getZ())).is(Ic2Blocks.MINING_PIPE)) {
			y--;
		}
		return y;
	}

	private static @org.jspecify.annotations.Nullable BlockPos findNearestOreOnLayer(
		final ServerLevel level,
		final int cx,
		final int y,
		final int cz,
		final int radius,
		final boolean diamondTier
	) {
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				cursor.set(cx + dx, y, cz + dz);
				BlockState st = level.getBlockState(cursor);
				if (st.isAir()) {
					continue;
				}
				String path = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
				if (path.endsWith("_ore") || st.is(Blocks.ANCIENT_DEBRIS)) {
					if (diamondTier || st.getDestroySpeed(level, cursor) < 40.0F) {
						return cursor.immutable();
					}
				}
			}
		}
		return null;
	}

	private void mineAndEject(final ServerLevel level, final BlockPos minerPos, final BlockPos targetPos, final ItemStack drill) {
		BlockState st = level.getBlockState(targetPos);
		List<ItemStack> drops = Block.getDrops(st, level, targetPos, level.getBlockEntity(targetPos), null, drill);
		level.setBlock(targetPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		for (ItemStack drop : drops) {
			ejectItem(level, minerPos, drop);
		}
	}

	private void ejectOrStorePipe(final ServerLevel level, final BlockPos minerPos) {
		ItemStack pipe = new ItemStack(Ic2Items.MINING_PIPE, 1);
		ItemStack slot = this.items.get(SLOT_PIPE);
		if (slot.isEmpty()) {
			this.items.set(SLOT_PIPE, pipe);
		} else if (slot.is(Ic2Items.MINING_PIPE) && slot.getCount() < slot.getMaxStackSize()) {
			slot.grow(1);
		} else {
			ejectItem(level, minerPos, pipe);
		}
	}

	private void ejectItem(final ServerLevel level, final BlockPos minerPos, final ItemStack stack) {
		ItemStack rem = stack.copy();
		for (Direction dir : Direction.values()) {
			BlockEntity adj = level.getBlockEntity(minerPos.relative(dir));
			if (adj instanceof Container container && adj != this) {
				for (int i = 0; i < container.getContainerSize() && !rem.isEmpty(); i++) {
					ItemStack cur = container.getItem(i);
					if (cur.isEmpty()) {
						container.setItem(i, rem.copy());
						rem.setCount(0);
						container.setChanged();
						return;
					}
					if (ItemStack.isSameItemSameComponents(cur, rem) && cur.getCount() < cur.getMaxStackSize()) {
						int add = Math.min(rem.getCount(), cur.getMaxStackSize() - cur.getCount());
						cur.grow(add);
						rem.shrink(add);
						container.setChanged();
					}
				}
			}
		}
		if (!rem.isEmpty()) {
			Block.popResource(level, minerPos.above(), rem);
		}
	}

	@Override
	public boolean canConnectEu(final Direction side) {
		return true;
	}

	@Override
	public boolean acceptsEuFrom(final Direction side) {
		return true;
	}

	@Override
	public int getMaxInputPacket() {
		return EuTier.MV.maxPacket();
	}

	@Override
	public int getDemandedEu() {
		return Math.max(0, MAX_ENERGY - this.storedEu);
	}

	@Override
	public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
		int accepted = Math.min(getDemandedEu(), amount);
		if (accepted > 0) {
			this.storedEu += accepted;
			this.setChanged();
		}
		return accepted;
	}

	@Override
	public Component getEuReaderReport() {
		return Component.literal(String.format("Miner | %,d / %,d EU (MV)", this.storedEu, MAX_ENERGY)).withStyle(EuTier.MV.color());
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir.miner");
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory playerInventory) {
		return new Ic2MinerMenu(containerId, playerInventory, this, this.data);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.storedEu = input.getIntOr("StoredEu", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("StoredEu", this.storedEu);
	}
}
