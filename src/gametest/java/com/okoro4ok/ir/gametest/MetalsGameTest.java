package com.okoro4ok.ir.gametest;

import com.okoro4ok.ir.registry.ModAttachments;
import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.registry.ModItems;
import com.okoro4ok.ir.world.entity.SlimeVariantHelper;
import com.okoro4ok.ir.world.level.block.BridgerBlock;
import com.okoro4ok.ir.world.level.block.BridgerBlockManager;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;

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
			"tin_ingot", "tin_nugget", "tin_plate", "tin_sheet", "tin_dust", "tiny_tin_dust", "tin_gear",
			"silver_ore", "deepslate_silver_ore", "nether_silver_ore", "raw_silver", "raw_silver_block",
			"silver_block", "silver_dust_block",
			"silver_ingot", "silver_nugget", "silver_plate", "silver_sheet", "silver_dust", "tiny_silver_dust", "silver_gear",
			"bronze_block", "bronze_dust_block",
			"bronze_ingot", "bronze_nugget", "bronze_plate", "bronze_sheet", "bronze_dust", "tiny_bronze_dust", "bronze_gear",
			"brass_block",
			"brass_ingot", "brass_nugget", "brass_plate", "brass_sheet", "brass_dust", "tiny_brass_dust", "brass_gear",
			"bridger"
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

		// Verify 1 plate + 4 nuggets -> 16 gears for all 4 metals
		assertGearRecipe(helper, level, ModItems.TIN_PLATE, ModItems.TIN_NUGGET, ModItems.TIN_GEAR);
		assertGearRecipe(helper, level, ModItems.SILVER_PLATE, ModItems.SILVER_NUGGET, ModItems.SILVER_GEAR);
		assertGearRecipe(helper, level, ModItems.BRONZE_PLATE, ModItems.BRONZE_NUGGET, ModItems.BRONZE_GEAR);
		assertGearRecipe(helper, level, ModItems.BRASS_PLATE, ModItems.BRASS_NUGGET, ModItems.BRASS_GEAR);

		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void bridgerExtendsRetractsAndPreventsDuplication(final GameTestHelper helper) {
		// Layout: [Oak Planks][Bridger SOUTH][Oak Planks] at z=1, gap at z=2..4 (3 blocks),
		//         [Oak Planks][Bridger NORTH][Oak Planks] at z=5 (exact same Y=2!)
		helper.setBlock(new BlockPos(1, 2, 1), Blocks.OAK_PLANKS);
		helper.setBlock(new BlockPos(2, 2, 1), ModBlocks.BRIDGER.defaultBlockState().setValue(BridgerBlock.FACING, Direction.SOUTH));
		helper.setBlock(new BlockPos(3, 2, 1), Blocks.OAK_PLANKS);

		helper.setBlock(new BlockPos(1, 2, 5), Blocks.OAK_PLANKS);
		helper.setBlock(new BlockPos(2, 2, 5), ModBlocks.BRIDGER.defaultBlockState().setValue(BridgerBlock.FACING, Direction.NORTH));
		helper.setBlock(new BlockPos(3, 2, 5), Blocks.OAK_PLANKS);

		// Power the first Bridger with a redstone block underneath (2, 1, 1)
		helper.setBlock(new BlockPos(2, 1, 1), Blocks.REDSTONE_BLOCK);

		ServerLevel level = helper.getLevel();
		BlockPos absBridger1 = helper.absolutePos(new BlockPos(2, 2, 1));
		BlockPos absBridger2 = helper.absolutePos(new BlockPos(2, 2, 5));
		BlockPos absMidBridge = helper.absolutePos(new BlockPos(2, 2, 3));

		// Verify both Bridgers turned ACTIVE and built the full 3x3 oak plank bridge!
		if (!level.getBlockState(absBridger1).getValue(BridgerBlock.ACTIVE)
			|| !level.getBlockState(absBridger2).getValue(BridgerBlock.ACTIVE)) {
			helper.fail("Expected both paired Bridgers to activate on redstone power");
		}
		for (int z = 2; z <= 4; z++) {
			for (int x = 1; x <= 3; x++) {
				BlockPos absP = helper.absolutePos(new BlockPos(x, 2, z));
				if (!level.getBlockState(absP).is(Blocks.OAK_PLANKS) || !BridgerBlockManager.isGenerated(level, absP)) {
					helper.fail("Expected tracked oak_planks bridge block at " + absP);
				}
			}
		}

		// Verify ANTI-DUPLICATION: pistons cannot push generated bridge blocks, and Block.getDrops returns 0 items!
		BlockState midState = level.getBlockState(absMidBridge);
		if (PistonBaseBlock.isPushable(midState, level, absMidBridge, Direction.EAST, false, Direction.EAST)) {
			helper.fail("Expected Bridger-generated block to be non-pushable by pistons");
		}
		List<ItemStack> drops = Block.getDrops(midState, level, absMidBridge, null);
		if (!drops.isEmpty()) {
			helper.fail("Expected ZERO drops from breaking Bridger-generated block (anti-dupe), got " + drops);
		}

		// Remove redstone power -> bridge must cleanly retract & both Bridgers return to ACTIVE=false!
		helper.setBlock(new BlockPos(2, 1, 1), Blocks.AIR);
		if (level.getBlockState(absBridger1).getValue(BridgerBlock.ACTIVE)
			|| level.getBlockState(absBridger2).getValue(BridgerBlock.ACTIVE)) {
			helper.fail("Expected both Bridgers to deactivate when unpowered");
		}
		for (int z = 2; z <= 4; z++) {
			for (int x = 1; x <= 3; x++) {
				BlockPos absP = helper.absolutePos(new BlockPos(x, 2, z));
				if (absP.equals(absMidBridge)) {
					continue;
				}
				if (!level.getBlockState(absP).isAir() || BridgerBlockManager.isGenerated(level, absP)) {
					helper.fail("Expected retracted bridge block to be cleared at " + absP);
				}
			}
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void coloredSlimesAndRedstoneLampsPlusWork(final GameTestHelper helper) {
		// 1. Verify all 19 Redstone Lamps Plus items are registered and light up when powered!
		List<String> lampIds = List.of(
			"white_redstone_lamp", "light_gray_redstone_lamp", "gray_redstone_lamp", "black_redstone_lamp",
			"brown_redstone_lamp", "red_redstone_lamp", "orange_redstone_lamp", "yellow_redstone_lamp",
			"lime_redstone_lamp", "green_redstone_lamp", "cyan_redstone_lamp", "light_blue_redstone_lamp",
			"blue_redstone_lamp", "purple_redstone_lamp", "magenta_redstone_lamp", "pink_redstone_lamp",
			"soul_lamp", "end_stone_brick_lamp", "nether_brick_lamp"
		);
		for (String id : lampIds) {
			if (BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("ir", id)) == Items.AIR) {
				helper.fail("Expected registered lamp item ir:" + id);
			}
		}
		helper.setBlock(new BlockPos(2, 2, 2), ModBlocks.RED_REDSTONE_LAMP);
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.REDSTONE_BLOCK);
		BlockPos absLamp = helper.absolutePos(new BlockPos(2, 2, 2));
		if (!helper.getLevel().getBlockState(absLamp).getValue(RedstoneLampBlock.LIT)) {
			helper.fail("Expected ir:red_redstone_lamp to light up when powered by redstone");
		}

		// 2. Verify spawned Slime gets assigned a Sludgy Slime variant (0..29) + TNT embed & ignition!
		Slime slime = helper.spawn(EntityTypes.SLIME, new BlockPos(3, 2, 3));
		int variant = ModAttachments.getSlimeVariant(slime);
		if (variant < 0 || variant >= SlimeVariantHelper.VARIANT_COUNT) {
			helper.fail("Expected Slime to receive a Sludgy Slime variant in [0..29], got " + variant);
		}
		SlimeVariantHelper.embedTnt(slime);
		if (!ModAttachments.getSlimeHasTnt(slime) || slime.getCustomName() == null || !"TNT".equals(slime.getCustomName().getString())) {
			helper.fail("Expected embedTnt to mark slime as TNT-loaded with red 'TNT' name");
		}
		SlimeVariantHelper.igniteTnt(slime);
		if (ModAttachments.getSlimeTntFuse(slime) != SlimeVariantHelper.TNT_FUSE_TICKS) {
			helper.fail("Expected igniteTnt to start 30-tick fuse");
		}
		helper.succeed();
	}

	private static void assertGearRecipe(
		final GameTestHelper helper,
		final ServerLevel level,
		final Item plate,
		final Item nugget,
		final Item expectedGear
	) {
		CraftingInput input = CraftingInput.of(3, 3, List.of(
			ItemStack.EMPTY, new ItemStack(nugget), ItemStack.EMPTY,
			new ItemStack(nugget), new ItemStack(plate), new ItemStack(nugget),
			ItemStack.EMPTY, new ItemStack(nugget), ItemStack.EMPTY
		));
		var recipe = level.recipeAccess()
			.getRecipeFor(RecipeType.CRAFTING, input, level)
			.orElseThrow(() -> new AssertionError("Missing gear recipe for " + expectedGear));
		ItemStack result = recipe.value().assemble(input);
		if (!result.is(expectedGear) || result.getCount() != 16) {
			helper.fail("Expected 16x " + expectedGear + ", got " + result.getCount() + "x " + result.getItem());
		}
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
