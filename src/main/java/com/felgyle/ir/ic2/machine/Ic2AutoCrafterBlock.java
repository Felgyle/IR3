package com.felgyle.ir.ic2.machine;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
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
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * EV Auto-Crafter: stores a 3x3 crafting pattern (slots 0..8) and automatically crafts from
 * its 9 supply slots (9..17) into slot 18 using real Minecraft RecipeManager lookup + EU.
 */
public class Ic2AutoCrafterBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public Ic2AutoCrafterBlock(final BlockBehaviour.Properties properties) {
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
		return level.isClientSide() || type != Ic2BlockEntities.AUTO_CRAFTER ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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

	public static class Be extends net.minecraft.world.level.block.entity.BaseContainerBlockEntity implements IEuSink, IEuInspectable {
		public static final int SLOT_OUT = 18;
		public static final int SLOT_BAT = 19;
		public static final int MAX_EU = 50_000;
		private static final int CRAFT_TICKS = 20;
		private static final int EU_PER_CRAFT = 500;

		private NonNullList<ItemStack> items = NonNullList.withSize(20, ItemStack.EMPTY);
		private int storedEu = 0;
		private int progress = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 4 -> Be.this.progress;
					case 5 -> CRAFT_TICKS;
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
			super(Ic2BlockEntities.AUTO_CRAFTER, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean dirty = false;
			if (be.storedEu < MAX_EU) {
				ItemStack bat = be.items.get(SLOT_BAT);
				if (!bat.isEmpty() && bat.getItem() instanceof IElectricItem) {
					int pulled = EuItemHelper.discharge(bat, Math.min(2048, MAX_EU - be.storedEu), EuTier.EV.level(), false);
					if (pulled > 0) {
						be.storedEu += pulled;
						dirty = true;
					}
				}
			}
			if (be.storedEu >= EU_PER_CRAFT) {
				List<ItemStack> grid = new ArrayList<>(9);
				boolean anyPattern = false;
				for (int i = 0; i < 9; i++) {
					ItemStack p = be.items.get(i);
					if (!p.isEmpty()) {
						anyPattern = true;
						grid.add(p.copyWithCount(1));
					} else {
						grid.add(ItemStack.EMPTY);
					}
				}
				if (anyPattern) {
					CraftingInput input = CraftingInput.of(3, 3, grid);
					Optional<RecipeHolder<CraftingRecipe>> match = serverLevel.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, serverLevel);
					if (match.isPresent()) {
						ItemStack result = match.get().value().assemble(input);
						ItemStack outSlot = be.items.get(SLOT_OUT);
						boolean spaceOk = !result.isEmpty() && (outSlot.isEmpty()
							|| (ItemStack.isSameItemSameComponents(outSlot, result) && outSlot.getCount() + result.getCount() <= outSlot.getMaxStackSize()));
						if (spaceOk && hasSupplies(be.items, grid)) {
							be.progress++;
							if (be.progress >= CRAFT_TICKS) {
								be.progress = 0;
								be.storedEu -= EU_PER_CRAFT;
								consumeSupplies(be.items, grid);
								if (outSlot.isEmpty()) {
									be.items.set(SLOT_OUT, result.copy());
								} else {
									outSlot.grow(result.getCount());
								}
							}
							dirty = true;
						} else if (be.progress > 0) {
							be.progress = 0;
							dirty = true;
						}
					}
				}
			}
			if (dirty) {
				be.setChanged();
			}
		}

		private static boolean hasSupplies(final NonNullList<ItemStack> items, final List<ItemStack> pattern) {
			int[] used = new int[9];
			for (ItemStack req : pattern) {
				if (req.isEmpty()) {
					continue;
				}
				boolean found = false;
				for (int s = 0; s < 9; s++) {
					ItemStack sup = items.get(9 + s);
					if (!sup.isEmpty() && sup.is(req.getItem()) && sup.getCount() - used[s] >= 1) {
						used[s]++;
						found = true;
						break;
					}
				}
				if (!found) {
					return false;
				}
			}
			return true;
		}

		private static void consumeSupplies(final NonNullList<ItemStack> items, final List<ItemStack> pattern) {
			for (ItemStack req : pattern) {
				if (req.isEmpty()) {
					continue;
				}
				for (int s = 0; s < 9; s++) {
					ItemStack sup = items.get(9 + s);
					if (!sup.isEmpty() && sup.is(req.getItem())) {
						sup.shrink(1);
						break;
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
			return EuTier.EV.maxPacket();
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
			return Component.literal(String.format("Auto-Crafter | %,d / %,d EU (EV)", this.storedEu, MAX_EU)).withStyle(EuTier.EV.color());
		}

		@Override
		public int getContainerSize() {
			return 20;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.auto_crafter");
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
			return new Ic2GenericMachineMenu(Ic2Menus.AUTO_CRAFTER, Ic2PanelLayout.AUTO_CRAFTER, id, inv, this, this.data, null);
		}

		@Override
		protected void loadAdditional(final net.minecraft.world.level.storage.ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(20, ItemStack.EMPTY);
			net.minecraft.world.ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
		}

		@Override
		protected void saveAdditional(final net.minecraft.world.level.storage.ValueOutput output) {
			super.saveAdditional(output);
			net.minecraft.world.ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
		}
	}
}
