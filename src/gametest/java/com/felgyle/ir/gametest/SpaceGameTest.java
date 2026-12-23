package com.felgyle.ir.gametest;

import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.space.BiomeDomeBuilder;
import com.felgyle.ir.space.GlassHelmetSupport;
import com.felgyle.ir.space.SpaceChunkGenerator;
import com.felgyle.ir.space.SpaceDimensions;
import com.felgyle.ir.space.SpaceManager;
import com.felgyle.ir.world.entity.PigeonEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/**
 * Automated Fabric GameTests verifying bSpace dimension, wearable Glass helmet (+1 armor),
 * breathable airlock cabin detection, Black Hole block registration, and Snail registration.
 */
public final class SpaceGameTest {
	@GameTest(maxTicks = 10)
	public void glassHelmetAndSpaceDimensionLoaded(final GameTestHelper helper) {
		ItemStack glass = new ItemStack(Items.GLASS);
		Equippable equippable = glass.get(DataComponents.EQUIPPABLE);
		if (equippable == null || equippable.slot() != EquipmentSlot.HEAD) {
			helper.fail("Expected vanilla minecraft:glass to be equippable in HEAD slot");
		}
		ItemAttributeModifiers attrs = glass.get(DataComponents.ATTRIBUTE_MODIFIERS);
		double[] armorBonus = {0.0D};
		if (attrs != null) {
			attrs.forEach(EquipmentSlotGroup.HEAD, (attr, mod) -> {
				if (attr.equals(Attributes.ARMOR)) {
					armorBonus[0] += mod.amount();
				}
			});
		}
		if (Math.abs(armorBonus[0] - 1.0D) > 0.001D) {
			helper.fail("Expected minecraft:glass HEAD armor bonus to be 1.0, got " + armorBonus[0]);
		}

		var server = helper.getLevel().getServer();
		ServerLevel spaceLevel = server.getLevel(SpaceDimensions.SPACE_LEVEL);
		if (spaceLevel == null) {
			helper.fail("Expected ir:space dimension to be registered and loaded on server");
		}
		SpaceChunkGenerator.ensureStarterPlatform(spaceLevel);
		if (spaceLevel.getBlockState(new BlockPos(0, SpaceDimensions.SPAWN_Y - 1, 0)).isAir()) {
			helper.fail("Expected starter landing pad under (0, 128, 0) in ir:space");
		}
		// Inside the sealed starter Glass Airlock cabin at (0, 129, -2) vs open space pad at (3, 129, 3)
		if (!SpaceManager.isInBreathableArea(spaceLevel, new BlockPos(0, SpaceDimensions.SPAWN_Y, -2))) {
			helper.fail("Expected sealed airlock cabin (0, 129, -2) to be breathable");
		}
		if (SpaceManager.isInBreathableArea(spaceLevel, new BlockPos(3, SpaceDimensions.SPAWN_Y, 3))) {
			helper.fail("Expected open launch pad (3, 129, 3) NOT to be breathable");
		}
		if (ModBlocks.BLACK_HOLE == Blocks.AIR || ModItems.BLACK_HOLE == Items.AIR) {
			helper.fail("Expected ir:black_hole block and item to be registered");
		}
		if (ModItems.SNAIL_SPAWN_EGG == Items.AIR) {
			helper.fail("Expected ir:snail_spawn_egg to be registered");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void breathableRoomDetectionWorksInChamber(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
		// Build a 3x3x3 sealed glass chamber
		for (int dx = 0; dx <= 2; dx++) {
			for (int dy = 0; dy <= 3; dy++) {
				for (int dz = 0; dz <= 2; dz++) {
					boolean shell = dx == 0 || dx == 2 || dy == 0 || dy == 3 || dz == 0 || dz == 2;
					level.setBlockAndUpdate(origin.offset(dx, dy, dz), shell ? Blocks.GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
			}
		}
		if (!SpaceManager.isInBreathableArea(level, origin.offset(1, 1, 1))) {
			helper.fail("Expected sealed 3x3 glass chamber to be detected as breathable");
		}
		// Break roof block -> leaks into vacuum!
		level.setBlockAndUpdate(origin.offset(1, 3, 1), Blocks.AIR.defaultBlockState());
		if (SpaceManager.isInBreathableArea(level, origin.offset(1, 1, 1))) {
			helper.fail("Expected open-roof chamber NOT to be detected as breathable");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void biomeDomesCoverAllBiomesAndFilterHostiles(final GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		ServerLevel spaceLevel = server.getLevel(SpaceDimensions.SPACE_LEVEL);
		if (spaceLevel == null || !(spaceLevel.getChunkSource().getGenerator() instanceof SpaceChunkGenerator gen)) {
			helper.fail("Expected ir:space to use SpaceChunkGenerator");
			return;
		}
		List<Holder<Biome>> allBiomes = gen.getDomeBiomes();
		if (allBiomes.size() < 60) {
			helper.fail("Expected all vanilla/modded biomes registered in biodomes, got " + allBiomes.size());
		}

		// Verify spiral covers ALL biomes without repeats across the first N non-origin cells
		Set<Identifier> seen = new HashSet<>();
		int n = allBiomes.size();
		for (int gx = -6; gx <= 6; gx++) {
			for (int gz = -6; gz <= 6; gz++) {
				if (gx == 0 && gz == 0) continue;
				int idx = BiomeDomeBuilder.ringIndex(gx, gz) - 1;
				if (idx >= 0 && idx < n) {
					BiomeDomeBuilder.DomeSpec spec = BiomeDomeBuilder.domeForCell(1337L, 42L, gx, gz, allBiomes);
					if (spec != null) {
						seen.add(spec.biomeId());
					}
				}
			}
		}
		if (seen.size() < n - 1) {
			helper.fail("Expected spiral domes to cover nearly all " + n + " biomes in inner ring, saw " + seen.size());
		}

		// Verify mob filter: Slimes allowed in Swamp, blocked in Plains, no Zombies/Skeletons anywhere!
		Holder<Biome> swamp = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getOrThrow(Biomes.SWAMP);
		Holder<Biome> plains = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getOrThrow(Biomes.PLAINS);
		var swampMonsters = BiomeDomeBuilder.filterSpawns(swamp, MobCategory.MONSTER).unwrap();
		if (swampMonsters.size() != 1 || swampMonsters.getFirst().value().type() != EntityTypes.SLIME) {
			helper.fail("Expected ONLY Slime allowed in Swamp biodome MONSTER list");
		}
		if (!BiomeDomeBuilder.filterSpawns(plains, MobCategory.MONSTER).isEmpty()) {
			helper.fail("Expected ZERO hostile mobs in non-swamp biodome MONSTER list");
		}
		if (!BiomeDomeBuilder.isHostileAllowedInDome(Biomes.MANGROVE_SWAMP.identifier(), EntityTypes.SLIME)) {
			helper.fail("Expected Slime allowed in Mangrove Swamp dome");
		}
		if (BiomeDomeBuilder.isHostileAllowedInDome(Biomes.SWAMP.identifier(), EntityTypes.ZOMBIE)) {
			helper.fail("Expected Zombie blocked even in Swamp dome");
		}

		// Verify filterSpawns NEVER returns null across ALL biomes x ALL MobCategory values
		for (Holder<Biome> b : allBiomes) {
			for (MobCategory cat : MobCategory.values()) {
				if (BiomeDomeBuilder.filterSpawns(b, cat) == null) {
					helper.fail("filterSpawns returned null for " + b.unwrapKey() + " / " + cat);
				}
			}
		}

		// Load a real dome chunk at (1, 0) cell, verify clear glass shell AND populateDomeMobs runs cleanly!
		BiomeDomeBuilder.DomeSpec sample = BiomeDomeBuilder.domeForCell(spaceLevel.getSeed(), SpaceManager.getGenerationNonce(), 1, 0, allBiomes);
		if (sample == null) {
			helper.fail("Expected cell (1, 0) to produce a glass biodome");
			return;
		}
		BlockPos topGlass = new BlockPos(sample.cx(), sample.cy() + sample.radius(), sample.cz());
		spaceLevel.getChunk(topGlass);
		boolean foundGlass = false;
		for (int dy = -1; dy <= 1; dy++) {
			if (spaceLevel.getBlockState(topGlass.above(dy)).is(Blocks.GLASS)) {
				foundGlass = true;
			}
		}
		if (!foundGlass) {
			helper.fail("Expected glass shell at top of biodome " + sample.biomeId() + " around " + topGlass);
		}
		// Must not throw NPE when spawning biome mobs for ANY biome
		BiomeDomeBuilder.populateDomeMobs(spaceLevel, sample);
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void barricadedMailboxAndCourierWallImmunityAndSpaceWipe(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos boxPos = helper.absolutePos(new BlockPos(4, 3, 4));
		level.setBlockAndUpdate(boxPos, ModBlocks.MAILBOX.defaultBlockState());
		if (MailDeliveryManager.isMailboxBarricaded(level, boxPos)) {
			helper.fail("Expected unblocked mailbox NOT to be barricaded");
		}
		for (Direction dir : Direction.values()) {
			level.setBlockAndUpdate(boxPos.relative(dir), Blocks.STONE.defaultBlockState());
		}
		if (!MailDeliveryManager.isMailboxBarricaded(level, boxPos)) {
			helper.fail("Expected 6-side enclosed mailbox to be detected as barricaded");
		}
		level.setBlockAndUpdate(boxPos.above(), Blocks.AIR.defaultBlockState());
		if (MailDeliveryManager.isMailboxBarricaded(level, boxPos)) {
			helper.fail("Expected mailbox with open top NOT to be barricaded");
		}

		// Courier wall/fall/cramming immunity check
		PigeonEntity pigeon = ModEntities.PIGEON.create(level, EntitySpawnReason.EVENT);
		if (pigeon == null) {
			helper.fail("Expected PigeonEntity creation to succeed");
			return;
		}
		if (pigeon.hurtServer(level, level.damageSources().inWall(), 5.0F)) {
			helper.fail("Expected PigeonEntity to be immune to inWall damage");
		}
		if (pigeon.hurtServer(level, level.damageSources().flyIntoWall(), 5.0F)) {
			helper.fail("Expected PigeonEntity to be immune to flyIntoWall damage");
		}
		if (pigeon.hurtServer(level, level.damageSources().cramming(), 5.0F)) {
			helper.fail("Expected PigeonEntity to be immune to cramming damage");
		}
		pigeon.discard();

		// /spaces space wipe check: marker block removed, nonce changed, starter platform identical!
		var server = level.getServer();
		long oldNonce = SpaceManager.getGenerationNonce();
		ServerLevel before = server.getLevel(SpaceDimensions.SPACE_LEVEL);
		if (before == null) {
			helper.fail("Expected ir:space loaded before wipe");
			return;
		}
		BlockPos marker = new BlockPos(12, 130, 12);
		before.setBlockAndUpdate(marker, Blocks.DIAMOND_BLOCK.defaultBlockState());
		if (!SpaceManager.requestWipeSpace(server, null)) {
			helper.fail("Expected wipeSpace to succeed");
		}
		long newNonce = SpaceManager.getGenerationNonce();
		if (newNonce == oldNonce) {
			helper.fail("Expected generationNonce to change after wipe");
		}
		ServerLevel after = server.getLevel(SpaceDimensions.SPACE_LEVEL);
		if (after == null) {
			helper.fail("Expected ir:space reloaded after wipe");
			return;
		}
		if (after.getBlockState(marker).is(Blocks.DIAMOND_BLOCK)) {
			helper.fail("Expected marker block to be wiped away after /spaces space wipe");
		}
		if (after.getBlockState(new BlockPos(0, SpaceDimensions.SPAWN_Y - 1, 0)).isAir()) {
			helper.fail("Expected identical starter landing pad preserved after wipe");
		}
		helper.succeed();
	}
}
