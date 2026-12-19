package com.okoro4ok.ir.world.level.block.entity;

import com.okoro4ok.ir.registry.ModItems;
import com.okoro4ok.ir.world.inventory.CrucibleMenu;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Crucible alloying recipes (order-independent across all 4 input slots).
 */
public final class CrucibleRecipes {
	public record IngredientRequirement(Item item, int count) {
	}

	public record Recipe(List<IngredientRequirement> ingredients, Item resultItem, int resultCount, int smeltTime) {
		public ItemStack createResult() {
			return new ItemStack(this.resultItem, this.resultCount);
		}
	}

	public record Match(Recipe recipe, int[] consumeCounts, int activeInputMask) {
	}

	private static final List<Recipe> RECIPES = List.of(
		// Bronze alloy: 1 Copper Ingot + 1 Tin Ingot -> 2 Bronze Ingots
		new Recipe(
			List.of(
				new IngredientRequirement(Items.COPPER_INGOT, 1),
				new IngredientRequirement(ModItems.TIN_INGOT, 1)
			),
			ModItems.BRONZE_INGOT,
			2,
			80
		)
	);

	private CrucibleRecipes() {
	}

	public static @Nullable Match findMatch(final Container container) {
		ItemStack currentOutput = container.getItem(CrucibleMenu.OUTPUT_SLOT);
		for (Recipe recipe : RECIPES) {
			if (!canAcceptOutput(currentOutput, recipe)) {
				continue;
			}
			Match match = tryMatchRecipe(container, recipe);
			if (match != null) {
				return match;
			}
		}
		return null;
	}

	private static boolean canAcceptOutput(final ItemStack currentOutput, final Recipe recipe) {
		if (currentOutput.isEmpty()) {
			return true;
		}
		return currentOutput.is(recipe.resultItem())
			&& currentOutput.getCount() + recipe.resultCount() <= currentOutput.getMaxStackSize();
	}

	private static @Nullable Match tryMatchRecipe(final Container container, final Recipe recipe) {
		int[] consume = new int[CrucibleMenu.INPUT_SLOT_COUNT];
		int activeMask = 0;

		for (IngredientRequirement req : recipe.ingredients()) {
			int remaining = req.count();
			for (int slot = 0; slot < CrucibleMenu.INPUT_SLOT_COUNT && remaining > 0; slot++) {
				ItemStack stack = container.getItem(slot);
				if (stack.isEmpty() || !stack.is(req.item())) {
					continue;
				}
				int available = stack.getCount() - consume[slot];
				if (available <= 0) {
					continue;
				}
				int take = Math.min(available, remaining);
				consume[slot] += take;
				remaining -= take;
				activeMask |= (1 << slot);
			}
			if (remaining > 0) {
				return null;
			}
		}

		return new Match(recipe, consume, activeMask);
	}
}
