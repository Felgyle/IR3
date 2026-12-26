package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Fluid-O-Mat: coin-operated fluid cell vending machine (Water / Lava / Fuel / Biofuel Cells)!
 */
public class Ic2FluidOMatBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public Ic2FluidOMatBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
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
		return level.isClientSide() || type != Ic2BlockEntities.FLUID_O_MAT ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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

	public static class Be extends BaseContainerBlockEntity {
		public static final int SLOT_PAY_IN = 0;
		public static final int SLOT_CELL_IN = 1;
		public static final int SLOT_CELL_OUT = 2;
		public static final int SLOT_PAY_STORE = 3;

		private NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
		private int fluidMode = 0; // 0=Water, 1=Lava, 2=Fuel, 3=Biofuel

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return i == 6 ? Be.this.fluidMode : 0;
			}

			@Override
			public void set(final int i, final int v) {
				if (i == 6) Be.this.fluidMode = Math.floorMod(v, 4);
			}

			@Override
			public int getCount() {
				return Ic2GenericMachineMenu.DATA_COUNT;
			}
		};

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.FLUID_O_MAT, pos, state);
		}

		private Item dispensedCell() {
			return switch (Math.floorMod(this.fluidMode, 4)) {
				case 1 -> Ic2Items.LAVA_CELL;
				case 2 -> Ic2Items.FUEL_CELL;
				case 3 -> Ic2Items.BIO_FUEL_CELL;
				default -> Ic2Items.WATER_CELL;
			};
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			ItemStack pay = be.items.get(SLOT_PAY_IN);
			ItemStack cellIn = be.items.get(SLOT_CELL_IN);
			ItemStack cellOut = be.items.get(SLOT_CELL_OUT);
			ItemStack payStore = be.items.get(SLOT_PAY_STORE);
			Item product = be.dispensedCell();

			if (pay.is(Ic2Items.INDUSTRIAL_COIN) && cellIn.is(Ic2Items.EMPTY_CELL)) {
				boolean outOk = cellOut.isEmpty() || (cellOut.is(product) && cellOut.getCount() < cellOut.getMaxStackSize());
				boolean storeOk = payStore.isEmpty() || (payStore.is(Ic2Items.INDUSTRIAL_COIN) && payStore.getCount() < payStore.getMaxStackSize());
				if (outOk && storeOk) {
					pay.shrink(1);
					cellIn.shrink(1);
					if (cellOut.isEmpty()) be.items.set(SLOT_CELL_OUT, new ItemStack(product));
					else cellOut.grow(1);
					if (payStore.isEmpty()) be.items.set(SLOT_PAY_STORE, new ItemStack(Ic2Items.INDUSTRIAL_COIN));
					else payStore.grow(1);
					serverLevel.playSound(null, pos, Ic2Sounds.TRADED, SoundSource.BLOCKS, 0.7F, 1.0F);
					be.setChanged();
				}
			}
		}

		@Override
		public int getContainerSize() {
			return 4;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.fluid_o_mat");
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
			return new Ic2GenericMachineMenu(Ic2Menus.FLUID_O_MAT, Ic2PanelLayout.FLUID_O_MAT, id, inv, this, this.data, (player, btn) -> {
				this.fluidMode = (this.fluidMode + 1) % 4;
				String name = switch (this.fluidMode) {
					case 1 -> "Lava Cell";
					case 2 -> "Fuel Cell";
					case 3 -> "Biofuel Cell";
					default -> "Water Cell";
				};
				player.sendOverlayMessage(Component.literal("Fluid-O-Mat: " + name));
				this.setChanged();
			});
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(4, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.fluidMode = Math.floorMod(input.getIntOr("FluidMode", 0), 4);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("FluidMode", this.fluidMode);
		}
	}
}
