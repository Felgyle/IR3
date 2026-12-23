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
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarverOutput;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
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
		FROZEN_RIVER, OCEAN, WARM_OCEAN, FROZEN_OCEAN, LUSH_CAVES, DRIPSTONE_CAVES, DEEP_DARK,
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
			// Three ocean depth buckets centered around sea level 63 so fish/squids/dolphins pass natural Y rules!
			int bucket = nextInt(rng, 3);
			if (bucket == 0) {
				// Shallow sunlit lagoon
				cy = Mth.clamp(SpaceChunkGenerator.SEA_LEVEL + Math.round(radius * 0.22F), minSafeCy, maxSafeCy);
				waterLevel = SpaceChunkGenerator.SEA_LEVEL - 1;
			} else if (bucket == 1) {
				// Classic balanced half-sphere ocean
				cy = Mth.clamp(SpaceChunkGenerator.SEA_LEVEL, minSafeCy, maxSafeCy);
				waterLevel = SpaceChunkGenerator.SEA_LEVEL;
			} else {
				// Deep abyssal aquarium orb (water fills upper half, seafloor deep below)
				cy = Mth.clamp(SpaceChunkGenerator.SEA_LEVEL - Math.round(radius * 0.16F), minSafeCy, maxSafeCy);
				waterLevel = SpaceChunkGenerator.SEA_LEVEL;
			}
		} else if (isSwampBiome(id) || family == Family.SWAMP || family == Family.MANGROVE) {
			// Swamps sit around y=62..65 so surface is in y=54..66 (matching Slime.checkSlimeSpawnRules 50 < y < 70!)
			cy = Mth.clamp(SpaceChunkGenerator.SEA_LEVEL + 1 + nextInt(rng, 4), minSafeCy, maxSafeCy);
			waterLevel = cy - 2;
		} else if (isCaveFamily(family) || isCaveBiome(id)) {
			// Cave spheres sit below sea level so bats, glow squids, axolotls, and monsters follow natural rules
			cy = Mth.clamp(52 + nextInt(rng, 14), minSafeCy, maxSafeCy);
			waterLevel = cy - Math.round(radius * 0.35F);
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
			case OCEAN, WARM_OCEAN, FROZEN_OCEAN, LUSH_CAVES, DRIPSTONE_CAVES, DEEP_DARK,
				JUNGLE, BAMBOO_JUNGLE, DARK_FOREST, PALE_GARDEN, CHERRY, OLD_TAIGA,
				BADLANDS, ICE_SPIKES, PEAKS, MANGROVE, MUSHROOM, CRIMSON, WARPED, BASALT_DELTAS -> true;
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
		return p.contains("lush_cave") || p.contains("dripstone") || p.contains("deep_dark") || p.contains("cave");
	}

	public static boolean isCaveFamily(final Family f) {
		return f == Family.LUSH_CAVES || f == Family.DRIPSTONE_CAVES || f == Family.DEEP_DARK;
	}

	public static boolean isOceanFamily(final Family f) {
		return f == Family.OCEAN || f == Family.WARM_OCEAN || f == Family.FROZEN_OCEAN;
	}

	public static boolean isNetherOrEndFamily(final Family f) {
		return f == Family.NETHER_WASTES || f == Family.CRIMSON || f == Family.WARPED
			|| f == Family.SOUL_VALLEY || f == Family.BASALT_DELTAS || f == Family.END;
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
		return list != null ? list : MobSpawnSettings.EMPTY_MOB_LIST;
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
			case PLAINS -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 2.8F);
			case SUNFLOWER -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 2.4F);
			case MEADOW -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 4.2F);
			case FOREST -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 3.6F);
			case FLOWER_FOREST -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 3.6F);
			case BIRCH -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 3.2F);
			case DARK_FOREST -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 3.2F);
			case PALE_GARDEN -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 3.6F);
			case CHERRY -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 4.2F);
			case TAIGA -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 4.0F);
			case OLD_TAIGA -> new SurfaceProfile(Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.STONE, false, false, false, 4.4F);
			case SNOWY_TAIGA -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, true, false, 4.0F);
			case JUNGLE -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, true, false, false, 4.0F);
			case BAMBOO_JUNGLE -> new SurfaceProfile(Blocks.PODZOL, Blocks.DIRT, Blocks.STONE, false, false, false, 3.2F);
			case SAVANNA -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, 3.0F);
			case DESERT -> new SurfaceProfile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, false, false, false, 3.4F);
			case BADLANDS -> new SurfaceProfile(Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.orange(), false, false, false, 5.5F);
			case SWAMP -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, true, false, false, 2.0F);
			case MANGROVE -> new SurfaceProfile(Blocks.MUD, Blocks.MUD, Blocks.STONE, true, false, false, 2.0F);
			case MUSHROOM -> new SurfaceProfile(Blocks.MYCELIUM, Blocks.DIRT, Blocks.STONE, false, false, false, 3.2F);
			case SNOWY_PLAINS -> new SurfaceProfile(Blocks.SNOW_BLOCK, Blocks.DIRT, Blocks.STONE, false, true, false, 2.8F);
			case ICE_SPIKES -> new SurfaceProfile(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE, false, true, false, 2.6F);
			case PEAKS -> new SurfaceProfile(Blocks.STONE, Blocks.CALCITE, Blocks.DEEPSLATE, false, true, false, 7.5F);
			case STONY_SHORE -> new SurfaceProfile(Blocks.STONE, Blocks.GRAVEL, Blocks.DEEPSLATE, true, false, false, 3.6F);
			case BEACH -> new SurfaceProfile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, true, false, false, 2.0F);
			case RIVER -> new SurfaceProfile(Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.STONE, true, false, false, 2.4F);
			case FROZEN_RIVER -> new SurfaceProfile(Blocks.SNOW_BLOCK, Blocks.GRAVEL, Blocks.STONE, true, true, false, 2.4F);
			case OCEAN -> new SurfaceProfile(Blocks.GRAVEL, Blocks.SAND, Blocks.STONE, true, false, false, 3.6F);
			case WARM_OCEAN -> new SurfaceProfile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, true, false, false, 3.4F);
			case FROZEN_OCEAN -> new SurfaceProfile(Blocks.GRAVEL, Blocks.PACKED_ICE, Blocks.STONE, true, true, false, 3.2F);
			case LUSH_CAVES -> new SurfaceProfile(Blocks.MOSS_BLOCK, Blocks.CLAY, Blocks.STONE, false, false, false, 3.0F);
			case DRIPSTONE_CAVES -> new SurfaceProfile(Blocks.DRIPSTONE_BLOCK, Blocks.STONE, Blocks.DEEPSLATE, false, false, false, 3.4F);
			case DEEP_DARK -> new SurfaceProfile(Blocks.SCULK, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, false, false, false, 3.0F);
			case NETHER_WASTES -> new SurfaceProfile(Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, true, 4.0F);
			case CRIMSON -> new SurfaceProfile(Blocks.CRIMSON_NYLIUM, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, false, 3.6F);
			case WARPED -> new SurfaceProfile(Blocks.WARPED_NYLIUM, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, false, 3.6F);
			case SOUL_VALLEY -> new SurfaceProfile(Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.BASALT, false, false, false, 3.6F);
			case BASALT_DELTAS -> new SurfaceProfile(Blocks.BASALT, Blocks.BLACKSTONE, Blocks.POLISHED_BASALT, false, false, true, 4.6F);
			case END -> new SurfaceProfile(Blocks.END_STONE, Blocks.END_STONE, Blocks.END_STONE, false, false, false, 3.4F);
		};
	}

	/**
	 * Deterministic noise-driven terrain surface height using authentic Minecraft NormalNoise
	 * (continentalness, erosion, ridges, surface) from SpaceWorldgenContext.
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
		float edgeFade = (float) Mth.clamp(1.0D - Math.max(0.0D, radial - 0.58D) * 1.45D, 0.22D, 1.0D);
		float scaleBoost = dome.showcase() ? 1.45F : 1.0F;

		float cont;
		float eros;
		float ridge;
		float detail;
		if (ctx != null) {
			cont = ctx.sampleContinentalness(x * 0.055D, z * 0.055D);
			eros = ctx.sampleErosion(x * 0.065D, z * 0.065D);
			ridge = 1.0F - Math.abs(ctx.sampleRidge(x * 0.085D, z * 0.085D)) * 2.0F;
			detail = ctx.sampleSurface(x * 0.14D, z * 0.14D);
		} else {
			cont = (float) Math.sin(dx * 0.07D + dome.rngSeed() * 0.0001D) * 0.5F;
			eros = (float) Math.cos(dz * 0.08D) * 0.4F;
			ridge = 0.0F;
			detail = 0.0F;
		}

		float combined = (cont * 0.50F + ridge * 0.30F - eros * 0.20F + detail * 0.22F)
			* prof.reliefAmp() * scaleBoost * edgeFade;

		float raw;
		if (isOceanFamily(dome.family())) {
			// Natural ocean bathymetry: deeper central abyssal basin rising toward outer shelf!
			boolean deepBiome = dome.biomeId().getPath().startsWith("deep_");
			float basinDepth = (deepBiome ? 0.52F : 0.38F) * dome.radius();
			float shelfRise = (float) Math.pow(Mth.clamp(radial, 0.0D, 1.0D), 1.8D) * (dome.radius() * 0.26F);
			raw = (dome.waterLevel() - dome.cy()) - basinDepth + shelfRise + combined * 0.95F;
		} else if (dome.family() == Family.RIVER || dome.family() == Family.FROZEN_RIVER) {
			double bend = Math.sin(dz * 0.11D + dome.rngSeed() * 0.001D) * (dome.showcase() ? 6.0D : 3.5D);
			double channelDist = Math.abs(dx - bend);
			double halfW = dome.showcase() ? 6.5D : 4.2D;
			float channel = channelDist < halfW ? -4.5F : (channelDist < halfW + 2.5D ? -1.4F : 1.5F);
			raw = -1.8F + channel + combined * 0.50F;
		} else if (dome.family() == Family.SWAMP || dome.family() == Family.MANGROVE) {
			raw = -1.6F + combined * 0.70F;
		} else if (dome.family() == Family.BEACH) {
			raw = -1.8F + (float) (dx / r) * (dome.showcase() ? 4.2F : 2.5F) + combined * 0.45F;
		} else if (dome.family() == Family.PEAKS) {
			float peakCone = (float) Math.max(0.0D, 1.0D - radial * 1.15D) * (dome.radius() * 0.32F);
			raw = -3.0F + peakCone + Math.abs(ridge) * prof.reliefAmp() * 0.75F + combined * 0.65F;
		} else {
			int baseOffset = prof.hasWater() ? -3 : -2;
			raw = baseOffset + combined;
		}

		int maxAllowed = isOceanFamily(dome.family())
			? Math.min(dome.waterLevel() - dome.cy() - 3, -2)
			: Math.max(4, dome.radius() - 10);
		int minAllowed = -dome.radius() + 5;
		return dome.cy() + Mth.clamp(Math.round(raw), minAllowed, maxAllowed);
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
					? ctx.sampleClayBandsOffset(x * 0.08D, z * 0.08D) * 4.0F
					: 0.0F;
				float icebergSignal = dome.family() == Family.FROZEN_OCEAN && ctx != null
					? ctx.sampleIcebergSurface(x * 0.06D, z * 0.06D)
					: -1.0F;
				int icebergTop = icebergSignal > 0.34F
					? waterLevel + Math.min(7, Math.round((icebergSignal - 0.34F) * 14.0F))
					: waterLevel;
				int icebergBottom = icebergSignal > 0.34F
					? waterLevel - Math.min(6, Math.round((icebergSignal - 0.34F) * 11.0F))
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
						// Underground carvers & aquifers deep below surface in large showcase spheres
						if (enableUndergroundCaves && y <= surfY - 6 && insideInterior(dome, x, y, z, 3.0D)) {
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
							mat = pickBadlandsBand(y + Math.round(badlandsShift));
						} else if (y == surfY) {
							if (useWater && y < waterLevel) {
								if (dome.family() == Family.MANGROVE || dome.family() == Family.SWAMP) {
									mat = Blocks.MUD.defaultBlockState();
								} else if (dome.family() == Family.WARM_OCEAN) {
									mat = Blocks.SAND.defaultBlockState();
								} else if (isOcean) {
									float gravelPatch = ctx != null ? ctx.sampleSurfaceSecondary(x * 0.12D, z * 0.12D) : 0.0F;
									mat = gravelPatch > 0.05F ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
								} else {
									mat = Blocks.SAND.defaultBlockState();
								}
							} else if (useWater && y == waterLevel && dome.family() != Family.MANGROVE && dome.family() != Family.SWAMP) {
								mat = Blocks.SAND.defaultBlockState();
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
						if (dome.family() == Family.FROZEN_OCEAN && icebergSignal > 0.34F && y >= icebergBottom) {
							chunk.setBlockState(cursor.set(x, y, z), packedIce, 0);
						} else if (prof.freezeWater() && y == waterLevel) {
							chunk.setBlockState(cursor.set(x, y, z), ice, 0);
						} else {
							chunk.setBlockState(cursor.set(x, y, z), water, 0);
						}
					} else if (dome.family() == Family.FROZEN_OCEAN && icebergSignal > 0.34F && y <= icebergTop && insideInterior(dome, x, y, z, 2.0D)) {
						chunk.setBlockState(cursor.set(x, y, z), y == icebergTop ? Blocks.SNOW_BLOCK.defaultBlockState() : packedIce, 0);
					} else if (useLava && y <= cy - 4) {
						chunk.setBlockState(cursor.set(x, y, z), lava, 0);
					} else {
						chunk.setBlockState(cursor.set(x, y, z), air, 0);
					}
				}
			}
		}
	}

	/**
	 * Carved, genuinely dark 3D underground cave sphere driven by real WorldCarvers,
	 * MC 3D cave noise (cave_cheese / spaghetti_3d / cave_entrance), and real Aquifer fluid logic.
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
			default -> Blocks.STONE.defaultBlockState();
		};
		BlockState secondaryRock = switch (dome.family()) {
			case DRIPSTONE_CAVES -> Blocks.STONE.defaultBlockState();
			case DEEP_DARK -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
			case LUSH_CAVES -> Blocks.CLAY.defaultBlockState();
			default -> Blocks.DEEPSLATE.defaultBlockState();
		};
		BlockState accent = switch (dome.family()) {
			case LUSH_CAVES -> Blocks.MOSS_BLOCK.defaultBlockState();
			case DEEP_DARK -> Blocks.SCULK.defaultBlockState();
			default -> Blocks.DRIPSTONE_BLOCK.defaultBlockState();
		};

		int aquiferLevel = dome.waterLevel();
		boolean lushAquifers = dome.family() == Family.LUSH_CAVES;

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
					float cheese = ctx != null ? ctx.sampleCaveCheese(x * 0.085D, y * 0.095D, z * 0.085D) : 0.0F;
					float spaghetti = ctx != null ? ctx.sampleSpaghetti3D(x * 0.065D, y * 0.065D, z * 0.065D) : 1.0F;
					boolean carverCut = carveGrid != null && carveGrid.isCarved(lx, y, lz);

					// Solid bottom floor + vaulted rocky ceiling (blocks skylight so monsters naturally spawn!)
					// with cavernous carved middle and open side viewing arches.
					double density = cheese * 0.72D;
					if (yn < -0.40D) {
						density += (-0.40D - yn) * 1.95D;
					} else if (yn > 0.48D) {
						density += (yn - 0.48D) * 1.45D;
					} else if (Math.abs(yn) < 0.25D && distNorm > 0.72D) {
						density -= 0.24D;
					}

					boolean solid = density > 0.06D && !carverCut && spaghetti > 0.075F;
					// Always retain an opaque roof cap near top of cave sphere so skylight stays blocked inside!
					if (yn > 0.72D && insideInterior(dome, x, y, z, 1.5D)) {
						solid = true;
					}

					if (solid) {
						BlockState mat = rock;
						if (dome.family() == Family.LUSH_CAVES) {
							if (yn < -0.20D && y <= aquiferLevel + 1) {
								mat = secondaryRock; // Clay beds beneath lush cave aquifer pools (for Axolotls!)
							} else if (cheese > 0.22F || yn > 0.25D) {
								mat = accent;
							}
						} else if (dome.family() == Family.DEEP_DARK) {
							mat = (yn < -0.18D && cheese > 0.08F) ? accent : (yn < -0.35D ? secondaryRock : rock);
						} else if (dome.family() == Family.DRIPSTONE_CAVES) {
							mat = cheese > 0.25F ? accent : secondaryRock;
						}
						chunk.setBlockState(cursor.set(x, y, z), mat, 0);
					} else {
						BlockState fill = resolveAquiferFluid(ctx, dome, x, y, z, false, lushAquifers);
						chunk.setBlockState(cursor.set(x, y, z), fill, 0);
					}
				}
			}
		}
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
		float cheese = ctx.sampleCaveCheese(x * 0.08D, y * 0.09D, z * 0.08D);
		if (cheese < (showcase ? -0.34F : -0.44F)) {
			return true;
		}
		float spaghetti = ctx.sampleSpaghetti3D(x * 0.07D, y * 0.07D, z * 0.07D);
		return spaghetti < 0.052F;
	}

	/**
	 * Aquifer fluid computation driven by Minecraft's real aquifer NormalNoise channels
	 * (AQUIFER_FLUID_LEVEL_FLOODEDNESS, AQUIFER_LAVA, AQUIFER_BARRIER).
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
		int fluidCeiling = dome.waterLevel();
		if (lushCave && y <= fluidCeiling) {
			return Blocks.WATER.defaultBlockState();
		}
		if (ctx == null) {
			return Blocks.AIR.defaultBlockState();
		}
		int deepFloor = dome.cy() - Math.round(dome.radius() * 0.58F);
		if (y > deepFloor + 6) {
			return Blocks.AIR.defaultBlockState();
		}
		float floodedness = ctx.sampleAquiferFloodedness(x * 0.035D, y * 0.035D, z * 0.035D);
		float barrier = ctx.sampleAquiferBarrier(x * 0.04D, y * 0.04D, z * 0.04D);
		if (floodedness > 0.28F && barrier < 0.45F && y <= deepFloor + 4) {
			float lavaChance = ctx.sampleAquiferLava(x * 0.03D, y * 0.03D, z * 0.03D);
			if (y <= deepFloor && lavaChance > 0.42F) {
				return Blocks.LAVA.defaultBlockState();
			}
			return Blocks.WATER.defaultBlockState();
		}
		return Blocks.AIR.defaultBlockState();
	}

	private static BlockState pickBadlandsBand(final int y) {
		return switch (Math.floorMod(y, 8)) {
			case 0, 1 -> Blocks.TERRACOTTA.defaultBlockState();
			case 2 -> Blocks.DYED_TERRACOTTA.orange().defaultBlockState();
			case 3 -> Blocks.DYED_TERRACOTTA.red().defaultBlockState();
			case 4 -> Blocks.DYED_TERRACOTTA.brown().defaultBlockState();
			case 5 -> Blocks.TERRACOTTA.defaultBlockState();
			case 6 -> Blocks.DYED_TERRACOTTA.yellow().defaultBlockState();
			default -> Blocks.DYED_TERRACOTTA.lightGray().defaultBlockState();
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

		DomeBoundedWorldGenLevel bounded = new DomeBoundedWorldGenLevel(level, dome);
		BlockPos chunkOrigin = new BlockPos(minX, level.getMinY(), minZ);

		WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(0L));
		long decorationSeed = random.setDecorationSeed(level.getSeed() ^ dome.rngSeed(), minX, minZ);

		// Collect all distinct real biomes present inside this chunk slice of the sphere
		Set<Holder<Biome>> chunkBiomes = collectBiomesInDomeSlice(level, dome, minX, maxX, minZ, maxZ);

		// 1. Place allowed registered structures (from StructureSets) inside large showcase spheres
		if (SpaceConfig.get().enableDomeStructures && dome.showcase() && structureManager.shouldGenerateStructures()) {
			placeAllowedStructuresInDome(bounded, chunk, generator, structureManager, random, decorationSeed);
		}

		// 2. Run REAL registered biome PlacedFeatures for each decoration step!
		// Skip LAKES (step 1) & FLUID_SPRINGS (step 8) to avoid stray floating lava/water springs against glass walls.
		GenerationStep.Decoration[] steps = {
			GenerationStep.Decoration.LOCAL_MODIFICATIONS,
			GenerationStep.Decoration.UNDERGROUND_ORES,
			GenerationStep.Decoration.UNDERGROUND_DECORATION,
			GenerationStep.Decoration.VEGETAL_DECORATION,
			GenerationStep.Decoration.TOP_LAYER_MODIFICATION
		};

		int featureCounter = 0;
		for (GenerationStep.Decoration step : steps) {
			int stepOrd = step.ordinal();
			Set<PlacedFeature> stepFeatures = new LinkedHashSet<>();
			for (Holder<Biome> b : chunkBiomes) {
				BiomeGenerationSettings settings = b.value().getGenerationSettings();
				List<HolderSet<PlacedFeature>> byStep = settings.features();
				if (stepOrd < byStep.size()) {
					for (Holder<PlacedFeature> pfHolder : byStep.get(stepOrd)) {
						stepFeatures.add(pfHolder.value());
					}
				}
			}
			for (PlacedFeature placed : stepFeatures) {
				random.setFeatureSeed(decorationSeed, featureCounter++, stepOrd);
				try {
					placed.place(bounded, generator, random, chunkOrigin);
				} catch (RuntimeException ex) {
					IndustrialReNew.LOGGER.debug("Skipped placed feature in ir:space dome {}: {}", dome.biomeId(), ex.getMessage());
				}
			}
		}

		// 3. Cave biomes (Lush Caves, Dripstone Caves, Deep Dark) in vanilla often use HeightRangePlacement y <= 0,
		//    which is below a floating sphere's Y band. Invoke their REAL registered UNDERGROUND_DECORATION /
		//    VEGETAL_DECORATION Features directly on carved interior cave surfaces so caves look 100% authentic!
		if (isCaveFamily(dome.family()) || isCaveBiome(dome.biomeId()) || hasCaveSubBiome(chunkBiomes)) {
			placeCaveBiomeFeaturesInsideSphere(bounded, generator, dome, chunkBiomes, minX, maxX, minZ, maxZ, random, decorationSeed);
		}

		// 4. Seal the full 1-block GLASS sphere shell cleanly for this chunk (protects starter station)
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		sealGlassShellForChunk(level, minX, maxX, minZ, maxZ, dome, cursor);

		// 5. Place predictable concentric ir:space_light_0..15 lighting (never vanilla Blocks.LIGHT or torches)
		SpaceDomeLighting.placeConcentricLights(level, minX, maxX, minZ, maxZ, dome, ctx, cursor);
	}

	private static Set<Holder<Biome>> collectBiomesInDomeSlice(
		final WorldGenLevel level,
		final DomeSpec dome,
		final int minX, final int maxX,
		final int minZ, final int maxZ
	) {
		Set<Holder<Biome>> result = new LinkedHashSet<>();
		result.add(dome.biome());
		BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
		int minY = Math.max(level.getMinY() + 4, dome.cy() - dome.radius() + 4);
		int maxY = Math.min(level.getMaxY() - 4, dome.cy() + dome.radius() - 4);
		for (int x = minX + 4; x <= maxX; x += 8) {
			for (int z = minZ + 4; z <= maxZ; z += 8) {
				for (int y = minY; y <= maxY; y += 12) {
					if (!insideInterior(dome, x, y, z, 2.0D)) {
						continue;
					}
					Holder<Biome> b = level.getBiome(probe.set(x, y, z));
					if (b.unwrapKey().map(k -> !k.equals(SpaceDimensions.SPACE_BIOME)).orElse(false)) {
						result.add(b);
					}
				}
			}
		}
		return result;
	}

	private static boolean hasCaveSubBiome(final Set<Holder<Biome>> biomes) {
		for (Holder<Biome> b : biomes) {
			if (b.is(SpaceWorldgenContext.SPACE_CAVE_BIOMES)) {
				return true;
			}
			if (b.unwrapKey().map(k -> isCaveBiome(k.identifier())).orElse(false)) {
				return true;
			}
		}
		return false;
	}

	private static void placeAllowedStructuresInDome(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkAccess chunk,
		final ChunkGenerator generator,
		final StructureManager structureManager,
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
			} catch (RuntimeException ex) {
				IndustrialReNew.LOGGER.debug("Skipped structure placement in ir:space dome: {}", ex.getMessage());
			}
		}
	}

	private static void placeCaveBiomeFeaturesInsideSphere(
		final DomeBoundedWorldGenLevel bounded,
		final ChunkGenerator generator,
		final DomeSpec dome,
		final Set<Holder<Biome>> chunkBiomes,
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
	 * Populates initial dome wildlife strictly following standard Minecraft mob spawn rules:
	 * - Reads ONLY the actual biome's registered MobSpawnSettings at each spawn position (including multi-noise ocean & cave sub-biomes).
	 * - Enforces SpawnPlacements.isSpawnPositionOk + SpawnPlacements.checkSpawnRules (biome tags, ground tags, water/air, height, light).
	 * - Monsters ONLY spawn where block light <= monsterSpawnBlockLightLimit (dark caves / dark underground), never on lit surfaces or bright oceans.
	 */
	public static int populateDomeMobs(final ServerLevel level, final DomeSpec dome) {
		RandomSource random = level.getRandom();
		int desired = dome.showcase()
			? (isOceanFamily(dome.family()) ? (7 + random.nextInt(5)) : (5 + random.nextInt(4)))
			: (isOceanFamily(dome.family()) ? (4 + random.nextInt(3)) : (3 + random.nextInt(3)));

		int spawned = 0;
		int maxTries = desired * 18;
		int span = Math.max(4, dome.radius() - 4);
		int monsterLightLimit = level.dimensionType().monsterSpawnBlockLightLimit();

		for (int attempt = 0; attempt < maxTries && spawned < desired; attempt++) {
			int x = dome.cx() + random.nextInt(span * 2 + 1) - span;
			int z = dome.cz() + random.nextInt(span * 2 + 1) - span;
			var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
			if (chunk == null) {
				continue;
			}

			int topY = Math.min(level.getMaxY() - 3, dome.cy() + dome.radius() - 3);
			int botY = Math.max(level.getMinY() + 3, dome.cy() - dome.radius() + 3);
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

			// Enforce authentic Minecraft spawn placement & spawn rules (height, light, biome tags, block tags!)
			EntitySpawnReason reason = chosen.getCategory() == MobCategory.MONSTER
				? EntitySpawnReason.NATURAL
				: EntitySpawnReason.CHUNK_GENERATION;
			if (!SpawnPlacements.isSpawnPositionOk(chosen, level, pos)) {
				continue;
			}
			if (!SpawnPlacements.checkSpawnRules(chosen, level, reason, pos, random)) {
				continue;
			}
			if (chosen.getCategory() == MobCategory.MONSTER && blockLight > monsterLightLimit) {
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
}
