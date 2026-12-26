package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.menu.Ic2IronFurnaceMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import org.jspecify.annotations.Nullable;

/**
 * Block entity for the classic IC2 Iron Furnace (160 ticks per smelt = 25% faster, 1.25x fuel burn efficiency).
 */
public class Ic2IronFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int SLOT_INPUT = 0;
	public static final int SLOT_FUEL = 1;
	public static final int SLOT_OUTPUT = 2;
	public static final int CONTAINER_SIZE = 3;
	public static final int COOK_TIME = 160;

	private static final int[] SLOTS_TOP = {SLOT_INPUT};
	private static final int[] SLOTS_SIDE = {SLOT_FUEL};
	private static final int[] SLOTS_BOTTOM = {SLOT_OUTPUT};

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int burnTime = 0;
	private int burnDuration = 0;
	private int cookProgress = 0;
	private int soundTimer = 0;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> Ic2IronFurnaceBlockEntity.this.burnTime;
				case 1 -> Ic2IronFurnaceBlockEntity.this.burnDuration;
				case 2 -> Ic2IronFurnaceBlockEntity.this.cookProgress;
				case 3 -> COOK_TIME;
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
			switch (index) {
				case 0 -> Ic2IronFurnaceBlockEntity.this.burnTime = value;
				case 1 -> Ic2IronFurnaceBlockEntity.this.burnDuration = value;
				case 2 -> Ic2IronFurnaceBlockEntity.this.cookProgress = value;
				default -> {
				}
			}
		}

		@Override
		public int getCount() {
			return 4;
		}
	};

	public Ic2IronFurnaceBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.IRON_FURNACE, pos, state);
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2IronFurnaceBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		boolean dirty = false;
		if (be.burnTime > 0) {
			be.burnTime--;
			dirty = true;
		}

		ItemStack input = be.items.get(SLOT_INPUT);
		ItemStack result = resolveSmeltResult(serverLevel, input);
		boolean canCook = !result.isEmpty() && canInsertOutput(be.items.get(SLOT_OUTPUT), result);

		if (be.burnTime <= 0 && canCook) {
			ItemStack fuel = be.items.get(SLOT_FUEL);
			if (!fuel.isEmpty()) {
				int rawBurn = ResolvableInt.getFromItem(
					fuel,
					DataComponents.COOKING_FUEL,
					CookingFuel::burnTime,
					be.getLootContext(serverLevel),
					0
				);
				if (rawBurn > 0) {
					// 25% more fuel-efficient than vanilla furnace!
					int effBurn = Math.max(1, (rawBurn * 5) / 4);
					be.burnTime = effBurn;
					be.burnDuration = effBurn;
					ItemStackTemplate remainder = fuel.getCraftingRemainder();
					fuel.shrink(1);
					if (fuel.isEmpty() && remainder != null) {
						be.items.set(SLOT_FUEL, remainder.create());
					}
					dirty = true;
				}
			}
		}

		if (be.burnTime > 0 && canCook) {
			be.cookProgress++;
			if (be.cookProgress >= COOK_TIME) {
				be.cookProgress = 0;
				input.shrink(1);
				ItemStack out = be.items.get(SLOT_OUTPUT);
				if (out.isEmpty()) {
					be.items.set(SLOT_OUTPUT, result.copy());
				} else {
					out.grow(result.getCount());
				}
			}
			dirty = true;
		} else if (be.cookProgress > 0) {
			be.cookProgress = Math.max(0, be.cookProgress - 2);
			dirty = true;
		}

		boolean active = be.burnTime > 0;
		if (state.getValue(Ic2IronFurnaceBlock.ACTIVE) != active) {
			serverLevel.setBlock(pos, state.setValue(Ic2IronFurnaceBlock.ACTIVE, active), Block.UPDATE_ALL);
		}
		if (active) {
			if (be.soundTimer <= 0) {
				serverLevel.playSound(null, pos, Ic2Sounds.IRON_FURNACE, SoundSource.BLOCKS, 0.35F, 1.0F);
				be.soundTimer = 60;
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

	public static ItemStack resolveSmeltResult(final ServerLevel level, final ItemStack input) {
		if (input.isEmpty()) {
			return ItemStack.EMPTY;
		}
		SingleRecipeInput recipeInput = new SingleRecipeInput(input);
		return level.recipeAccess()
			.getRecipeFor(RecipeType.SMELTING, recipeInput, level)
			.map(RecipeHolder::value)
			.map((SmeltingRecipe recipe) -> recipe.assemble(recipeInput))
			.orElse(ItemStack.EMPTY);
	}

	private static boolean canInsertOutput(final ItemStack existing, final ItemStack result) {
		if (existing.isEmpty()) {
			return true;
		}
		return ItemStack.isSameItemSameComponents(existing, result)
			&& existing.getCount() + result.getCount() <= existing.getMaxStackSize();
	}

	@Override
	public int[] getSlotsForFace(final Direction side) {
		if (side == Direction.UP) {
			return SLOTS_TOP;
		}
		return side == Direction.DOWN ? SLOTS_BOTTOM : SLOTS_SIDE;
	}

	@Override
	public boolean canPlaceItemThroughFace(final int index, final ItemStack stack, final @Nullable Direction direction) {
		return index != SLOT_OUTPUT;
	}

	@Override
	public boolean canTakeItemThroughFace(final int index, final ItemStack stack, final Direction direction) {
		return index == SLOT_OUTPUT;
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir.iron_furnace");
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
		return new Ic2IronFurnaceMenu(containerId, playerInventory, this, this.data);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.burnTime = input.getIntOr("BurnTime", 0);
		this.burnDuration = input.getIntOr("BurnDuration", 0);
		this.cookProgress = input.getIntOr("CookProgress", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("BurnTime", this.burnTime);
		output.putInt("BurnDuration", this.burnDuration);
		output.putInt("CookProgress", this.cookProgress);
	}
}
