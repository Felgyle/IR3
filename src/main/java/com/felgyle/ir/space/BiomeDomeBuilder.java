package com.felgyle.ir.space;

import com.felgyle.ir.IndustrialReNew;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.SpawnUtil;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CreakingHeartBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.CreakingHeartBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.CreakingHeartState;
import net.minecraft.world.level.chunk.CarverOutput;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.placement.FeaturePlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.NetherFossilPieces;
import org.jspecify.annotations.Nullable;

/**
 * Generates authentic Glass Biome Spheres covering ALL registered vanilla & modded biomes:
 * - Standard spheres (20..28 radius) + Grand Showcase Spheres (34..46 radius, configurable) for scenic biomes!
 * - Real Minecraft NormalNoise terrain, bathymetry, badlands strata, icebergs, and stone/deepslate underground.
 * - Real registered WorldCarvers + 3D noise caves + Aquifer fluid levels (water & lava pools).
 * - Real registered biome PlacedFeatures (trees, flora, coral, seagrass, kelp, dripstone, moss, sculk, ores)
 *   and allowed StructureSets clipped cleanly inside the glass shell via DomeBoundedWorldGenLevel.
 * - Predictable concentric lighting using ONLY ir:space_light_0..15 (via SpaceDomeLighting).
 * - Authentic Minecraft mob spawning governed by biome MobSpawnSettings, SpawnPlacements, height, and light.
 */
public final class BiomeDomeBuilder {
	public enum Family {
		PLAINS, MEADOW, SUNFLOWER, FOREST, FLOWER_FOREST, BIRCH, DARK_FOREST, PALE_GARDEN, CHERRY,
		TAIGA, OLD_TAIGA, SNOWY_TAIGA, JUNGLE, BAMBOO_JUNGLE, SAVANNA, DESERT, BADLANDS,
		SWAMP, MANGROVE, MUSHROOM, SNOWY_PLAINS, ICE_SPIKES, PEAKS, STONY_SHORE, BEACH, RIVER,
		FROZEN_RIVER, OCEAN, WARM_OCEAN, FROZEN_OCEAN, LUSH_CAVES, DRIPSTONE_CAVES, DEEP_DARK, SULFUR_CAVES, SULFUR_LAKES,
		NETHER_WASTES, CRIMSON, WARPED, SOUL_VALLEY, BASALT_DELTAS, END
	}

	public record DomeSpec(
		int gx,
		int gz,
		int cx,
		int cy,
		int cz,
		int radius,
		boolean showcase,
		int waterLevel,
		Holder<Biome> biome,
		Identifier biomeId,
		Family family,
		long rngSeed
	) {
		public long packKey() {
			return (((long) gx) << 32) ^ (gz & 0xFFFFFFFFL);
		}
	}

	private record SurfaceProfile(
		Block top,
		Block filler,
		Block base,
		boolean hasWater,
		boolean freezeWater,
		boolean hasLava,
		float reliefAmp
	) {
	}

	private static final class ChunkCarveGrid implements CarverOutput {
		private final int minY;
		private final int maxY;
		private final int height;
		private final BitSet bits;

		private ChunkCarveGrid(final int minY, final int maxY) {
			this.minY = minY;
			this.maxY = maxY;
			this.height = maxY - minY + 1;
			this.bits = new BitSet(256 * this.height);
		}

		@Override
		public void carve(final int x, final int y, final int z) {
			int lx = x & 15;
			int lz = z & 15;
			if (y < this.minY || y > this.maxY) {
				return;
			}
			this.bits.set(((lx << 4) | lz) * this.height + (y - this.minY));
		}

		public boolean isCarved(final int lx, final int y, final int lz) {
			if (y < this.minY || y > this.maxY) {
				return false;
			}
			return this.bits.get(((lx << 4) | lz) * this.height + (y - this.minY));
		}

		@Override
		public int minY() {
			return this.minY;
		}

		@Override
		public int maxY() {
			return this.maxY;
		}
	}

	private BiomeDomeBuilder() {
	}

	public static List<Holder<Biome>> collectAllBiomes(final RegistryAccess access) {
		List<Holder<Biome>> list = new ArrayList<>();
		access.lookupOrThrow(Registries.BIOME).listElements().forEach(ref -> {
			Identifier id = ref.key().identifier();
			if (!id.equals(SpaceDimensions.SPACE_BIOME.identifier())) {
				list.add(ref);
			}
		});
		list.sort(Comparator.comparing(h -> h.unwrapKey().map(k -> k.identifier().toString()).orElse("")));
		return list;
	}

	public static int ringIndex(final int gx, final int gz) {
		if (gx == 0 && gz == 0) {
			return 0;
		}
		int layer = Math.max(Math.abs(gx), Math.abs(gz));
		int prevArea = (2 * layer - 1) * (2 * layer - 1);
		int side = 2 * layer;
		if (gx == layer && gz > -layer) {
			return prevArea + (gz + layer - 1);
		}
		if (gz == layer) {
			return prevArea + side + (layer - gx - 1);
		}
		if (gx == -layer) {
			return prevArea + 2 * side + (layer - gz - 1);
		}
		return prevArea + 3 * side + (gx + layer - 1);
	}

	private static long mix(long h) {
		h ^= (h >>> 33);
		h *= 0xff51afd7ed558ccdL;
		h ^= (h >>> 33);
		h *= 0xc4ceb9fe1a85ec53L;
		h ^= (h >>> 33);
		return h;
	}

	private static int nextInt(final long[] s, final int bound) {
		return Math.floorMod((int) (mix(s[0] += 0x9e3779b97f4a7c15L) >>> 16), Math.max(1, bound));
	}

	private static double nextDouble(final long[] s) {
		s[0] = mix(s[0] + 0x9e3779b97f4a7c15L);
		return ((s[0] >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
	}

	private static int shuffledBiomeIndex(final int spiralZeroBased, final int count, final long seed, final long salt) {
		int cycle = Math.floorDiv(spiralZeroBased, count);
		int slot = Math.floorMod(spiralZeroBased, count);
		int[] order = new int[count];
		for (int i = 0; i < count; i++) {
			order[i] = i;
		}
		long[] rng = {mix(seed ^ salt ^ (cycle * 0x517cc1b727220a95L) ^ 0xD03E5F1A2B3C4D5EL)};
		for (int i = count - 1; i > 0; i--) {
			int j = nextInt(rng, i + 1);
			int tmp = order[i];
			order[i] = order[j];
			order[j] = tmp;
		}
		return order[slot];
	}

	public static @Nullable DomeSpec domeForCell(
		final long worldSeed,
		final long worldSalt,
		final int gx,
		final int gz,
		final List<Holder<Biome>> biomes
	) {
		SpaceConfig cfg = SpaceConfig.get();
		if (!cfg.enableBiomeDomes || biomes.isEmpty()) {
			return null;
		}
		if (gx == 0 && gz == 0) {
			return null;
		}
		int grid = cfg.domeGridChunks;
		int span = grid * 16;
		long cellSeed = mix(worldSeed ^ worldSalt ^ (gx * 341873128712L) ^ (gz * 132897987541L) ^ 0xB10D03E5L);
		long[] rng = {cellSeed};

		int spiralIdx = ringIndex(gx, gz) - 1;
		int biomeIdx = shuffledBiomeIndex(spiralIdx, biomes.size(), worldSeed, worldSalt);
		Holder<Biome> holder = biomes.get(biomeIdx);
		Identifier id = holder.unwrapKey().map(k -> k.identifier()).orElse(Identifier.withDefaultNamespace("plains"));
		Family family = classify(id, holder.value());

		// Determine if this cell generates a Grand Showcase Sphere (34..46 radius) for breathtaking biome views!
		boolean prefersShowcase = holder.is(SpaceWorldgenContext.SPACE_SHOWCASE_BIOMES) || prefersShowcaseFamily(family);
		double effectiveShowcaseChance = prefersShowcase
			? Math.min(0.85D, Math.max(cfg.showcaseDomeChance, cfg.showcaseDomeChance + 0.30D))
			: cfg.showcaseDomeChance;
		boolean showcase = nextDouble(rng) < effectiveShowcaseChance;

		int radius;
		if (showcase) {
			int minR = cfg.showcaseDomeRadiusMin;
			int maxR = Math.max(minR, cfg.showcaseDomeRadiusMax);
			radius = minR + nextInt(rng, maxR - minR + 1);
		} else {
			int minR = cfg.domeRadiusMin;
			int maxR = Math.max(minR, cfg.domeRadiusMax);
			radius = minR + nextInt(rng, maxR - minR + 1);
		}

		// Ensure spheres never touch adjacent cells even at grand showcase radii
		int maxAllowedRadius = Math.max(12, span / 2 - 8);
		radius = Math.min(radius, maxAllowedRadius);

		int margin = Math.min(span / 2 - 4, radius + 6);
		int cx = gx * span + margin + nextInt(rng, Math.max(1, span - margin * 2));
		int cz = gz * span + margin + nextInt(rng, Math.max(1, span - margin * 2));

		// Align ocean, swamp, and cave spheres naturally with SpaceChunkGenerator.SEA_LEVEL (63)
		// so standard Minecraft height-based mob spawn rules (WaterAnimal, Slime, Bat, GlowSquid, etc.) work natively!
		int minSafeCy = radius + 8;
		int maxSafeCy = Math.max(minSafeCy, 248 - radius);
		int cy;
		int waterLevel;
		if (isOceanFamily(family)) {
			// Smooth random ocean fill strictly from 55% up to 100% of the sphere's interior height!
			double fillFraction = 0.55D + nextDouble(rng) * 0.45D;
			int innerHalf = Math.max(2, radius - 1);
			int interiorSpan = innerHalf * 2;
			int relWaterHeight = fillFraction >= 0.992D
				? interiorSpan
				: Mth.clamp((int) Math.round(fillFraction * interiorSpan), (int) Math.ceil(0.55D * interiorSpan), interiorSpan);
			cy = Mth.clamp(SpaceChunkGenerator.SEA_LEVEL - Math.round((relWaterHeight - innerHalf) * 0.25F), minSafeCy, maxSafeCy);
			waterLevel = (cy - innerHalf) + relWaterHeight;
		} else if (isSwampBiome(id) || family == Family.SWAMP || family == Family.MANGROVE) {
			// Swamps sit around y=62..65 so surface is in y=54..66 (matching Slime.checkSlimeSpawnRules 50 < y < 70!)
			cy = Mth.clamp(SpaceChunkGenerator.SEA_LEVEL + 1 + nextInt(rng, 4), minSafeCy, maxSafeCy);
			waterLevel = cy - 2;
		} else if (isCaveFamily(family) || isCaveBiome(id)) {
			// Cave spheres sit below sea level so bats, glow squids, axolotls, and monsters follow natural rules
			cy = Mth.clamp(52 + nextInt(rng, 14), minSafeCy, maxSafeCy);
			waterLevel = cy - Math.round(radius * 0.35F);
		} else if (family == Family.SOUL_VALLEY) {
			// Keep Soul Sand Valley comfortably above SEA_LEVEL (63) so NetherFossilStructure always finds valid ground!
			int lo = Math.max(minSafeCy, 88);
			int hi = Math.min(maxSafeCy, 166);
			cy = lo >= hi ? minSafeCy : (lo + nextInt(rng, hi - lo + 1));
			waterLevel = cy - 2;
		} else {
			int lo = Math.max(minSafeCy, 76);
			int hi = Math.min(maxSafeCy, 166);
			cy = lo >= hi ? minSafeCy : (lo + nextInt(rng, hi - lo + 1));
			waterLevel = cy - 2;
		}

		if (Math.hypot(cx, cz) < radius + 26) {
			return null;
		}

		return new DomeSpec(gx, gz, cx, cy, cz, radius, showcase, waterLevel, holder, id, family, cellSeed);
	}

	private static boolean prefersShowcaseFamily(final Family f) {
		return switch (f) {
			case OCEAN, WARM_OCEAN, FROZEN_OCEAN, LUSH_CAVES, DRIPSTONE_CAVES, DEEP_DARK, SULFUR_CAVES, SULFUR_LAKES,
				JUNGLE, BAMBOO_JUNGLE, DARK_FOREST, PALE_GARDEN, CHERRY, OLD_TAIGA,
				BADLANDS, ICE_SPIKES, PEAKS, MANGROVE, MUSHROOM, CRIMSON, WARPED, SOUL_VALLEY, BASALT_DELTAS -> true;
			default -> false;
		};
	}

	public static @Nullable DomeSpec findContainingDome(
		final long worldSeed,
		final long worldSalt,
		final int wx,
		final int wy,
		final int wz,
		final List<Holder<Biome>> biomes
	) {
		int span = SpaceConfig.get().domeGridChunks * 16;
		int gx = Math.floorDiv(wx, span);
		int gz = Math.floorDiv(wz, span);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				DomeSpec dome = domeForCell(worldSeed, worldSalt, gx + dx, gz + dz, biomes);
				if (dome == null) {
					continue;
				}
				double ddx = wx - dome.cx();
				double ddy = wy - dome.cy();
				double ddz = wz - dome.cz();
				if (ddx * ddx + ddy * ddy + ddz * ddz <= (double) dome.radius() * dome.radius()) {
					return dome;
				}
			}
		}
		return null;
	}

	public static @Nullable DomeSpec findHorizontalDome(
		final long worldSeed,
		final long worldSalt,
		final int wx,
		final int wz,
		final List<Holder<Biome>> biomes
	) {
		int span = SpaceConfig.get().domeGridChunks * 16;
		int gx = Math.floorDiv(wx, span);
		int gz = Math.floorDiv(wz, span);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				DomeSpec dome = domeForCell(worldSeed, worldSalt, gx + dx, gz + dz, biomes);
				if (dome == null) {
					continue;
				}
				double ddx = wx - dome.cx();
				double ddz = wz - dome.cz();
				if (ddx * ddx + ddz * ddz <= (double) dome.radius() * dome.radius()) {
					return dome;
				}
			}
		}
		return null;
	}

	public static boolean overlapsAnyDome(
		final long worldSeed,
		final long worldSalt,
		final int px,
		final int py,
		final int pz,
		final int radius,
		final List<Holder<Biome>> biomes
	) {
		if (!SpaceConfig.get().enableBiomeDomes || biomes.isEmpty()) {
			return false;
		}
		int span = SpaceConfig.get().domeGridChunks * 16;
		int gx = Math.floorDiv(px, span);
		int gz = Math.floorDiv(pz, span);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				DomeSpec dome = domeForCell(worldSeed, worldSalt, gx + dx, gz + dz, biomes);
				if (dome == null) {
					continue;
				}
				double minSep = radius + dome.radius() + 6.0D;
				double ddx = px - dome.cx();
				double ddy = py - dome.cy();
				double ddz = pz - dome.cz();
				if (ddx * ddx + ddy * ddy + ddz * ddz <= minSep * minSep) {
					return true;
				}
			}
		}
		return false;
	}

	public static boolean isSwampBiome(final Identifier id) {
		String p = id.getPath().toLowerCase(Locale.ROOT);
		return p.equals("swamp") || p.equals("mangrove_swamp") || p.contains("swamp") || p.contains("marsh") || p.contains("bog");
	}

	public static boolean isCaveBiome(final Identifier id) {
		String p = id.getPath().toLowerCase(Locale.ROOT);
		return p.contains("lush_cave") || p.contains("dripstone") || p.contains("deep_dark") || p.contains("sulfur_cave") || p.contains("cave");
	}

	public static boolean isCaveFamily(final Family f) {
		return f == Family.LUSH_CAVES || f == Family.DRIPSTONE_CAVES || f == Family.DEEP_DARK || f == Family.SULFUR_CAVES;
	}

	public static boolean isSulfurBiome(final Identifier id) {
		String p = id.getPath().toLowerCase(Locale.ROOT);
		return p.contains("sulfur");
	}

	public static boolean isSulfurFamily(final Family f) {
		return f == Family.SULFUR_CAVES || f == Family.SULFUR_LAKES;
	}

	public static boolean isOceanFamily(final Family f) {
		return f == Family.OCEAN || f == Family.WARM_OCEAN || f == Family.FROZEN_OCEAN;
	}

	public static boolean isNetherFamily(final Family f) {
		return f == Family.NETHER_WASTES || f == Family.CRIMSON || f == Family.WARPED
			|| f == Family.SOUL_VALLEY || f == Family.BASALT_DELTAS;
	}

	public static boolean isNetherOrEndFamily(final Family f) {
		return isNetherFamily(f) || f == Family.END;
	}

	/**
	 * Returns the authentic biome MobSpawnSettings for the given category directly from Minecraft's
	 * registered biome attributes (no fake overrides or dummy lists).
	 */
	public static WeightedList<MobSpawnSettings.SpawnerData> getNaturalSpawns(
		final Holder<Biome> biome,
		final MobCategory category
	) {
		if (biome.unwrapKey().map(k -> k.equals(SpaceDimensions.SPACE_BIOME)).orElse(true)) {
			return MobSpawnSettings.EMPTY_MOB_LIST;
		}
		MobSpawnSettings settings = biome.value().getAttributes()
			.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
		if (settings == null) {
			return MobSpawnSettings.EMPTY_MOB_LIST;
		}
		WeightedList<MobSpawnSettings.SpawnerData> list = settings.getMobsToSpawn(category);
		if (list == null || list.isEmpty()) {
			return MobSpawnSettings.EMPTY_MOB_LIST;
		}
		// Hard guard: Sulfur Cubes may ONLY ever spawn inside Sulfur Caves / Sulfur Lakes biomes!
		Identifier biomeId = biome.unwrapKey().map(ResourceKey::identifier).orElse(null);
		if (biomeId == null || !isSulfurBiome(biomeId)) {
			boolean hasSulfurCube = false;
			for (Weighted<MobSpawnSettings.SpawnerData> w : list.unwrap()) {
				if (w.value().type() == EntityTypes.SULFUR_CUBE) {
					hasSulfurCube = true;
					break;
				}
			}
			if (hasSulfurCube) {
				List<Weighted<MobSpawnSettings.SpawnerData>> filtered = new ArrayList<>();
				for (Weighted<MobSpawnSettings.SpawnerData> w : list.unwrap()) {
					if (w.value().type() != EntityTypes.SULFUR_CUBE) {
						filtered.add(w);
					}
				}
				return filtered.isEmpty() ? MobSpawnSettings.EMPTY_MOB_LIST : WeightedList.of(filtered);
			}
		}
		return list;
	}

	public static Family classify(final Identifier id, final Biome biome) {
		String p = id.getPath().toLowerCase(Locale.ROOT);
		if (p.equals("sunflower_plains")) return Family.SUNFLOWER;
		if (p.equals("meadow")) return Family.MEADOW;
		if (p.equals("flower_forest")) return Family.FLOWER_FOREST;
		if (p.contains("pale_garden")) return Family.PALE_GARDEN;
		if (p.contains("cherry")) return Family.CHERRY;
		if (p.contains("mangrove")) return Family.MANGROVE;
		if (p.contains("swamp") || p.contains("bog") || p.contains("marsh")) return Family.SWAMP;
		if (p.contains("mushroom")) return Family.MUSHROOM;
		if (p.contains("bamboo")) return Family.BAMBOO_JUNGLE;
		if (p.contains("jungle") || p.contains("rainforest")) return Family.JUNGLE;
		if (p.contains("dark_forest") || p.contains("roofed")) return Family.DARK_FOREST;
		if (p.contains("birch")) return Family.BIRCH;
		if (p.contains("snowy_taiga")) return Family.SNOWY_TAIGA;
		if (p.contains("old_growth_pine") || p.contains("old_growth_spruce")) return Family.OLD_TAIGA;
		if (p.contains("taiga") || p.contains("grove")) return Family.TAIGA;
		if (p.contains("savanna")) return Family.SAVANNA;
		if (p.contains("badlands") || p.contains("mesa")) return Family.BADLANDS;
		if (p.contains("desert") || p.contains("dune")) return Family.DESERT;
		if (p.contains("ice_spikes")) return Family.ICE_SPIKES;
		if (p.contains("frozen_ocean")) return Family.FROZEN_OCEAN;
		if (p.contains("warm_ocean") || p.contains("coral")) return Family.WARM_OCEAN;
		if (p.contains("ocean")) return Family.OCEAN;
		if (p.contains("frozen_river")) return Family.FROZEN_RIVER;
		if (p.contains("river")) return Family.RIVER;
		if (p.contains("snowy_beach")) return Family.SNOWY_PLAINS;
		if (p.contains("beach")) return Family.BEACH;
		if (p.contains("stony_shore")) return Family.STONY_SHORE;
		if (p.contains("peaks") || p.contains("slopes")) return Family.PEAKS;
		if (p.contains("snowy") || p.contains("frozen") || p.contains("tundra")) return Family.SNOWY_PLAINS;
		if (p.contains("lush_cave")) return Family.LUSH_CAVES;
		if (p.contains("dripstone")) return Family.DRIPSTONE_CAVES;
		if (p.contains("deep_dark") || p.contains("sculk")) return Family.DEEP_DARK;
		if (p.contains("sulfur_lake")) return Family.SULFUR_LAKES;
		if (p.contains("sulfur")) return Family.SULFUR_CAVES;
		if (p.contains("crimson")) return Family.CRIMSON;
		if (p.contains("warped")) return Family.WARPED;
		if (p.contains("soul_sand") || p.contains("soul_valley")) return Family.SOUL_VALLEY;
		if (p.contains("basalt")) return Family.BASALT_DELTAS;
		if (p.contains("nether")) return Family.NETHER_WASTES;
		if (p.contains("end")) return Family.END;
		if (p.contains("forest") || p.contains("woods")) return Family.FOREST;
		if (p.contains("plains") || p.contains("steppe") || p.contains("prairie")) return Family.PLAINS;
		float temp = biome.getBaseTemperature();
		if (temp <= 0.1F) return Family.SNOWY_PLAINS;
		if (temp >= 1.5F) return biome.hasPrecipitation() ? Family.JUNGLE : Family.DESERT;
		if (temp >= 1.0F) return Family.SAVANNA;
		return Family.FOREST;
	}

	private static SurfaceProfile profileFor(final Family f) {
		return switch (f) {
			case PLAINS -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 4.5F);
			case SUNFLOWER -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 4.0F);
			case MEADOW -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 6.8F);
			case FOREST -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 6.2F);
			case FLOWER_FOREST -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 6.0F);
			case BIRCH -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 5.5F);
			case DARK_FOREST -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 5.6F);
			case PALE_GARDEN -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 6.0F);
			case CHERRY -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 7.2F);
			case TAIGA -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 6.8F);
			case OLD_TAIGA -> new SurfaceProfile(Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.STONE, false, false, false, 7.2F);
			case SNOWY_TAIGA -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, true, false, 6.8F);
			case JUNGLE -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, true, false, false, 6.8F);
			case BAMBOO_JUNGLE -> new SurfaceProfile(Blocks.PODZOL, Blocks.DIRT, Blocks.STONE, false, false, false, 5.6F);
			case SAVANNA -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 5.8F);
			case DESERT -> new SurfaceProfile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, false, false, false, 6.4F);
			case BADLANDS -> new SurfaceProfile(Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.orange(), false, false, false, 9.5F);
			case SWAMP -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, true, false, false, 3.6F);
			case MANGROVE -> new SurfaceProfile(Blocks.MUD, Blocks.MUD, Blocks.STONE, true, false, false, 3.6F);
			case MUSHROOM -> new SurfaceProfile(Blocks.MYCELIUM, Blocks.DIRT, Blocks.STONE, false, false, false, 5.8F);
			case SNOWY_PLAINS -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, true, false, 4.8F);
			case ICE_SPIKES -> new SurfaceProfile(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE, false, true, false, 5.2F);
			case PEAKS -> new SurfaceProfile(Blocks.STONE, Blocks.CALCITE, Blocks.DEEPSLATE, false, true, false, 11.5F);
			case STONY_SHORE -> new SurfaceProfile(Blocks.STONE, Blocks.GRAVEL, Blocks.DEEPSLATE, true, false, false, 6.4F);
			case BEACH -> new SurfaceProfile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, true, false, false, 3.8F);
			case RIVER -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, true, false, false, 5.4F);
			case FROZEN_RIVER -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, true, true, false, 5.4F);
			case OCEAN -> new SurfaceProfile(Blocks.GRAVEL, Blocks.SAND, Blocks.STONE, true, false, false, 6.2F);
			case WARM_OCEAN -> new SurfaceProfile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, true, false, false, 5.6F);
			case FROZEN_OCEAN -> new SurfaceProfile(Blocks.GRAVEL, Blocks.PACKED_ICE, Blocks.STONE, true, true, false, 5.8F);
			case LUSH_CAVES -> new SurfaceProfile(Blocks.MOSS_BLOCK, Blocks.CLAY, Blocks.STONE, false, false, false, 5.0F);
			case DRIPSTONE_CAVES -> new SurfaceProfile(Blocks.DRIPSTONE_BLOCK, Blocks.STONE, Blocks.DEEPSLATE, false, false, false, 5.4F);
			case DEEP_DARK -> new SurfaceProfile(Blocks.SCULK, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, false, false, false, 5.0F);
			case SULFUR_CAVES -> new SurfaceProfile(Blocks.SULFUR, Blocks.CINNABAR, Blocks.TUFF, true, false, false, 5.4F);
			case SULFUR_LAKES -> new SurfaceProfile(Blocks.SULFUR, Blocks.CINNABAR, Blocks.TUFF, true, false, false, 4.6F);
			case NETHER_WASTES -> new SurfaceProfile(Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, true, 7.0F);
			case CRIMSON -> new SurfaceProfile(Blocks.CRIMSON_NYLIUM, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, false, 6.6F);
			case WARPED -> new SurfaceProfile(Blocks.WARPED_NYLIUM, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, false, 6.6F);
			case SOUL_VALLEY -> new SurfaceProfile(Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.BASALT, false, false, false, 6.2F);
			case BASALT_DELTAS -> new SurfaceProfile(Blocks.BASALT, Blocks.BLACKSTONE, Blocks.POLISHED_BASALT, false, false, true, 8.0F);
			case END -> new SurfaceProfile(Blocks.END_STONE, Blocks.END_STONE, Blocks.END_STONE, false, false, false, 6.2F);
		};
	}

	/**
	 * Deterministic, expressive noise-driven terrain surface height using authentic Minecraft NormalNoise
	 * (continentalness, erosion, ridges, surface, surface_secondary) at sphere-appropriate wavelengths.
	 */
	public static int estimateTerrainSurfaceY(
		final DomeSpec dome,
		final @Nullable SpaceWorldgenContext ctx,
		final int x,
		final int z
	) {
		SurfaceProfile prof = profileFor(dome.family());
		double dx = x - dome.cx();
		double dz = z - dome.cz();
		double r = Math.max(1.0D, dome.radius());
		double radial = Math.hypot(dx, dz) / r;
		float edgeFade = (float) Mth.clamp(1.0D - Math.max(0.0D, radial - 0.65D) * 1.45D, 0.30D, 1.0D);
		float scaleBoost = dome.showcase() ? 1.35F : 1.0F;

		float cont;
		float eros;
		float ridge;
		float detail;
		float micro;
		if (ctx != null) {
			cont = ctx.sampleContinentalness(x, z);
			eros = ctx.sampleErosion(x, z);
			ridge = 1.0F - Math.abs(ctx.sampleRidge(x, z)) * 1.8F;
			detail = ctx.sampleSurface(x, z);
			micro = ctx.sampleSurfaceSecondary(x, z);
		} else {
			double fallbackPhase = ((mix(dome.rngSeed() ^ 0xFA11BACCL) >>> 16) & 0xFFFF) * (Math.PI * 2.0D / 65536.0D);
			cont = (float) Math.sin(dx * 0.12D + fallbackPhase) * 0.65F;
			eros = (float) Math.cos(dz * 0.14D) * 0.55F;
			ridge = (float) Math.sin((dx + dz) * 0.10D) * 0.5F;
			detail = (float) Math.cos((dx - dz) * 0.22D) * 0.4F;
			micro = 0.0F;
		}

		float combined = (cont * 0.42F + ridge * 0.34F - eros * 0.20F + detail * 0.30F + micro * 0.14F)
			* prof.reliefAmp() * scaleBoost * edgeFade;

		float raw;
		if (isOceanFamily(dome.family())) {
			// Sculpted ocean bathymetry anchored to sphere center cy (so 55%..100% water fill always gives a deep aquarium!)
			boolean deepBiome = dome.biomeId().getPath().startsWith("deep_");
			float basinDepth = (deepBiome ? 0.52F : 0.44F) * dome.radius();
			float shelfRise = (float) Math.pow(Mth.clamp(radial, 0.0D, 1.0D), 1.65D) * (dome.radius() * 0.26F);
			raw = -basinDepth + shelfRise + combined * 1.05F;
		} else if (dome.family() == Family.RIVER || dome.family() == Family.FROZEN_RIVER) {
			// Authentic meandering Minecraft river slice: rotated flow direction, alias-free smooth Minecraft noise meanders,
			// and a C1-smooth continuous valley cross-section (deep U-shaped riverbed -> gentle sloping banks -> rolling hills).
			double theta = ((mix(dome.rngSeed() ^ 0x217E2A11L) >>> 16) & 0xFFFF) * (Math.PI * 2.0D / 65536.0D);
			double cosT = Math.cos(theta);
			double sinT = Math.sin(theta);
			double along = dx * cosT + dz * sinT;
			double across = -dx * sinT + dz * cosT;

			float smoothN1 = ctx != null ? ctx.sampleSmoothTerrain(x, z) : cont;
			float smoothN2 = ctx != null ? ctx.sampleSmoothTerrain(x + 137.0D, z - 89.0D) : detail;

			double warp = smoothN1 * (dome.showcase() ? 5.5D : 3.2D);
			double phase = ((mix(dome.rngSeed() ^ 0x51A5E7L) >>> 16) & 0xFFFF) * (Math.PI * 2.0D / 65536.0D);
			double bend = Math.sin(along * 0.080D + phase) * (dome.showcase() ? 8.5D : 5.0D)
				+ Math.cos(along * 0.042D + phase * 0.5D) * (dome.showcase() ? 3.0D : 1.8D)
				+ warp;
			double channelDist = Math.abs(across - bend);
			double halfW = (dome.showcase() ? 7.0D : 4.8D) + smoothN2 * (dome.showcase() ? 2.2D : 1.3D);
			halfW = Mth.clamp(halfW, dome.showcase() ? 4.8D : 3.5D, dome.showcase() ? 10.5D : 7.0D);

			double u = channelDist / halfW;
			double waterRel = dome.waterLevel() - dome.cy();
			double t = Mth.clamp(u / 2.25D, 0.0D, 1.0D);
			double smooth = t * t * (3.0D - 2.0D * t);
			double depthAmp = dome.showcase() ? 5.8D : 4.4D;
			double bankTop = dome.showcase() ? 6.6D : 4.2D;
			// At u=0 -> -depthAmp; near u=1.0 (t~0.44, smooth~0.42) -> right around waterline (0); at u>=2.25 -> +bankTop
			double baseValley = -depthAmp + (depthAmp + bankTop) * smooth;
			double gentleHills = (0.15D + 0.85D * smooth) * (smoothN1 * 0.55D + smoothN2 * 0.45D) * prof.reliefAmp() * 0.90D * edgeFade;
			double bedUndulation = (1.0D - smooth) * smoothN2 * 1.2D;
			raw = (float) (waterRel + baseValley + gentleHills + bedUndulation);
		} else if (dome.family() == Family.BASALT_DELTAS) {
			// Dramatic volcanic Basalt Deltas: stepped craggy basalt cliffs & ridges framing sunken magma/lava delta basins!
			float basin = cont * 0.55F - Math.abs(ridge) * 0.45F;
			float terrace = Math.round((basin * 6.5F + detail * 2.5F) * 0.8F) * 1.25F;
			float crag = Math.max(0.0F, ridge) * (dome.showcase() ? 7.5F : 4.8F) * edgeFade;
			raw = -3.8F + terrace * edgeFade + crag + micro * 2.2F;
		} else if (dome.family() == Family.SWAMP || dome.family() == Family.MANGROVE || dome.family() == Family.SULFUR_LAKES) {
			// Meandering shallow lagoons / sulfur lakes & elevated islands right around water level
			raw = -1.8F + (cont * 0.55F + detail * 0.45F) * prof.reliefAmp() * scaleBoost * edgeFade;
		} else if (dome.family() == Family.BEACH || dome.family() == Family.STONY_SHORE) {
			float slope = (float) (dx / r) * (dome.showcase() ? 8.0F : 4.5F);
			raw = -1.8F + slope + combined * 0.55F;
		} else if (dome.family() == Family.PEAKS) {
			// Dramatic soaring craggy mountain peak!
			float peakCone = (float) Math.max(0.0D, 1.0D - radial * 1.05D) * (dome.radius() * 0.46F);
			float crags = Math.abs(ridge) * prof.reliefAmp() * 0.55F * edgeFade;
			raw = -5.5F + peakCone + crags + combined * 0.55F;
		} else if (dome.family() == Family.BADLANDS) {
			// Authentic rugged Badlands: deep red-sand canyon gullies, steep eroded terracotta plateaus,
			// organic uneven mesa tops, and tall narrow hoodoo spires (strongest in eroded_badlands)!
			boolean eroded = dome.biomeId().getPath().contains("eroded");
			float canyonCut = Math.abs(ridge);
			float plateauStep = cont * 0.65F + detail * 0.35F;
			// Steep cliff transition from canyon floor (-7..-3) to rugged mesa tops (+4..+13)
			float shaped = plateauStep > 0.08F
				? 4.0F + (plateauStep - 0.08F) * (dome.showcase() ? 14.0F : 9.0F)
				: -4.5F + plateauStep * 8.0F;
			// Carve winding canyon gullies through the mesa
			if (canyonCut < 0.22F) {
				shaped -= (0.22F - canyonCut) * (dome.showcase() ? 22.0F : 14.0F);
			}
			// Tall narrow sculpted hoodoo pillars on high-frequency ridges
			float spireNoise = Math.abs(micro);
			float spireThreshold = eroded ? 0.56F : 0.72F;
			if (spireNoise > spireThreshold) {
				shaped += (spireNoise - spireThreshold) * (eroded ? 26.0F : 16.0F) * scaleBoost;
			}
			raw = (shaped + detail * 2.4F + micro * 1.4F) * edgeFade;
		} else if (dome.family() == Family.DESERT) {
			// Sweeping wind-sculpted desert dunes!
			float duneWave = (float) Math.sin(dx * 0.18D + dz * 0.09D + detail * 2.2D) * (dome.showcase() ? 4.2F : 2.6F) * edgeFade;
			raw = -2.2F + duneWave + combined * 0.55F;
		} else if (dome.family() == Family.SAVANNA || dome.family() == Family.CHERRY || dome.family() == Family.MEADOW) {
			// Broad scenic hillsides & terraced plateaus
			float hillBias = (float) Math.max(0.0D, 0.75D - radial) * (dome.showcase() ? 4.5F : 2.4F);
			raw = -3.2F + hillBias + combined * 0.85F;
		} else {
			int baseOffset = prof.hasWater() ? -3 : -2;
			raw = baseOffset + combined;
		}

		int maxAllowed = isOceanFamily(dome.family())
			? Math.min(dome.waterLevel() - dome.cy() - 2, -2)
			: Math.max(6, dome.radius() - 9);
		int minAllowed = -dome.radius() + 5;
		return dome.cy() + Mth.clamp(Math.round(raw), minAllowed, maxAllowed);
	}

	/**
	 * Returns the fraction [0.0..1.0] of an ocean sphere's vertical interior filled with water.
	 */
	public static double oceanFillFraction(final DomeSpec dome) {
		double innerHalf = Math.max(1.0D, dome.radius() - 1);
		return Mth.clamp((dome.waterLevel() - (dome.cy() - innerHalf)) / (2.0D * innerHalf), 0.0D, 1.0D);
	}

	public static boolean insideInterior(final DomeSpec dome, final int x, final int y, final int z, final double pad) {
		double dx = x - dome.cx();
		double dy = y - dome.cy();
		double dz = z - dome.cz();
		double limit = dome.radius() - pad;
		return dx * dx + dy * dy + dz * dz <= limit * limit;
	}

	/**
	 * Stage 1 (buildTerrain): Builds authentic noise-driven terrain, bathymetry, aquifers,
	 * real WorldCarvers + 3D noise caves, and lower glass bowl (leaving upper dome open for heightmap-accurate PlacedFeatures).
	 */
	public static void buildDomeTerrainSlice(
		final ChunkAccess chunk,
		final ChunkGenerator generator,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final DomeSpec dome,
		final @Nullable SpaceWorldgenContext ctx,
		final BlockPos.MutableBlockPos cursor
	) {
		int r = dome.radius();
		int cx = dome.cx();
		int cy = dome.cy();
		int cz = dome.cz();
		if (cx + r < minX || cx - r > maxX || cz + r < minZ || cz - r > maxZ) {
			return;
		}

		ChunkCarveGrid carveGrid = null;
		SpaceConfig cfg = SpaceConfig.get();
		boolean runCarvers = cfg.enableBiomeCarvers && (
			isCaveFamily(dome.family())
				|| isCaveBiome(dome.biomeId())
				|| (cfg.enableUndergroundCavesInLargeDomes && dome.showcase() && !isNetherOrEndFamily(dome.family()))
		);
		if (runCarvers) {
			carveGrid = computeChunkCarveGrid(chunk, generator, dome, ctx);
		}

		if (isCaveFamily(dome.family()) || isCaveBiome(dome.biomeId())) {
			buildCarvedCaveDomeTerrain(chunk, minX, maxX, minZ, maxZ, dome, ctx, carveGrid, cursor);
			return;
		}

		SurfaceProfile prof = profileFor(dome.family());
		int waterLevel = dome.waterLevel();
		boolean useWater = prof.hasWater();
		boolean useLava = prof.hasLava();
		boolean isOcean = isOceanFamily(dome.family());
		boolean enableUndergroundCaves = cfg.enableUndergroundCavesInLargeDomes && dome.showcase() && !isNetherOrEndFamily(dome.family());

		double rSq = (double) r * r;
		double innerRSq = (r - 1.05D) * (r - 1.05D);

		int x0 = Math.max(minX, cx - r);
		int x1 = Math.min(maxX, cx + r);
		int z0 = Math.max(minZ, cz - r);
		int z1 = Math.min(maxZ, cz + r);
		int y0 = Math.max(2, cy - r);
		int y1 = Math.min(253, cy + r);

		BlockState glass = Blocks.GLASS.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();
		BlockState water = Blocks.WATER.defaultBlockState();
		BlockState ice = Blocks.ICE.defaultBlockState();
		BlockState packedIce = Blocks.PACKED_ICE.defaultBlockState();
		BlockState lava = Blocks.LAVA.defaultBlockState();
		BlockState deepslate = Blocks.DEEPSLATE.defaultBlockState();

		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			int lx = x & 15;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				int lz = z & 15;
				int hSq = dx * dx + dz * dz;
				if (hSq > rSq) {
					continue;
				}
				int surfY = estimateTerrainSurfaceY(dome, ctx, x, z);
				float badlandsShift = dome.family() == Family.BADLANDS && ctx != null
					? ctx.sampleClayBandsOffset(x, z) * 4.5F
					: 0.0F;
				float icebergSignal = dome.family() == Family.FROZEN_OCEAN && ctx != null
					? ctx.sampleIcebergSurface(x, z)
					: -1.0F;
				int icebergTop = icebergSignal > 0.28F
					? waterLevel + Math.min(9, Math.round((icebergSignal - 0.28F) * 18.0F))
					: waterLevel;
				int icebergBottom = icebergSignal > 0.28F
					? waterLevel - Math.min(7, Math.round((icebergSignal - 0.28F) * 13.0F))
					: waterLevel;

				for (int y = y0; y <= y1; y++) {
					int dy = y - cy;
					double dSq = hSq + (double) dy * dy;
					if (dSq > rSq) {
						continue;
					}
					// In buildTerrain we seal ONLY the lower glass bowl (below surface/water) so vanilla
					// HeightmapPlacement features never collide with the upper glass dome! Full shell seals after decoration.
					if (dSq > innerRSq) {
						if (y <= Math.max(surfY, useWater ? waterLevel : surfY) + 1) {
							chunk.setBlockState(cursor.set(x, y, z), glass, 0);
						}
						continue;
					}

					if (y <= surfY) {
						// Underground carvers & coherent contained pools deep below surface in large showcase spheres
						if (enableUndergroundCaves && y <= surfY - 7 && y >= cy - r + 5 && insideInterior(dome, x, y, z, 3.5D)) {
							boolean carved = (carveGrid != null && carveGrid.isCarved(lx, y, lz))
								|| isNoiseCaveAt(ctx, x, y, z, dome.showcase());
							if (carved) {
								BlockState fluidOrAir = resolveAquiferFluid(ctx, dome, x, y, z, isOcean, false);
								chunk.setBlockState(cursor.set(x, y, z), fluidOrAir, 0);
								continue;
							}
						}

						BlockState mat;
						if (dome.family() == Family.BADLANDS) {
							boolean woodedBadlands = dome.biomeId().getPath().contains("wooded");
							int relY = y - dome.cy();
							if (y == surfY && woodedBadlands && relY >= 3) {
								// Authentic wooded_badlands grassy / coarse-dirt plateau caps so oak trees grow naturally!
								mat = (ctx != null && ctx.sampleSurfaceSecondary(x, z) > 0.15F)
									? Blocks.COARSE_DIRT.defaultBlockState()
									: Blocks.GRASS_BLOCK.defaultBlockState();
							} else if (y == surfY && relY <= -2) {
								// Red sand canyon floors & gullies
								mat = Blocks.RED_SAND.defaultBlockState();
							} else if (y >= surfY - 2 && woodedBadlands && relY >= 3) {
								mat = Blocks.COARSE_DIRT.defaultBlockState();
							} else {
								mat = pickBadlandsBand(y + Math.round(badlandsShift));
							}
						} else if (y == surfY) {
							if (useWater && y < waterLevel) {
								if (dome.family() == Family.SULFUR_LAKES) {
									mat = Blocks.POTENT_SULFUR.defaultBlockState()
										.setValue(net.minecraft.world.level.block.PotentSulfurBlock.STATE, net.minecraft.world.level.block.state.properties.PotentSulfurState.WET);
								} else if (dome.family() == Family.MANGROVE || dome.family() == Family.SWAMP) {
									mat = Blocks.MUD.defaultBlockState();
								} else if (dome.family() == Family.WARM_OCEAN) {
									mat = Blocks.SAND.defaultBlockState();
								} else if (dome.family() == Family.RIVER || dome.family() == Family.FROZEN_RIVER) {
									// Realistic Minecraft riverbed: natural patches of sand, gravel, clay, and submerged dirt!
									float bedNoise = ctx != null ? ctx.sampleSurface(x, z) : 0.0F;
									float bedDetail = ctx != null ? ctx.sampleSurfaceSecondary(x, z) : 0.0F;
									if (bedDetail > 0.34F) {
										mat = Blocks.CLAY.defaultBlockState();
									} else if (bedNoise > 0.18F) {
										mat = Blocks.GRAVEL.defaultBlockState();
									} else if (bedNoise < -0.25F) {
										mat = Blocks.DIRT.defaultBlockState();
									} else {
										mat = Blocks.SAND.defaultBlockState();
									}
								} else if (isOcean) {
									float gravelPatch = ctx != null ? ctx.sampleSurfaceSecondary(x, z) : 0.0F;
									mat = gravelPatch > 0.05F ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
								} else {
									mat = Blocks.SAND.defaultBlockState();
								}
							} else if (useWater && y == waterLevel && dome.family() != Family.MANGROVE && dome.family() != Family.SWAMP) {
								if (dome.family() == Family.RIVER || dome.family() == Family.FROZEN_RIVER) {
									// Natural patchy shoreline: blends grass banks with sandy & gravelly water edges
									float shoreNoise = ctx != null ? ctx.sampleSurfaceSecondary(x, z) : 0.0F;
									if (shoreNoise > 0.25F) {
										mat = Blocks.GRAVEL.defaultBlockState();
									} else if (shoreNoise > -0.15F) {
										mat = Blocks.SAND.defaultBlockState();
									} else {
										mat = prof.top().defaultBlockState();
									}
								} else {
									mat = Blocks.SAND.defaultBlockState();
								}
							} else if (dome.biomeId().getPath().contains("snowy_beach")) {
								mat = Blocks.SAND.defaultBlockState();
							} else if (dome.biomeId().getPath().equals("grove") || dome.biomeId().getPath().contains("snowy_slopes")) {
								mat = Blocks.SNOW_BLOCK.defaultBlockState();
							} else {
								mat = prof.top().defaultBlockState();
							}
						} else if (y >= surfY - 3) {
							mat = prof.filler().defaultBlockState();
						} else if (y <= cy - (int) (r * 0.45F) && prof.base() == Blocks.STONE) {
							mat = deepslate;
						} else {
							mat = prof.base().defaultBlockState();
						}
						chunk.setBlockState(cursor.set(x, y, z), mat, 0);
					} else if (useWater && y <= waterLevel) {
						if (dome.family() == Family.FROZEN_OCEAN && icebergSignal > 0.28F && y >= icebergBottom) {
							chunk.setBlockState(cursor.set(x, y, z), packedIce, 0);
						} else if (prof.freezeWater() && y == waterLevel) {
							chunk.setBlockState(cursor.set(x, y, z), ice, 0);
						} else {
							chunk.setBlockState(cursor.set(x, y, z), water, 0);
						}
					} else if (dome.family() == Family.FROZEN_OCEAN && icebergSignal > 0.28F && y <= icebergTop && insideInterior(dome, x, y, z, 2.0D)) {
						chunk.setBlockState(cursor.set(x, y, z), y == icebergTop ? Blocks.SNOW_BLOCK.defaultBlockState() : packedIce, 0);
					} else if (useLava && y <= cy - 4) {
						chunk.setBlockState(cursor.set(x, y, z), lava, 0);
					} else {
						chunk.setBlockState(cursor.set(x, y, z), air, 0);
					}
				}
			}
		}
		if (enableUndergroundCaves) {
			containFluidsInChunkColumn(chunk, x0, x1, y0, Math.min(y1, cy - Math.round(r * 0.48F)), z0, z1, dome, deepslate, cursor);
		}
	}

	/**
	 * Carved, genuinely dark 3D underground cave sphere with 3 distinct architectural archetypes:
	 * - 0: Grand Cavern (vaulted hall with natural pillars & recessed lower basin)
	 * - 1: Spaghetti Tunnels (winding multi-level carved tunnel network & side chambers)
	 * - 2: Terraced Karst / Canyon Vault (stepped ledges, central chasm & vaulted ceiling)
	 * Supports all 4 MC 26.3 cave biomes: LUSH_CAVES, DRIPSTONE_CAVES, DEEP_DARK, and SULFUR_CAVES.
	 */
	private static void buildCarvedCaveDomeTerrain(
		final ChunkAccess chunk,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final DomeSpec dome,
		final @Nullable SpaceWorldgenContext ctx,
		final @Nullable ChunkCarveGrid carveGrid,
		final BlockPos.MutableBlockPos cursor
	) {
		int r = dome.radius();
		int cx = dome.cx();
		int cy = dome.cy();
		int cz = dome.cz();
		double rSq = (double) r * r;
		double innerRSq = (r - 1.05D) * (r - 1.05D);

		int x0 = Math.max(minX, cx - r);
		int x1 = Math.min(maxX, cx + r);
		int z0 = Math.max(minZ, cz - r);
		int z1 = Math.min(maxZ, cz + r);
		int y0 = Math.max(2, cy - r);
		int y1 = Math.min(253, cy + r);

		BlockState glass = Blocks.GLASS.defaultBlockState();
		BlockState rock = switch (dome.family()) {
			case DRIPSTONE_CAVES -> Blocks.DRIPSTONE_BLOCK.defaultBlockState();
			case DEEP_DARK -> Blocks.DEEPSLATE.defaultBlockState();
			case SULFUR_CAVES -> Blocks.TUFF.defaultBlockState();
			default -> Blocks.STONE.defaultBlockState();
		};
		BlockState secondaryRock = switch (dome.family()) {
			case DRIPSTONE_CAVES -> Blocks.STONE.defaultBlockState();
			case DEEP_DARK -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
			case LUSH_CAVES -> Blocks.CLAY.defaultBlockState();
			case SULFUR_CAVES -> Blocks.CINNABAR.defaultBlockState();
			default -> Blocks.DEEPSLATE.defaultBlockState();
		};
		BlockState accent = switch (dome.family()) {
			case LUSH_CAVES -> Blocks.MOSS_BLOCK.defaultBlockState();
			case DEEP_DARK -> Blocks.SCULK.defaultBlockState();
			case SULFUR_CAVES -> Blocks.SULFUR.defaultBlockState();
			default -> Blocks.DRIPSTONE_BLOCK.defaultBlockState();
		};
		BlockState wetSulfur = Blocks.POTENT_SULFUR.defaultBlockState()
			.setValue(net.minecraft.world.level.block.PotentSulfurBlock.STATE, net.minecraft.world.level.block.state.properties.PotentSulfurState.WET);

		int archetype = Math.floorMod((int) (mix(dome.rngSeed() ^ 0xCA7E4A11L) >>> 16), 3);
		boolean lushAquifers = dome.family() == Family.LUSH_CAVES;
		boolean sulfurAquifers = dome.family() == Family.SULFUR_CAVES;
		int poolSurfaceY = cy - Math.round(r * 0.36F);

		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			int lx = x & 15;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				int lz = z & 15;
				int hSq = dx * dx + dz * dz;
				if (hSq > rSq) {
					continue;
				}
				double theta = ((mix(dome.rngSeed() ^ 0xC4F3821L) >>> 16) & 0xFFFF) * (Math.PI * 2.0D / 65536.0D);
				double across = -dx * Math.sin(theta) + dz * Math.cos(theta);
				for (int y = y0; y <= y1; y++) {
					int dy = y - cy;
					double dSq = hSq + (double) dy * dy;
					if (dSq > rSq) {
						continue;
					}
					if (dSq > innerRSq) {
						if (y <= cy) {
							chunk.setBlockState(cursor.set(x, y, z), glass, 0);
						}
						continue;
					}

					double yn = (double) dy / r;
					double distNorm = Math.sqrt(dSq) / r;
					float cheese = ctx != null ? ctx.sampleCaveCheese(x, y, z) : 0.0F;
					float spaghetti = ctx != null ? ctx.sampleSpaghetti3D(x, y, z) : 1.0F;
					boolean carverCut = carveGrid != null && carveGrid.isCarved(lx, y, lz);

					// Organic spherical rocky rim + 3 distinct cave architectures (no flat cut pancakes!)
					double shellBias = Math.max(0.0D, distNorm - 0.72D) * 1.45D;
					double density = cheese * 0.65D + shellBias;
					if (archetype == 0) {
						// Grand Cavern: wide vaulted chamber inside with floor & arched roof + natural pillars
						double chamberOpen = 0.42D * Math.max(0.0D, 1.0D - distNorm * 1.15D);
						density -= chamberOpen;
						if (yn < -0.34D) density += (-0.34D - yn) * 1.90D;
						if (yn > 0.36D) density += (yn - 0.36D) * 1.65D;
					} else if (archetype == 1) {
						// Spaghetti Tunnels: denser rock carved by winding multi-level tunnels & pocket caves
						density += 0.24D;
						if (yn < -0.45D) density += (-0.45D - yn) * 1.85D;
						if (yn > 0.45D) density += (yn - 0.45D) * 1.60D;
					} else {
						// Terraced Karst / Canyon Vault: stepped rock terraces & winding central rift
						double canyon = Math.abs(across - Math.sin((dx * 0.09D) + (dz * 0.07D)) * 5.0D) / Math.max(4.5D, r * 0.22D);
						density += (canyon < 1.0D ? -0.42D * (1.0D - canyon) : 0.16D);
						if (yn < -0.38D) density += (-0.38D - yn) * 1.85D;
						if (yn > 0.42D) density += (yn - 0.42D) * 1.55D;
					}

					boolean solid = density > 0.08D && !carverCut && spaghetti > (archetype == 1 ? 0.095F : 0.068F);
					// Retain a thick organic dark roof vault near the top so cave stays genuinely dark inside!
					if (yn > 0.60D + cheese * 0.12D) {
						solid = true;
					}
					// Keep solid rock floor foundation at very bottom
					if (yn < -0.76D) {
						solid = true;
					}

					if (solid) {
						BlockState mat = rock;
						if (dome.family() == Family.LUSH_CAVES) {
							if (yn < -0.22D && y <= poolSurfaceY + 1) {
								mat = secondaryRock; // Clay under lush cave pools
							} else if (cheese > 0.16F || yn > 0.22D) {
								mat = accent;
							}
						} else if (dome.family() == Family.DEEP_DARK) {
							mat = (yn < -0.15D && cheese > 0.04F) ? accent : (yn < -0.35D ? secondaryRock : rock);
						} else if (dome.family() == Family.DRIPSTONE_CAVES) {
							mat = cheese > 0.22F ? accent : secondaryRock;
						} else if (dome.family() == Family.SULFUR_CAVES) {
							if (y <= poolSurfaceY && distNorm < 0.72D && cheese < 0.10F) {
								mat = wetSulfur; // Active bubbling wet potent_sulfur beneath sulfur pools
							} else if (cheese > 0.18F) {
								mat = accent; // Bright yellow sulfur bands
							} else if (cheese < -0.12F) {
								mat = secondaryRock; // Rich crimson cinnabar bands
							}
						}
						chunk.setBlockState(cursor.set(x, y, z), mat, 0);
					} else {
						BlockState fill = resolveAquiferFluid(ctx, dome, x, y, z, false, lushAquifers || sulfurAquifers);
						chunk.setBlockState(cursor.set(x, y, z), fill, 0);
					}
				}
			}
		}
		// Guarantee all cave dome fluids sit inside solid rock basins (never spilling out side arches or floating over air!)
		containFluidsInChunkColumn(chunk, x0, x1, y0, y1, z0, z1, dome, secondaryRock, cursor);
	}

	/**
	 * Runs authentic registered Minecraft WorldCarvers (biome carvers + ir:space_dome_cave/canyon)
	 * across the 3x3 chunk neighborhood into a CarverOutput grid for this chunk.
	 */
	private static ChunkCarveGrid computeChunkCarveGrid(
		final ChunkAccess chunk,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final @Nullable SpaceWorldgenContext ctx
	) {
		int minY = Math.max(chunk.getMinY() + 2, dome.cy() - dome.radius() + 2);
		int maxY = Math.min(chunk.getMaxY() - 2, dome.cy() + dome.radius() - 2);
		ChunkCarveGrid grid = new ChunkCarveGrid(minY, maxY);

		List<Holder<WorldCarver>> carvers = new ArrayList<>();
		for (Holder<WorldCarver> c : dome.biome().value().getGenerationSettings().getCarvers()) {
			carvers.add(c);
		}
		if (ctx != null) {
			for (Holder<WorldCarver> c : ctx.spaceCaveCarvers()) {
				if (!carvers.contains(c)) {
					carvers.add(c);
				}
			}
		}
		if (carvers.isEmpty()) {
			return grid;
		}

		ChunkPos targetPos = chunk.getPos();
		WorldGenerationContext genCtx = new WorldGenerationContext(generator, chunk.getHeightAccessorForGeneration());
		WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
		long effectiveSeed = ctx != null ? ctx.effectiveSeed() : dome.rngSeed();

		int range = 2;
		for (int cx = targetPos.x() - range; cx <= targetPos.x() + range; cx++) {
			for (int cz = targetPos.z() - range; cz <= targetPos.z() + range; cz++) {
				ChunkPos carverPos = new ChunkPos(cx, cz);
				int idx = 0;
				for (Holder<WorldCarver> carverHolder : carvers) {
					WorldCarver carver = carverHolder.value();
					random.setLargeFeatureSeed(effectiveSeed + idx, cx, cz);
					idx++;
					if (carver.isStartChunk(random)) {
						carver.carve(genCtx, random, carverPos, targetPos, grid);
					}
				}
			}
		}
		return grid;
	}

	private static boolean isNoiseCaveAt(
		final @Nullable SpaceWorldgenContext ctx,
		final int x,
		final int y,
		final int z,
		final boolean showcase
	) {
		if (ctx == null) {
			return false;
		}
		float cheese = ctx.sampleCaveCheese(x, y, z);
		if (cheese < (showcase ? -0.30F : -0.40F)) {
			return true;
		}
		float spaghetti = ctx.sampleSpaghetti3D(x, y, z);
		return spaghetti < 0.065F;
	}

	/**
	 * Coherent, physically contained cave fluid computation driven by low-frequency aquifer zones:
	 * - Separates WATER basins, DRY rock buffers, and deep LAVA basins horizontally so water and lava NEVER collide.
	 * - Keeps all cave pools strictly recessed below dome interior floor levels and away from glass shells.
	 */
	private static BlockState resolveAquiferFluid(
		final @Nullable SpaceWorldgenContext ctx,
		final DomeSpec dome,
		final int x,
		final int y,
		final int z,
		final boolean isOcean,
		final boolean lushCave
	) {
		if (isOcean) {
			return y <= dome.waterLevel() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
		}
		int r = dome.radius();
		int minPoolY = dome.cy() - r + 5;
		if (y < minPoolY || !insideInterior(dome, x, y, z, 3.5D)) {
			return Blocks.AIR.defaultBlockState();
		}
		// Dedicated Lush Caves dome: keep water pools recessed cleanly in lower clay-lined basins
		if (lushCave) {
			int lushPoolY = dome.cy() - Math.round(r * 0.36F);
			if (y <= lushPoolY && Math.hypot(x - dome.cx(), z - dome.cz()) <= r * 0.68D) {
				return Blocks.WATER.defaultBlockState();
			}
			return Blocks.AIR.defaultBlockState();
		}
		if (ctx == null) {
			return Blocks.AIR.defaultBlockState();
		}
		int waterPoolY = dome.cy() - Math.round(r * 0.56F);
		int lavaPoolY = dome.cy() - Math.round(r * 0.66F);
		if (y > waterPoolY) {
			return Blocks.AIR.defaultBlockState();
		}
		// Broad smooth horizontal aquifer zone separates water (-1..-0.28), dry buffer (-0.28..0.34), and lava (0.34..1)
		float zone = ctx.sampleContinentalness(x * 0.45D, z * 0.45D);
		if (zone > 0.34F && y <= lavaPoolY) {
			return Blocks.LAVA.defaultBlockState();
		}
		if (zone < -0.28F && y <= waterPoolY) {
			return Blocks.WATER.defaultBlockState();
		}
		return Blocks.AIR.defaultBlockState();
	}

	/**
	 * Post-pass ensuring cave WATER/LAVA NEVER floats above AIR, touches GLASS, spills across side arches,
	 * or sits directly adjacent to the opposite fluid (converts any stray edge voxel to solid stone/basin rim).
	 */
	private static void containFluidsInChunkColumn(
		final ChunkAccess chunk,
		final int x0, final int x1,
		final int y0, final int y1,
		final int z0, final int z1,
		final DomeSpec dome,
		final BlockState rockLip,
		final BlockPos.MutableBlockPos cursor
	) {
		int minX = chunk.getPos().getMinBlockX();
		int maxX = minX + 15;
		int minZ = chunk.getPos().getMinBlockZ();
		int maxZ = minZ + 15;

		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				for (int y = y0; y <= y1; y++) {
					if (!insideInterior(dome, x, y, z, 1.1D)) {
						continue;
					}
					cursor.set(x, y, z);
					BlockState st = chunk.getBlockState(cursor);
					boolean isWater = st.is(Blocks.WATER);
					boolean isLava = st.is(Blocks.LAVA);
					if (!isWater && !isLava) {
						continue;
					}
					// Seal floating floor directly underneath fluid
					if (y > y0) {
						cursor.set(x, y - 1, z);
						BlockState below = chunk.getBlockState(cursor);
						if (below.isAir() || below.is(Blocks.GLASS)) {
							chunk.setBlockState(cursor, rockLip, 0);
						}
					}
					// Remove fluid directly touching glass shell or opposite fluid / open horizontal air drop-off
					boolean needsSeal = false;
					int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
					for (int[] d : dirs) {
						int nx = x + d[0];
						int nz = z + d[1];
						if (nx < minX || nx > maxX || nz < minZ || nz > maxZ) {
							continue;
						}
						cursor.set(nx, y, nz);
						BlockState nb = chunk.getBlockState(cursor);
						if (nb.is(Blocks.GLASS)) {
							needsSeal = true;
							break;
						}
						if ((isWater && nb.is(Blocks.LAVA)) || (isLava && nb.is(Blocks.WATER))) {
							needsSeal = true;
							break;
						}
						if (nb.isAir() && y > y0) {
							// Keep open pool surfaces intact when rock holds the floor; seal side spills with a rock dam!
							cursor.set(nx, y - 1, nz);
							BlockState nbBelow = chunk.getBlockState(cursor);
							if (nbBelow.isAir() || nbBelow.is(Blocks.GLASS)) {
								needsSeal = true;
								break;
							}
							chunk.setBlockState(cursor.set(nx, y, nz), rockLip, 0);
						}
					}
					if (needsSeal) {
						chunk.setBlockState(cursor.set(x, y, z), rockLip, 0);
					}
				}
			}
		}
	}

	private static BlockState pickBadlandsBand(final int y) {
		return switch (Math.floorMod(y, 16)) {
			case 0, 1, 8, 9 -> Blocks.TERRACOTTA.defaultBlockState();
			case 2, 10 -> Blocks.DYED_TERRACOTTA.orange().defaultBlockState();
			case 3 -> Blocks.DYED_TERRACOTTA.red().defaultBlockState();
			case 4, 13 -> Blocks.DYED_TERRACOTTA.brown().defaultBlockState();
			case 5 -> Blocks.DYED_TERRACOTTA.yellow().defaultBlockState();
			case 6 -> Blocks.DYED_TERRACOTTA.white().defaultBlockState();
			case 7, 14 -> Blocks.DYED_TERRACOTTA.lightGray().defaultBlockState();
			case 11 -> Blocks.DYED_TERRACOTTA.orange().defaultBlockState();
			case 12 -> Blocks.DYED_TERRACOTTA.red().defaultBlockState();
			default -> Blocks.TERRACOTTA.defaultBlockState();
		};
	}

	/**
	 * Stage 2 (applyBiomeDecoration):
	 * 1. Executes authentic registered biome PlacedFeatures (trees, vegetation, coral, seagrass, kelp,
	 *    ores, dripstone, moss, sculk, ice spikes, basalt, fungi, chorus, modded features) clipped inside DomeBoundedWorldGenLevel.
	 * 2. Executes allowed registered StructureStarts inside large showcase spheres clipped inside DomeBoundedWorldGenLevel.
	 * 3. Seals the complete 1-block GLASS sphere shell for this chunk.
	 * 4. Places predictable concentric ir:space_light_0..15 lighting (ZERO vanilla light blocks or torches).
	 */
	public static void decorateDomeChunk(
		final WorldGenLevel level,
		final ChunkAccess chunk,
		final ChunkGenerator generator,
		final StructureManager structureManager,
		final DomeSpec dome,
		final @Nullable SpaceWorldgenContext ctx
	) {
		ChunkPos chunkPos = chunk.getPos();
		int minX = chunkPos.getMinBlockX();
		int minZ = chunkPos.getMinBlockZ();
		int maxX = minX + 15;
		int maxZ = minZ + 15;

		int r = dome.radius();
		if (dome.cx() + r < minX || dome.cx() - r > maxX || dome.cz() + r < minZ || dome.cz() - r > maxZ) {
			return;
		}

		DomeBoundedWorldGenLevel bounded = new DomeBoundedWorldGenLevel(level, chunkPos, dome);
		BlockPos chunkOrigin = new BlockPos(minX, level.getMinY(), minZ);

		WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(0L));
		long decorationSeed = random.setDecorationSeed(level.getSeed() ^ dome.rngSeed(), minX, minZ);

		// Strictly ONE biome per glass sphere — zero sub-biome mixing inside decoration!
		Set<Holder<Biome>> chunkBiomes = Set.of(dome.biome());

		// 1. Place allowed registered biome structures (from StructureSets) inside biome spheres
		//    and build natural terrain foundations (Beardifier) beneath any overhanging structure bases!
		if (SpaceConfig.get().enableDomeStructures && dome.radius() >= 20 && structureManager.shouldGenerateStructures()) {
			bounded.setStructureMode(true);
			try {
				placeAllowedStructuresInDome(bounded, chunk, generator, structureManager, dome, random, decorationSeed);
			} finally {
				bounded.setStructureMode(false);
			}
		}

		// Register structure exclusion boxes across the 3x3 chunk neighborhood so trees, foliage, and pebbles
		// NEVER grow on structure walls/roofs or clip into adjacent structure pieces!
		collectStructureExclusionBoxes(bounded, chunkPos, structureManager);

		// 2. Run REAL registered biome PlacedFeatures using FeaturePlacer.placeWithBiomeCheck!
		// (PlacedFeature.place() passes biomeCheck=false which makes BiomeFilter throw IllegalStateException!)
		// Includes SURFACE_STRUCTURES (step 4: basalt_columns, delta, ice_spike, desert_well, blue_ice) while skipping
		// LAKES (step 1), FLUID_SPRINGS (step 8), hardcoded End origin features, and stray pumpkin patches.
		Registry<PlacedFeature> pfRegistry = bounded.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
		FeaturePlacer featurePlacer = new FeaturePlacer(bounded, generator);
		boolean hasRealLushCaveBelow = dome.family() != Family.PALE_GARDEN
			&& dome.family() != Family.MUSHROOM
			&& (dome.family() == Family.LUSH_CAVES
				|| hasCarvedLushCaveUnderneath(bounded, dome, minX, maxX, minZ, maxZ, ctx));

		GenerationStep.Decoration[] steps = {
			GenerationStep.Decoration.LOCAL_MODIFICATIONS,
			GenerationStep.Decoration.SURFACE_STRUCTURES,
			GenerationStep.Decoration.UNDERGROUND_ORES,
			GenerationStep.Decoration.UNDERGROUND_DECORATION,
			GenerationStep.Decoration.VEGETAL_DECORATION,
			GenerationStep.Decoration.TOP_LAYER_MODIFICATION
		};

		int featureCounter = 0;
		for (GenerationStep.Decoration step : steps) {
			int stepOrd = step.ordinal();
			List<PlacedFeatureEntry> stepFeatures = new ArrayList<>();
			Set<PlacedFeature> seenFeatures = new LinkedHashSet<>();
			for (Holder<Biome> b : chunkBiomes) {
				BiomeGenerationSettings settings = b.value().getGenerationSettings();
				List<HolderSet<PlacedFeature>> byStep = settings.features();
				if (stepOrd < byStep.size()) {
					for (Holder<PlacedFeature> pfHolder : byStep.get(stepOrd)) {
						PlacedFeature pf = pfHolder.value();
						if (seenFeatures.contains(pf)) {
							continue;
						}
						Identifier key = pfHolder.unwrapKey().map(k -> k.identifier())
							.orElseGet(() -> pfRegistry.getKey(pf));
						if (key != null) {
							String path = key.getPath();
							if (path.contains("pumpkin")
								|| path.equals("end_gateway_return")
								|| path.equals("end_spike")
								|| path.equals("end_platform")) {
								continue;
							}
							// Pebbles only run in rocky/river/forest biomes (never in snow, mushroom, desert, pale garden, ocean, nether, end!)
							if (path.equals("pebbles") && !bounded.isAllowPebbles()) {
								continue;
							}
							// Mushroom Fields must NEVER run wood tree or azalea features
							if (!bounded.isAllowTrees() && (path.contains("tree") || path.contains("azalea"))) {
								continue;
							}
							// Azalea trees ONLY spawn when there is an actual carved Lush Cave directly underneath (and NEVER in Pale Garden / Mushroom!)
							if (path.contains("azalea_tree") && !hasRealLushCaveBelow) {
								continue;
							}
						}
						seenFeatures.add(pf);
						stepFeatures.add(new PlacedFeatureEntry(pf, key));
					}
				}
			}
			for (PlacedFeatureEntry entry : stepFeatures) {
				PlacedFeature placed = entry.feature();
				boolean isTreeFeature = step == GenerationStep.Decoration.VEGETAL_DECORATION
					&& isTreeOrCanopyFeature(entry.key());
				random.setFeatureSeed(decorationSeed, featureCounter++, stepOrd);
				bounded.setTreePlacementProfile(isTreeFeature, entry.key());
				try {
					if (step == GenerationStep.Decoration.TOP_LAYER_MODIFICATION) {
						// freeze_top_layer only has a BiomeFilter (no heightmap), which checks chunkOrigin at Y=0 (void ir:space!)
						// and would skip 100% of snowy spheres. SnowAndFreezeFeature already checks level.getBiome(pos) per column!
						placed.feature().value().place(bounded, generator, random, chunkOrigin);
					} else {
						featurePlacer.placeWithBiomeCheck(placed, random, chunkOrigin);
					}
				} catch (RuntimeException ex) {
					Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
					IndustrialReNew.LOGGER.warn("Skipped placed feature in ir:space dome {}: {} ({})", dome.biomeId(), ex.getMessage(), cause.toString());
				} finally {
					bounded.setTreePlacementProfile(false, null);
				}
			}
		}

		// 2a. Flower & pebble polish: vanilla flower features use rarity_filter: 32 and pebbles use rarity_filter: 18,
		//     which leaves most spheres completely barren and others over-clustered. Ensure a light natural scattering
		//     using ONLY the biome's own registered flower/pebble features on sturdy ground away from glass & structures!
		ensureNaturalFlowersAndPebblesInsideSphere(bounded, generator, dome, chunkBiomes, pfRegistry, minX, maxX, minZ, maxZ, random, decorationSeed);

		// 2b. Ocean biomes (warm_ocean coral reefs & kelp use 80..400-block noise_based_count that can evaluate to 0
		//     over an entire 3x3 chunk sphere): invoke the biome's OWN registered underwater features on seabed spots
		//     if this ocean chunk didn't already receive rich seabed flora!
		if (isOceanFamily(dome.family())) {
			ensureOceanBiomeFeaturesInsideSphere(bounded, generator, dome, chunkBiomes, minX, maxX, minZ, maxZ, random, decorationSeed);
		}

		// 2c. Basalt Deltas: ensure towering stepped basalt columns/peaks & magma-lava deltas are prominent inside the sphere!
		if (dome.family() == Family.BASALT_DELTAS) {
			ensureBasaltDeltasFeaturesInsideSphere(bounded, generator, dome, pfRegistry, minX, maxX, minZ, maxZ, random, decorationSeed);
		}

		// 2c2. Mushroom Fields: slightly boost both small 1-block mushrooms AND large structural giant mushrooms!
		if (dome.family() == Family.MUSHROOM) {
			ensureMushroomFeaturesInsideSphere(bounded, generator, dome, pfRegistry, minX, maxX, minZ, maxZ, random, decorationSeed);
		}

		// 2c3. Sulfur Caves & rare surface Sulfur Lakes: authentic sulfur spikes & wet bubbling potent sulfur beds!
		if (isSulfurFamily(dome.family())) {
			ensureSulfurFeaturesInsideSphere(bounded, generator, dome, pfRegistry, minX, maxX, minZ, maxZ, random, decorationSeed);
		}

		// 2d. End biomes: ensure authentic Chorus Plants & Chorus Flowers grow across End biome spheres!
		if (dome.family() == Family.END) {
			ensureEndChorusInsideSphere(bounded, generator, dome, pfRegistry, minX, maxX, minZ, maxZ, random, decorationSeed);
		}

		// 2e. Pale Garden: ensure Pale Oak trunks inside Pale Garden spheres reliably contain natural AWAKE Creaking Hearts!
		if (dome.family() == Family.PALE_GARDEN) {
			ensureCreakingHeartsInPaleGardenChunk(bounded, dome, minX, maxX, minZ, maxZ, random);
		}

		// 2f. Soul Sand Valley: guarantee authentic vanilla giant Nether bone fossils (NetherFossilPieces)
		//     on the soul sand surface if no fossil structure was already placed in this sphere!
		if (dome.family() == Family.SOUL_VALLEY) {
			ensureSoulValleyFossilsInsideSphere(bounded, chunk, generator, structureManager, dome, ctx, random, decorationSeed);
		}

		// 3. Cave biomes (Lush Caves, Dripstone Caves, Deep Dark) in vanilla often use HeightRangePlacement y <= 0,
		//    which is below a floating sphere's Y band. Invoke their REAL registered UNDERGROUND_DECORATION /
		//    VEGETAL_DECORATION Features directly on carved interior cave surfaces so caves look 100% authentic!
		if (isCaveFamily(dome.family()) || isCaveBiome(dome.biomeId())) {
			placeCaveBiomeFeaturesInsideSphere(bounded, generator, dome, chunkBiomes, pfRegistry, minX, maxX, minZ, maxZ, random, decorationSeed);
		}

		// 4. Seal the full 1-block GLASS sphere shell cleanly for this chunk (protects starter station)
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		sealGlassShellForChunk(level, minX, maxX, minZ, maxZ, dome, cursor);

		// 4b. Prune any non-persistent leaves left disconnected/floating after dome-shell clipping
		if (!isCaveFamily(dome.family()) && !isCaveBiome(dome.biomeId())) {
			pruneFloatingLeavesInChunk(bounded, minX, maxX, minZ, maxZ, dome, cursor);
		}

		// 5. Place predictable concentric ir:space_light_0..15 lighting (skipping structure boxes & seabed/surface water!)
		SpaceDomeLighting.placeConcentricLights(level, minX, maxX, minZ, maxZ, dome, ctx, bounded.getStructureExclusionBoxes(), cursor);
	}

	/**
	 * Removes detached, floating non-persistent LeavesBlock clusters inside a biome sphere (e.g. near the curved
	 * glass wall where canopy growth got clipped) via bounded 3D BFS up to 6 blocks looking for a connected log.
	 */
	public static int pruneFloatingLeavesInChunk(
		final DomeBoundedWorldGenLevel bounded,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final DomeSpec dome,
		final BlockPos.MutableBlockPos cursor
	) {
		int y0 = Math.max(bounded.getMinY() + 2, dome.cy() - dome.radius() + 2);
		int y1 = Math.min(bounded.getMaxY() - 2, dome.cy() + dome.radius() - 2);
		List<BlockPos> toRemove = new ArrayList<>();
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				for (int y = y0; y <= y1; y++) {
					if (!insideInterior(dome, x, y, z, 1.3D)) {
						continue;
					}
					cursor.set(x, y, z);
					BlockState st = bounded.getBlockState(cursor);
					if (!(st.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock)) {
						continue;
					}
					if (st.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)) {
						continue;
					}
					if (!isLeafConnectedToLog(bounded, x, y, z)) {
						toRemove.add(cursor.immutable());
					}
				}
			}
		}
		BlockState air = Blocks.AIR.defaultBlockState();
		for (BlockPos p : toRemove) {
			bounded.setBlock(p, air, 2);
		}
		return toRemove.size();
	}

	private static boolean isLeafConnectedToLog(
		final DomeBoundedWorldGenLevel bounded,
		final int startX,
		final int startY,
		final int startZ
	) {
		final int maxDist = 6;
		java.util.ArrayDeque<long[]> queue = new java.util.ArrayDeque<>();
		java.util.HashSet<Long> visited = new java.util.HashSet<>();
		BlockPos.MutableBlockPos scan = new BlockPos.MutableBlockPos();
		queue.add(new long[]{startX, startY, startZ, 0});
		visited.add(BlockPos.asLong(startX, startY, startZ));

		while (!queue.isEmpty()) {
			long[] node = queue.poll();
			int x = (int) node[0];
			int y = (int) node[1];
			int z = (int) node[2];
			int dist = (int) node[3];
			if (dist >= maxDist) {
				continue;
			}
			for (Direction dir : Direction.values()) {
				int nx = x + dir.getStepX();
				int ny = y + dir.getStepY();
				int nz = z + dir.getStepZ();
				// If BFS hits the edge of the loaded 3x3 region, conservatively assume connected to avoid false deletions.
				if (!bounded.isBlockInRegion(nx, nz)) {
					return true;
				}
				long key = BlockPos.asLong(nx, ny, nz);
				if (!visited.add(key)) {
					continue;
				}
				BlockState nb = bounded.getBlockState(scan.set(nx, ny, nz));
				if (nb.is(net.minecraft.tags.BlockTags.LOGS)
					|| nb.is(Blocks.MANGROVE_ROOTS)
					|| nb.is(Blocks.MUDDY_MANGROVE_ROOTS)
					|| nb.is(Blocks.AZALEA)
					|| nb.is(Blocks.FLOWERING_AZALEA)) {
					return true;
				}
				if (nb.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) {
					queue.add(new long[]{nx, ny, nz, dist + 1});
				}
			}
		}
		return false;
	}

	private record PlacedFeatureEntry(PlacedFeature feature, @Nullable Identifier key) {
	}

	private static boolean isTreeOrCanopyFeature(final @Nullable Identifier key) {
		if (key == null) {
			return false;
		}
		String p = key.getPath();
		return p.contains("tree")
			|| p.contains("dark_forest_vegetation")
			|| p.contains("pale_garden_vegetation")
			|| p.contains("mushroom_island_vegetation")
			|| p.contains("huge_brown_mushroom")
			|| p.contains("huge_red_mushroom")
			|| p.contains("mushroom")
			|| p.contains("fungi")
			|| p.contains("bamboo")
			|| p.contains("hollow_")
			|| p.contains("chorus");
	}

	private static void ensureNaturalFlowersAndPebblesInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final Set<Holder<Biome>> chunkBiomes,
		final Registry<PlacedFeature> pfRegistry,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		Family fam = dome.family();
		boolean flowerBiome = switch (fam) {
			case PLAINS, SUNFLOWER, MEADOW, FLOWER_FOREST, CHERRY, FOREST, BIRCH, DARK_FOREST -> true;
			default -> false;
		};
		int vegStep = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		if (flowerBiome) {
			List<PlacedFeature> flowerFeatures = new ArrayList<>();
			for (Holder<Biome> b : chunkBiomes) {
				List<HolderSet<PlacedFeature>> byStep = b.value().getGenerationSettings().features();
				if (vegStep >= byStep.size()) {
					continue;
				}
				for (Holder<PlacedFeature> pfHolder : byStep.get(vegStep)) {
					Identifier key = pfHolder.unwrapKey().map(k -> k.identifier())
						.orElseGet(() -> pfRegistry.getKey(pfHolder.value()));
					if (key == null) {
						continue;
					}
					String path = key.getPath();
					if (path.contains("flower") || path.contains("wildflowers") || path.contains("pink_petals")) {
						flowerFeatures.add(pfHolder.value());
					}
				}
			}
			if (!flowerFeatures.isEmpty()) {
				int existingFlowers = 0;
				List<BlockPos> flowerSpots = new ArrayList<>();
				for (int x = minX + 1; x <= maxX - 1; x += 2) {
					for (int z = minZ + 1; z <= maxZ - 1; z += 2) {
						int topY = bounded.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
						if (topY <= bounded.getMinY() + 2 || topY >= dome.cy() + dome.radius() - 3) {
							continue;
						}
						cursor.set(x, topY, z);
						if (!bounded.isInsideWritableInterior(cursor)) {
							continue;
						}
						BlockState st = bounded.getBlockState(cursor);
						if (st.is(net.minecraft.tags.BlockTags.FLOWERS) || st.is(net.minecraft.tags.BlockTags.SMALL_FLOWERS)) {
							existingFlowers++;
						} else if (st.isAir() && bounded.getBlockState(cursor.below()).is(Blocks.GRASS_BLOCK)
							&& !bounded.isInsideAnyStructureBox(x, topY, z)) {
							flowerSpots.add(cursor.immutable());
						}
					}
				}
				int target = (fam == Family.FLOWER_FOREST || fam == Family.MEADOW) ? 6 : 2;
				if (existingFlowers < target && !flowerSpots.isEmpty()) {
					random.setFeatureSeed(decorationSeed, 419, vegStep);
					int tries = Math.min(fam == Family.FLOWER_FOREST ? 3 : 1, flowerSpots.size());
					for (int i = 0; i < tries; i++) {
						BlockPos spot = flowerSpots.get(random.nextInt(flowerSpots.size()));
						PlacedFeature pf = flowerFeatures.get(random.nextInt(flowerFeatures.size()));
						try {
							pf.feature().value().place(bounded, generator, random, spot);
						} catch (RuntimeException ignored) {
						}
					}
				}
			}
		}

		// Gentle scattered pebbles in pebble-friendly biomes (avoid dense clumps and never in structures/water/snow)
		if (bounded.isAllowPebbles()) {
			PlacedFeature pebbleFeature = pfRegistry.getValue(com.felgyle.ir.IndustrialReNew.id("pebbles"));
			if (pebbleFeature != null) {
				random.setFeatureSeed(decorationSeed, 431, vegStep);
				int tries = (fam == Family.RIVER || fam == Family.STONY_SHORE || fam == Family.BEACH) ? 3 : 1;
				for (int i = 0; i < tries; i++) {
					int x = minX + 1 + random.nextInt(14);
					int z = minZ + 1 + random.nextInt(14);
					int topY = bounded.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
					if (topY <= bounded.getMinY() + 2 || topY >= dome.cy() + dome.radius() - 3) {
						continue;
					}
					cursor.set(x, topY, z);
					if (!bounded.isInsideWritableInterior(cursor) || !bounded.getBlockState(cursor).isAir()
						|| !bounded.getFluidState(cursor).isEmpty()) {
						continue;
					}
					try {
						pebbleFeature.feature().value().place(bounded, generator, random, cursor.immutable());
					} catch (RuntimeException ignored) {
					}
				}
			}
		}
	}

	private static void collectStructureExclusionBoxes(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkPos centerChunk,
		final StructureManager structureManager
	) {
		if (!structureManager.shouldGenerateStructures()) {
			return;
		}
		Registry<Structure> structureRegistry = bounded.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int cx = centerChunk.x() + dx;
				int cz = centerChunk.z() + dz;
				for (StructureStart start : structureManager.startsForStructure(cx, cz, s -> true)) {
					if (!start.isValid()) {
						continue;
					}
					Holder<Structure> holder = structureRegistry.wrapAsHolder(start.getStructure());
					if (!holder.is(SpaceWorldgenContext.SPACE_DOME_ALLOWED_STRUCTURES)) {
						continue;
					}
					BoundingBox bb = start.getBoundingBox();
					bounded.addStructureExclusionBox(new BoundingBox(
						bb.minX() - 2, bb.minY() - 1, bb.minZ() - 2,
						bb.maxX() + 2, bb.maxY() + 2, bb.maxZ() + 2
					));
				}
			}
		}
	}

	private static void placeAllowedStructuresInDome(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkAccess chunk,
		final ChunkGenerator generator,
		final StructureManager structureManager,
		final DomeSpec dome,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		Registry<Structure> structureRegistry = bounded.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		ChunkPos chunkPos = chunk.getPos();
		SectionPos sectionPos = SectionPos.of(chunkPos, bounded.getMinSectionY());
		BoundingBox writableArea = new BoundingBox(
			chunkPos.getMinBlockX(), bounded.getMinY(), chunkPos.getMinBlockZ(),
			chunkPos.getMaxBlockX(), bounded.getMaxY(), chunkPos.getMaxBlockZ()
		);

		int idx = 0;
		for (StructureStart start : structureManager.startsForStructure(sectionPos.x(), sectionPos.z(), s -> true)) {
			if (!start.isValid()) {
				continue;
			}
			Holder<Structure> holder = structureRegistry.wrapAsHolder(start.getStructure());
			if (!holder.is(SpaceWorldgenContext.SPACE_DOME_ALLOWED_STRUCTURES)) {
				continue;
			}
			random.setFeatureSeed(decorationSeed, idx++, GenerationStep.Decoration.SURFACE_STRUCTURES.ordinal());
			try {
				start.placeInChunk(bounded, structureManager, generator, random, writableArea, chunkPos);
				// Build natural Beardifier-style terrain foundation under any overhanging base of the structure
				// so pillager outposts, huts, igloos, pyramids, camps, and dovecotes NEVER float in mid-air!
				buildStructureFoundationInChunk(bounded, dome, start.getBoundingBox(), chunkPos);
			} catch (RuntimeException ex) {
				IndustrialReNew.LOGGER.debug("Skipped structure placement in ir:space dome: {}", ex.getMessage());
			}
		}
	}

	/**
	 * Builds a natural terrain foundation & gentle sloped embankment beneath any overhanging blocks of a structure
	 * within the current chunk (Beardifier equivalent for ir:space biome spheres).
	 */
	public static void buildStructureFoundationInChunk(
		final WorldGenLevel level,
		final DomeSpec dome,
		final BoundingBox structureBox,
		final ChunkPos chunkPos
	) {
		int minX = Math.max(chunkPos.getMinBlockX(), structureBox.minX());
		int maxX = Math.min(chunkPos.getMaxBlockX(), structureBox.maxX());
		int minZ = Math.max(chunkPos.getMinBlockZ(), structureBox.minZ());
		int maxZ = Math.min(chunkPos.getMaxBlockZ(), structureBox.maxZ());
		if (minX > maxX || minZ > maxZ) {
			return;
		}

		SurfaceProfile prof = profileFor(dome.family());
		BlockState topMat = prof.top().defaultBlockState();
		BlockState fillerMat = prof.filler().defaultBlockState();
		BlockState baseMat = prof.base().defaultBlockState();
		int searchLowY = Math.max(level.getMinY() + 3, structureBox.minY());
		int searchHighY = Math.min(level.getMaxY() - 3, Math.min(structureBox.maxY(), structureBox.minY() + 6));
		int domeBottomY = Math.max(level.getMinY() + 2, dome.cy() - dome.radius() + 2);

		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				// Find the lowest solid base block belonging to the structure in this column
				int baseY = Integer.MIN_VALUE;
				for (int y = searchLowY; y <= searchHighY; y++) {
					BlockState st = level.getBlockState(cursor.set(x, y, z));
					if (isSolidFoundationSupport(st)) {
						baseY = y;
						break;
					}
				}
				if (baseY == Integer.MIN_VALUE) {
					continue;
				}
				// Check whether the block directly under baseY is empty/water/non-solid (i.e. overhanging!)
				BlockState directlyBelow = level.getBlockState(cursor.set(x, baseY - 1, z));
				if (isSolidFoundationSupport(directlyBelow)) {
					continue;
				}
				// Fill straight down until hitting existing solid terrain or the inner sphere floor
				int filled = 0;
				for (int y = baseY - 1; y >= domeBottomY && filled < 24; y--) {
					cursor.set(x, y, z);
					if (!insideInterior(dome, x, y, z, 1.45D)) {
						break;
					}
					BlockState cur = level.getBlockState(cursor);
					if (isSolidFoundationSupport(cur)) {
						break;
					}
					BlockState mat = filled < 3 ? fillerMat : baseMat;
					if (level.ensureCanWrite(cursor)) {
						level.setBlock(cursor, mat, 2);
					}
					filled++;
				}
				// Add a gentle 1-block tapered natural skirt around outer overhang edges so the hill looks organic
				if (filled >= 2) {
					int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
					for (int[] d : dirs) {
						int sx = x + d[0];
						int sz = z + d[1];
						if (sx >= structureBox.minX() && sx <= structureBox.maxX()
							&& sz >= structureBox.minZ() && sz <= structureBox.maxZ()) {
							continue;
						}
						int skirtTop = baseY - 2;
						for (int y = skirtTop; y >= domeBottomY && (skirtTop - y) < 16; y--) {
							cursor.set(sx, y, sz);
							if (!insideInterior(dome, sx, y, sz, 1.45D)) {
								break;
							}
							BlockState cur = level.getBlockState(cursor);
							if (isSolidFoundationSupport(cur)) {
								break;
							}
							BlockState skirtMat = (y == skirtTop) ? topMat : ((skirtTop - y) <= 3 ? fillerMat : baseMat);
							if (level.ensureCanWrite(cursor)) {
								level.setBlock(cursor, skirtMat, 2);
							}
						}
					}
				}
			}
		}
	}

	private static boolean isSolidFoundationSupport(final BlockState state) {
		return !state.isAir()
			&& !SpaceLightBlock.isSpaceLightState(state)
			&& !state.is(Blocks.GLASS)
			&& state.getFluidState().isEmpty()
			&& state.isSolidRender();
	}

	/**
	 * Ensures ocean spheres always display their own registered underwater vegetation (seagrass, kelp, coral reefs, sea pickles)
	 * even when Minecraft's 400-block Overworld noise_based_count happens to be negative at the sphere's world coordinates.
	 * Uses ONLY the ocean biome's own registered PlacedFeature -> Feature objects.
	 */
	private static void ensureOceanBiomeFeaturesInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final Set<Holder<Biome>> chunkBiomes,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		Registry<PlacedFeature> pfRegistry = bounded.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
		List<PlacedFeature> underwaterFeatures = new ArrayList<>();
		int vegStep = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();
		for (Holder<Biome> b : chunkBiomes) {
			List<HolderSet<PlacedFeature>> byStep = b.value().getGenerationSettings().features();
			if (vegStep >= byStep.size()) {
				continue;
			}
			for (Holder<PlacedFeature> pfHolder : byStep.get(vegStep)) {
				Identifier key = pfHolder.unwrapKey().map(k -> k.identifier())
					.orElseGet(() -> pfRegistry.getKey(pfHolder.value()));
				if (key == null) {
					continue;
				}
				String path = key.getPath();
				if (path.contains("seagrass") || path.contains("kelp") || path.contains("warm_ocean") || path.contains("coral") || path.contains("sea_pickle")) {
					underwaterFeatures.add(pfHolder.value());
				}
			}
		}
		if (underwaterFeatures.isEmpty()) {
			return;
		}

		// Collect valid submerged seabed anchors (pure water block directly above solid seafloor)
		List<BlockPos> shallowAnchors = new ArrayList<>();
		List<BlockPos> deepAnchors = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = minX; x <= maxX; x += 2) {
			for (int z = minZ; z <= maxZ; z += 2) {
				int floorY = bounded.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x, z);
				if (floorY <= bounded.getMinY() + 2 || floorY >= dome.waterLevel()) {
					continue;
				}
				cursor.set(x, floorY, z);
				if (!bounded.isInsideWritableInterior(cursor)) {
					continue;
				}
				if (bounded.getBlockState(cursor).is(Blocks.WATER)) {
					BlockPos anchor = cursor.immutable();
					shallowAnchors.add(anchor);
					if (floorY <= dome.waterLevel() - 2 && bounded.getBlockState(cursor.above()).is(Blocks.WATER)) {
						deepAnchors.add(anchor);
					}
				}
			}
		}
		if (shallowAnchors.isEmpty()) {
			return;
		}

		random.setFeatureSeed(decorationSeed, 773, vegStep);
		int attempts = Math.min(28, Math.max(shallowAnchors.size(), deepAnchors.size()));
		for (int i = 0; i < attempts; i++) {
			PlacedFeature pf = underwaterFeatures.get(random.nextInt(underwaterFeatures.size()));
			Identifier pfKey = pfRegistry.getKey(pf);
			boolean needsDepth = pfKey != null && (pfKey.getPath().contains("kelp") || pfKey.getPath().contains("warm_ocean") || pfKey.getPath().contains("coral"));
			List<BlockPos> pool = (needsDepth && !deepAnchors.isEmpty()) ? deepAnchors : shallowAnchors;
			BlockPos anchor = pool.get(random.nextInt(pool.size()));
			try {
				pf.feature().value().place(bounded, generator, random, anchor);
			} catch (RuntimeException ignored) {
			}
		}
	}

	private static boolean hasCarvedLushCaveUnderneath(
		final DomeBoundedWorldGenLevel bounded,
		final DomeSpec dome,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final @Nullable SpaceWorldgenContext ctx
	) {
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int botY = Math.max(bounded.getMinY() + 3, dome.cy() - dome.radius() + 3);
		for (int x = minX + 2; x <= maxX; x += 4) {
			for (int z = minZ + 2; z <= maxZ; z += 4) {
				int surfY = estimateTerrainSurfaceY(dome, ctx, x, z);
				int topCaveY = surfY - 8;
				for (int y = botY; y <= topCaveY; y += 3) {
					cursor.set(x, y, z);
					if (!bounded.isInsideWritableInterior(cursor)) {
						continue;
					}
					if (bounded.getBlockState(cursor).isAir() && bounded.getBiome(cursor).is(Biomes.LUSH_CAVES)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private static void ensureBasaltDeltasFeaturesInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final Registry<PlacedFeature> pfRegistry,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		PlacedFeature largeCols = pfRegistry.getValue(Identifier.withDefaultNamespace("large_basalt_columns"));
		PlacedFeature smallCols = pfRegistry.getValue(Identifier.withDefaultNamespace("small_basalt_columns"));
		PlacedFeature delta = pfRegistry.getValue(Identifier.withDefaultNamespace("delta"));
		if (largeCols == null && smallCols == null && delta == null) {
			return;
		}
		List<BlockPos> surfaceAnchors = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = minX + 1; x <= maxX - 1; x += 3) {
			for (int z = minZ + 1; z <= maxZ - 1; z += 3) {
				int topY = bounded.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
				if (topY <= bounded.getMinY() + 3 || topY >= dome.cy() + dome.radius() - 6) {
					continue;
				}
				cursor.set(x, topY, z);
				if (!bounded.isInsideWritableInterior(cursor)) {
					continue;
				}
				BlockState below = bounded.getBlockState(cursor.below());
				if (below.is(Blocks.BASALT) || below.is(Blocks.BLACKSTONE) || below.is(Blocks.POLISHED_BASALT) || below.is(Blocks.MAGMA_BLOCK)) {
					surfaceAnchors.add(cursor.immutable());
				}
			}
		}
		if (surfaceAnchors.isEmpty()) {
			return;
		}
		random.setFeatureSeed(decorationSeed, 841, GenerationStep.Decoration.SURFACE_STRUCTURES.ordinal());
		if (delta != null) {
			int deltaTries = Math.min(6, surfaceAnchors.size());
			for (int i = 0; i < deltaTries; i++) {
				BlockPos anchor = surfaceAnchors.get(random.nextInt(surfaceAnchors.size()));
				try {
					delta.feature().value().place(bounded, generator, random, anchor);
				} catch (RuntimeException ignored) {
				}
			}
		}
		if (largeCols != null) {
			int largeTries = Math.min(3, surfaceAnchors.size());
			for (int i = 0; i < largeTries; i++) {
				BlockPos anchor = surfaceAnchors.get(random.nextInt(surfaceAnchors.size()));
				try {
					largeCols.feature().value().place(bounded, generator, random, anchor);
				} catch (RuntimeException ignored) {
				}
			}
		}
		if (smallCols != null) {
			int smallTries = Math.min(5, surfaceAnchors.size());
			for (int i = 0; i < smallTries; i++) {
				BlockPos anchor = surfaceAnchors.get(random.nextInt(surfaceAnchors.size()));
				try {
					smallCols.feature().value().place(bounded, generator, random, anchor);
				} catch (RuntimeException ignored) {
				}
			}
		}
	}

	private static void ensureMushroomFeaturesInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final Registry<PlacedFeature> pfRegistry,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		PlacedFeature hugeRed = pfRegistry.getValue(Identifier.withDefaultNamespace("huge_red_mushroom"));
		PlacedFeature hugeBrown = pfRegistry.getValue(Identifier.withDefaultNamespace("huge_brown_mushroom"));
		List<BlockPos> myceliumSpots = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = minX + 1; x <= maxX - 1; x += 2) {
			for (int z = minZ + 1; z <= maxZ - 1; z += 2) {
				int topY = bounded.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				if (topY <= bounded.getMinY() + 2 || topY >= dome.cy() + dome.radius() - 4) {
					continue;
				}
				cursor.set(x, topY, z);
				if (!bounded.isInsideWritableInterior(cursor)) {
					continue;
				}
				if (bounded.getBlockState(cursor).isAir() && bounded.getBlockState(cursor.below()).is(Blocks.MYCELIUM)) {
					myceliumSpots.add(cursor.immutable());
				}
			}
		}
		if (myceliumSpots.isEmpty()) {
			return;
		}
		random.setFeatureSeed(decorationSeed, 653, GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());

		// Slightly more small 1-block red & brown mushrooms scattered naturally on mycelium
		int smallCount = Math.min(10, myceliumSpots.size());
		for (int i = 0; i < smallCount; i++) {
			BlockPos spot = myceliumSpots.get(random.nextInt(myceliumSpots.size()));
			if (bounded.getBlockState(spot).isAir() && bounded.getBlockState(spot.below()).is(Blocks.MYCELIUM)) {
				BlockState mush = (random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState();
				bounded.setBlock(spot, mush, 2);
			}
		}

		// Extra large structural giant mushrooms (with full dome canopy clearance so they NEVER clip glass!)
		if (hugeRed != null || hugeBrown != null) {
			int giantTries = dome.showcase() ? 3 : 2;
			bounded.setTreePlacementProfile(true, Identifier.withDefaultNamespace("huge_red_mushroom"));
			try {
				for (int i = 0; i < giantTries; i++) {
					BlockPos spot = myceliumSpots.get(random.nextInt(myceliumSpots.size()));
					int safeY = bounded.getHeight(Heightmap.Types.OCEAN_FLOOR, spot.getX(), spot.getZ());
					if (safeY <= bounded.getMinY() + 2) {
						continue;
					}
					PlacedFeature pf = (random.nextBoolean() && hugeRed != null) ? hugeRed
						: (hugeBrown != null ? hugeBrown : hugeRed);
					if (pf != null) {
						try {
							pf.feature().value().place(bounded, generator, random, new BlockPos(spot.getX(), safeY, spot.getZ()));
						} catch (RuntimeException ignored) {
						}
					}
				}
			} finally {
				bounded.setTreePlacementProfile(false, null);
			}
		}
	}

	private static void ensureSulfurFeaturesInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final Registry<PlacedFeature> pfRegistry,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		PlacedFeature spikeCluster = pfRegistry.getValue(Identifier.withDefaultNamespace("sulfur_spike_cluster"));
		PlacedFeature spike = pfRegistry.getValue(Identifier.withDefaultNamespace("sulfur_spike"));
		List<BlockPos> anchors = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int y0 = Math.max(bounded.getMinY() + 3, dome.cy() - dome.radius() + 3);
		int y1 = Math.min(bounded.getMaxY() - 3, dome.cy() + dome.radius() - 3);
		for (int x = minX + 1; x <= maxX - 1; x += 2) {
			for (int z = minZ + 1; z <= maxZ - 1; z += 2) {
				for (int y = y0; y <= y1; y += 2) {
					cursor.set(x, y, z);
					if (!bounded.isInsideWritableInterior(cursor)) {
						continue;
					}
					if (!bounded.getBlockState(cursor).isAir()) {
						continue;
					}
					BlockState below = bounded.getBlockState(cursor.below());
					if (below.is(Blocks.SULFUR) || below.is(Blocks.CINNABAR) || below.is(Blocks.TUFF)) {
						anchors.add(cursor.immutable());
					}
				}
			}
		}
		if (anchors.isEmpty()) {
			return;
		}
		random.setFeatureSeed(decorationSeed, 677, GenerationStep.Decoration.UNDERGROUND_DECORATION.ordinal());
		int tries = Math.min(10, anchors.size());
		for (int i = 0; i < tries; i++) {
			BlockPos spot = anchors.get(random.nextInt(anchors.size()));
			PlacedFeature pf = (i % 3 == 0 && spikeCluster != null) ? spikeCluster : spike;
			if (pf != null) {
				try {
					pf.feature().value().place(bounded, generator, random, spot);
				} catch (RuntimeException ignored) {
				}
			}
		}
	}

	private static void ensureEndChorusInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final Registry<PlacedFeature> pfRegistry,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		PlacedFeature chorus = pfRegistry.getValue(Identifier.withDefaultNamespace("chorus_plant"));
		if (chorus == null) {
			return;
		}
		List<BlockPos> anchors = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = minX + 1; x <= maxX - 1; x += 2) {
			for (int z = minZ + 1; z <= maxZ - 1; z += 2) {
				int topY = bounded.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
				if (topY <= bounded.getMinY() + 3 || topY >= dome.cy() + dome.radius() - 6) {
					continue;
				}
				cursor.set(x, topY, z);
				if (!bounded.isInsideWritableInterior(cursor)) {
					continue;
				}
				if (bounded.getBlockState(cursor).isAir() && bounded.getBlockState(cursor.below()).is(Blocks.END_STONE)) {
					anchors.add(cursor.immutable());
				}
			}
		}
		if (anchors.isEmpty()) {
			return;
		}
		random.setFeatureSeed(decorationSeed, 613, GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
		String path = dome.biomeId().getPath();
		int target = (path.contains("highlands") || path.contains("midlands")) ? 5 : 3;
		int attempts = Math.min(target, anchors.size());
		for (int i = 0; i < attempts; i++) {
			BlockPos anchor = anchors.get(random.nextInt(anchors.size()));
			try {
				chorus.feature().value().place(bounded, generator, random, anchor);
			} catch (RuntimeException ignored) {
			}
		}
	}

	private static void ensureCreakingHeartsInPaleGardenChunk(
		final DomeBoundedWorldGenLevel bounded,
		final DomeSpec dome,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final WorldgenRandom random
	) {
		int y0 = Math.max(bounded.getMinY() + 3, dome.cy() - dome.radius() + 3);
		int y1 = Math.min(bounded.getMaxY() - 4, dome.cy() + dome.radius() - 3);
		List<BlockPos> trunkCandidates = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		boolean alreadyHasHeart = false;

		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				for (int y = y0; y <= y1; y++) {
					cursor.set(x, y, z);
					if (!bounded.isInsideWritableInterior(cursor)) {
						continue;
					}
					BlockState st = bounded.getBlockState(cursor);
					if (st.is(Blocks.CREAKING_HEART)) {
						alreadyHasHeart = true;
						if (st.getValue(CreakingHeartBlock.STATE) != CreakingHeartState.AWAKE) {
							bounded.setBlock(cursor, st.setValue(CreakingHeartBlock.STATE, CreakingHeartState.AWAKE), 2);
						}
					} else if (st.is(Blocks.PALE_OAK_LOG)
						&& bounded.getBlockState(cursor.above()).is(Blocks.PALE_OAK_LOG)
						&& bounded.getBlockState(cursor.below()).is(Blocks.PALE_OAK_LOG)) {
						trunkCandidates.add(cursor.immutable());
					}
				}
			}
		}

		if (alreadyHasHeart || trunkCandidates.isEmpty()) {
			return;
		}
		// Embed a natural AWAKE Creaking Heart inside a Pale Oak trunk (always in center chunk, ~65% in surrounding chunks)
		boolean isCenterChunk = (dome.cx() >> 4) == (minX >> 4) && (dome.cz() >> 4) == (minZ >> 4);
		if (!isCenterChunk && random.nextFloat() > 0.65F) {
			return;
		}
		BlockPos chosen = trunkCandidates.get(random.nextInt(trunkCandidates.size()));
		BlockState heartState = Blocks.CREAKING_HEART.defaultBlockState()
			.setValue(CreakingHeartBlock.AXIS, Direction.Axis.Y)
			.setValue(CreakingHeartBlock.NATURAL, true)
			.setValue(CreakingHeartBlock.STATE, CreakingHeartState.AWAKE);
		bounded.setBlock(chosen, heartState, 2);
	}

	private static final Identifier[] GIANT_NETHER_FOSSILS = {
		Identifier.withDefaultNamespace("nether_fossils/fossil_1"),
		Identifier.withDefaultNamespace("nether_fossils/fossil_6"),
		Identifier.withDefaultNamespace("nether_fossils/fossil_7"),
		Identifier.withDefaultNamespace("nether_fossils/fossil_9"),
		Identifier.withDefaultNamespace("nether_fossils/fossil_11"),
		Identifier.withDefaultNamespace("nether_fossils/fossil_13"),
		Identifier.withDefaultNamespace("nether_fossils/fossil_14")
	};

	/**
	 * Places 2-3 authentic vanilla giant Nether bone fossil templates (NetherFossilPieces) inside Soul Sand Valley
	 * spheres when the sphere center chunk is decorated and no fossil structure already placed bone blocks there.
	 */
	private static void ensureSoulValleyFossilsInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkAccess chunk,
		final ChunkGenerator generator,
		final StructureManager structureManager,
		final DomeSpec dome,
		final @Nullable SpaceWorldgenContext ctx,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		ChunkPos chunkPos = chunk.getPos();
		if ((dome.cx() >> 4) != chunkPos.x() || (dome.cz() >> 4) != chunkPos.z()) {
			return;
		}
		var server = bounded.getServer();
		if (server == null) {
			return;
		}
		// Check if StructureStart placement already placed substantial bone blocks near the center of this sphere
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int checkR = Math.min(14, dome.radius() - 3);
		int existingBones = 0;
		for (int dx = -checkR; dx <= checkR && existingBones < 12; dx += 2) {
			for (int dz = -checkR; dz <= checkR && existingBones < 12; dz += 2) {
				int surfY = estimateTerrainSurfaceY(dome, ctx, dome.cx() + dx, dome.cz() + dz);
				for (int dy = 0; dy <= 10 && existingBones < 12; dy += 2) {
					cursor.set(dome.cx() + dx, surfY + dy, dome.cz() + dz);
					if (bounded.getBlockState(cursor).is(Blocks.BONE_BLOCK)) {
						existingBones++;
					}
				}
			}
		}
		if (existingBones >= 12) {
			return;
		}

		var templateManager = server.getStructureTemplateManager();
		int minWritableX = (chunkPos.x() - 1) << 4;
		int maxWritableX = ((chunkPos.x() + 1) << 4) + 15;
		int minWritableZ = (chunkPos.z() - 1) << 4;
		int maxWritableZ = ((chunkPos.z() + 1) << 4) + 15;
		int fossilCount = dome.showcase() ? 3 : 2;
		int[][] offsets = dome.showcase()
			? new int[][]{{0, 0}, {-9, -7}, {7, 6}}
			: new int[][]{{0, 0}, {-6, 5}};

		bounded.setStructureMode(true);
		try {
			random.setFeatureSeed(decorationSeed, 521, GenerationStep.Decoration.UNDERGROUND_DECORATION.ordinal());
			for (int i = 0; i < fossilCount; i++) {
				int targetX = Mth.clamp(dome.cx() + offsets[i][0], minWritableX + 7, maxWritableX - 7);
				int targetZ = Mth.clamp(dome.cz() + offsets[i][1], minWritableZ + 7, maxWritableZ - 7);
				int surfY = estimateTerrainSurfaceY(dome, ctx, targetX, targetZ);
				Rotation rot = Rotation.getRandom(random);
				Identifier templateId = GIANT_NETHER_FOSSILS[random.nextInt(GIANT_NETHER_FOSSILS.length)];
				var templateOpt = templateManager.get(templateId);
				if (templateOpt.isEmpty()) {
					continue;
				}
				var template = templateOpt.get();
				// Center the rotated template cleanly around (targetX, surfY, targetZ) so it never clips outside the 3x3 chunk region!
				BlockPos approxOrigin = new BlockPos(targetX, Math.max(bounded.getMinY() + 3, surfY - 1), targetZ);
				var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
					.setRotation(rot)
					.setMirror(net.minecraft.world.level.block.Mirror.NONE);
				BoundingBox rawBox = template.getBoundingBox(settings, approxOrigin);
				int shiftX = targetX - (rawBox.minX() + rawBox.maxX()) / 2;
				int shiftZ = targetZ - (rawBox.minZ() + rawBox.maxZ()) / 2;
				BlockPos anchor = new BlockPos(
					Mth.clamp(approxOrigin.getX() + shiftX, minWritableX + 2, maxWritableX - 2),
					approxOrigin.getY(),
					Mth.clamp(approxOrigin.getZ() + shiftZ, minWritableZ + 2, maxWritableZ - 2)
				);
				if (!bounded.isInsideWritableInterior(anchor)) {
					continue;
				}
				BoundingBox regionBox = new BoundingBox(
					minWritableX, bounded.getMinY() + 2, minWritableZ,
					maxWritableX, bounded.getMaxY() - 2, maxWritableZ
				);
				NetherFossilPieces.NetherFossilPiece piece = new NetherFossilPieces.NetherFossilPiece(
					templateManager, templateId, anchor, rot
				);
				piece.postProcess(bounded, structureManager, generator, random, regionBox, chunkPos, anchor);
			}
		} catch (RuntimeException ex) {
			IndustrialReNew.LOGGER.warn("Skipped Soul Sand Valley fossil fallback: {}", ex.getMessage());
		} finally {
			bounded.setStructureMode(false);
		}
	}

	private static void placeCaveBiomeFeaturesInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final Set<Holder<Biome>> chunkBiomes,
		final Registry<PlacedFeature> pfRegistry,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final WorldgenRandom random,
		final long decorationSeed
	) {
		List<PlacedFeature> cavePlaced = new ArrayList<>();
		int[] caveSteps = {
			GenerationStep.Decoration.UNDERGROUND_DECORATION.ordinal(),
			GenerationStep.Decoration.VEGETAL_DECORATION.ordinal()
		};
		for (Holder<Biome> b : chunkBiomes) {
			boolean isCave = b.is(SpaceWorldgenContext.SPACE_CAVE_BIOMES)
				|| b.unwrapKey().map(k -> isCaveBiome(k.identifier())).orElse(false);
			if (!isCave) {
				continue;
			}
			List<HolderSet<PlacedFeature>> byStep = b.value().getGenerationSettings().features();
			for (int stepIdx : caveSteps) {
				if (stepIdx < byStep.size()) {
					for (Holder<PlacedFeature> pf : byStep.get(stepIdx)) {
						Identifier key = pf.unwrapKey().map(k -> k.identifier())
							.orElseGet(() -> pfRegistry.getKey(pf.value()));
						// Never spam surface rooted_azalea_tree from the underground cave anchor decorator!
						if (key != null && key.getPath().contains("azalea_tree")) {
							continue;
						}
						cavePlaced.add(pf.value());
					}
				}
			}
		}
		if (cavePlaced.isEmpty()) {
			return;
		}

		// Collect valid air-adjacent floor & ceiling anchors inside carved cave chambers of this chunk
		List<BlockPos> anchors = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int y0 = Math.max(bounded.getMinY() + 3, dome.cy() - dome.radius() + 3);
		int y1 = Math.min(bounded.getMaxY() - 3, dome.cy() + dome.radius() - 3);
		for (int x = minX; x <= maxX; x += 2) {
			for (int z = minZ; z <= maxZ; z += 2) {
				for (int y = y0; y <= y1; y += 2) {
					cursor.set(x, y, z);
					if (!bounded.isInsideWritableInterior(cursor)) {
						continue;
					}
					if (!bounded.getBlockState(cursor).isAir()) {
						continue;
					}
					BlockState below = bounded.getBlockState(cursor.below());
					BlockState above = bounded.getBlockState(cursor.above());
					if ((!below.isAir() && !below.is(Blocks.GLASS) && below.getFluidState().isEmpty())
						|| (!above.isAir() && !above.is(Blocks.GLASS) && above.getFluidState().isEmpty())) {
						anchors.add(cursor.immutable());
					}
				}
			}
		}
		if (anchors.isEmpty()) {
			return;
		}

		random.setFeatureSeed(decorationSeed, 991, GenerationStep.Decoration.UNDERGROUND_DECORATION.ordinal());
		int maxAttempts = Math.min(18, anchors.size());
		for (int i = 0; i < maxAttempts; i++) {
			BlockPos anchor = anchors.get(random.nextInt(anchors.size()));
			PlacedFeature pf = cavePlaced.get(random.nextInt(cavePlaced.size()));
			try {
				pf.feature().value().place(bounded, generator, random, anchor);
			} catch (RuntimeException ignored) {
			}
		}
	}

	private static void sealGlassShellForChunk(
		final WorldGenLevel level,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final DomeSpec dome,
		final BlockPos.MutableBlockPos cursor
	) {
		int r = dome.radius();
		int cx = dome.cx();
		int cy = dome.cy();
		int cz = dome.cz();
		double rSq = (double) r * r;
		double innerRSq = (r - 1.05D) * (r - 1.05D);

		int x0 = Math.max(minX, cx - r);
		int x1 = Math.min(maxX, cx + r);
		int z0 = Math.max(minZ, cz - r);
		int z1 = Math.min(maxZ, cz + r);
		int y0 = Math.max(level.getMinY() + 2, cy - r);
		int y1 = Math.min(level.getMaxY() - 2, cy + r);

		BlockState glass = Blocks.GLASS.defaultBlockState();
		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				int hSq = dx * dx + dz * dz;
				if (hSq > rSq) {
					continue;
				}
				for (int y = y0; y <= y1; y++) {
					int dy = y - cy;
					double dSq = hSq + (double) dy * dy;
					if (dSq > rSq || dSq <= innerRSq) {
						continue;
					}
					if (Math.abs(x) <= 5 && Math.abs(z) <= 5 && y >= SpaceDimensions.SPAWN_Y - 2 && y <= SpaceDimensions.SPAWN_Y + 6) {
						continue;
					}
					cursor.set(x, y, z);
					if (level.ensureCanWrite(cursor) && !level.getBlockState(cursor).is(Blocks.GLASS)) {
						level.setBlock(cursor, glass, 2);
					}
				}
			}
		}
	}

	/**
	 * Populates initial dome wildlife evenly across all biomes strictly following standard Minecraft mob spawn rules:
	 * - Target count is balanced consistently by sphere size (4..6 standard, 7..10 showcase) and respects existing mobs.
	 * - Reads ONLY the actual biome's registered MobSpawnSettings at each spawn position (including multi-noise ocean & cave sub-biomes).
	 * - Enforces SpawnPlacements.isSpawnPositionOk + SpawnPlacements.checkSpawnRules (biome tags, ground tags, water/air, height, light).
	 * - Monsters ONLY spawn where block light <= monsterSpawnBlockLightLimit (dark caves / dark underground), never on lit surfaces or bright oceans.
	 */
	public static int populateDomeMobs(final ServerLevel level, final DomeSpec dome) {
		RandomSource random = level.getRandom();
		int r = dome.radius();
		net.minecraft.world.phys.AABB domeBox = new net.minecraft.world.phys.AABB(
			dome.cx() - r, dome.cy() - r, dome.cz() - r,
			dome.cx() + r, dome.cy() + r, dome.cz() + r
		);
		int existingMobs = level.getEntitiesOfClass(Mob.class, domeBox, Mob::isAlive).size();
		int targetTotal = dome.showcase()
			? (11 + random.nextInt(5)) // 11..15 balanced mobs for grand showcase spheres (+~45% spawn rate)
			: (6 + random.nextInt(4));  // 6..9 balanced mobs for standard spheres (+~45% spawn rate)
		int desired = Math.max(0, targetTotal - existingMobs);

		int spawned = 0;
		// Populate structure-native inhabitants (Pillager Outpost -> Pillagers, Swamp Hut -> Witch & Cat!)
		spawned += populateStructureMobs(level, dome, domeBox);
		// Pale Garden spheres: awaken natural Creaking Hearts and spawn linked Creakings!
		if (dome.family() == Family.PALE_GARDEN) {
			spawned += populatePaleGardenCreakings(level, dome, domeBox);
		}
		// All Swamp & Mangrove Swamp spheres: guarantee Slimes spawn even under bright level 15 light & new moon!
		if (dome.family() == Family.SWAMP || dome.family() == Family.MANGROVE || isSwampBiome(dome.biomeId())) {
			spawned += populateSwampSlimes(level, dome, domeBox);
		}
		// Sulfur Caves & rare surface Sulfur Lakes: guarantee Sulfur Cubes!
		if (isSulfurFamily(dome.family()) || isSulfurBiome(dome.biomeId())) {
			spawned += populateSulfurCubes(level, dome, domeBox);
		}
		if (desired == 0) {
			return spawned;
		}
		int maxTries = desired * 36;
		int span = Math.max(4, r - 4);
		int monsterLightLimit = level.dimensionType().monsterSpawnBlockLightLimit();
		boolean netherOrEnd = isNetherOrEndFamily(dome.family());

		for (int attempt = 0; attempt < maxTries && spawned < desired; attempt++) {
			int x = dome.cx() + random.nextInt(span * 2 + 1) - span;
			int z = dome.cz() + random.nextInt(span * 2 + 1) - span;
			var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
			if (chunk == null) {
				continue;
			}

			int topY = Math.min(level.getMaxY() - 3, dome.cy() + r - 3);
			int botY = Math.max(level.getMinY() + 3, dome.cy() - r + 3);
			int y = findCandidateSpawnY(level, dome, x, z, botY, topY, random);
			if (y == Integer.MIN_VALUE) {
				continue;
			}

			BlockPos pos = new BlockPos(x, y, z);
			if (!insideInterior(dome, x, y, z, 2.5D)) {
				continue;
			}

			Holder<Biome> actualBiome = level.getBiome(pos);
			if (actualBiome.unwrapKey().map(k -> k.equals(SpaceDimensions.SPACE_BIOME)).orElse(true)) {
				continue;
			}

			boolean inWater = level.getFluidState(pos).is(FluidTags.WATER);
			int blockLight = level.getBrightness(LightLayer.BLOCK, pos);

			MobCategory[] categories;
			if (inWater) {
				categories = new MobCategory[]{
					MobCategory.WATER_AMBIENT,
					MobCategory.WATER_CREATURE,
					MobCategory.AXOLOTLS,
					MobCategory.UNDERGROUND_WATER_CREATURE
				};
			} else if (netherOrEnd) {
				categories = new MobCategory[]{
					MobCategory.CREATURE,
					MobCategory.MONSTER
				};
			} else if (blockLight <= monsterLightLimit && (isCaveFamily(dome.family()) || isCaveBiome(dome.biomeId()) || !level.canSeeSky(pos))) {
				categories = new MobCategory[]{
					MobCategory.MONSTER,
					MobCategory.AMBIENT
				};
			} else {
				categories = new MobCategory[]{
					MobCategory.CREATURE,
					MobCategory.AMBIENT,
					MobCategory.MONSTER
				};
			}

			EntityType<?> chosen = pickWeightedMob(actualBiome, categories, random);
			if (chosen == null) {
				continue;
			}
			// Hard guard: Sulfur Cubes may NEVER spawn outside Sulfur Caves / Sulfur Lakes biomes!
			if (chosen == EntityTypes.SULFUR_CUBE && !isSulfurFamily(dome.family()) && !isSulfurBiome(dome.biomeId())) {
				continue;
			}

			// Enforce authentic Minecraft spawn placement & spawn rules (height, light, biome tags, block tags!)
			boolean isNetherMobInNetherDome = netherOrEnd && chosen.getCategory() == MobCategory.MONSTER;
			boolean isSwampSlime = chosen == EntityTypes.SLIME && (dome.family() == Family.SWAMP || dome.family() == Family.MANGROVE || isSwampBiome(dome.biomeId()));
			boolean isSulfurCubeHere = chosen == EntityTypes.SULFUR_CUBE && (isSulfurFamily(dome.family()) || isSulfurBiome(dome.biomeId()));
			boolean isOceanWaterMobHere = inWater && isOceanFamily(dome.family())
				&& (chosen.getCategory() == MobCategory.WATER_AMBIENT || chosen.getCategory() == MobCategory.WATER_CREATURE);
			EntitySpawnReason reason = (chosen.getCategory() == MobCategory.MONSTER && !isNetherMobInNetherDome && !isSwampSlime && !isSulfurCubeHere)
				? EntitySpawnReason.NATURAL
				: EntitySpawnReason.CHUNK_GENERATION;
			if (!SpawnPlacements.isSpawnPositionOk(chosen, level, pos)) {
				continue;
			}
			// Ocean spheres filled to 55%..100% can have waterLevel > global SEA_LEVEL (63); validate against the
			// dome's own water column so fish/squid/dolphins spawn authentically in every ocean sphere!
			if (isOceanWaterMobHere) {
				if (pos.getY() >= dome.waterLevel() || !level.getFluidState(pos.above()).is(FluidTags.WATER)) {
					continue;
				}
			} else if (!isSwampSlime && !isSulfurCubeHere && !SpawnPlacements.checkSpawnRules(chosen, level, reason, pos, random)) {
				continue;
			}
			if (chosen.getCategory() == MobCategory.MONSTER && !isNetherMobInNetherDome && !isSwampSlime && !isSulfurCubeHere && blockLight > monsterLightLimit) {
				continue;
			}

			if (instantiateMob(level, chosen, pos)) {
				spawned++;
			}
		}
		return spawned;
	}

	private static int findCandidateSpawnY(
		final ServerLevel level,
		final DomeSpec dome,
		final int x,
		final int z,
		final int botY,
		final int topY,
		final RandomSource random
	) {
		List<Integer> candidates = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		boolean nether = isNetherFamily(dome.family());
		for (int y = botY; y <= topY; y++) {
			if (!insideInterior(dome, x, y, z, 2.5D)) {
				continue;
			}
			cursor.set(x, y, z);
			BlockState st = level.getBlockState(cursor);
			if (st.getFluidState().is(FluidTags.WATER)) {
				if (y <= dome.waterLevel() && y >= dome.waterLevel() - 16) {
					candidates.add(y);
				}
				continue;
			}
			if (nether && st.getFluidState().is(FluidTags.LAVA) && isAirOrSpaceLight(level.getBlockState(cursor.above()))) {
				candidates.add(y);
				continue;
			}
			if (isAirOrSpaceLight(st) && isAirOrSpaceLight(level.getBlockState(cursor.above()))) {
				BlockState below = level.getBlockState(cursor.below());
				if (!below.isAir()
					&& !SpaceLightBlock.isSpaceLightState(below)
					&& !below.is(Blocks.GLASS)
					&& below.getFluidState().isEmpty()
					&& !below.getCollisionShape(level, cursor.below()).isEmpty()) {
					candidates.add(y);
				}
			}
		}
		if (candidates.isEmpty()) {
			return Integer.MIN_VALUE;
		}
		return candidates.get(random.nextInt(candidates.size()));
	}

	private static @Nullable EntityType<?> pickWeightedMob(
		final Holder<Biome> biome,
		final MobCategory[] categories,
		final RandomSource random
	) {
		List<Weighted<MobSpawnSettings.SpawnerData>> combined = new ArrayList<>();
		for (MobCategory cat : categories) {
			WeightedList<MobSpawnSettings.SpawnerData> list = getNaturalSpawns(biome, cat);
			if (!list.isEmpty()) {
				combined.addAll(list.unwrap());
			}
		}
		if (combined.isEmpty()) {
			return null;
		}
		int totalWeight = 0;
		for (Weighted<MobSpawnSettings.SpawnerData> w : combined) {
			totalWeight += Math.max(1, w.weight());
		}
		int roll = random.nextInt(totalWeight);
		for (Weighted<MobSpawnSettings.SpawnerData> w : combined) {
			roll -= Math.max(1, w.weight());
			if (roll < 0) {
				return w.value().type();
			}
		}
		return combined.get(0).value().type();
	}

	private static boolean isAirOrSpaceLight(final BlockState state) {
		return state.isAir() || SpaceLightBlock.isSpaceLightState(state);
	}

	private static boolean instantiateMob(final ServerLevel level, final EntityType<?> type, final BlockPos pos) {
		var entity = type.create(level, EntitySpawnReason.CHUNK_GENERATION);
		if (!(entity instanceof Mob mob)) {
			if (entity != null) {
				entity.discard();
			}
			return false;
		}
		mob.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
		mob.setYRot(level.getRandom().nextFloat() * 360.0F);
		if (!mob.checkSpawnObstruction(level)) {
			mob.discard();
			return false;
		}
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.CHUNK_GENERATION, null);
		if (!(mob instanceof AbstractFish) && !(mob instanceof WaterAnimal) && type.getCategory() != MobCategory.MONSTER) {
			mob.setPersistenceRequired();
		}
		return level.addFreshEntity(mob);
	}

	/**
	 * Populates native occupants inside generated structures within a sphere:
	 * - minecraft:pillager_outpost -> 2..4 armed Pillagers (with crossbows, persistent)
	 * - minecraft:swamp_hut -> 1 Witch + 1 Cat (persistent)
	 */
	public static int populateStructureMobs(
		final ServerLevel level,
		final DomeSpec dome,
		final net.minecraft.world.phys.AABB domeBox
	) {
		StructureManager sm = level.structureManager();
		if (!sm.shouldGenerateStructures()) {
			return 0;
		}
		Registry<Structure> structureRegistry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		int minCX = (dome.cx() - dome.radius()) >> 4;
		int maxCX = (dome.cx() + dome.radius()) >> 4;
		int minCZ = (dome.cz() - dome.radius()) >> 4;
		int maxCZ = (dome.cz() + dome.radius()) >> 4;
		int spawned = 0;
		Set<Long> visitedStarts = new LinkedHashSet<>();

		for (int cx = minCX; cx <= maxCX; cx++) {
			for (int cz = minCZ; cz <= maxCZ; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					continue;
				}
				for (StructureStart start : sm.startsForStructure(cx, cz, s -> true)) {
					if (!start.isValid()) {
						continue;
					}
					long startKey = (((long) start.getChunkPos().x()) << 32) ^ (start.getChunkPos().z() & 0xFFFFFFFFL);
					if (!visitedStarts.add(startKey)) {
						continue;
					}
					Identifier structId = structureRegistry.getKey(start.getStructure());
					if (structId == null) {
						continue;
					}
					String path = structId.getPath();
					BoundingBox bb = start.getBoundingBox();
					if (path.equals("pillager_outpost")) {
						int existing = level.getEntitiesOfClass(
							net.minecraft.world.entity.monster.illager.Pillager.class,
							domeBox,
							net.minecraft.world.entity.monster.illager.Pillager::isAlive
						).size();
						int target = 3 + level.getRandom().nextInt(2); // 3..4 Pillagers
						int needed = Math.max(0, target - existing);
						for (int i = 0; i < needed; i++) {
							if (trySpawnPersistentNearBox(level, dome, bb, 5, EntityTypes.PILLAGER, false)) {
								spawned++;
							}
						}
					} else if (path.equals("swamp_hut")) {
						int existingWitches = level.getEntitiesOfClass(
							net.minecraft.world.entity.monster.Witch.class,
							domeBox,
							net.minecraft.world.entity.monster.Witch::isAlive
						).size();
						if (existingWitches == 0 && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
							// Locate the exact spruce-planks interior room first so the Witch spawns INSIDE the hut (not under stilts!)
							BlockPos hutFloor = findSwampHutInteriorFloor(level, dome, bb);
							if ((hutFloor != null && instantiatePersistentMob(level, EntityTypes.WITCH, hutFloor))
								|| trySpawnPersistentNearBox(level, dome, bb, 0, EntityTypes.WITCH, true)
								|| trySpawnPersistentNearBox(level, dome, bb, 4, EntityTypes.WITCH, true)) {
								spawned++;
							}
						}
						int existingCats = level.getEntitiesOfClass(
							net.minecraft.world.entity.animal.feline.Cat.class,
							domeBox,
							net.minecraft.world.entity.animal.feline.Cat::isAlive
						).size();
						if (existingCats == 0) {
							BlockPos hutFloor = findSwampHutInteriorFloor(level, dome, bb);
							if ((hutFloor != null && instantiatePersistentMob(level, EntityTypes.CAT, hutFloor))
								|| trySpawnPersistentNearBox(level, dome, bb, 2, EntityTypes.CAT, false)) {
								spawned++;
							}
						}
					}
				}
			}
		}
		return spawned;
	}

	/**
	 * Finds an unobstructed interior standing position strictly ON TOP of a Swamp Hut's spruce-planks floor,
	 * avoiding the cauldron, crafting table, stilts, and swamp water underneath.
	 */
	public static @Nullable BlockPos findSwampHutInteriorFloor(
		final ServerLevel level,
		final DomeSpec dome,
		final BoundingBox bb
	) {
		List<BlockPos> spots = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int yMax = Math.min(level.getMaxY() - 3, bb.maxY() - 1);
		int yMin = Math.max(level.getMinY() + 3, bb.minY() + 1);
		for (int y = yMax; y >= yMin; y--) {
			for (int x = bb.minX() + 1; x <= bb.maxX() - 1; x++) {
				for (int z = bb.minZ() + 1; z <= bb.maxZ() - 1; z++) {
					if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
						continue;
					}
					if (!insideInterior(dome, x, y, z, 1.5D)) {
						continue;
					}
					cursor.set(x, y, z);
					BlockState below = level.getBlockState(cursor.below());
					if (!below.is(Blocks.SPRUCE_PLANKS)) {
						continue;
					}
					BlockState cur = level.getBlockState(cursor);
					BlockState above = level.getBlockState(cursor.above());
					if (!isAirOrSpaceLight(cur) || !isAirOrSpaceLight(above)) {
						continue;
					}
					// Ensure this spruce floor tile is actually inside the roofed hut (solid roof within 4 blocks above)
					boolean underRoof = false;
					for (int ry = 2; ry <= 4; ry++) {
						if (level.getBlockState(cursor.above(ry)).is(Blocks.SPRUCE_PLANKS)) {
							underRoof = true;
							break;
						}
					}
					if (underRoof) {
						spots.add(cursor.immutable());
					}
				}
			}
		}
		if (spots.isEmpty()) {
			return null;
		}
		return spots.get(level.getRandom().nextInt(spots.size()));
	}

	private static boolean trySpawnPersistentNearBox(
		final ServerLevel level,
		final DomeSpec dome,
		final BoundingBox bb,
		final int padXZ,
		final EntityType<?> type,
		final boolean checkExtraHeadroom
	) {
		for (int attempt = 0; attempt < 24; attempt++) {
			BlockPos pos = findSafeSpotInOrNearBox(level, dome, bb, padXZ, checkExtraHeadroom);
			if (pos != null && instantiatePersistentMob(level, type, pos)) {
				return true;
			}
		}
		return false;
	}

	private static @Nullable BlockPos findSafeSpotInOrNearBox(
		final ServerLevel level,
		final DomeSpec dome,
		final BoundingBox bb,
		final int padXZ,
		final boolean checkExtraHeadroom
	) {
		RandomSource random = level.getRandom();
		int x0 = bb.minX() - padXZ;
		int x1 = bb.maxX() + padXZ;
		int z0 = bb.minZ() - padXZ;
		int z1 = bb.maxZ() + padXZ;
		int y0 = Math.max(level.getMinY() + 3, bb.minY() - 2);
		int y1 = Math.min(level.getMaxY() - 3, bb.maxY() + 2);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int attempt = 0; attempt < 36; attempt++) {
			int x = x0 + random.nextInt(Math.max(1, x1 - x0 + 1));
			int z = z0 + random.nextInt(Math.max(1, z1 - z0 + 1));
			if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				continue;
			}
			for (int y = y0; y <= y1; y++) {
				if (!insideInterior(dome, x, y, z, 2.0D)) {
					continue;
				}
				cursor.set(x, y, z);
				BlockState cur = level.getBlockState(cursor);
				BlockState above = level.getBlockState(cursor.above());
				BlockState below = level.getBlockState(cursor.below());
				if (!isAirOrSpaceLight(cur) || !isAirOrSpaceLight(above)) {
					continue;
				}
				if (checkExtraHeadroom && !cur.getCollisionShape(level, cursor).isEmpty()) {
					continue;
				}
				if (!below.isAir() && !SpaceLightBlock.isSpaceLightState(below)
					&& !below.is(Blocks.GLASS) && below.getFluidState().isEmpty()
					&& !below.getCollisionShape(level, cursor.below()).isEmpty()) {
					return cursor.immutable();
				}
			}
		}
		return null;
	}

	/**
	 * Guarantees natural Slime spawning in ALL swamp & mangrove swamp spheres (even with bright level 15 light
	 * or new moon phase where vanilla SURFACE_SLIME_SPAWN_CHANCE is 0).
	 */
	private static int populateSwampSlimes(
		final ServerLevel level,
		final DomeSpec dome,
		final net.minecraft.world.phys.AABB domeBox
	) {
		int existing = level.getEntitiesOfClass(
			net.minecraft.world.entity.monster.cubemob.Slime.class,
			domeBox,
			net.minecraft.world.entity.monster.cubemob.Slime::isAlive
		).size();
		int target = dome.showcase() ? (3 + level.getRandom().nextInt(2)) : (2 + level.getRandom().nextInt(2));
		int needed = Math.max(0, target - existing);
		if (needed == 0) {
			return 0;
		}
		RandomSource random = level.getRandom();
		int span = Math.max(4, dome.radius() - 5);
		int botY = Math.max(level.getMinY() + 3, dome.cy() - dome.radius() + 3);
		int topY = Math.min(level.getMaxY() - 3, dome.cy() + dome.radius() - 3);
		int spawned = 0;

		for (int attempt = 0; attempt < needed * 28 && spawned < needed; attempt++) {
			int x = dome.cx() + random.nextInt(span * 2 + 1) - span;
			int z = dome.cz() + random.nextInt(span * 2 + 1) - span;
			if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				continue;
			}
			int y = findCandidateSpawnY(level, dome, x, z, botY, topY, random);
			if (y == Integer.MIN_VALUE) {
				continue;
			}
			BlockPos pos = new BlockPos(x, y, z);
			if (!level.getFluidState(pos).isEmpty()) {
				continue;
			}
			var slime = EntityTypes.SLIME.create(level, EntitySpawnReason.CHUNK_GENERATION);
			if (slime == null) {
				continue;
			}
			slime.setSize(1 + random.nextInt(2), true);
			slime.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
			slime.setYRot(random.nextFloat() * 360.0F);
			if (!slime.checkSpawnObstruction(level)) {
				slime.discard();
				continue;
			}
			slime.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.CHUNK_GENERATION, null);
			if (level.addFreshEntity(slime)) {
				spawned++;
			}
		}
		return spawned;
	}

	/**
	 * Guarantees natural Sulfur Cube spawning inside Sulfur Caves & rare surface Sulfur Lakes spheres.
	 */
	private static int populateSulfurCubes(
		final ServerLevel level,
		final DomeSpec dome,
		final net.minecraft.world.phys.AABB domeBox
	) {
		int existing = level.getEntitiesOfClass(
			net.minecraft.world.entity.monster.cubemob.SulfurCube.class,
			domeBox,
			net.minecraft.world.entity.monster.cubemob.SulfurCube::isAlive
		).size();
		int target = dome.showcase() ? (3 + level.getRandom().nextInt(2)) : (2 + level.getRandom().nextInt(2));
		int needed = Math.max(0, target - existing);
		if (needed == 0) {
			return 0;
		}
		RandomSource random = level.getRandom();
		int span = Math.max(4, dome.radius() - 5);
		int botY = Math.max(level.getMinY() + 3, dome.cy() - dome.radius() + 3);
		int topY = Math.min(level.getMaxY() - 3, dome.cy() + dome.radius() - 3);
		int spawned = 0;

		for (int attempt = 0; attempt < needed * 28 && spawned < needed; attempt++) {
			int x = dome.cx() + random.nextInt(span * 2 + 1) - span;
			int z = dome.cz() + random.nextInt(span * 2 + 1) - span;
			if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				continue;
			}
			int y = findCandidateSpawnY(level, dome, x, z, botY, topY, random);
			if (y == Integer.MIN_VALUE) {
				continue;
			}
			BlockPos pos = new BlockPos(x, y, z);
			if (!level.getFluidState(pos).isEmpty()) {
				continue;
			}
			if (instantiateMob(level, EntityTypes.SULFUR_CUBE, pos)) {
				spawned++;
			}
		}
		return spawned;
	}

	private static boolean instantiatePersistentMob(final ServerLevel level, final EntityType<?> type, final BlockPos pos) {
		var entity = type.create(level, EntitySpawnReason.STRUCTURE);
		if (!(entity instanceof Mob mob)) {
			if (entity != null) {
				entity.discard();
			}
			return false;
		}
		mob.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
		mob.setYRot(level.getRandom().nextFloat() * 360.0F);
		if (!mob.checkSpawnObstruction(level)) {
			mob.discard();
			return false;
		}
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
		mob.setPersistenceRequired();
		return level.addFreshEntity(mob);
	}

	/**
	 * Spawns authentic heart-bound Creakings inside Pale Garden spheres linked to natural CreakingHeartBlockEntities.
	 */
	private static int populatePaleGardenCreakings(
		final ServerLevel level,
		final DomeSpec dome,
		final net.minecraft.world.phys.AABB domeBox
	) {
		int existingCreakings = level.getEntitiesOfClass(Creaking.class, domeBox, Creaking::isAlive).size();
		int targetCreakings = dome.showcase() ? 3 : 2;
		if (existingCreakings >= targetCreakings) {
			return 0;
		}
		int r = dome.radius();
		int x0 = dome.cx() - r + 2;
		int x1 = dome.cx() + r - 2;
		int z0 = dome.cz() - r + 2;
		int z1 = dome.cz() + r - 2;
		int y0 = Math.max(level.getMinY() + 3, dome.cy() - r + 2);
		int y1 = Math.min(level.getMaxY() - 3, dome.cy() + r - 2);

		List<BlockPos> heartPositions = new ArrayList<>();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
					continue;
				}
				for (int y = y0; y <= y1; y++) {
					if (!insideInterior(dome, x, y, z, 2.0D)) {
						continue;
					}
					cursor.set(x, y, z);
					if (level.getBlockState(cursor).is(Blocks.CREAKING_HEART)) {
						heartPositions.add(cursor.immutable());
					}
				}
			}
		}

		int spawned = 0;
		for (BlockPos heartPos : heartPositions) {
			if (existingCreakings + spawned >= targetCreakings) {
				break;
			}
			BlockState heartState = level.getBlockState(heartPos);
			if (heartState.is(Blocks.CREAKING_HEART) && heartState.getValue(CreakingHeartBlock.STATE) != CreakingHeartState.AWAKE) {
				level.setBlockAndUpdate(heartPos, heartState.setValue(CreakingHeartBlock.STATE, CreakingHeartState.AWAKE));
			}
			if (!(level.getBlockEntity(heartPos) instanceof CreakingHeartBlockEntity heartBe)) {
				continue;
			}
			var spawnedOpt = SpawnUtil.trySpawnMob(
				EntityTypes.CREAKING,
				EntitySpawnReason.SPAWNER,
				level,
				heartPos,
				8,
				12,
				6,
				SpawnUtil.Strategy.ON_TOP_OF_COLLIDER_NO_LEAVES,
				true
			);
			if (spawnedOpt.isPresent()) {
				Creaking creaking = spawnedOpt.get();
				creaking.setHomePos(heartPos);
				heartBe.setCreakingInfo(creaking);
				spawned++;
			}
		}
		return spawned;
	}
}
