package com.okoro4ok.ir.gametest;

import com.okoro4ok.ir.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import java.util.Collections;
import java.util.List;

/**
 * Automated Fabric GameTests verifying tin, silver, bronze, and brass component registrations and crafting/smelting recipes.
 */
public final class MetalsGameTest {
	@GameTest(maxTicks = 10)
	public void allMetalComponentsRegisteredAndCraftable(final GameTestHelper helper) {
		List<String> expectedIds = List.of(
			"tin_ore", "deepslate_tin_ore", "raw_tin", "tin_block", "tin_dust_block",
			"tin_ingot", "tin_nugget", "tin_plate", "tin_sheet", "tin_dust", "tiny_tin_dust",
			"silver_ore", "deepslate_silver_ore", "nether_silver_ore", "raw_silver", "raw_silver_block",
			"silver_block", "silver_dust_block",
			"silver_ingot", "silver_nugget", "silver_plate", "silver_sheet", "silver_dust", "tiny_silver_dust",
			"bronze_block", "bronze_dust_block",
			"bronze_ingot", "bronze_nugget", "bronze_plate", "bronze_sheet", "bronze_dust", "tiny_bronze_dust",
			"brass_block",
			"brass_ingot", "brass_nugget", "brass_plate", "brass_sheet", "brass_dust", "tiny_brass_dust"
		);

		for (String path : expectedIds) {
			Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("ir", path));
			if (item == Items.AIR) {
				helper.fail("Expected registered metal item ir:" + path);
			}
		}

		ServerLevel level = helper.getLevel();

		// 9x tiny dust <-> dust <-> dust_block, 9x nugget <-> ingot <-> block, dust -> ingot smelting & blasting
		assertMetalConversions(helper, level, ModItems.TINY_TIN_DUST, ModItems.TIN_DUST, ModItems.TIN_DUST_BLOCK, ModItems.TIN_NUGGET, ModItems.TIN_INGOT, ModItems.TIN_BLOCK);
		assertMetalConversions(helper, level, ModItems.TINY_SILVER_DUST, ModItems.SILVER_DUST, ModItems.SILVER_DUST_BLOCK, ModItems.SILVER_NUGGET, ModItems.SILVER_INGOT, ModItems.SILVER_BLOCK);
		assertMetalConversions(helper, level, ModItems.TINY_BRONZE_DUST, ModItems.BRONZE_DUST, ModItems.BRONZE_DUST_BLOCK, ModItems.BRONZE_NUGGET, ModItems.BRONZE_INGOT, ModItems.BRONZE_BLOCK);
		assertMetalConversions(helper, level, ModItems.TINY_BRASS_DUST, ModItems.BRASS_DUST, null, ModItems.BRASS_NUGGET, ModItems.BRASS_INGOT, ModItems.BRASS_BLOCK);

		helper.succeed();
	}

	private static void assertMetalConversions(
		final GameTestHelper helper,
		final ServerLevel level,
		final Item tinyDust,
		final Item dust,
		final Item dustBlock,
		final Item nugget,
		final Item ingot,
		final Item block
	) {
		assertPackAndUnpack(helper, level, tinyDust, dust);
		if (dustBlock != null) {
			assertPackAndUnpack(helper, level, dust, dustBlock);
		}
		assertPackAndUnpack(helper, level, nugget, ingot);
		assertPackAndUnpack(helper, level, ingot, block);
		assertSingleRecipe(helper, level, RecipeType.SMELTING, dust, ingot);
		assertSingleRecipe(helper, level, RecipeType.BLASTING, dust, ingot);
	}

	private static void assertPackAndUnpack(
		final GameTestHelper helper,
		final ServerLevel level,
		final Item smallItem,
		final Item largeItem
	) {
		CraftingInput packInput = CraftingInput.of(3, 3, Collections.nCopies(9, new ItemStack(smallItem)));
		var packRecipe = level.recipeAccess()
			.getRecipeFor(RecipeType.CRAFTING, packInput, level)
			.orElseThrow(() -> new AssertionError("Missing 3x3 packing recipe from " + smallItem + " to " + largeItem));
		ItemStack packed = packRecipe.value().assemble(packInput);
		if (!packed.is(largeItem) || packed.getCount() != 1) {
			helper.fail("Expected 1x " + largeItem + " from 9x " + smallItem + ", got " + packed.getCount() + "x " + packed.getItem());
		}

		CraftingInput unpackInput = CraftingInput.of(1, 1, List.of(new ItemStack(largeItem)));
		var unpackRecipe = level.recipeAccess()
			.getRecipeFor(RecipeType.CRAFTING, unpackInput, level)
			.orElseThrow(() -> new AssertionError("Missing unpack recipe from " + largeItem + " to " + smallItem));
		ItemStack unpacked = unpackRecipe.value().assemble(unpackInput);
		if (!unpacked.is(smallItem) || unpacked.getCount() != 9) {
			helper.fail("Expected 9x " + smallItem + " from 1x " + largeItem + ", got " + unpacked.getCount() + "x " + unpacked.getItem());
		}
	}

	private static void assertSingleRecipe(
		final GameTestHelper helper,
		final ServerLevel level,
		final RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type,
		final Item inputItem,
		final Item expectedOutput
	) {
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(inputItem));
		var recipe = level.recipeAccess()
			.getRecipeFor(type, input, level)
			.orElseThrow(() -> new AssertionError("Missing " + type + " recipe for " + inputItem));
		ItemStack output = recipe.value().assemble(input);
		if (!output.is(expectedOutput) || output.getCount() != 1) {
			helper.fail("Expected 1x " + expectedOutput + " from " + type + " " + inputItem + ", got " + output.getCount() + "x " + output.getItem());
		}
	}
}
