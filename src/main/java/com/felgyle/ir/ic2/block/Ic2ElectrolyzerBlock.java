package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2ElectrolyzerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Electrolyzer (LV/MV):
 * - Normal mode (no redstone): electrolyzes {@code ir:water_cell} into {@code ir:electrolyzed_water_cell} (20,000 EU/cell).
 * - Discharge mode (redstone ON): discharges {@code ir:electrolyzed_water_cell} back into {@code ir:water_cell}, emitting 16,000 EU!
 */
public class Ic2ElectrolyzerBlock extends Block implements EntityBlock, IWrenchable {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2ElectrolyzerBlock(final BlockBehaviour.Properties properties) {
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
	protected InteractionResult useWithoutItem(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final BlockHitResult hitResult
	) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Ic2ElectrolyzerBlockEntity be) {
			player.openMenu(be);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean wrenchCanSetFacing(final Level level, final BlockPos pos, final BlockState state, final Direction newFacing, final Player player) {
		return newFacing.getAxis().isHorizontal() && state.getValue(FACING) != newFacing;
	}

	@Override
	public boolean wrenchSetFacing(final Level level, final BlockPos pos, final BlockState state, final Direction newFacing, final Player player) {
		if (wrenchCanSetFacing(level, pos, state, newFacing, player)) {
			level.setBlock(pos, state.setValue(FACING, newFacing), Block.UPDATE_ALL);
			return true;
		}
		return false;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Ic2ElectrolyzerBlockEntity be) {
			Containers.dropContents(level, pos, be);
		}
		level.removeBlock(pos, false);
		Block.popResource(level, pos, new ItemStack(this.asItem()));
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2ElectrolyzerBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.ELECTROLYZER) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2ElectrolyzerBlockEntity.serverTick(lvl, p, st, (Ic2ElectrolyzerBlockEntity) be);
	}

	public static class Ic2ElectrolyzerBlockEntity extends BaseContainerBlockEntity implements IEuSink, IEuSource, IEuInspectable {
		public static final int SLOT_WATER = 0;
		public static final int SLOT_ELECTROLYZED = 1;
		public static final int CONTAINER_SIZE = 2;
		public static final int EU_PER_CELL = 20_000;

		private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		private int storedEu = 0;
		private int soundTimer = 0;
		private boolean discharging = false;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int index) {
				return switch (index) {
					case 0 -> Ic2ElectrolyzerBlockEntity.this.storedEu;
					case 1 -> EU_PER_CELL;
					case 2 -> Ic2ElectrolyzerBlockEntity.this.discharging ? 1 : 0;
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

		public Ic2ElectrolyzerBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.ELECTROLYZER, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2ElectrolyzerBlockEntity be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			be.discharging = serverLevel.hasNeighborSignal(pos);
			boolean working = false;
			boolean dirty = false;

			if (!be.discharging) {
				// Charge Water Cell -> Electrolyzed Water Cell (20,000 EU)
				ItemStack water = be.items.get(SLOT_WATER);
				ItemStack elec = be.items.get(SLOT_ELECTROLYZED);
				if (water.is(Ic2Items.WATER_CELL)
					&& (elec.isEmpty() || (elec.is(Ic2Items.ELECTROLYZED_WATER_CELL) && elec.getCount() < elec.getMaxStackSize()))) {
					if (be.storedEu >= EU_PER_CELL) {
						be.storedEu -= EU_PER_CELL;
						water.shrink(1);
						if (elec.isEmpty()) {
							be.items.set(SLOT_ELECTROLYZED, new ItemStack(Ic2Items.ELECTROLYZED_WATER_CELL));
						} else {
							elec.grow(1);
						}
						dirty = true;
					}
					working = be.storedEu > 0;
				}
			} else {
				// Discharge Electrolyzed Water Cell -> Water Cell (emits 16,000 EU)
				ItemStack elec = be.items.get(SLOT_ELECTROLYZED);
				ItemStack water = be.items.get(SLOT_WATER);
				if (be.storedEu <= 0 && elec.is(Ic2Items.ELECTROLYZED_WATER_CELL)
					&& (water.isEmpty() || (water.is(Ic2Items.WATER_CELL) && water.getCount() < water.getMaxStackSize()))) {
					elec.shrink(1);
					if (water.isEmpty()) {
						be.items.set(SLOT_WATER, new ItemStack(Ic2Items.WATER_CELL));
					} else {
						water.grow(1);
					}
					be.storedEu = 16_000;
					dirty = true;
				}
				if (be.storedEu > 0) {
					int sent = EuEnergyNet.emitEu(serverLevel, pos, be, EuTier.LV.maxPacket(), be.storedEu);
					if (sent > 0) {
						be.storedEu -= sent;
						working = true;
						dirty = true;
					}
				}
			}

			if (state.getValue(ACTIVE) != working) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, working), Block.UPDATE_ALL);
			}
			if (working) {
				if (be.soundTimer <= 0) {
					serverLevel.playSound(null, pos, Ic2Sounds.ELECTROLYZER, SoundSource.BLOCKS, 0.35F, 1.0F);
					be.soundTimer = 50;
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

		@Override
		public boolean canConnectEu(final Direction side) {
			return true;
		}

		@Override
		public boolean acceptsEuFrom(final Direction side) {
			return !this.discharging;
		}

		@Override
		public boolean emitsEuTo(final Direction side) {
			return this.discharging;
		}

		@Override
		public int getMaxInputPacket() {
			return EuTier.MV.maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return this.discharging ? 0 : Math.max(0, EU_PER_CELL - this.storedEu);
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
		public int getSourcePacketSize() {
			return EuTier.LV.maxPacket();
		}

		@Override
		public int getAvailableEu() {
			return this.discharging ? this.storedEu : 0;
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Electrolyzer (%s) | %,d / %,d EU",
				this.discharging ? "Discharge" : "Charge",
				this.storedEu,
				EU_PER_CELL
			)).withStyle(EuTier.MV.color());
		}

		@Override
		public int getContainerSize() {
			return CONTAINER_SIZE;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.electrolyzer");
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
			return new Ic2ElectrolyzerMenu(containerId, playerInventory, this, this.data);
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
}
