package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Industrial Worktable: persistent 3x3 crafting grid (slots 0..8) + crafted output (slot 9) +
 * 9-slot integrated storage buffer (slots 10..18). Press Craft button to assemble recipes cleanly!
 */
public class Ic2IndustrialWorktableBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public Ic2IndustrialWorktableBlock(final BlockBehaviour.Properties properties) {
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
		public static final int SLOT_OUTPUT = 9;
		private NonNullList<ItemStack> items = NonNullList.withSize(19, ItemStack.EMPTY);

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.INDUSTRIAL_WORKTABLE, pos, state);
		}

		public boolean craftOnce(final ServerLevel level) {
			List<ItemStack> grid = new ArrayList<>(9);
			for (int i = 0; i < 9; i++) {
				grid.add(this.items.get(i).copyWithCount(1));
			}
			CraftingInput input = CraftingInput.of(3, 3, grid);
			Optional<RecipeHolder<CraftingRecipe>> match = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
			if (match.isEmpty()) return false;
			ItemStack result = match.get().value().assemble(input);
			if (result.isEmpty()) return false;
			ItemStack out = this.items.get(SLOT_OUTPUT);
			if (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, result) || out.getCount() + result.getCount() > out.getMaxStackSize())) {
				return false;
			}
			for (int i = 0; i < 9; i++) {
				ItemStack st = this.items.get(i);
				if (!st.isEmpty()) {
					// Refill from buffer if stack hits 1
					if (st.getCount() == 1) {
						boolean refilled = false;
						for (int b = 10; b < 19; b++) {
							ItemStack buf = this.items.get(b);
							if (!buf.isEmpty() && ItemStack.isSameItemSameComponents(buf, st)) {
								buf.shrink(1);
								refilled = true;
								break;
							}
						}
						if (!refilled) st.shrink(1);
					} else {
						st.shrink(1);
					}
				}
			}
			if (out.isEmpty()) this.items.set(SLOT_OUTPUT, result.copy());
			else out.grow(result.getCount());
			this.setChanged();
			return true;
		}

		@Override
		public int getContainerSize() {
			return 19;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.industrial_worktable");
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
			return new Ic2GenericMachineMenu(
				Ic2Menus.INDUSTRIAL_WORKTABLE,
				Ic2PanelLayout.INDUSTRIAL_WORKTABLE,
				id,
				inv,
				this,
				new SimpleContainerData(Ic2GenericMachineMenu.DATA_COUNT),
				(player, btn) -> {
					if (this.level instanceof ServerLevel sl) {
						this.craftOnce(sl);
					}
				}
			);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(19, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
		}
	}
}
