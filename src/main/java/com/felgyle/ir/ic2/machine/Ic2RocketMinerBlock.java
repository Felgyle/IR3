package com.felgyle.ir.ic2.machine;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * HV Rocket Miner: high-speed automated 9x9 deep-bore quarry down to bedrock (no Mining Pipes needed!),
 * storing drops into its 18-slot buffer and ejecting overflow into adjacent chests.
 */
public class Ic2RocketMinerBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2RocketMinerBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ACTIVE);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.ROCKET_MINER ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider mp ? mp : null;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			player.openMenu(be);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Be be) {
			Containers.dropContents(level, pos, be);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BaseContainerBlockEntity implements IEuSink, IEuInspectable {
		public static final int SLOT_BAT = 18;
		public static final int MAX_EU = 250_000;
		private static final int EU_PER_BLOCK = 600;
		private static final int RADIUS = 4; // 9x9 footprint

		private NonNullList<ItemStack> items = NonNullList.withSize(19, ItemStack.EMPTY);
		private int storedEu = 0;
		private int currentY = Integer.MIN_VALUE;
		private int scanIndex = 0;
		private int minedCount = 0;
		private int cooldown = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 6 -> Be.this.currentY == Integer.MIN_VALUE ? Be.this.worldPosition.getY() - 1 : Be.this.currentY;
					case 7 -> Be.this.minedCount;
					default -> 0;
				};
			}

			@Override
			public void set(final int i, final int v) {
			}

			@Override
			public int getCount() {
				return Ic2GenericMachineMenu.DATA_COUNT;
			}
		};

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.ROCKET_MINER, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			if (be.currentY == Integer.MIN_VALUE) {
				be.currentY = pos.getY() - 1;
			}
			boolean dirty = false;
			if (be.storedEu < MAX_EU) {
				ItemStack bat = be.items.get(SLOT_BAT);
				if (!bat.isEmpty() && bat.getItem() instanceof IElectricItem) {
					int pulled = EuItemHelper.discharge(bat, Math.min(512, MAX_EU - be.storedEu), EuTier.HV.level(), false);
					if (pulled > 0) {
						be.storedEu += pulled;
						dirty = true;
					}
				}
			}

			boolean active = false;
			int minY = serverLevel.getMinY() + 1;
			if (!serverLevel.hasNeighborSignal(pos) && be.storedEu >= EU_PER_BLOCK && be.currentY >= minY) {
				active = true;
				if (be.cooldown <= 0) {
					be.cooldown = 4;
					be.mineNextBlock(serverLevel, pos, minY);
					dirty = true;
				} else {
					be.cooldown--;
				}
			}

			if (state.getValue(ACTIVE) != active) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
			}
			if (dirty) {
				be.setChanged();
			}
		}

		private void mineNextBlock(final ServerLevel level, final BlockPos origin, final int minY) {
			int side = RADIUS * 2 + 1;
			int area = side * side;
			for (int attempts = 0; attempts < 12 && this.currentY >= minY; attempts++) {
				int dx = (this.scanIndex % side) - RADIUS;
				int dz = (this.scanIndex / side) - RADIUS;
				this.scanIndex++;
				if (this.scanIndex >= area) {
					this.scanIndex = 0;
					this.currentY--;
				}
				BlockPos target = new BlockPos(origin.getX() + dx, this.currentY, origin.getZ() + dz);
				BlockState st = level.getBlockState(target);
				if (st.isAir() || !st.getFluidState().isEmpty() || st.getDestroySpeed(level, target) < 0.0F) {
					continue;
				}
				List<ItemStack> drops = Block.getDrops(st, level, target, level.getBlockEntity(target), null, new ItemStack(Items.DIAMOND_PICKAXE));
				level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				this.storedEu -= EU_PER_BLOCK;
				this.minedCount++;
				for (ItemStack drop : drops) {
					this.storeDrop(level, origin, drop);
				}
				if (this.minedCount % 6 == 0) {
					level.playSound(null, origin, Ic2Sounds.MINER, SoundSource.BLOCKS, 0.35F, 1.2F);
				}
				return;
			}
		}

		private void storeDrop(final ServerLevel level, final BlockPos origin, final ItemStack drop) {
			for (int i = 0; i < 18 && !drop.isEmpty(); i++) {
				ItemStack ex = this.items.get(i);
				if (ex.isEmpty()) {
					this.items.set(i, drop.copy());
					drop.setCount(0);
					return;
				}
				if (ItemStack.isSameItemSameComponents(ex, drop) && ex.getCount() < ex.getMaxStackSize()) {
					int add = Math.min(drop.getCount(), ex.getMaxStackSize() - ex.getCount());
					ex.grow(add);
					drop.shrink(add);
				}
			}
			if (!drop.isEmpty()) {
				for (Direction d : Direction.values()) {
					if (level.getBlockEntity(origin.relative(d)) instanceof Container c && c != this) {
						if (Ic2MachineBlockEntity.insertIntoContainer(c, drop) && drop.isEmpty()) {
							return;
						}
					}
				}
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
			return EuTier.HV.maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return Math.max(0, MAX_EU - this.storedEu);
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			int acc = Math.min(this.getDemandedEu(), Math.max(0, amount));
			if (acc > 0) {
				this.storedEu += acc;
				this.setChanged();
			}
			return acc;
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Rocket Miner | Y=%d | Mined: %d | %,d / %,d EU (HV)",
				this.currentY, this.minedCount, this.storedEu, MAX_EU
			)).withStyle(EuTier.HV.color());
		}

		@Override
		public int getContainerSize() {
			return 19;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.rocket_miner");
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
		protected AbstractContainerMenu createMenu(final int id, final Inventory inv) {
			return new Ic2GenericMachineMenu(Ic2Menus.ROCKET_MINER, Ic2PanelLayout.ROCKET_MINER, id, inv, this, this.data, null);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(19, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
			this.currentY = input.getIntOr("CurrentY", Integer.MIN_VALUE);
			this.scanIndex = input.getIntOr("ScanIndex", 0);
			this.minedCount = input.getIntOr("MinedCount", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
			output.putInt("CurrentY", this.currentY);
			output.putInt("ScanIndex", this.scanIndex);
			output.putInt("MinedCount", this.minedCount);
		}
	}
}
