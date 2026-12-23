package com.felgyle.ir.gametest;

import com.felgyle.ir.compat.SpaceLightMeltingCompat;
import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.space.BiomeDomeBuilder;
import com.felgyle.ir.space.SpaceBiomeSource;
import com.felgyle.ir.space.SpaceChunkGenerator;
import com.felgyle.ir.space.SpaceConfig;
import com.felgyle.ir.space.SpaceDimensions;
import com.felgyle.ir.space.SpaceDomeLighting;
import com.felgyle.ir.space.SpaceLightBlock;
import com.felgyle.ir.space.SpaceLightMeltingHelper;
import com.felgyle.ir.space.SpaceManager;
import com.felgyle.ir.space.SpaceWorldgenContext;
import com.felgyle.ir.world.entity.PigeonEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Automated Fabric GameTests verifying bSpace dimension, wearable Glass helmet (+1 armor),
 * breathable airlock cabin detection, Black Hole block, space_light_0..15 blocks & non-melting ice/snow,
 * real biome spheres (including large showcase spheres), multi-noise oceans/caves, and /spaces space wipe.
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
	public void spaceLightBlocksEmitExactLevelsAndNeverMeltSnowOrIce(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// 1. Verify all 16 space_light_0..15 blocks & items exist with exact light emission 0..15 and zero collision
		for (int i = 0; i <= 15; i++) {
			Block block = ModBlocks.SPACE_LIGHTS[i];
			if (!(block instanceof SpaceLightBlock lightBlock)) {
				helper.fail("Expected ModBlocks.SPACE_LIGHTS[" + i + "] to be SpaceLightBlock");
				return;
			}
			BlockState st = block.defaultBlockState();
			if (st.getLightEmission() != i || lightBlock.getLightEmissionLevel() != i) {
				helper.fail("Expected space_light_" + i + " to emit light level " + i + ", got " + st.getLightEmission());
				return;
			}
			if (ModItems.SPACE_LIGHTS[i] == Items.AIR || !SpaceLightBlock.isSpaceLightItem(ModItems.SPACE_LIGHTS[i])) {
				helper.fail("Expected item space_light_" + i + " to be registered and recognized");
				return;
			}
			if (!SpaceLightMeltingHelper.isNonMeltingLightSource(st)) {
				helper.fail("Expected space_light_" + i + " to be recognized as a non-melting light source");
				return;
			}
			if (!st.getCollisionShape(level, helper.absolutePos(new BlockPos(2, 2, 2))).isEmpty()) {
				helper.fail("Expected space_light_" + i + " to have empty collision shape");
				return;
			}
		}

		// 2. Verify space_light_15 next to Ice and Snow NEVER triggers melting, while a real Torch DOES!
		BlockPos icePos = helper.absolutePos(new BlockPos(2, 2, 2));
		BlockPos snowPos = helper.absolutePos(new BlockPos(4, 2, 2));
		level.setBlockAndUpdate(icePos, Blocks.ICE.defaultBlockState());
		level.setBlockAndUpdate(icePos.above(), ModBlocks.SPACE_LIGHT_15.defaultBlockState());
		level.setBlockAndUpdate(snowPos.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(snowPos, Blocks.SNOW.defaultBlockState());
		level.setBlockAndUpdate(snowPos.above(), ModBlocks.SPACE_LIGHT_15.defaultBlockState());

		int iceEffective = SpaceLightMeltingCompat.adjustIceBlockLight(level, icePos, level.getBlockState(icePos), 14);
		if (iceEffective != 0) {
			helper.fail("Expected space_light_15 NOT to melt adjacent ice (effective light=" + iceEffective + ")");
		}
		int snowEffective = SpaceLightMeltingCompat.adjustSnowBlockLight(level, snowPos, 14);
		if (snowEffective != 0) {
			helper.fail("Expected space_light_15 NOT to melt adjacent snow (effective light=" + snowEffective + ")");
		}

		// Place a real torch adjacent to snow -> real melting MUST still happen!
		level.setBlockAndUpdate(snowPos.east(), Blocks.TORCH.defaultBlockState());
		int snowWithTorch = SpaceLightMeltingCompat.adjustSnowBlockLight(level, snowPos, 13);
		if (snowWithTorch != 13) {
			helper.fail("Expected real torch adjacent to snow to still melt snow (got effective light=" + snowWithTorch + ")");
		}

		// 3. Verify concentric level falloff is strictly monotonic from center (15) to outer shell (8)
		int centerLvl = SpaceDomeLighting.concentricLevel(0.0D, 15, 8);
		int midLvl = SpaceDomeLighting.concentricLevel(0.5D, 15, 8);
		int edgeLvl = SpaceDomeLighting.concentricLevel(1.0D, 15, 8);
		if (!(centerLvl == 15 && edgeLvl == 8 && midLvl < centerLvl && midLvl > edgeLvl)) {
			helper.fail("Expected smooth concentric falloff 15 -> mid -> 8, got " + centerLvl + " -> " + midLvl + " -> " + edgeLvl);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void breathableRoomDetectionWorksInChamber(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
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
		level.setBlockAndUpdate(origin.offset(1, 3, 1), Blocks.AIR.defaultBlockState());
		if (SpaceManager.isInBreathableArea(level, origin.offset(1, 1, 1))) {
			helper.fail("Expected open-roof chamber NOT to be detected as breathable");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void biomeDomesHaveShowcaseSpheresMultiNoiseAndSpaceLights(final GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		ServerLevel spaceLevel = server.getLevel(SpaceDimensions.SPACE_LEVEL);
		if (spaceLevel == null || !(spaceLevel.getChunkSource().getGenerator() instanceof SpaceChunkGenerator gen)) {
			helper.fail("Expected ir:space to use SpaceChunkGenerator");
			return;
		}
		if (!(gen.getBiomeSource() instanceof SpaceBiomeSource biomeSource)) {
			helper.fail("Expected ir:space to use SpaceBiomeSource");
			return;
		}
		List<Holder<Biome>> allBiomes = gen.getDomeBiomes();
		if (allBiomes.size() < 60) {
			helper.fail("Expected all vanilla/modded biomes registered in biodomes, got " + allBiomes.size());
		}
		if (biomeSource.possibleBiomes().size() < allBiomes.size()) {
			helper.fail("Expected SpaceBiomeSource.possibleBiomes() to expose all dome biomes, got " + biomeSource.possibleBiomes().size());
		}
		SpaceWorldgenContext ctx = gen.getWorldgenContext();
		if (ctx == null) {
			helper.fail("Expected SpaceWorldgenContext (NoiseGeneratorSettings + Multi-Noise) to be initialized");
			return;
		}

		// Verify spiral covers all biomes AND includes large showcase spheres (radius >= showcaseDomeRadiusMin)
		Set<Identifier> seen = new HashSet<>();
		int showcaseCount = 0;
		int standardCount = 0;
		int n = allBiomes.size();
		for (int gx = -6; gx <= 6; gx++) {
			for (int gz = -6; gz <= 6; gz++) {
				if (gx == 0 && gz == 0) continue;
				int idx = BiomeDomeBuilder.ringIndex(gx, gz) - 1;
				if (idx >= 0 && idx < n) {
					BiomeDomeBuilder.DomeSpec spec = BiomeDomeBuilder.domeForCell(1337L, 42L, gx, gz, allBiomes);
					if (spec != null) {
						seen.add(spec.biomeId());
						if (spec.showcase() && spec.radius() >= SpaceConfig.get().showcaseDomeRadiusMin) {
							showcaseCount++;
						} else {
							standardCount++;
						}
					}
				}
			}
		}
		if (seen.size() < n - 1) {
			helper.fail("Expected spiral domes to cover nearly all " + n + " biomes in inner ring, saw " + seen.size());
		}
		if (showcaseCount == 0 || standardCount == 0) {
			helper.fail("Expected a mix of large showcase spheres (" + showcaseCount + ") and standard spheres (" + standardCount + ")");
		}

		// Verify real multi-noise ocean & cave resolvers work cleanly
		Holder<Biome> ocean = server.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.OCEAN);
		BiomeDomeBuilder.DomeSpec oceanSpec = new BiomeDomeBuilder.DomeSpec(
			1, 0, 200, 63, 200, 40, true, 63, ocean, Biomes.OCEAN.identifier(), BiomeDomeBuilder.Family.OCEAN, 9973L
		);
		Holder<Biome> resolvedOcean = ctx.resolveOceanBiome(oceanSpec, 200, 50, 200);
		if (resolvedOcean == null) {
			helper.fail("Expected multi-noise ocean resolver to return a valid ocean biome");
		}
		Holder<Biome> resolvedCave = ctx.resolveUndergroundCaveBiome(oceanSpec, 200, 30, 200, 0.55F);
		if (resolvedCave == null) {
			helper.fail("Expected multi-noise cave resolver to return a valid cave biome");
		}

		// Verify getNaturalSpawns NEVER returns null across ALL biomes x ALL MobCategory values
		for (Holder<Biome> b : allBiomes) {
			for (MobCategory cat : MobCategory.values()) {
				if (BiomeDomeBuilder.getNaturalSpawns(b, cat) == null) {
					helper.fail("getNaturalSpawns returned null for " + b.unwrapKey() + " / " + cat);
				}
			}
		}

		// Load a real non-cave dome chunk, verify GLASS shell, ZERO vanilla Blocks.LIGHT, and concentric ir:space_light_*!
		BiomeDomeBuilder.DomeSpec sample = null;
		for (int gx = 1; gx <= 4 && sample == null; gx++) {
			BiomeDomeBuilder.DomeSpec candidate = BiomeDomeBuilder.domeForCell(spaceLevel.getSeed(), SpaceManager.getGenerationNonce(), gx, 0, allBiomes);
			if (candidate != null && !BiomeDomeBuilder.isCaveFamily(candidate.family()) && !BiomeDomeBuilder.isCaveBiome(candidate.biomeId())) {
				sample = candidate;
			}
		}
		if (sample == null) {
			helper.fail("Expected a non-cave biodome in cells (1..4, 0)");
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
		boolean sawVanillaLight = false;
		boolean sawSpaceLight = false;
		int scanR = Math.min(sample.radius() - 2, 16);
		for (int dx = -scanR; dx <= scanR; dx++) {
			for (int dy = -scanR; dy <= scanR; dy++) {
				for (int dz = -scanR; dz <= scanR; dz++) {
					BlockPos p = new BlockPos(sample.cx() + dx, sample.cy() + dy, sample.cz() + dz);
					if (!spaceLevel.isLoaded(p)) {
						continue;
					}
					BlockState st = spaceLevel.getBlockState(p);
					if (st.is(Blocks.LIGHT)) {
						sawVanillaLight = true;
					}
					if (SpaceLightBlock.isSpaceLightState(st)) {
						sawSpaceLight = true;
					}
				}
			}
		}
		if (sawVanillaLight) {
			helper.fail("Expected ZERO vanilla Blocks.LIGHT inside biodome " + sample.biomeId());
		}
		if (!sawSpaceLight) {
			helper.fail("Expected ir:space_light_* inside non-cave biodome " + sample.biomeId());
		}

		// Must not throw when populating mobs via real SpawnPlacements rules
		BiomeDomeBuilder.populateDomeMobs(spaceLevel, sample);

		// Also locate & verify a real ocean dome and a real dark cave dome in the spiral!
		BiomeDomeBuilder.DomeSpec oceanDome = null;
		BiomeDomeBuilder.DomeSpec caveDome = null;
		for (int gx = -6; gx <= 6 && (oceanDome == null || caveDome == null); gx++) {
			for (int gz = -6; gz <= 6 && (oceanDome == null || caveDome == null); gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(spaceLevel.getSeed(), SpaceManager.getGenerationNonce(), gx, gz, allBiomes);
				if (d == null) continue;
				if (oceanDome == null && BiomeDomeBuilder.isOceanFamily(d.family())) {
					oceanDome = d;
				}
				if (caveDome == null && BiomeDomeBuilder.isCaveFamily(d.family())) {
					caveDome = d;
				}
			}
		}
		if (oceanDome == null || caveDome == null) {
			helper.fail("Expected both ocean and cave biodomes in inner spiral");
			return;
		}
		// Load ocean dome center chunk -> verify water present, ZERO vanilla Blocks.LIGHT!
		spaceLevel.getChunk(new BlockPos(oceanDome.cx(), oceanDome.cy(), oceanDome.cz()));
		boolean oceanHasWater = false;
		boolean oceanHasVanillaLight = false;
		for (int dx = -6; dx <= 6; dx++) {
			for (int dy = -10; dy <= 10; dy++) {
				for (int dz = -6; dz <= 6; dz++) {
					BlockPos p = new BlockPos(oceanDome.cx() + dx, oceanDome.cy() + dy, oceanDome.cz() + dz);
					if (!spaceLevel.isLoaded(p)) continue;
					BlockState st = spaceLevel.getBlockState(p);
					if (st.is(Blocks.WATER) || (SpaceLightBlock.isSpaceLightState(st) && st.getValue(SpaceLightBlock.WATERLOGGED))) {
						oceanHasWater = true;
					}
					if (st.is(Blocks.LIGHT)) {
						oceanHasVanillaLight = true;
					}
				}
			}
		}
		if (!oceanHasWater) {
			helper.fail("Expected ocean biodome " + oceanDome.biomeId() + " to contain water");
		}
		if (oceanHasVanillaLight) {
			helper.fail("Expected ZERO vanilla Blocks.LIGHT inside ocean biodome " + oceanDome.biomeId());
		}

		// Load cave dome center chunk -> verify ZERO space_light_* and ZERO vanilla Blocks.LIGHT!
		spaceLevel.getChunk(new BlockPos(caveDome.cx(), caveDome.cy(), caveDome.cz()));
		for (int dx = -6; dx <= 6; dx++) {
			for (int dy = -6; dy <= 6; dy++) {
				for (int dz = -6; dz <= 6; dz++) {
					BlockPos p = new BlockPos(caveDome.cx() + dx, caveDome.cy() + dy, caveDome.cz() + dz);
					if (!spaceLevel.isLoaded(p)) continue;
					BlockState st = spaceLevel.getBlockState(p);
					if (st.is(Blocks.LIGHT) || SpaceLightBlock.isSpaceLightState(st)) {
						helper.fail("Expected dark cave biodome " + caveDome.biomeId() + " to have ZERO light blocks, found " + st);
						return;
					}
				}
			}
		}
		BiomeDomeBuilder.populateDomeMobs(spaceLevel, oceanDome);
		BiomeDomeBuilder.populateDomeMobs(spaceLevel, caveDome);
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
