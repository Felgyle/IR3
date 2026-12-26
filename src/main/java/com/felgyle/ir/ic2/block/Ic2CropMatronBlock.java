package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.crop.Ic2CropBlockEntity;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2CropMatronMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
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
 * Classic IC2 Crop-Matron: automatically tends all IC2 Crops in a 9x9x3 volume around it using
 * Fertilizer, Hydration Cells, and Weed-EX from its 9-slot tank/hopper inventory!
 */
public class Ic2CropMatronBlock extends Block implements EntityBlock, IWrenchable {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2CropMatronBlock(final BlockBehaviour.Properties properties) {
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
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Ic2CropMatronBlockEntity be) {
			player.openMenu(be);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Ic2CropMatronBlockEntity be) {
			Containers.dropContents(level, pos, be);
		}
		level.removeBlock(pos, false);
		Block.popResource(level, pos, new ItemStack(this.asItem()));
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2CropMatronBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.CROP_MATRON) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2CropMatronBlockEntity.serverTick(lvl, p, st, (Ic2CropMatronBlockEntity) be);
	}

	public static class Ic2CropMatronBlockEntity extends BaseContainerBlockEntity implements IEuSink, IEuInspectable {
		public static final int CONTAINER_SIZE = 9;
		public static final int MAX_ENERGY = 10_000;
		private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		private int storedEu = 0;
		private int scanTimer = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int index) {
				return index == 0 ? Ic2CropMatronBlockEntity.this.storedEu : MAX_ENERGY;
			}

			@Override
			public void set(final int index, final int value) {
			}

			@Override
			public int getCount() {
				return 2;
			}
		};

		public Ic2CropMatronBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.CROP_MATRON, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2CropMatronBlockEntity be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean active = be.storedEu >= 10;
			if (state.getValue(ACTIVE) != active) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
			}
			if (!active) {
				return;
			}
			if (be.scanTimer > 0) {
				be.scanTimer--;
				return;
			}
			be.scanTimer = 20;

			BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
			for (int dx = -4; dx <= 4; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -4; dz <= 4; dz++) {
						cursor.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
						if (!(serverLevel.getBlockEntity(cursor) instanceof Ic2CropBlockEntity crop)) {
							continue;
						}
						if (be.storedEu >= 10 && crop.getNutrients() < 50 && be.consumeItem(Ic2Items.FERTILIZER)) {
							crop.applyFertilizer();
							be.storedEu -= 10;
							be.setChanged();
						}
						if (be.storedEu >= 10 && crop.getHydration() < 100 && be.consumeItem(Ic2Items.HYDRATION_CELL)) {
							crop.applyHydration();
							be.storedEu -= 10;
							be.setChanged();
						}
						if (be.storedEu >= 10 && crop.getWeedEx() < 50 && be.consumeItem(Ic2Items.WEED_EX)) {
							crop.applyWeedEx();
							be.storedEu -= 10;
							be.setChanged();
						}
					}
				}
			}
		}

		private boolean consumeItem(final Item item) {
			for (int i = 0; i < CONTAINER_SIZE; i++) {
				ItemStack st = this.items.get(i);
				if (st.is(item)) {
					st.shrink(1);
					return true;
				}
			}
			return false;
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
			return Component.literal(String.format("Crop-Matron | %,d / %,d EU (MV)", this.storedEu, MAX_ENERGY)).withStyle(EuTier.MV.color());
		}

		@Override
		public int getContainerSize() {
			return CONTAINER_SIZE;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.crop_matron");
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
			return new Ic2CropMatronMenu(containerId, playerInventory, this, this.data);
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
