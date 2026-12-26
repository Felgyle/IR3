package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.item.BatteryItem;
import com.felgyle.ir.ic2.menu.Ic2PumpMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Electric Pump (LV, 200 EU per fluid source):
 * - Pumps Water or Lava from a 9x9x8 pool beneath it into Empty Cells or Buckets!
 * - Also pumps Lava directly into adjacent Geothermal Generators (classic IC2 synergy!).
 */
public class Ic2PumpBlockEntity extends BaseContainerBlockEntity implements IEuSink, IEuInspectable {
	public static final int SLOT_CONTAINER_IN = 0;
	public static final int SLOT_CONTAINER_OUT = 1;
	public static final int SLOT_BATTERY = 2;
	public static final int CONTAINER_SIZE = 3;
	public static final int MAX_ENERGY = 4_000;
	public static final int PUMP_COST = 200;

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int storedEu = 0;
	private int progress = 0;
	private int soundTimer = 0;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> Ic2PumpBlockEntity.this.storedEu;
				case 1 -> MAX_ENERGY;
				case 2 -> Ic2PumpBlockEntity.this.progress;
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
		}

		@Override
		public int getCount() {
			return 3;
		}
	};

	public Ic2PumpBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.PUMP, pos, state);
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2PumpBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		boolean dirty = false;

		if (be.storedEu < MAX_ENERGY) {
			ItemStack bat = be.items.get(SLOT_BATTERY);
			if (!bat.isEmpty() && bat.getItem() instanceof IElectricItem electric) {
				if (electric instanceof BatteryItem b && b.isSingleUse()) {
					be.storedEu += Math.min(b.getMaxEu(bat), MAX_ENERGY - be.storedEu);
					bat.shrink(1);
					dirty = true;
				} else {
					int pulled = EuItemHelper.discharge(bat, Math.min(32, MAX_ENERGY - be.storedEu), EuTier.LV.level(), false);
					if (pulled > 0) {
						be.storedEu += pulled;
						dirty = true;
					}
				}
			}
		}

		ItemStack in = be.items.get(SLOT_CONTAINER_IN);
		boolean wantsCell = in.is(Ic2Items.EMPTY_CELL);
		boolean wantsBucket = in.is(Items.BUCKET);
		boolean working = false;

		if ((wantsCell || wantsBucket) && be.storedEu >= PUMP_COST) {
			BlockPos sourcePos = findFluidSourceBelow(serverLevel, pos);
			if (sourcePos != null) {
				FluidState fluid = serverLevel.getFluidState(sourcePos);
				Item filled = null;
				if (fluid.is(Fluids.WATER)) {
					filled = wantsCell ? Ic2Items.WATER_CELL : Items.WATER_BUCKET;
				} else if (fluid.is(Fluids.LAVA)) {
					filled = wantsCell ? Ic2Items.LAVA_CELL : Items.LAVA_BUCKET;
				}
				ItemStack out = be.items.get(SLOT_CONTAINER_OUT);
				boolean canOut = filled != null && (out.isEmpty() || (out.is(filled) && out.getCount() < out.getMaxStackSize()));
				if (canOut) {
					working = true;
					be.progress += 10;
					if (be.progress >= 200) {
						be.progress = 0;
						be.storedEu -= PUMP_COST;
						serverLevel.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
						in.shrink(1);
						if (out.isEmpty()) {
							be.items.set(SLOT_CONTAINER_OUT, new ItemStack(filled));
						} else {
							out.grow(1);
						}
					}
					dirty = true;
				}
			} else if (be.progress > 0) {
				be.progress = 0;
				dirty = true;
			}
		} else if (be.progress > 0) {
			be.progress = 0;
			dirty = true;
		}

		if (state.getValue(Ic2PumpBlock.ACTIVE) != working) {
			serverLevel.setBlock(pos, state.setValue(Ic2PumpBlock.ACTIVE, working), Block.UPDATE_ALL);
		}
		if (working) {
			if (be.soundTimer <= 0) {
				serverLevel.playSound(null, pos, Ic2Sounds.PUMP, SoundSource.BLOCKS, 0.4F, 1.0F);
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

	private static @Nullable BlockPos findFluidSourceBelow(final ServerLevel level, final BlockPos pumpPos) {
		// Check directly below first, then scan outward 9x9 down 8 blocks
		for (int dy = 1; dy <= 8; dy++) {
			int y = pumpPos.getY() - dy;
			if (y < level.getMinY()) {
				break;
			}
			for (int r = 0; r <= 4; r++) {
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						if (Math.abs(dx) != r && Math.abs(dz) != r) {
							continue;
						}
						BlockPos p = new BlockPos(pumpPos.getX() + dx, y, pumpPos.getZ() + dz);
						FluidState fs = level.getFluidState(p);
						if (fs.isSource() && (fs.is(Fluids.WATER) || fs.is(Fluids.LAVA))) {
							return p;
						}
					}
				}
			}
		}
		return null;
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
		return EuTier.LV.maxPacket();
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
		return Component.literal(String.format("Pump | %,d / %,d EU (LV)", this.storedEu, MAX_ENERGY)).withStyle(EuTier.LV.color());
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir.pump");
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
		return new Ic2PumpMenu(containerId, playerInventory, this, this.data);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.storedEu = input.getIntOr("StoredEu", 0);
		this.progress = input.getIntOr("Progress", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("StoredEu", this.storedEu);
		output.putInt("Progress", this.progress);
	}
}
