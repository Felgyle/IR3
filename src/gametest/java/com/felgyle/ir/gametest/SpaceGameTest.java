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
		// Verify general underground cave multi-noise NEVER resolves to deep_dark (sculk stays ONLY in deep_dark spheres!)
		for (int i = 0; i < 40; i++) {
			Holder<Biome> deepSample = ctx.resolveUndergroundCaveBiome(oceanSpec, 200 + i * 17, 20, 200 - i * 13, 0.85F);
			if (deepSample != null && deepSample.is(Biomes.DEEP_DARK)) {
				helper.fail("Expected non-deep-dark underground caves NEVER to resolve to minecraft:deep_dark");
			}
		}

		// Verify Badlands terrain has dramatic rugged relief (not flat!)
		Holder<Biome> erodedBadlands = server.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.ERODED_BADLANDS);
		BiomeDomeBuilder.DomeSpec mesaSpec = new BiomeDomeBuilder.DomeSpec(
			2, 0, 400, 120, 200, 40, true, 118, erodedBadlands, Biomes.ERODED_BADLANDS.identifier(), BiomeDomeBuilder.Family.BADLANDS, 4242L
		);
		int mesaMin = Integer.MAX_VALUE;
		int mesaMax = Integer.MIN_VALUE;
		for (int dx = -24; dx <= 24; dx += 2) {
			for (int dz = -24; dz <= 24; dz += 2) {
				int sy = BiomeDomeBuilder.estimateTerrainSurfaceY(mesaSpec, ctx, 400 + dx, 200 + dz);
				mesaMin = Math.min(mesaMin, sy);
				mesaMax = Math.max(mesaMax, sy);
			}
		}
		if (mesaMax - mesaMin < 8) {
			helper.fail("Expected rugged Badlands relief span >= 8, got " + (mesaMax - mesaMin));
		}

		// Verify Piglin and Hoglin inside a Nether-biome sphere in ir:space do NOT zombify!
		BiomeDomeBuilder.DomeSpec netherDome = null;
		for (int gx = -6; gx <= 6 && netherDome == null; gx++) {
			for (int gz = -6; gz <= 6 && netherDome == null; gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(spaceLevel.getSeed(), SpaceManager.getGenerationNonce(), gx, gz, allBiomes);
				if (d != null && BiomeDomeBuilder.isNetherFamily(d.family())) {
					netherDome = d;
				}
			}
		}
		if (netherDome != null) {
			BlockPos nCenter = new BlockPos(netherDome.cx(), netherDome.cy(), netherDome.cz());
			spaceLevel.getChunk(nCenter);
			var piglin = net.minecraft.world.entity.EntityTypes.PIGLIN.create(spaceLevel, EntitySpawnReason.EVENT);
			var hoglin = net.minecraft.world.entity.EntityTypes.HOGLIN.create(spaceLevel, EntitySpawnReason.EVENT);
			if (piglin != null) {
				piglin.setPos(nCenter.getX() + 0.5D, nCenter.getY(), nCenter.getZ() + 0.5D);
				if (piglin.isConverting()) {
					piglin.discard();
					helper.fail("Expected Piglin NOT to zombify inside Nether biodome " + netherDome.biomeId());
				}
				piglin.discard();
			}
			if (hoglin != null) {
				hoglin.setPos(nCenter.getX() + 0.5D, nCenter.getY(), nCenter.getZ() + 0.5D);
				if (hoglin.isConverting()) {
					hoglin.discard();
					helper.fail("Expected Hoglin NOT to zombify inside Nether biodome " + netherDome.biomeId());
				}
				hoglin.discard();
			}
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

		// Also locate & verify a real non-frozen ocean dome (with underwater flora!) and a real dark cave dome in the spiral!
		BiomeDomeBuilder.DomeSpec oceanDome = null;
		BiomeDomeBuilder.DomeSpec caveDome = null;
		for (int gx = -6; gx <= 6 && (oceanDome == null || caveDome == null); gx++) {
			for (int gz = -6; gz <= 6 && (oceanDome == null || caveDome == null); gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(spaceLevel.getSeed(), SpaceManager.getGenerationNonce(), gx, gz, allBiomes);
				if (d == null) continue;
				if (oceanDome == null && (d.family() == BiomeDomeBuilder.Family.OCEAN || d.family() == BiomeDomeBuilder.Family.WARM_OCEAN)) {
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
		// Load ocean dome center chunk -> verify water present, REAL underwater vegetation present, ZERO vanilla Blocks.LIGHT!
		spaceLevel.getChunk(new BlockPos(oceanDome.cx(), oceanDome.cy(), oceanDome.cz()));
		boolean oceanHasWater = false;
		boolean oceanHasVanillaLight = false;
		int underwaterPlantCount = 0;
		int oceanFloorMinY = Integer.MAX_VALUE;
		int oceanFloorMaxY = Integer.MIN_VALUE;
		for (int dx = -10; dx <= 10; dx++) {
			for (int dz = -10; dz <= 10; dz++) {
				int wx = oceanDome.cx() + dx;
				int wz = oceanDome.cz() + dz;
				int sy = BiomeDomeBuilder.estimateTerrainSurfaceY(oceanDome, ctx, wx, wz);
				oceanFloorMinY = Math.min(oceanFloorMinY, sy);
				oceanFloorMaxY = Math.max(oceanFloorMaxY, sy);
				int scanLowY = Math.max(oceanDome.cy() - oceanDome.radius() + 2, sy - 2);
				int scanHighY = Math.min(oceanDome.cy() + oceanDome.radius() - 2, oceanDome.waterLevel() + 2);
				for (int wy = scanLowY; wy <= scanHighY; wy++) {
					BlockPos p = new BlockPos(wx, wy, wz);
					if (!spaceLevel.isLoaded(p)) continue;
					BlockState st = spaceLevel.getBlockState(p);
					if (st.is(Blocks.WATER) || (SpaceLightBlock.isSpaceLightState(st) && st.getValue(SpaceLightBlock.WATERLOGGED))) {
						oceanHasWater = true;
					}
					if (st.is(Blocks.LIGHT)) {
						oceanHasVanillaLight = true;
					}
					if (st.is(Blocks.SEAGRASS) || st.is(Blocks.TALL_SEAGRASS) || st.is(Blocks.KELP) || st.is(Blocks.KELP_PLANT)
						|| st.is(Blocks.SEA_PICKLE) || st.is(net.minecraft.tags.BlockTags.CORAL_BLOCKS) || st.is(net.minecraft.tags.BlockTags.CORALS)) {
						underwaterPlantCount++;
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
		if (underwaterPlantCount == 0) {
			helper.fail("Expected real underwater vegetation (seagrass/kelp/coral) in ocean biodome " + oceanDome.biomeId());
		}
		if (oceanFloorMaxY - oceanFloorMinY < 3) {
			helper.fail("Expected sculpted non-flat terrain relief in ocean biodome " + oceanDome.biomeId() + ", got span=" + (oceanFloorMaxY - oceanFloorMinY));
		}

		// Verify a forest/taiga/jungle biodome has non-flat terrain AND real PlacedFeature trees/flora!
		BiomeDomeBuilder.DomeSpec forestDome = null;
		for (int gx = -6; gx <= 6 && forestDome == null; gx++) {
			for (int gz = -6; gz <= 6 && forestDome == null; gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(spaceLevel.getSeed(), SpaceManager.getGenerationNonce(), gx, gz, allBiomes);
				if (d != null && (d.family() == BiomeDomeBuilder.Family.FOREST || d.family() == BiomeDomeBuilder.Family.BIRCH
					|| d.family() == BiomeDomeBuilder.Family.TAIGA || d.family() == BiomeDomeBuilder.Family.DARK_FOREST
					|| d.family() == BiomeDomeBuilder.Family.JUNGLE || d.family() == BiomeDomeBuilder.Family.CHERRY)) {
					forestDome = d;
				}
			}
		}
		if (forestDome != null) {
			loadDomeCenterArea(spaceLevel, forestDome, 1);
			int fMinY = Integer.MAX_VALUE;
			int fMaxY = Integer.MIN_VALUE;
			int treeOrFloraCount = 0;
			for (int dx = -10; dx <= 10; dx++) {
				for (int dz = -10; dz <= 10; dz++) {
					int wx = forestDome.cx() + dx;
					int wz = forestDome.cz() + dz;
					int sy = BiomeDomeBuilder.estimateTerrainSurfaceY(forestDome, ctx, wx, wz);
					fMinY = Math.min(fMinY, sy);
					fMaxY = Math.max(fMaxY, sy);
					for (int dy = -8; dy <= 14; dy++) {
						BlockPos p = new BlockPos(wx, forestDome.cy() + dy, wz);
						if (!spaceLevel.isLoaded(p)) continue;
						BlockState st = spaceLevel.getBlockState(p);
						if (st.is(net.minecraft.tags.BlockTags.LOGS) || st.is(net.minecraft.tags.BlockTags.LEAVES)
							|| st.is(net.minecraft.tags.BlockTags.FLOWERS) || st.is(Blocks.SHORT_GRASS) || st.is(Blocks.FERN)) {
							treeOrFloraCount++;
						}
					}
				}
			}
			if (fMaxY - fMinY < 3) {
				helper.fail("Expected non-flat rolling terrain in " + forestDome.biomeId() + ", got span=" + (fMaxY - fMinY));
			}
			if (treeOrFloraCount == 0) {
				helper.fail("Expected real PlacedFeature trees/flora inside " + forestDome.biomeId());
			}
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

	@GameTest(maxTicks = 80)
	public void spaceBiomeFixesSnowRiverAzaleaCreakingChorusWoolFossilBasalt(final GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		ServerLevel spaceLevel = server.getLevel(SpaceDimensions.SPACE_LEVEL);
		if (spaceLevel == null || !(spaceLevel.getChunkSource().getGenerator() instanceof SpaceChunkGenerator gen)) {
			helper.fail("Expected ir:space to use SpaceChunkGenerator");
			return;
		}
		List<Holder<Biome>> allBiomes = gen.getDomeBiomes();
		SpaceWorldgenContext ctx = gen.getWorldgenContext();
		if (ctx == null) {
			helper.fail("Expected SpaceWorldgenContext initialized");
			return;
		}
		long seed = spaceLevel.getSeed();
		long nonce = SpaceManager.getGenerationNonce();

		// 1. Verify CREAKING_ACTIVE environment attribute is true in ir:space
		Boolean creakingActive = spaceLevel.environmentAttributes()
			.getValue(net.minecraft.world.attribute.EnvironmentAttributes.CREAKING_ACTIVE, new BlockPos(0, 128, 0));
		if (!Boolean.TRUE.equals(creakingActive)) {
			helper.fail("Expected minecraft:gameplay/creaking_active to be true in ir:space, got " + creakingActive);
			return;
		}

		// Locate real domes for each tested biome in the inner spiral
		BiomeDomeBuilder.DomeSpec snowyDome = null;
		BiomeDomeBuilder.DomeSpec riverDome = null;
		BiomeDomeBuilder.DomeSpec paleDome = null;
		BiomeDomeBuilder.DomeSpec endDome = null;
		BiomeDomeBuilder.DomeSpec soulDome = null;
		BiomeDomeBuilder.DomeSpec basaltDome = null;
		for (int gx = -7; gx <= 7; gx++) {
			for (int gz = -7; gz <= 7; gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(seed, nonce, gx, gz, allBiomes);
				if (d == null) continue;
				if (snowyDome == null && (d.family() == BiomeDomeBuilder.Family.SNOWY_PLAINS || d.family() == BiomeDomeBuilder.Family.SNOWY_TAIGA)) {
					snowyDome = d;
				}
				if (riverDome == null && d.family() == BiomeDomeBuilder.Family.RIVER) {
					riverDome = d;
				}
				if (paleDome == null && d.family() == BiomeDomeBuilder.Family.PALE_GARDEN) {
					paleDome = d;
				}
				if (endDome == null && d.family() == BiomeDomeBuilder.Family.END) {
					endDome = d;
				}
				if (soulDome == null && d.family() == BiomeDomeBuilder.Family.SOUL_VALLEY) {
					soulDome = d;
				}
				if (basaltDome == null && d.family() == BiomeDomeBuilder.Family.BASALT_DELTAS) {
					basaltDome = d;
				}
			}
		}
		if (snowyDome == null || riverDome == null || paleDome == null || endDome == null || soulDome == null || basaltDome == null) {
			helper.fail("Expected snowy, river, pale_garden, end, soul_sand_valley, and basalt_deltas domes in spiral");
			return;
		}

		// 2. Snowy biome: verify Blocks.SNOW carpet generates on surface!
		loadDomeCenterArea(spaceLevel, snowyDome, 1);
		int snowLayerCount = countBlocksInDome(spaceLevel, snowyDome, 12, st -> st.is(Blocks.SNOW));
		if (snowLayerCount < 10) {
			helper.fail("Expected snow carpet (Blocks.SNOW) in snowy dome " + snowyDome.biomeId() + ", found only " + snowLayerCount);
			return;
		}

		// 3. River biome: verify smooth sculpted relief (no harsh vertical cliff jump > 3 per block) & varied riverbed!
		int riverMinY = Integer.MAX_VALUE;
		int riverMaxY = Integer.MIN_VALUE;
		int maxStepDelta = 0;
		for (int dx = -14; dx <= 14; dx++) {
			for (int dz = -14; dz <= 14; dz++) {
				int sy = BiomeDomeBuilder.estimateTerrainSurfaceY(riverDome, ctx, riverDome.cx() + dx, riverDome.cz() + dz);
				int syX = BiomeDomeBuilder.estimateTerrainSurfaceY(riverDome, ctx, riverDome.cx() + dx + 1, riverDome.cz() + dz);
				int syZ = BiomeDomeBuilder.estimateTerrainSurfaceY(riverDome, ctx, riverDome.cx() + dx, riverDome.cz() + dz + 1);
				riverMinY = Math.min(riverMinY, sy);
				riverMaxY = Math.max(riverMaxY, sy);
				maxStepDelta = Math.max(maxStepDelta, Math.max(Math.abs(sy - syX), Math.abs(sy - syZ)));
			}
		}
		if (riverMaxY - riverMinY < 5) {
			helper.fail("Expected river dome relief span >= 5, got " + (riverMaxY - riverMinY));
			return;
		}
		if (maxStepDelta > 3) {
			helper.fail("Expected smooth sculpted river slopes (step delta <= 3), got harsh cliff delta=" + maxStepDelta);
			return;
		}

		// 4. Pale Garden: ZERO azalea blocks, HAS natural AWAKE Creaking Heart, AND spawns Creaking(s)!
		loadDomeCenterArea(spaceLevel, paleDome, 1);
		int azaleaCount = countBlocksInDome(spaceLevel, paleDome, 18, st ->
			st.is(Blocks.AZALEA) || st.is(Blocks.FLOWERING_AZALEA)
				|| st.is(Blocks.AZALEA_LEAVES) || st.is(Blocks.FLOWERING_AZALEA_LEAVES));
		if (azaleaCount > 0) {
			helper.fail("Expected ZERO azalea blocks in pale_garden dome, found " + azaleaCount);
			return;
		}
		int heartCount = countBlocksInDome(spaceLevel, paleDome, 20, st -> st.is(Blocks.CREAKING_HEART));
		if (heartCount == 0) {
			helper.fail("Expected at least one natural Creaking Heart inside pale_garden dome");
			return;
		}
		BiomeDomeBuilder.populateDomeMobs(spaceLevel, paleDome);
		int pr = paleDome.radius();
		var paleBox = new net.minecraft.world.phys.AABB(
			paleDome.cx() - pr, paleDome.cy() - pr, paleDome.cz() - pr,
			paleDome.cx() + pr, paleDome.cy() + pr, paleDome.cz() + pr
		);
		int creakings = spaceLevel.getEntitiesOfClass(
			net.minecraft.world.entity.monster.creaking.Creaking.class,
			paleBox,
			net.minecraft.world.entity.monster.creaking.Creaking::isAlive
		).size();
		if (creakings == 0) {
			helper.fail("Expected at least one Creaking spawned in pale_garden dome");
			return;
		}

		// 5. End biome: verify Chorus Plant / Chorus Flower restored!
		loadDomeCenterArea(spaceLevel, endDome, 1);
		int chorusCount = countBlocksInDome(spaceLevel, endDome, 18, st ->
			st.is(Blocks.CHORUS_PLANT) || st.is(Blocks.CHORUS_FLOWER));
		if (chorusCount == 0) {
			helper.fail("Expected Chorus Plants/Flowers in End dome " + endDome.biomeId());
			return;
		}

		// 6. Soul Sand Valley: verify giant Nether bone fossil (Blocks.BONE_BLOCK) generates!
		loadDomeCenterArea(spaceLevel, soulDome, 1);
		int boneCount = countBlocksInDome(spaceLevel, soulDome, 22, st -> st.is(Blocks.BONE_BLOCK));
		if (boneCount < 10) {
			helper.fail("Expected giant Nether fossil (Blocks.BONE_BLOCK) in soul_sand_valley dome, found " + boneCount);
			return;
		}

		// 7. Basalt Deltas: verify towering basalt columns & lava/magma delta features!
		loadDomeCenterArea(spaceLevel, basaltDome, 1);
		int basaltCount = countBlocksInDome(spaceLevel, basaltDome, 16, st -> st.is(Blocks.BASALT));
		int magmaOrLava = countBlocksInDome(spaceLevel, basaltDome, 16, st -> st.is(Blocks.MAGMA_BLOCK) || st.is(Blocks.LAVA));
		if (basaltCount < 40 || magmaOrLava == 0) {
			helper.fail("Expected Basalt Deltas columns & magma/lava deltas, found basalt=" + basaltCount + " magma/lava=" + magmaOrLava);
			return;
		}

		// 8. Wool planetoid helper check: verify all 16 wool colors are recognized by SpaceChunkGenerator.isWoolBlock
		if (Blocks.WOOL.asList().size() != 16 || !Blocks.WOOL.asList().stream().allMatch(SpaceChunkGenerator::isWoolBlock)) {
			helper.fail("Expected all 16 wool blocks to be recognized as wool planetoid layers");
			return;
		}
		if (SpaceChunkGenerator.isWoolBlock(Blocks.STONE) || SpaceChunkGenerator.isWoolBlock(Blocks.LAVA)) {
			helper.fail("Expected non-wool blocks NOT to match isWoolBlock");
			return;
		}

		// 9. Mushroom Fields: ZERO wood trees (LOGS/LEAVES) and ZERO azalea, but has giant mushrooms / mycelium!
		BiomeDomeBuilder.DomeSpec mushroomDome = null;
		BiomeDomeBuilder.DomeSpec forestedDome = null;
		for (int gx = -7; gx <= 7; gx++) {
			for (int gz = -7; gz <= 7; gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(seed, nonce, gx, gz, allBiomes);
				if (d == null) continue;
				if (mushroomDome == null && d.family() == BiomeDomeBuilder.Family.MUSHROOM) {
					mushroomDome = d;
				}
				if (forestedDome == null && (d.family() == BiomeDomeBuilder.Family.FOREST || d.family() == BiomeDomeBuilder.Family.DARK_FOREST || d.family() == BiomeDomeBuilder.Family.TAIGA)) {
					forestedDome = d;
				}
			}
		}
		if (mushroomDome != null) {
			loadDomeCenterArea(spaceLevel, mushroomDome, 1);
			int badMushroomTrees = countBlocksInDome(spaceLevel, mushroomDome, mushroomDome.radius() - 2, st ->
				st.is(net.minecraft.tags.BlockTags.LOGS)
					|| st.is(net.minecraft.tags.BlockTags.LEAVES)
					|| st.is(Blocks.AZALEA)
					|| st.is(Blocks.FLOWERING_AZALEA)
					|| st.is(Blocks.AZALEA_LEAVES)
					|| st.is(Blocks.FLOWERING_AZALEA_LEAVES));
			if (badMushroomTrees > 0) {
				helper.fail("Expected ZERO trees or azalea in mushroom_fields dome, found " + badMushroomTrees);
				return;
			}
		}

		// 10. Edge tree clearance: verify NO tree trunks (LOGS) stick into the glass shell in forested spheres!
		if (forestedDome != null) {
			loadDomeCenterArea(spaceLevel, forestedDome, 2);
			int r = forestedDome.radius();
			double minTrunkGlassClearance = 3.2D;
			BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz > r * r) continue;
					for (int dy = -r; dy <= r; dy++) {
						p.set(forestedDome.cx() + dx, forestedDome.cy() + dy, forestedDome.cz() + dz);
						if (!spaceLevel.isLoaded(p)) continue;
						BlockState st = spaceLevel.getBlockState(p);
						if (st.is(net.minecraft.tags.BlockTags.LOGS)) {
							double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
							if (r - dist < minTrunkGlassClearance) {
								helper.fail("Found tree trunk stuck too close to glass shell in " + forestedDome.biomeId() + " (clearance=" + (r - dist) + ")");
								return;
							}
						}
					}
				}
			}
		}

		// 11. Structure foundation builder (Beardifier) & exclusion zone test:
		//     Place a floating cobblestone structure base 5 blocks above terrain inside a test dome and verify foundation fills cleanly!
		ServerLevel testLevel = helper.getLevel();
		BlockPos fBase = helper.absolutePos(new BlockPos(6, 12, 6));
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				testLevel.setBlockAndUpdate(fBase.offset(dx, -5, dz), Blocks.STONE.defaultBlockState());
				for (int dy = -4; dy <= -1; dy++) {
					testLevel.setBlockAndUpdate(fBase.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
				}
				testLevel.setBlockAndUpdate(fBase.offset(dx, 0, dz), Blocks.COBBLESTONE.defaultBlockState());
			}
		}
		Holder<Biome> plainsBiome = server.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
		BiomeDomeBuilder.DomeSpec synthDome = new BiomeDomeBuilder.DomeSpec(
			99, 99, fBase.getX(), fBase.getY(), fBase.getZ(), 24, false, fBase.getY() - 2,
			plainsBiome, Biomes.PLAINS.identifier(), BiomeDomeBuilder.Family.PLAINS, 12345L
		);
		net.minecraft.world.level.levelgen.structure.BoundingBox structBox = new net.minecraft.world.level.levelgen.structure.BoundingBox(
			fBase.getX() - 2, fBase.getY(), fBase.getZ() - 2,
			fBase.getX() + 2, fBase.getY() + 4, fBase.getZ() + 2
		);
		BiomeDomeBuilder.buildStructureFoundationInChunk(
			testLevel, synthDome, structBox, new net.minecraft.world.level.ChunkPos(fBase.getX() >> 4, fBase.getZ() >> 4)
		);
		if (testLevel.getBlockState(fBase.below()).isAir() || testLevel.getBlockState(fBase.below(3)).isAir()) {
			helper.fail("Expected buildStructureFoundationInChunk to fill air beneath floating structure floor!");
			return;
		}

		// 12. Verify pebbles NEVER spawn inside snowy/pale_garden/mushroom domes!
		int badSnowPebbles = countBlocksInDome(spaceLevel, snowyDome, 12, st -> st.getBlock() instanceof com.felgyle.ir.world.level.block.PebbleBlock);
		int badPalePebbles = countBlocksInDome(spaceLevel, paleDome, 16, st -> st.getBlock() instanceof com.felgyle.ir.world.level.block.PebbleBlock);
		if (badSnowPebbles > 0 || badPalePebbles > 0) {
			helper.fail("Expected ZERO pebbles in snowy/pale_garden domes, found snow=" + badSnowPebbles + " pale=" + badPalePebbles);
			return;
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void singleBiomePerSphereOceanFillNoIceMeltCaveFluidsAndStructures(final GameTestHelper helper) {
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
		long seed = spaceLevel.getSeed();
		long nonce = SpaceManager.getGenerationNonce();

		// 1. Strictly ONE biome per glass sphere across surface, deep underground, and ocean coordinates!
		var resolver = biomeSource.createResolver(null);
		int checkedDomes = 0;
		for (int gx = -5; gx <= 5 && checkedDomes < 12; gx++) {
			for (int gz = -5; gz <= 5 && checkedDomes < 12; gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(seed, nonce, gx, gz, allBiomes);
				if (d == null) continue;
				int step = Math.max(4, d.radius() / 3);
				for (int dx = -step; dx <= step; dx += step) {
					for (int dy = -step; dy <= step; dy += step) {
						for (int dz = -step; dz <= step; dz += step) {
							if (!BiomeDomeBuilder.insideInterior(d, d.cx() + dx, d.cy() + dy, d.cz() + dz, 2.0D)) continue;
							Holder<Biome> resolved = resolver.getNoiseBiome((d.cx() + dx) >> 2, (d.cy() + dy) >> 2, (d.cz() + dz) >> 2);
							if (!resolved.equals(d.biome())) {
								helper.fail("Expected strictly single biome " + d.biomeId() + " inside sphere, got " + resolved.unwrapKey());
								return;
							}
						}
					}
				}
				checkedDomes++;
			}
		}

		// 2. Ocean water fill fraction MUST be strictly within [0.55..1.00] and span both lower & upper ranges!
		double minOceanFill = 1.0D;
		double maxOceanFill = 0.0D;
		int oceanSamples = 0;
		for (int gx = -18; gx <= 18; gx++) {
			for (int gz = -18; gz <= 18; gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(seed, nonce, gx, gz, allBiomes);
				if (d != null && BiomeDomeBuilder.isOceanFamily(d.family())) {
					double fill = BiomeDomeBuilder.oceanFillFraction(d);
					if (fill < 0.549D || fill > 1.001D) {
						helper.fail("Ocean fill out of [0.55..1.00] range: " + fill + " for " + d.biomeId());
						return;
					}
					minOceanFill = Math.min(minOceanFill, fill);
					maxOceanFill = Math.max(maxOceanFill, fill);
					oceanSamples++;
				}
			}
		}
		if (oceanSamples < 10 || minOceanFill > 0.72D || maxOceanFill < 0.86D) {
			helper.fail("Expected varied ocean fills across [0.55..1.00], got count=" + oceanSamples
				+ " min=" + minOceanFill + " max=" + maxOceanFill);
			return;
		}

		// 3. NO type of ice (ICE, FROSTED_ICE) may melt in ir:space even directly next to TORCH / LAVA / light 15!
		BlockPos spaceIce = new BlockPos(20, 140, 20);
		BlockPos spaceFrosted = new BlockPos(22, 140, 20);
		spaceLevel.getChunk(spaceIce);
		spaceLevel.setBlockAndUpdate(spaceIce, Blocks.ICE.defaultBlockState());
		spaceLevel.setBlockAndUpdate(spaceIce.east(), Blocks.TORCH.defaultBlockState());
		spaceLevel.setBlockAndUpdate(spaceIce.west(), Blocks.LAVA.defaultBlockState());
		if (SpaceLightMeltingCompat.adjustIceBlockLight(spaceLevel, spaceIce, Blocks.ICE.defaultBlockState(), 15) != 0) {
			helper.fail("Expected ICE melting light to be forced to 0 inside ir:space");
			return;
		}
		Blocks.ICE.defaultBlockState().randomTick(spaceLevel, spaceIce, spaceLevel.getRandom());
		if (!spaceLevel.getBlockState(spaceIce).is(Blocks.ICE)) {
			helper.fail("Expected ICE NOT to melt in ir:space next to torch & lava!");
			return;
		}
		spaceLevel.setBlockAndUpdate(spaceFrosted, Blocks.FROSTED_ICE.defaultBlockState());
		spaceLevel.setBlockAndUpdate(spaceFrosted.above(), Blocks.GLOWSTONE.defaultBlockState());
		for (int i = 0; i < 16; i++) {
			BlockState st = spaceLevel.getBlockState(spaceFrosted);
			if (!st.is(Blocks.FROSTED_ICE)) {
				helper.fail("Expected FROSTED_ICE NOT to melt in ir:space (tick " + i + "), became " + st);
				return;
			}
			st.tick(spaceLevel, spaceFrosted, spaceLevel.getRandom());
		}
		if (spaceLevel.getBlockState(spaceFrosted).getValue(net.minecraft.world.level.block.FrostedIceBlock.AGE) != 0) {
			helper.fail("Expected FROSTED_ICE NOT to age/crack inside ir:space");
			return;
		}
		// Clean up test blocks in ir:space
		spaceLevel.setBlockAndUpdate(spaceIce, Blocks.AIR.defaultBlockState());
		spaceLevel.setBlockAndUpdate(spaceIce.east(), Blocks.AIR.defaultBlockState());
		spaceLevel.setBlockAndUpdate(spaceIce.west(), Blocks.AIR.defaultBlockState());
		spaceLevel.setBlockAndUpdate(spaceFrosted, Blocks.AIR.defaultBlockState());
		spaceLevel.setBlockAndUpdate(spaceFrosted.above(), Blocks.AIR.defaultBlockState());

		// 4. Cave fluid containment: ZERO floating WATER/LAVA above AIR and ZERO WATER touching LAVA in cave spheres!
		BiomeDomeBuilder.DomeSpec caveCheck = null;
		for (int gx = -7; gx <= 7 && caveCheck == null; gx++) {
			for (int gz = -7; gz <= 7 && caveCheck == null; gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(seed, nonce, gx, gz, allBiomes);
				if (d != null && BiomeDomeBuilder.isCaveFamily(d.family())) {
					caveCheck = d;
				}
			}
		}
		if (caveCheck != null) {
			loadDomeCenterArea(spaceLevel, caveCheck, 1);
			int cr = Math.min(18, caveCheck.radius() - 2);
			BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
			for (int dx = -cr; dx <= cr; dx++) {
				for (int dz = -cr; dz <= cr; dz++) {
					for (int dy = -cr; dy <= cr; dy++) {
						p.set(caveCheck.cx() + dx, caveCheck.cy() + dy, caveCheck.cz() + dz);
						if (!spaceLevel.isLoaded(p)) continue;
						BlockState st = spaceLevel.getBlockState(p);
						if (st.is(Blocks.WATER) || st.is(Blocks.LAVA)) {
							if (spaceLevel.getBlockState(p.below()).isAir()) {
								helper.fail("Found floating cave fluid " + st + " above AIR at " + p + " in " + caveCheck.biomeId());
								return;
							}
							boolean isW = st.is(Blocks.WATER);
							for (Direction dir : Direction.Plane.HORIZONTAL) {
								BlockState nb = spaceLevel.getBlockState(p.relative(dir));
								if ((isW && nb.is(Blocks.LAVA)) || (!isW && nb.is(Blocks.WATER))) {
									helper.fail("Found cave WATER directly touching LAVA at " + p + " in " + caveCheck.biomeId());
									return;
								}
							}
						}
					}
				}
			}
		}

		// 5. Verify space_dome_allowed tag contains vanilla structures including abandoned_camp_*, village_*, buried_treasure, pillager_outpost!
		var structReg = server.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		String[] requiredAllowed = {
			"minecraft:pillager_outpost",
			"minecraft:swamp_hut",
			"minecraft:igloo",
			"minecraft:desert_pyramid",
			"minecraft:jungle_pyramid",
			"minecraft:buried_treasure",
			"minecraft:village_plains",
			"minecraft:abandoned_camp_forest",
			"minecraft:abandoned_camp_taiga",
			"minecraft:abandoned_camp_savanna",
			"minecraft:abandoned_camp_pale_garden",
			"minecraft:nether_fossil",
			"minecraft:fortress",
			"minecraft:end_city"
		};
		for (String idStr : requiredAllowed) {
			var key = net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE, Identifier.parse(idStr));
			var holderOpt = structReg.get(key);
			if (holderOpt.isEmpty() || !holderOpt.get().is(SpaceWorldgenContext.SPACE_DOME_ALLOWED_STRUCTURES)) {
				helper.fail("Expected structure " + idStr + " to exist and be in #ir:space_dome_allowed");
				return;
			}
		}

		// 6. Verify Pillager Outpost has MONSTER -> pillager spawn override and populateStructureMobs works!
		var outpostKey = net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace("pillager_outpost"));
		var outpost = structReg.getOrThrow(outpostKey).value();
		var override = outpost.spawnOverrides().get(MobCategory.MONSTER);
		if (override == null || override.spawns().isEmpty()) {
			helper.fail("Expected pillager_outpost to expose MONSTER spawnOverride with pillagers");
			return;
		}
		if (caveCheck != null) {
			var box = new net.minecraft.world.phys.AABB(
				caveCheck.cx() - caveCheck.radius(), caveCheck.cy() - caveCheck.radius(), caveCheck.cz() - caveCheck.radius(),
				caveCheck.cx() + caveCheck.radius(), caveCheck.cy() + caveCheck.radius(), caveCheck.cz() + caveCheck.radius()
			);
			BiomeDomeBuilder.populateStructureMobs(spaceLevel, caveCheck, box);
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 80)
	public void sulfurCavesLakesLight15SwampSlimesAndMushrooms(final GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		ServerLevel spaceLevel = server.getLevel(SpaceDimensions.SPACE_LEVEL);
		if (spaceLevel == null || !(spaceLevel.getChunkSource().getGenerator() instanceof SpaceChunkGenerator gen)) {
			helper.fail("Expected ir:space to use SpaceChunkGenerator");
			return;
		}
		List<Holder<Biome>> allBiomes = gen.getDomeBiomes();
		long seed = spaceLevel.getSeed();
		long nonce = SpaceManager.getGenerationNonce();

		// 1. Non-cave & ocean dome lighting config MUST be full level 15 everywhere!
		SpaceConfig cfg = SpaceConfig.get();
		if (cfg.domeLightMaxLevel != 15 || cfg.domeLightMinLevel != 15
			|| cfg.domeLightUnderwaterMaxLevel != 15 || cfg.domeLightUnderwaterMinLevel != 15) {
			helper.fail("Expected full brightness 15 in non-cave & ocean spheres, got air="
				+ cfg.domeLightMinLevel + ".." + cfg.domeLightMaxLevel
				+ " water=" + cfg.domeLightUnderwaterMinLevel + ".." + cfg.domeLightUnderwaterMaxLevel);
			return;
		}

		// 2. Verify minecraft:sulfur_caves & rare ir:sulfur_lakes exist, classify properly, and NO non-sulfur biome yields SULFUR_CUBE!
		var biomeReg = server.registryAccess().lookupOrThrow(Registries.BIOME);
		var sulfurCavesKey = net.minecraft.resources.ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace("sulfur_caves"));
		var sulfurLakesKey = net.minecraft.resources.ResourceKey.create(Registries.BIOME, com.felgyle.ir.IndustrialReNew.id("sulfur_lakes"));
		if (biomeReg.get(sulfurCavesKey).isEmpty() || biomeReg.get(sulfurLakesKey).isEmpty()) {
			helper.fail("Expected both minecraft:sulfur_caves and ir:sulfur_lakes biomes to be registered");
			return;
		}
		if (!biomeReg.getOrThrow(sulfurCavesKey).is(SpaceWorldgenContext.SPACE_CAVE_BIOMES)) {
			helper.fail("Expected minecraft:sulfur_caves to be in #ir:space_cave_biomes");
			return;
		}
		if (BiomeDomeBuilder.classify(sulfurCavesKey.identifier(), biomeReg.getOrThrow(sulfurCavesKey).value()) != BiomeDomeBuilder.Family.SULFUR_CAVES) {
			helper.fail("Expected minecraft:sulfur_caves to classify as SULFUR_CAVES");
			return;
		}
		if (BiomeDomeBuilder.classify(sulfurLakesKey.identifier(), biomeReg.getOrThrow(sulfurLakesKey).value()) != BiomeDomeBuilder.Family.SULFUR_LAKES) {
			helper.fail("Expected ir:sulfur_lakes to classify as SULFUR_LAKES");
			return;
		}
		for (Holder<Biome> b : allBiomes) {
			Identifier bid = b.unwrapKey().map(net.minecraft.resources.ResourceKey::identifier).orElse(null);
			if (bid == null || BiomeDomeBuilder.isSulfurBiome(bid)) {
				continue;
			}
			for (var w : BiomeDomeBuilder.getNaturalSpawns(b, MobCategory.MONSTER).unwrap()) {
				if (w.value().type() == net.minecraft.world.entity.EntityTypes.SULFUR_CUBE) {
					helper.fail("Non-sulfur biome " + bid + " MUST NOT spawn SULFUR_CUBE!");
					return;
				}
			}
		}

		// 3. Locate & check sulfur_caves, sulfur_lakes, swamp, mangrove_swamp, and mushroom_fields spheres in spiral
		BiomeDomeBuilder.DomeSpec sulfurCaveDome = null;
		BiomeDomeBuilder.DomeSpec sulfurLakeDome = null;
		BiomeDomeBuilder.DomeSpec swampDome = null;
		BiomeDomeBuilder.DomeSpec mangroveDome = null;
		BiomeDomeBuilder.DomeSpec mushroomDome = null;
		for (int gx = -8; gx <= 8; gx++) {
			for (int gz = -8; gz <= 8; gz++) {
				BiomeDomeBuilder.DomeSpec d = BiomeDomeBuilder.domeForCell(seed, nonce, gx, gz, allBiomes);
				if (d == null) continue;
				if (sulfurCaveDome == null && d.family() == BiomeDomeBuilder.Family.SULFUR_CAVES) sulfurCaveDome = d;
				if (sulfurLakeDome == null && d.family() == BiomeDomeBuilder.Family.SULFUR_LAKES) sulfurLakeDome = d;
				if (swampDome == null && d.family() == BiomeDomeBuilder.Family.SWAMP) swampDome = d;
				if (mangroveDome == null && d.family() == BiomeDomeBuilder.Family.MANGROVE) mangroveDome = d;
				if (mushroomDome == null && d.family() == BiomeDomeBuilder.Family.MUSHROOM) mushroomDome = d;
			}
		}
		if (sulfurCaveDome == null || sulfurLakeDome == null || swampDome == null || mangroveDome == null || mushroomDome == null) {
			helper.fail("Expected sulfur_caves, sulfur_lakes, swamp, mangrove_swamp, and mushroom_fields in inner spiral");
			return;
		}

		// 4. Verify Sulfur Caves dome has sulfur/cinnabar/tuff and spawns Sulfur Cubes!
		loadDomeCenterArea(spaceLevel, sulfurCaveDome, 1);
		int sulfurBlocks = countBlocksInDome(spaceLevel, sulfurCaveDome, 14, st ->
			st.is(Blocks.SULFUR) || st.is(Blocks.CINNABAR) || st.is(Blocks.POTENT_SULFUR));
		if (sulfurBlocks < 20) {
			helper.fail("Expected sulfur/cinnabar/potent_sulfur blocks in sulfur_caves dome, got " + sulfurBlocks);
			return;
		}
		BiomeDomeBuilder.populateDomeMobs(spaceLevel, sulfurCaveDome);
		var scBox = new net.minecraft.world.phys.AABB(
			sulfurCaveDome.cx() - sulfurCaveDome.radius(), sulfurCaveDome.cy() - sulfurCaveDome.radius(), sulfurCaveDome.cz() - sulfurCaveDome.radius(),
			sulfurCaveDome.cx() + sulfurCaveDome.radius(), sulfurCaveDome.cy() + sulfurCaveDome.radius(), sulfurCaveDome.cz() + sulfurCaveDome.radius()
		);
		int sulfurCaveCubes = spaceLevel.getEntitiesOfClass(
			net.minecraft.world.entity.monster.cubemob.SulfurCube.class, scBox, net.minecraft.world.entity.monster.cubemob.SulfurCube::isAlive
		).size();
		if (sulfurCaveCubes == 0) {
			helper.fail("Expected Sulfur Cubes spawned inside sulfur_caves dome");
			return;
		}

		// 5. Verify rare surface Sulfur Lakes dome is bright (space_light_15) and spawns Sulfur Cubes!
		loadDomeCenterArea(spaceLevel, sulfurLakeDome, 1);
		int lakeLight15 = countBlocksInDome(spaceLevel, sulfurLakeDome, 14, st -> st.is(ModBlocks.SPACE_LIGHT_15));
		if (lakeLight15 == 0) {
			helper.fail("Expected space_light_15 inside surface sulfur_lakes dome");
			return;
		}
		BiomeDomeBuilder.populateDomeMobs(spaceLevel, sulfurLakeDome);
		var slBox = new net.minecraft.world.phys.AABB(
			sulfurLakeDome.cx() - sulfurLakeDome.radius(), sulfurLakeDome.cy() - sulfurLakeDome.radius(), sulfurLakeDome.cz() - sulfurLakeDome.radius(),
			sulfurLakeDome.cx() + sulfurLakeDome.radius(), sulfurLakeDome.cy() + sulfurLakeDome.radius(), sulfurLakeDome.cz() + sulfurLakeDome.radius()
		);
		int sulfurLakeCubes = spaceLevel.getEntitiesOfClass(
			net.minecraft.world.entity.monster.cubemob.SulfurCube.class, slBox, net.minecraft.world.entity.monster.cubemob.SulfurCube::isAlive
		).size();
		if (sulfurLakeCubes == 0) {
			helper.fail("Expected Sulfur Cubes spawned inside rare sulfur_lakes dome");
			return;
		}

		// 6. Verify BOTH Swamp AND Mangrove Swamp spawn Slimes even under bright level 15 lighting!
		for (BiomeDomeBuilder.DomeSpec sw : new BiomeDomeBuilder.DomeSpec[]{swampDome, mangroveDome}) {
			loadDomeCenterArea(spaceLevel, sw, 1);
			BiomeDomeBuilder.populateDomeMobs(spaceLevel, sw);
			var swBox = new net.minecraft.world.phys.AABB(
				sw.cx() - sw.radius(), sw.cy() - sw.radius(), sw.cz() - sw.radius(),
				sw.cx() + sw.radius(), sw.cy() + sw.radius(), sw.cz() + sw.radius()
			);
			int slimes = spaceLevel.getEntitiesOfClass(
				net.minecraft.world.entity.monster.cubemob.Slime.class, swBox, net.minecraft.world.entity.monster.cubemob.Slime::isAlive
			).size();
			if (slimes == 0) {
				helper.fail("Expected Slimes spawned inside swamp sphere " + sw.biomeId());
				return;
			}
		}

		// 7. Verify Mushroom Fields dome has BOTH small 1-block mushrooms AND giant structural mushrooms!
		loadDomeCenterArea(spaceLevel, mushroomDome, 1);
		int smallMushrooms = countBlocksInDome(spaceLevel, mushroomDome, 16, st -> st.is(Blocks.RED_MUSHROOM) || st.is(Blocks.BROWN_MUSHROOM));
		int bigMushrooms = countBlocksInDome(spaceLevel, mushroomDome, 18, st -> st.is(Blocks.RED_MUSHROOM_BLOCK) || st.is(Blocks.BROWN_MUSHROOM_BLOCK));
		if (smallMushrooms < 3 || bigMushrooms == 0) {
			helper.fail("Expected both small and giant mushrooms in mushroom_fields dome, got small=" + smallMushrooms + " big=" + bigMushrooms);
			return;
		}

		// 8. Verify Swamp Hut interior floor detector picks the spruce planks room (NOT under stilts!)
		ServerLevel testLevel = helper.getLevel();
		BlockPos hutBase = helper.absolutePos(new BlockPos(3, 5, 3));
		for (int dx = 0; dx <= 6; dx++) {
			for (int dz = 0; dz <= 6; dz++) {
				// Ground/water underneath stilts
				testLevel.setBlockAndUpdate(hutBase.offset(dx, 0, dz), Blocks.DIRT.defaultBlockState());
				testLevel.setBlockAndUpdate(hutBase.offset(dx, 1, dz), Blocks.AIR.defaultBlockState());
				testLevel.setBlockAndUpdate(hutBase.offset(dx, 2, dz), Blocks.AIR.defaultBlockState());
				// Elevated spruce planks floor at y+3
				testLevel.setBlockAndUpdate(hutBase.offset(dx, 3, dz), Blocks.SPRUCE_PLANKS.defaultBlockState());
				testLevel.setBlockAndUpdate(hutBase.offset(dx, 4, dz), Blocks.AIR.defaultBlockState());
				testLevel.setBlockAndUpdate(hutBase.offset(dx, 5, dz), Blocks.AIR.defaultBlockState());
				// Roof at y+6
				testLevel.setBlockAndUpdate(hutBase.offset(dx, 6, dz), Blocks.SPRUCE_PLANKS.defaultBlockState());
			}
		}
		Holder<Biome> swampHolder = biomeReg.getOrThrow(Biomes.SWAMP);
		BiomeDomeBuilder.DomeSpec hutDome = new BiomeDomeBuilder.DomeSpec(
			88, 88, hutBase.getX() + 3, hutBase.getY() + 3, hutBase.getZ() + 3, 24, false, hutBase.getY() + 1,
			swampHolder, Biomes.SWAMP.identifier(), BiomeDomeBuilder.Family.SWAMP, 7777L
		);
		var hutBox = new net.minecraft.world.level.levelgen.structure.BoundingBox(
			hutBase.getX(), hutBase.getY(), hutBase.getZ(),
			hutBase.getX() + 6, hutBase.getY() + 7, hutBase.getZ() + 6
		);
		BlockPos foundHutFloor = BiomeDomeBuilder.findSwampHutInteriorFloor(testLevel, hutDome, hutBox);
		if (foundHutFloor == null || foundHutFloor.getY() != hutBase.getY() + 4) {
			helper.fail("Expected Swamp Hut interior floor at y=" + (hutBase.getY() + 4) + ", got " + foundHutFloor);
			return;
		}

		// 9. Verify SpaceDomeLighting skips structure exclusion boxes completely!
		BlockPos excOrigin = helper.absolutePos(new BlockPos(12, 10, 12));
		var excBox = new net.minecraft.world.level.levelgen.structure.BoundingBox(
			excOrigin.getX() - 4, excOrigin.getY() - 2, excOrigin.getZ() - 4,
			excOrigin.getX() + 4, excOrigin.getY() + 8, excOrigin.getZ() + 4
		);
		Holder<Biome> plainsHolder = biomeReg.getOrThrow(Biomes.PLAINS);
		BiomeDomeBuilder.DomeSpec excDome = new BiomeDomeBuilder.DomeSpec(
			89, 89, excOrigin.getX(), excOrigin.getY(), excOrigin.getZ(), 20, false, excOrigin.getY() - 4,
			plainsHolder, Biomes.PLAINS.identifier(), BiomeDomeBuilder.Family.PLAINS, 8888L
		);
		SpaceDomeLighting.placeConcentricLights(
			testLevel, excOrigin.getX() - 6, excOrigin.getX() + 6, excOrigin.getZ() - 6, excOrigin.getZ() + 6,
			excDome, gen.getWorldgenContext(), List.of(excBox), new BlockPos.MutableBlockPos()
		);
		for (int x = excBox.minX(); x <= excBox.maxX(); x++) {
			for (int y = excBox.minY(); y <= excBox.maxY(); y++) {
				for (int z = excBox.minZ(); z <= excBox.maxZ(); z++) {
					if (SpaceLightBlock.isSpaceLightState(testLevel.getBlockState(new BlockPos(x, y, z)))) {
						helper.fail("Expected ZERO space_light_* blocks inside structure exclusion box, found at " + x + "," + y + "," + z);
						return;
					}
				}
			}
		}

		// 10. Verify orphan floating leaf pruning removes disconnected leaves while keeping log-connected leaves!
		BlockPos leafTest = helper.absolutePos(new BlockPos(20, 15, 20));
		BlockPos floatingLeaf = leafTest.offset(2, 5, 2);
		BlockPos attachedLog = leafTest.offset(-2, 0, -2);
		BlockPos attachedLeaf = leafTest.offset(-1, 0, -2);
		testLevel.setBlockAndUpdate(floatingLeaf, Blocks.OAK_LEAVES.defaultBlockState());
		testLevel.setBlockAndUpdate(attachedLog, Blocks.OAK_LOG.defaultBlockState());
		testLevel.setBlockAndUpdate(attachedLeaf, Blocks.OAK_LEAVES.defaultBlockState());
		BiomeDomeBuilder.DomeSpec leafDome = new BiomeDomeBuilder.DomeSpec(
			90, 90, leafTest.getX(), leafTest.getY(), leafTest.getZ(), 20, false, leafTest.getY() - 5,
			plainsHolder, Biomes.PLAINS.identifier(), BiomeDomeBuilder.Family.FOREST, 9999L
		);
		var testBounded = new com.felgyle.ir.space.DomeBoundedWorldGenLevel(
			testLevel, new net.minecraft.world.level.ChunkPos(leafTest.getX() >> 4, leafTest.getZ() >> 4), leafDome
		);
		BiomeDomeBuilder.pruneFloatingLeavesInChunk(
			testBounded, leafTest.getX() - 4, leafTest.getX() + 4, leafTest.getZ() - 4, leafTest.getZ() + 4,
			leafDome, new BlockPos.MutableBlockPos()
		);
		if (!testLevel.getBlockState(floatingLeaf).isAir()) {
			helper.fail("Expected floating disconnected leaf block to be pruned!");
			return;
		}
		if (!testLevel.getBlockState(attachedLeaf).is(Blocks.OAK_LEAVES)) {
			helper.fail("Expected log-attached leaf block to be preserved!");
			return;
		}

		// 11. Verify ocean domes with waterLevel > 63 still populate live aquatic mobs!
		for (int gx = -12; gx <= 12; gx++) {
			for (int gz = -12; gz <= 12; gz++) {
				BiomeDomeBuilder.DomeSpec od = BiomeDomeBuilder.domeForCell(seed, nonce, gx, gz, allBiomes);
				if (od != null && BiomeDomeBuilder.isOceanFamily(od.family()) && od.waterLevel() > SpaceChunkGenerator.SEA_LEVEL) {
					loadDomeCenterArea(spaceLevel, od, 2);
					BiomeDomeBuilder.populateDomeMobs(spaceLevel, od);
					var oBox = new net.minecraft.world.phys.AABB(
						od.cx() - od.radius(), od.cy() - od.radius(), od.cz() - od.radius(),
						od.cx() + od.radius(), od.cy() + od.radius(), od.cz() + od.radius()
					);
					int aquatic = spaceLevel.getEntitiesOfClass(
						net.minecraft.world.entity.Mob.class, oBox,
						m -> m.isAlive() && (m.getType().getCategory() == MobCategory.WATER_AMBIENT
							|| m.getType().getCategory() == MobCategory.WATER_CREATURE)
					).size();
					if (aquatic == 0) {
						helper.fail("Expected aquatic mobs spawned in ocean dome " + od.biomeId() + " with waterLevel=" + od.waterLevel());
						return;
					}
					gx = 99;
					break;
				}
			}
		}

		helper.succeed();
	}

	private static void loadDomeCenterArea(final ServerLevel level, final BiomeDomeBuilder.DomeSpec dome, final int chunkRadius) {
		int ccx = dome.cx() >> 4;
		int ccz = dome.cz() >> 4;
		for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
			for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
				level.getChunk(ccx + dx, ccz + dz);
			}
		}
	}

	private static int countBlocksInDome(
		final ServerLevel level,
		final BiomeDomeBuilder.DomeSpec dome,
		final int scanR,
		final java.util.function.Predicate<BlockState> predicate
	) {
		int count = 0;
		int r = Math.min(scanR, dome.radius() - 2);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dy = -r; dy <= r; dy++) {
					cursor.set(dome.cx() + dx, dome.cy() + dy, dome.cz() + dz);
					if (!level.isLoaded(cursor)) continue;
					if (predicate.test(level.getBlockState(cursor))) {
						count++;
					}
				}
			}
		}
		return count;
	}
}
