package com.okoro4ok.ir.gametest;

import com.mojang.serialization.JsonOps;
import com.okoro4ok.ir.cosmetic.CosmeticEquipmentData;
import com.okoro4ok.ir.cosmetic.CosmeticSlotType;
import com.okoro4ok.ir.registry.ModAttachments;
import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.registry.ModItemTags;
import com.okoro4ok.ir.registry.ModItems;
import com.okoro4ok.ir.registry.ModSounds;
import com.okoro4ok.ir.registry.ModWorldgen;
import com.okoro4ok.ir.world.inventory.CrucibleMenu;
import com.okoro4ok.ir.world.inventory.SewingTableMenu;
import com.okoro4ok.ir.world.level.block.CrucibleBlock;
import com.okoro4ok.ir.world.level.block.CrucibleContent;
import com.okoro4ok.ir.world.level.block.RubberLeafCarpetBlock;
import com.okoro4ok.ir.world.level.block.RubberLeavesBlock;
import com.okoro4ok.ir.world.level.block.RubberSapLogBlock;
import com.okoro4ok.ir.world.level.block.SewingTableBlock;
import com.okoro4ok.ir.world.level.block.entity.CrucibleBlockEntity;
import com.okoro4ok.ir.world.level.block.entity.SewingTableBlockEntity;
import com.okoro4ok.ir.world.level.block.entity.SewingTableRecipes;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Automated Fabric GameTests verifying Spruce-style 1x1 and 2x2 mega rubber tree generation.
 */
public final class RubberTreeGameTest {
	@GameTest(structure = "ir-gametest:tree_13x36x13", maxTicks = 20)
	public void singleRubberSaplingGrowsSpruceShapedTree(final GameTestHelper helper) {
		prepareDirtPad(helper, 6, 6, 3);
		BlockPos saplingRel = new BlockPos(6, 1, 6);
		helper.setBlock(saplingRel, ModBlocks.RUBBER_SAPLING);

		ServerLevel level = helper.getLevel();
		boolean grown = ModWorldgen.RUBBER_TREE_GROWER.growTree(
			level,
			level.getChunkSource().getGenerator(),
			helper.absolutePos(saplingRel),
			helper.getBlockState(saplingRel),
			RandomSource.create(42L)
		);
		if (!grown) {
			helper.fail("Expected single rubber sapling to grow");
		}

		TreeStats stats = scanTree(helper, 13, 36, 13);
		if (stats.totalLogs < 8) {
			helper.fail("Expected single rubber tree to have at least 8 logs, got " + stats.totalLogs);
		}
		if (stats.branchLogs == 0) {
			helper.fail("Expected single rubber tree to grow horizontal sequoia branches");
		}
		if (stats.sapLogs < 1 || stats.sapLogs > 3) {
			helper.fail("Expected single rubber tree to have 1..3 sap logs, got " + stats.sapLogs);
		}
		if (stats.inwardFacingSapLogs > 0) {
			helper.fail("Expected single rubber tree sap logs to face outward, got inward=" + stats.inwardFacingSapLogs);
		}
		if (stats.leaves == 0) {
			helper.fail("Expected single rubber tree to have rubber leaves");
		}
		if (isTrunkLog(helper.getBlockState(new BlockPos(7, 1, 6))) || isTrunkLog(helper.getBlockState(new BlockPos(6, 1, 7)))) {
			helper.fail("Expected single rubber tree trunk to be 1x1");
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void sapLogPlacementRandomizesFacingAndVariant(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos placeAbs = helper.absolutePos(new BlockPos(1, 1, 1));
		Set<Direction> facings = new HashSet<>();
		Set<Integer> variants = new HashSet<>();
		ItemStack stack = new ItemStack(ModItems.RUBBER_LOG_SAP);

		for (int i = 0; i < 40; i++) {
			DirectionalPlaceContext ctx = new DirectionalPlaceContext(level, placeAbs, Direction.NORTH, stack, Direction.UP);
			BlockState placed = ModBlocks.RUBBER_LOG_SAP.getStateForPlacement(ctx);
			if (placed == null) {
				helper.fail("Expected non-null placement state for RUBBER_LOG_SAP");
				return;
			}
			facings.add(placed.getValue(RubberSapLogBlock.FACING));
			variants.add(placed.getValue(RubberSapLogBlock.VARIANT));
		}

		if (facings.size() < 2) {
			helper.fail("Expected randomized horizontal facing on RUBBER_LOG_SAP placement, got " + facings);
		}
		if (variants.size() < 2) {
			helper.fail("Expected randomized resin variant (1..4) on RUBBER_LOG_SAP placement, got " + variants);
		}
		helper.succeed();
	}

	@GameTest(structure = "ir-gametest:tree_13x36x13", maxTicks = 20)
	public void diagonalRubberSaplingsGrowMediumBranchedTreeBothDiagonals(final GameTestHelper helper) {
		verifyDiagonalTree(helper, new BlockPos(5, 1, 5), new BlockPos(6, 1, 6), 111L);
		clearVolume(helper, 13, 36, 13);
		verifyDiagonalTree(helper, new BlockPos(6, 1, 5), new BlockPos(5, 1, 6), 222L);
		helper.succeed();
	}

	@GameTest(structure = "ir-gametest:tree_13x36x13", maxTicks = 20)
	public void twoByTwoRubberSaplingsGrowMegaTreeWithMoreOutwardSapLogs(final GameTestHelper helper) {
		prepareDirtPad(helper, 6, 6, 4);
		BlockPos originRel = new BlockPos(5, 1, 5);
		helper.setBlock(5, 1, 5, ModBlocks.RUBBER_SAPLING);
		helper.setBlock(6, 1, 5, ModBlocks.RUBBER_SAPLING);
		helper.setBlock(5, 1, 6, ModBlocks.RUBBER_SAPLING);
		helper.setBlock(6, 1, 6, ModBlocks.RUBBER_SAPLING);

		ServerLevel level = helper.getLevel();
		boolean grown = ModWorldgen.RUBBER_TREE_GROWER.growTree(
			level,
			level.getChunkSource().getGenerator(),
			helper.absolutePos(originRel),
			helper.getBlockState(originRel),
			RandomSource.create(12345L)
		);
		if (!grown) {
			helper.fail("Expected 2x2 rubber saplings to grow mega rubber tree");
		}

		assertMegaTreeValid(helper, originRel);
		helper.succeed();
	}

	@GameTest(structure = "ir-gametest:tree_13x36x13", maxTicks = 20)
	public void megaRubberSpruceAndPineFeaturesPlaceCleanly(final GameTestHelper helper) {
		verifyMegaFeature(helper, ModWorldgen.MEGA_RUBBER_SPRUCE_FEATURE, 1001L);
		clearVolume(helper, 13, 36, 13);
		verifyMegaFeature(helper, ModWorldgen.MEGA_RUBBER_PINE_FEATURE, 2002L);
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void rubberTreesRegisteredInConfiguredBiomes(final GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.SWAMP).value(), ModWorldgen.RUBBER_TREES_FREQUENT, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.MANGROVE_SWAMP).value(), ModWorldgen.RUBBER_TREES_FREQUENT, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.JUNGLE).value(), ModWorldgen.RUBBER_TREES_FREQUENT, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.SPARSE_JUNGLE).value(), ModWorldgen.RUBBER_TREES_FREQUENT, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.BAMBOO_JUNGLE).value(), ModWorldgen.RUBBER_TREES_FREQUENT, false);

		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.TAIGA).value(), ModWorldgen.RUBBER_TREES_TAIGA_RARE, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.OLD_GROWTH_SPRUCE_TAIGA).value(), ModWorldgen.RUBBER_TREES_TAIGA_RARE, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.OLD_GROWTH_PINE_TAIGA).value(), ModWorldgen.RUBBER_TREES_TAIGA_RARE, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.SWAMP).value(), ModWorldgen.RUBBER_TREES_TAIGA_RARE, false);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.JUNGLE).value(), ModWorldgen.RUBBER_TREES_TAIGA_RARE, false);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.FOREST).value(), ModWorldgen.RUBBER_TREES_TAIGA_RARE, false);

		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.FOREST).value(), ModWorldgen.RUBBER_TREES_RARE, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.FLOWER_FOREST).value(), ModWorldgen.RUBBER_TREES_RARE, true);
		assertBiomeHasPlacedFeature(helper, biomes.getOrThrow(Biomes.DAPPLED_FOREST).value(), ModWorldgen.RUBBER_TREES_RARE, true);
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void rubberLeafCarpetAgesThroughAllStagesPreservingState(final GameTestHelper helper) {
		BlockPos groundRel = new BlockPos(1, 0, 1);
		BlockPos carpetRel = new BlockPos(1, 1, 1);
		helper.setBlock(groundRel, Blocks.GRASS_BLOCK);
		helper.setBlock(
			carpetRel,
			ModBlocks.RUBBER_LEAF_CARPET.defaultBlockState()
				.setValue(RubberLeafCarpetBlock.FACING, Direction.EAST)
				.setValue(RubberLeafCarpetBlock.STAGE, 3)
		);

		ServerLevel level = helper.getLevel();
		BlockPos carpetAbs = helper.absolutePos(carpetRel);
		RandomSource random = RandomSource.create(777L);

		Block[] expectedChain = {
			ModBlocks.WILTED_RUBBER_LEAF_CARPET,
			ModBlocks.YELLOWED_RUBBER_LEAF_CARPET,
			ModBlocks.DRIED_RUBBER_LEAF_CARPET,
			ModBlocks.SILVER_RUBBER_LEAF_CARPET
		};

		for (Block expectedNext : expectedChain) {
			boolean aged = false;
			for (int i = 0; i < 200; i++) {
				BlockState current = level.getBlockState(carpetAbs);
				if (current.is(expectedNext)) {
					aged = true;
					break;
				}
				current.randomTick(level, carpetAbs, random);
			}
			BlockState after = level.getBlockState(carpetAbs);
			if (!aged && !after.is(expectedNext)) {
				helper.fail("Expected leaf carpet to age into " + expectedNext + ", stayed " + after.getBlock());
			}
			if (after.getValue(RubberLeafCarpetBlock.FACING) != Direction.EAST
				|| after.getValue(RubberLeafCarpetBlock.STAGE) != 3) {
				helper.fail("Expected leaf carpet aging to preserve FACING=EAST and STAGE=3, got " + after);
			}
		}

		BlockState finalState = level.getBlockState(carpetAbs);
		if (finalState.isRandomlyTicking()) {
			helper.fail("Expected final silver rubber leaf carpet to stop random ticking");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void rubberLeavesSpawnAndStackLeafCarpetsBelow(final GameTestHelper helper) {
		BlockPos groundRel = new BlockPos(1, 0, 1);
		BlockPos carpetRel = new BlockPos(1, 1, 1);
		BlockPos leavesRel = new BlockPos(1, 5, 1);
		helper.setBlock(groundRel, Blocks.GRASS_BLOCK);
		helper.setBlock(leavesRel, ModBlocks.RUBBER_LEAVES.defaultBlockState().setValue(RubberLeavesBlock.PERSISTENT, false));

		ServerLevel level = helper.getLevel();
		BlockPos leavesAbs = helper.absolutePos(leavesRel);
		BlockPos carpetAbs = helper.absolutePos(carpetRel);
		RandomSource random = RandomSource.create(999L);

		RubberLeavesBlock leaves = (RubberLeavesBlock) ModBlocks.RUBBER_LEAVES;
		if (!leaves.tryDropLeafCarpet(level, leavesAbs, random)) {
			helper.fail("Expected rubber leaves to spawn a new leaf carpet on sturdy ground below");
		}
		BlockState first = level.getBlockState(carpetAbs);
		if (!first.is(ModBlocks.RUBBER_LEAF_CARPET) || first.getValue(RubberLeafCarpetBlock.STAGE) != 1) {
			helper.fail("Expected fresh rubber_leaf_carpet with stage=1, got " + first);
		}

		for (int expectedStage = 2; expectedStage <= 4; expectedStage++) {
			if (!leaves.tryDropLeafCarpet(level, leavesAbs, random)) {
				helper.fail("Expected rubber leaves to stack carpet to stage " + expectedStage);
			}
			int actualStage = level.getBlockState(carpetAbs).getValue(RubberLeafCarpetBlock.STAGE);
			if (actualStage != expectedStage) {
				helper.fail("Expected carpet stage=" + expectedStage + ", got " + actualStage);
			}
		}

		if (leaves.tryDropLeafCarpet(level, leavesAbs, random)) {
			helper.fail("Expected rubber leaves not to exceed stage 4");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void cosmeticAccessoriesPartitionedBySlotTagsAndEquipSimultaneously(final GameTestHelper helper) {
		if (ModItems.ALL_HATS.size() != 80) {
			helper.fail("Expected 80 registered cosmetic head items, got " + ModItems.ALL_HATS.size());
		}
		int glassesCount = 0;
		int masksCount = 0;
		int hatsCount = 0;
		int earsCount = 0;
		for (Item item : ModItems.ALL_HATS) {
			ItemStack stack = new ItemStack(item);
			if (stack.getMaxStackSize() != 1) {
				helper.fail("Expected accessory " + item + " maxStackSize=1, got " + stack.getMaxStackSize());
			}
			boolean isGlasses = stack.is(ModItemTags.GLASSES);
			boolean isMask = stack.is(ModItemTags.MASKS);
			boolean isHat = stack.is(ModItemTags.HATS);
			boolean isEars = stack.is(ModItemTags.EARS);
			int matchCount = (isGlasses ? 1 : 0) + (isMask ? 1 : 0) + (isHat ? 1 : 0) + (isEars ? 1 : 0);
			if (matchCount != 1) {
				helper.fail("Expected accessory " + item + " to belong to exactly one cosmetic tag, matched " + matchCount);
			}
			if (isGlasses) {
				glassesCount++;
			} else if (isMask) {
				masksCount++;
			} else if (isEars) {
				earsCount++;
			} else {
				hatsCount++;
			}
		}
		if (glassesCount != 9 || masksCount != 7 || hatsCount != 59 || earsCount != 5) {
			helper.fail("Expected tag counts glasses=9, masks=7, hats=59, ears=5, got " + glassesCount + "/" + masksCount + "/" + hatsCount + "/" + earsCount);
		}
		for (Item item : ModItems.HATS) {
			if (!new ItemStack(item).is(ModItemTags.HATS)) {
				helper.fail("Expected ModItems.HATS item " + item + " to have tag ir:hats");
			}
		}
		for (Item item : ModItems.EARS) {
			if (!new ItemStack(item).is(ModItemTags.EARS)) {
				helper.fail("Expected ModItems.EARS item " + item + " to have tag ir:ears");
			}
		}
		for (Item item : ModItems.MASKS) {
			if (!new ItemStack(item).is(ModItemTags.MASKS)) {
				helper.fail("Expected ModItems.MASKS item " + item + " to have tag ir:masks");
			}
		}
		for (Item item : ModItems.GLASSES) {
			if (!new ItemStack(item).is(ModItemTags.GLASSES)) {
				helper.fail("Expected ModItems.GLASSES item " + item + " to have tag ir:glasses");
			}
		}

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		InventoryMenu menu = player.inventoryMenu;
		Slot glassesSlot = menu.getSlot(CosmeticSlotType.GLASSES.menuSlotIndex());
		Slot hatSlot = menu.getSlot(CosmeticSlotType.HAT.menuSlotIndex());
		Slot maskSlot = menu.getSlot(CosmeticSlotType.MASK.menuSlotIndex());
		Slot earsSlot = menu.getSlot(CosmeticSlotType.EARS.menuSlotIndex());

		// Verify strict slot filtering
		ItemStack glasses = new ItemStack(ModItems.SUNGLASSES);
		ItemStack mask = new ItemStack(ModItems.RESPIRATOR);
		ItemStack hat = new ItemStack(ModItems.SOMIE);
		ItemStack ears = new ItemStack(ModItems.NEKO_EARS);
		if (!glassesSlot.mayPlace(glasses) || hatSlot.mayPlace(glasses) || maskSlot.mayPlace(glasses) || earsSlot.mayPlace(glasses)) {
			helper.fail("Expected sunglasses to fit only in glasses slot");
		}
		if (!glassesSlot.mayPlace(new ItemStack(ModItems.DISGUISE_HAT)) || !glassesSlot.mayPlace(new ItemStack(ModItems.NECOARC_EYES))) {
			helper.fail("Expected disguise glasses and necoarc eyes to fit in glasses slot");
		}
		if (!maskSlot.mayPlace(mask) || glassesSlot.mayPlace(mask) || hatSlot.mayPlace(mask) || earsSlot.mayPlace(mask)) {
			helper.fail("Expected respirator to fit only in mask slot");
		}
		if (!maskSlot.mayPlace(new ItemStack(ModItems.CIGARETTE_HAT)) || !maskSlot.mayPlace(new ItemStack(ModItems.BEEKEEPER_MASK))) {
			helper.fail("Expected cigarette and beekeeper mask to fit in mask slot");
		}
		if (!hatSlot.mayPlace(hat) || glassesSlot.mayPlace(hat) || maskSlot.mayPlace(hat) || earsSlot.mayPlace(hat)) {
			helper.fail("Expected somie hat to fit only in hat slot");
		}
		ItemStack chemicalRespirator = new ItemStack(ModItems.CHEMICAL_RESPIRATOR);
		if (!hatSlot.mayPlace(chemicalRespirator) || glassesSlot.mayPlace(chemicalRespirator) || maskSlot.mayPlace(chemicalRespirator) || earsSlot.mayPlace(chemicalRespirator)) {
			helper.fail("Expected chemical respirator to fit only in hat slot");
		}
		if (!earsSlot.mayPlace(ears) || glassesSlot.mayPlace(ears) || maskSlot.mayPlace(ears) || hatSlot.mayPlace(ears)) {
			helper.fail("Expected neko ears to fit only in ears slot");
		}

		// Equip vanilla helmet + glasses + mask + hat + ears simultaneously (via Shift-click for cosmetics)
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
		player.getInventory().setItem(0, glasses.copy());
		player.getInventory().setItem(1, mask.copy());
		player.getInventory().setItem(2, hat.copy());
		player.getInventory().setItem(3, ears.copy());
		menu.quickMoveStack(player, InventoryMenu.USE_ROW_SLOT_START);
		menu.quickMoveStack(player, InventoryMenu.USE_ROW_SLOT_START + 1);
		menu.quickMoveStack(player, InventoryMenu.USE_ROW_SLOT_START + 2);
		menu.quickMoveStack(player, InventoryMenu.USE_ROW_SLOT_START + 3);

		CosmeticEquipmentData equipped = ModAttachments.getCosmeticEquipment(player);
		if (!player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)) {
			helper.fail("Expected vanilla diamond helmet to stay equipped in HEAD slot");
		}
		if (!equipped.glasses().is(ModItems.SUNGLASSES)
			|| !equipped.mask().is(ModItems.RESPIRATOR)
			|| !equipped.hat().is(ModItems.SOMIE)
			|| !equipped.ears().is(ModItems.NEKO_EARS)) {
			helper.fail("Expected glasses + mask + hat + ears all equipped simultaneously, got " + equipped);
		}
		if (!equipped.hasHat()) {
			helper.fail("Expected equipped.hasHat() to be true when hat slot is occupied");
		}

		// Verify CosmeticEquipmentData Codec persistence round-trip for all 4 slots
		var encoded = CosmeticEquipmentData.CODEC.encodeStart(JsonOps.INSTANCE, equipped).getOrThrow();
		CosmeticEquipmentData decoded = CosmeticEquipmentData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
		if (!ItemStack.isSameItemSameComponents(decoded.glasses(), equipped.glasses())
			|| !ItemStack.isSameItemSameComponents(decoded.mask(), equipped.mask())
			|| !ItemStack.isSameItemSameComponents(decoded.hat(), equipped.hat())
			|| !ItemStack.isSameItemSameComponents(decoded.ears(), equipped.ears())) {
			helper.fail("Expected CosmeticEquipmentData CODEC round-trip to preserve all 4 slots");
		}

		// Shift-click hat, mask, and ears back out to inventory
		menu.quickMoveStack(player, CosmeticSlotType.HAT.menuSlotIndex());
		menu.quickMoveStack(player, CosmeticSlotType.MASK.menuSlotIndex());
		menu.quickMoveStack(player, CosmeticSlotType.EARS.menuSlotIndex());
		CosmeticEquipmentData afterUnequip = ModAttachments.getCosmeticEquipment(player);
		if (afterUnequip.hasHat() || !afterUnequip.mask().isEmpty() || !afterUnequip.ears().isEmpty()) {
			helper.fail("Expected Shift-clicking hat/mask/ears slots to unequip them, got " + afterUnequip);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void crucibleFillsAndEmptiesLavaBucketAndSewingTableHasTallShape(final GameTestHelper helper) {
		BlockPos crucibleRel = new BlockPos(1, 1, 1);
		BlockPos crucibleAbs = helper.absolutePos(crucibleRel);
		helper.setBlock(crucibleRel, ModBlocks.CRUCIBLE.defaultBlockState().setValue(CrucibleBlock.FACING, Direction.SOUTH));

		ServerLevel level = helper.getLevel();
		BlockState emptyState = level.getBlockState(crucibleAbs);
		if (emptyState.getValue(CrucibleBlock.CONTENT) != CrucibleContent.EMPTY || emptyState.getLightEmission() != 0) {
			helper.fail("Expected fresh crucible to be EMPTY with light=0");
		}

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(crucibleAbs), Direction.UP, crucibleAbs, false);
		emptyState.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);

		BlockState filledState = level.getBlockState(crucibleAbs);
		if (filledState.getValue(CrucibleBlock.CONTENT) != CrucibleContent.LAVA || filledState.getLightEmission() != 15) {
			helper.fail("Expected lava-filled crucible to have CONTENT=LAVA and light=15");
		}
		if (!player.getMainHandItem().is(Items.BUCKET)) {
			helper.fail("Expected lava bucket to become empty bucket in survival, got " + player.getMainHandItem());
		}

		// Clean lava scoops back into a lava bucket
		filledState.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
		BlockState emptiedState = level.getBlockState(crucibleAbs);
		if (emptiedState.getValue(CrucibleBlock.CONTENT) != CrucibleContent.EMPTY || !player.getMainHandItem().is(Items.LAVA_BUCKET)) {
			helper.fail("Expected empty bucket to scoop clean lava back out of crucible");
		}

		// Refill with fresh lava and test bronze smelting through all slag darkening thresholds (2, 4, 8, 16, 32)
		emptiedState.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
		if (!(level.getBlockEntity(crucibleAbs) instanceof CrucibleBlockEntity crucibleBe)) {
			helper.fail("Expected CrucibleBlockEntity at crucible position");
			return;
		}
		var rawMenu = crucibleBe.createMenu(1, player.getInventory(), player);
		if (!(rawMenu instanceof CrucibleMenu crucibleMenu)) {
			helper.fail("Expected CrucibleMenu from CrucibleBlockEntity");
			return;
		}
		if (crucibleMenu.getSlot(CrucibleMenu.OUTPUT_SLOT).mayPlace(new ItemStack(Items.IRON_INGOT))) {
			helper.fail("Expected crucible output slot to reject manual item placement");
		}

		crucibleBe.setItem(0, new ItemStack(Items.COPPER_INGOT, 20));
		crucibleBe.setItem(1, new ItemStack(ModItems.TIN_INGOT, 20));

		// Run 16 bronze crafts (32 bronze ingots total) and verify state at 2, 4, 8, 16, 32
		for (int craft = 1; craft <= 16; craft++) {
			for (int t = 0; t < 80; t++) {
				CrucibleBlockEntity.serverTick(level, crucibleAbs, level.getBlockState(crucibleAbs), crucibleBe);
			}
			int expectedBronze = craft * 2;
			ItemStack out = crucibleBe.getItem(CrucibleMenu.OUTPUT_SLOT);
			if (!out.is(ModItems.BRONZE_INGOT) || out.getCount() != expectedBronze) {
				helper.fail("After craft " + craft + " expected " + expectedBronze + " bronze ingots, got " + out);
			}
			CrucibleContent actualContent = level.getBlockState(crucibleAbs).getValue(CrucibleBlock.CONTENT);
			CrucibleContent expectedContent = CrucibleContent.forSmeltedCount(expectedBronze);
			if (actualContent != expectedContent) {
				helper.fail("At " + expectedBronze + " ingots expected " + expectedContent + ", got " + actualContent);
			}
		}

		// At 32 ingots (SLAG_5), further ticking must NOT craft more bronze even with inputs left
		for (int t = 0; t < 100; t++) {
			CrucibleBlockEntity.serverTick(level, crucibleAbs, level.getBlockState(crucibleAbs), crucibleBe);
		}
		if (crucibleBe.getItem(CrucibleMenu.OUTPUT_SLOT).getCount() != 32) {
			helper.fail("Expected smelting to stop at 32 ingots (SLAG_5), got " + crucibleBe.getItem(CrucibleMenu.OUTPUT_SLOT).getCount());
		}

		// Dump slag using an empty bucket: crucible becomes EMPTY and bucket stays empty
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
		level.getBlockState(crucibleAbs).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
		if (level.getBlockState(crucibleAbs).getValue(CrucibleBlock.CONTENT) != CrucibleContent.EMPTY
			|| !player.getMainHandItem().is(Items.BUCKET)
			|| crucibleBe.getSmeltedCount() != 0) {
			helper.fail("Expected dumping slag with empty bucket to reset crucible to EMPTY and keep bucket empty");
		}

		BlockPos tableRel = new BlockPos(3, 1, 1);
		BlockPos tableAbs = helper.absolutePos(tableRel);
		helper.setBlock(tableRel, ModBlocks.SEWING_TABLE.defaultBlockState().setValue(SewingTableBlock.FACING, Direction.EAST));
		double maxY = level.getBlockState(tableAbs).getShape(level, tableAbs).max(Direction.Axis.Y);
		if (maxY <= 1.2) {
			helper.fail("Expected sewing table shape to include tall spool stand (maxY > 1.2), got " + maxY);
		}
		if (!(level.getBlockEntity(tableAbs) instanceof SewingTableBlockEntity sewingBe)) {
			helper.fail("Expected SewingTableBlockEntity at sewing table position");
			return;
		}
		var rawSewingMenu = sewingBe.createMenu(2, player.getInventory(), player);
		if (!(rawSewingMenu instanceof SewingTableMenu sewingMenu)) {
			helper.fail("Expected SewingTableMenu from SewingTableBlockEntity");
			return;
		}
		if (sewingMenu.getSlot(SewingTableMenu.OUTPUT_SLOT).mayPlace(new ItemStack(Items.STRING))) {
			helper.fail("Expected sewing table output slot to reject manual item placement");
		}
		player.getInventory().setItem(3, new ItemStack(Items.STRING, 4));
		sewingMenu.quickMoveStack(player, SewingTableMenu.CONTAINER_SLOT_COUNT + 27 + 3);
		if (!sewingBe.getItem(0).is(Items.STRING) || sewingBe.getItem(0).getCount() != 4) {
			helper.fail("Expected Shift-click to move string into sewing table 3x3 grid slot 0");
		}
		if (ModSounds.CRUCIBLE_INGOT_CASTING == null
			|| ModSounds.CRUCIBLE_BOILING == null
			|| ModSounds.SEWING_TABLE_WORKING == null
			|| ModSounds.SEWING_TABLE_STOP_WORKING == null) {
			helper.fail("Expected all 4 machine sound events to be registered");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void crucibleLiquidBurnsAndAppliesSlagEffectsByStage(final GameTestHelper helper) {
		BlockPos posRel = new BlockPos(1, 1, 1);
		BlockPos posAbs = helper.absolutePos(posRel);
		ServerLevel level = helper.getLevel();

		// 1. Fresh LAVA: burns (300 ticks), no nausea or poison
		helper.setBlock(posRel, ModBlocks.CRUCIBLE.defaultBlockState().setValue(CrucibleBlock.CONTENT, CrucibleContent.LAVA));
		Pig pigLava = helper.spawn(EntityTypes.PIG, posRel);
		triggerCrucibleContact(level, posAbs, pigLava);
		if (pigLava.getRemainingFireTicks() != CrucibleBlock.LAVA_BURN_TICKS) {
			helper.fail("Expected LAVA crucible to ignite entity for " + CrucibleBlock.LAVA_BURN_TICKS + " ticks, got " + pigLava.getRemainingFireTicks());
		}
		if (pigLava.hasEffect(MobEffects.NAUSEA) || pigLava.hasEffect(MobEffects.POISON)) {
			helper.fail("Expected fresh LAVA crucible not to apply nausea or poison");
		}

		// 2. SLAG_2 (after 4 ingots): burns + nausea (300 ticks), no poison
		helper.setBlock(posRel, ModBlocks.CRUCIBLE.defaultBlockState().setValue(CrucibleBlock.CONTENT, CrucibleContent.SLAG_2));
		Pig pigSlag2 = helper.spawn(EntityTypes.PIG, posRel);
		triggerCrucibleContact(level, posAbs, pigSlag2);
		if (pigSlag2.getRemainingFireTicks() != CrucibleBlock.LAVA_BURN_TICKS
			|| !pigSlag2.hasEffect(MobEffects.NAUSEA)
			|| pigSlag2.getEffect(MobEffects.NAUSEA).getDuration() != CrucibleBlock.LAVA_BURN_TICKS
			|| pigSlag2.hasEffect(MobEffects.POISON)) {
			helper.fail("Expected SLAG_2 crucible to apply burn + 300t nausea without poison");
		}

		// 3. SLAG_4 (after 16 ingots): burns + nausea (300 ticks) + poison (300 ticks)
		helper.setBlock(posRel, ModBlocks.CRUCIBLE.defaultBlockState().setValue(CrucibleBlock.CONTENT, CrucibleContent.SLAG_4));
		Pig pigSlag4 = helper.spawn(EntityTypes.PIG, posRel);
		triggerCrucibleContact(level, posAbs, pigSlag4);
		if (pigSlag4.getRemainingFireTicks() != CrucibleBlock.LAVA_BURN_TICKS
			|| !pigSlag4.hasEffect(MobEffects.NAUSEA)
			|| pigSlag4.getEffect(MobEffects.NAUSEA).getDuration() != CrucibleBlock.LAVA_BURN_TICKS
			|| !pigSlag4.hasEffect(MobEffects.POISON)
			|| pigSlag4.getEffect(MobEffects.POISON).getDuration() != CrucibleBlock.LAVA_BURN_TICKS) {
			helper.fail("Expected SLAG_4 crucible to apply burn + 300t nausea + 300t poison");
		}
		helper.succeed();
	}

	private static void triggerCrucibleContact(final ServerLevel level, final BlockPos pos, final Pig entity) {
		InsideBlockEffectApplier.StepBasedCollector collector = new InsideBlockEffectApplier.StepBasedCollector();
		level.getBlockState(pos).entityInside(level, pos, entity, collector, true);
		collector.applyAndClear(entity);
	}

	private static void assertBiomeHasPlacedFeature(
		final GameTestHelper helper,
		final Biome biome,
		final ResourceKey<PlacedFeature> expectedKey,
		final boolean expectedPresent
	) {
		int stepIndex = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();
		var features = biome.getGenerationSettings().features();
		boolean found = stepIndex < features.size()
			&& features.get(stepIndex).stream().anyMatch(holder -> holder.is(expectedKey));
		if (found != expectedPresent) {
			helper.fail("Expected placed feature " + expectedKey.identifier() + " present=" + expectedPresent + ", got " + found);
		}
	}

	private static void verifyMegaFeature(final GameTestHelper helper, final ResourceKey<Feature> featureKey, final long seed) {
		prepareDirtPad(helper, 6, 6, 4);
		BlockPos originRel = new BlockPos(5, 1, 5);
		ServerLevel level = helper.getLevel();
		Feature feature = level.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(featureKey).value();
		boolean placed = feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), helper.absolutePos(originRel));
		if (!placed) {
			helper.fail("Expected feature " + featureKey.identifier() + " to place");
		}
		assertMegaTreeValid(helper, originRel);
	}

	private static void assertMegaTreeValid(final GameTestHelper helper, final BlockPos originRel) {
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				BlockPos basePos = originRel.offset(dx, 0, dz);
				if (!isTrunkLog(helper.getBlockState(basePos))) {
					helper.fail("Expected 2x2 mega trunk log at " + basePos);
				}
			}
		}

		TreeStats stats = scanTree(helper, 13, 36, 13);
		if (stats.maxTrunkY < 13) {
			helper.fail("Expected mega rubber tree height >= 13, got maxTrunkY=" + stats.maxTrunkY);
		}
		if (stats.branchLogs == 0) {
			helper.fail("Expected mega rubber tree to have horizontal sequoia branches");
		}
		if (stats.sapLogs < 8 || stats.sapLogs > 18) {
			helper.fail("Expected mega rubber tree to have 8..18 sap logs, got " + stats.sapLogs);
		}
		if (stats.inwardFacingSapLogs > 0) {
			helper.fail("Expected all mega rubber tree sap logs to face outward, found " + stats.inwardFacingSapLogs + " inward");
		}
		if (stats.leaves == 0) {
			helper.fail("Expected mega rubber tree to have rubber leaves");
		}
	}

	private static void verifyDiagonalTree(
		final GameTestHelper helper,
		final BlockPos saplingA,
		final BlockPos saplingB,
		final long seed
	) {
		prepareDirtPad(helper, 6, 6, 4);
		BlockState readySapling = ModBlocks.RUBBER_SAPLING.defaultBlockState().setValue(SaplingBlock.STAGE, 1);
		helper.setBlock(saplingA, readySapling);
		helper.setBlock(saplingB, readySapling);

		ServerLevel level = helper.getLevel();
		((SaplingBlock) ModBlocks.RUBBER_SAPLING).advanceTree(level, helper.absolutePos(saplingA), readySapling, RandomSource.create(seed));

		if (!isTrunkLog(helper.getBlockState(saplingA)) || !isTrunkLog(helper.getBlockState(saplingB))) {
			helper.fail("Expected both diagonal sapling positions " + saplingA + " and " + saplingB + " to become trunk logs");
		}

		TreeStats stats = scanTree(helper, 13, 36, 13);
		if (stats.maxTrunkY < 13) {
			helper.fail("Expected medium diagonal rubber tree height >= 13, got maxTrunkY=" + stats.maxTrunkY);
		}
		if (stats.branchLogs == 0) {
			helper.fail("Expected medium diagonal rubber tree to have horizontal branches");
		}
		if (stats.sapLogs < 3 || stats.sapLogs > 6) {
			helper.fail("Expected medium diagonal rubber tree to have 3..6 sap logs, got " + stats.sapLogs);
		}
		if (stats.inwardFacingSapLogs > 0) {
			helper.fail("Expected diagonal rubber tree sap logs to face outward, got inward=" + stats.inwardFacingSapLogs);
		}
		if (stats.leaves == 0) {
			helper.fail("Expected medium diagonal rubber tree to have leaves");
		}
	}

	@GameTest(maxTicks = 10)
	public void sewingTableCoversAllCosmeticsAndCraftsAndTogglesWorkingState(final GameTestHelper helper) {
		Set<Item> craftable = new HashSet<>();
		for (SewingTableRecipes.Recipe recipe : SewingTableRecipes.allRecipes()) {
			craftable.add(recipe.resultItem());
		}
		for (Item item : ModItems.ALL_HATS) {
			if (!craftable.contains(item)) {
				helper.fail("Missing SewingTable recipe for cosmetic item " + item);
			}
		}

		BlockPos tableRel = new BlockPos(1, 1, 1);
		BlockPos tableAbs = helper.absolutePos(tableRel);
		helper.setBlock(tableRel, ModBlocks.SEWING_TABLE.defaultBlockState().setValue(SewingTableBlock.FACING, Direction.NORTH));
		ServerLevel level = helper.getLevel();
		if (!(level.getBlockEntity(tableAbs) instanceof SewingTableBlockEntity sewingBe)) {
			helper.fail("Expected SewingTableBlockEntity");
			return;
		}

		// Verify all 80 recipes match uniquely without pattern collisions
		for (SewingTableRecipes.Recipe recipe : SewingTableRecipes.allRecipes()) {
			sewingBe.clearContent();
			for (int y = 0; y < recipe.height(); y++) {
				for (int x = 0; x < recipe.width(); x++) {
					Item ing = recipe.at(x, y);
					if (ing != null) {
						sewingBe.setItem(y * SewingTableMenu.GRID_SIZE + x, new ItemStack(ing));
					}
				}
			}
			SewingTableRecipes.Match match = SewingTableRecipes.findMatch(sewingBe);
			if (match == null || match.recipe().resultItem() != recipe.resultItem()) {
				helper.fail("Recipe collision or mismatch for " + recipe.resultItem() + ", got " + (match != null ? match.recipe().resultItem() : "null"));
			}
		}
		sewingBe.clearContent();

		// Opening the sewing table GUI with empty grid activates WORKING state (spinning spools + working sound)
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(tableAbs.getX() + 0.5, tableAbs.getY(), tableAbs.getZ() + 1.5);
		player.openMenu(sewingBe);
		SewingTableBlockEntity.serverTick(level, tableAbs, level.getBlockState(tableAbs), sewingBe);
		if (!level.getBlockState(tableAbs).getValue(SewingTableBlock.WORKING)) {
			helper.fail("Expected SewingTableBlock.WORKING=true while player is in the GUI");
		}
		if (!sewingBe.shouldPlayWorkingSound()) {
			helper.fail("Expected SewingTable working sound active while player is in the GUI");
		}
		player.closeContainer();
		SewingTableBlockEntity.serverTick(level, tableAbs, level.getBlockState(tableAbs), sewingBe);
		if (level.getBlockState(tableAbs).getValue(SewingTableBlock.WORKING)) {
			helper.fail("Expected SewingTableBlock.WORKING=false after player closes empty GUI");
		}
		if (sewingBe.shouldPlayWorkingSound()) {
			helper.fail("Expected SewingTable working sound stopped immediately after closing GUI");
		}

		// Craft Chemical Respirator from 3x3 recipe
		sewingBe.setItem(0, new ItemStack(ModItems.BRASS_SHEET));
		sewingBe.setItem(1, new ItemStack(Items.GLASS_PANE));
		sewingBe.setItem(2, new ItemStack(ModItems.BRASS_SHEET));
		sewingBe.setItem(3, new ItemStack(ModItems.SILICONE));
		sewingBe.setItem(4, new ItemStack(Items.CHARCOAL));
		sewingBe.setItem(5, new ItemStack(ModItems.SILICONE));
		sewingBe.setItem(6, new ItemStack(Items.LEATHER));
		sewingBe.setItem(7, new ItemStack(Items.STRING));
		sewingBe.setItem(8, new ItemStack(Items.LEATHER));
		for (int tick = 0; tick < SewingTableRecipes.DEFAULT_SEW_TIME; tick++) {
			SewingTableBlockEntity.serverTick(level, tableAbs, level.getBlockState(tableAbs), sewingBe);
		}
		if (!sewingBe.getItem(SewingTableMenu.OUTPUT_SLOT).is(ModItems.CHEMICAL_RESPIRATOR)) {
			helper.fail("Expected Chemical Respirator in output slot after crafting, got " + sewingBe.getItem(SewingTableMenu.OUTPUT_SLOT));
		}
		if (sewingBe.shouldPlayWorkingSound()) {
			helper.fail("Expected SewingTable working sound stopped immediately after crafting completes");
		}

		// Craft Cheese Slice to verify bucket crafting remainder leaves empty bucket
		sewingBe.clearContent();
		sewingBe.setItem(0, new ItemStack(Items.MILK_BUCKET));
		sewingBe.setItem(1, new ItemStack(Items.DYE.yellow()));
		for (int tick = 0; tick < SewingTableRecipes.DEFAULT_SEW_TIME; tick++) {
			SewingTableBlockEntity.serverTick(level, tableAbs, level.getBlockState(tableAbs), sewingBe);
		}
		if (!sewingBe.getItem(SewingTableMenu.OUTPUT_SLOT).is(ModItems.CHEESE_SLICE)) {
			helper.fail("Expected Cheese Slice in output slot");
		}
		if (!sewingBe.getItem(0).is(Items.BUCKET)) {
			helper.fail("Expected empty bucket remainder in slot 0, got " + sewingBe.getItem(0));
		}
		helper.succeed();
	}

	private static void prepareDirtPad(final GameTestHelper helper, final int centerX, final int centerZ, final int radius) {
		for (int x = centerX - radius; x <= centerX + radius; x++) {
			for (int z = centerZ - radius; z <= centerZ + radius; z++) {
				helper.setBlock(x, 0, z, Blocks.DIRT);
			}
		}
	}

	private static void clearVolume(final GameTestHelper helper, final int sizeX, final int sizeY, final int sizeZ) {
		for (int x = 0; x < sizeX; x++) {
			for (int y = 0; y < sizeY; y++) {
				for (int z = 0; z < sizeZ; z++) {
					helper.setBlock(x, y, z, Blocks.AIR);
				}
			}
		}
	}

	private static TreeStats scanTree(final GameTestHelper helper, final int sizeX, final int sizeY, final int sizeZ) {
		int totalLogs = 0;
		int branchLogs = 0;
		int sapLogs = 0;
		int inwardFacingSapLogs = 0;
		int leaves = 0;
		int maxTrunkY = 0;

		for (int x = 0; x < sizeX; x++) {
			for (int y = 1; y < sizeY; y++) {
				for (int z = 0; z < sizeZ; z++) {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState state = helper.getBlockState(pos);
					if (state.is(ModBlocks.RUBBER_LOG)) {
						totalLogs++;
						maxTrunkY = Math.max(maxTrunkY, y);
						if (state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y) {
							branchLogs++;
						}
					} else if (state.is(ModBlocks.RUBBER_LOG_SAP)) {
						totalLogs++;
						sapLogs++;
						maxTrunkY = Math.max(maxTrunkY, y);
						Direction facing = state.getValue(RubberSapLogBlock.FACING);
						BlockState frontState = helper.getBlockState(pos.relative(facing));
						if (isTrunkLog(frontState)) {
							inwardFacingSapLogs++;
						}
					} else if (state.is(ModBlocks.RUBBER_LEAVES)) {
						leaves++;
					}
				}
			}
		}

		return new TreeStats(totalLogs, branchLogs, sapLogs, inwardFacingSapLogs, leaves, maxTrunkY);
	}

	private static boolean isTrunkLog(final BlockState state) {
		return state.is(ModBlocks.RUBBER_LOG) || state.is(ModBlocks.RUBBER_LOG_SAP);
	}

	private record TreeStats(int totalLogs, int branchLogs, int sapLogs, int inwardFacingSapLogs, int leaves, int maxTrunkY) {
	}
}
