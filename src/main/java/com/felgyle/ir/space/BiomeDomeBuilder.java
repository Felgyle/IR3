package com.felgyle.ir.space;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jspecify.annotations.Nullable;

/**
 * Generates Glass Biome Spheres (biodomes) covering ALL registered biomes (vanilla + modded!)
 * using a deterministic outward spiral so every single biome appears around spawn before repeating.
 *
 * Inside every sphere:
 * - Clear outer minecraft:glass shell + subtle rim lighting visible across the starry space void
 * - Smooth relief terrain bowl matched to the biome family (with water/ice ponds or safe lava pools)
 * - Biome-appropriate trees, bushes, grass, flowers, vines, fungi, bamboo, cactus, dripstone, coral, sculk
 * - Passive / ambient / aquatic mobs from that biome; NO hostile mobs EXCEPT Slimes in swamp domes
 *   (clean hook isHostileAllowedInDome ready for future dedicated hostile biodomes).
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
		Holder<Biome> biome,
		Identifier biomeId,
		Family family,
		long rngSeed
	) {
		public long packKey() {
			return (((long) gx) << 32) ^ (gz & 0xFFFFFFFFL);
		}
	}

	private record Profile(
		Block top,
		Block filler,
		Block base,
		Block light,
		boolean hasWater,
		boolean freezeWater,
		boolean hasLava,
		boolean snowCap,
		float reliefAmp,
		int treeCount,
		int floraChancePct
	) {
	}

	private static final Block[] PLAINS_FLOWERS = {
		Blocks.DANDELION, Blocks.POPPY, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER
	};
	private static final Block[] FLOWER_FOREST_FLOWERS = {
		Blocks.DANDELION, Blocks.POPPY, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.RED_TULIP,
		Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY,
		Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY
	};
	private static final Block[] CORAL_BLOCKS = {
		Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK,
		Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK
	};

	private BiomeDomeBuilder() {
	}

	/**
	 * Collects ALL registered biomes (vanilla + modded, excluding ir:space), sorted deterministically by ID.
	 */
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

	/**
	 * Deterministic integer spiral mapping: (0,0)->0, then ring 1 -> 1..8, ring 2 -> 9..24, etc.
	 */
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
		return Math.floorMod((int) (mix(s[0] += 0x9e3779b97f4a7c15L) >>> 16), bound);
	}

	private static double nextDouble(final long[] s) {
		s[0] = mix(s[0] + 0x9e3779b97f4a7c15L);
		return ((s[0] >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
	}

	private static int shuffledBiomeIndex(final int spiralZeroBased, final int count, final long seed, final long salt) {
		// Deterministic Fisher-Yates cycle per generation block of size `count`:
		// Guarantees 100% of ALL biomes appear once in the first `count` domes around spawn!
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
		if (!SpaceConfig.get().enableBiomeDomes || biomes.isEmpty()) {
			return null;
		}
		// Cell (0,0) is reserved for the clean starter landing pad & glass airlock cabin!
		if (gx == 0 && gz == 0) {
			return null;
		}
		SpaceConfig cfg = SpaceConfig.get();
		int grid = cfg.domeGridChunks;
		int span = grid * 16;
		long cellSeed = mix(worldSeed ^ worldSalt ^ (gx * 341873128712L) ^ (gz * 132897987541L) ^ 0xB10D03E5L);
		long[] rng = {cellSeed};
		int radius = cfg.domeRadiusMin + nextInt(rng, Math.max(1, cfg.domeRadiusMax - cfg.domeRadiusMin + 1));
		int margin = Math.min(span / 2 - 4, radius + 6);
		int cx = gx * span + margin + nextInt(rng, Math.max(1, span - margin * 2));
		int cz = gz * span + margin + nextInt(rng, Math.max(1, span - margin * 2));
		int cy = 96 + nextInt(rng, 58);

		// Keep generous clearance around starter platform (0, 128, 0)
		if (Math.hypot(cx, cz) < radius + 24) {
			return null;
		}

		int spiralIdx = ringIndex(gx, gz) - 1;
		int biomeIdx = shuffledBiomeIndex(spiralIdx, biomes.size(), worldSeed, worldSalt);
		Holder<Biome> holder = biomes.get(biomeIdx);
		Identifier id = holder.unwrapKey().map(k -> k.identifier()).orElse(Identifier.withDefaultNamespace("plains"));
		Family family = classify(id, holder.value());
		return new DomeSpec(gx, gz, cx, cy, cz, radius, holder, id, family, cellSeed);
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
		return p.equals("swamp") || p.equals("mangrove_swamp") || p.contains("swamp");
	}

	/**
	 * Future hook for separate hostile biodomes: currently ONLY Slimes in swamp biomes are allowed.
	 */
	public static boolean isHostileAllowedInDome(final Identifier biomeId, final EntityType<?> type) {
		return type == EntityTypes.SLIME && isSwampBiome(biomeId);
	}

	public static WeightedList<MobSpawnSettings.SpawnerData> filterSpawns(
		final Holder<Biome> biome,
		final MobCategory category
	) {
		Identifier id = biome.unwrapKey().map(k -> k.identifier()).orElse(SpaceDimensions.SPACE_BIOME.identifier());
		if (category == MobCategory.MONSTER) {
			if (isSwampBiome(id)) {
				return WeightedList.of(new MobSpawnSettings.SpawnerData(EntityTypes.SLIME, ConstantInt.of(1)));
			}
			return MobSpawnSettings.EMPTY_MOB_LIST;
		}
		MobSpawnSettings settings = biome.value().getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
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
		// Climate fallback for modded biomes
		float temp = biome.getBaseTemperature();
		if (temp <= 0.1F) return Family.SNOWY_PLAINS;
		if (temp >= 1.5F) return biome.hasPrecipitation() ? Family.JUNGLE : Family.DESERT;
		if (temp >= 1.0F) return Family.SAVANNA;
		return Family.FOREST;
	}

	private static Profile profileFor(final Family f) {
		return switch (f) {
			case PLAINS -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, false, false, false, 2.2F, 1, 30);
			case SUNFLOWER -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, false, false, false, 1.8F, 0, 36);
			case MEADOW -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, false, false, false, 2.4F, 1, 42);
			case FOREST -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, false, false, false, 2.4F, 6, 32);
			case FLOWER_FOREST -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, false, false, false, 2.4F, 5, 58);
			case BIRCH -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, false, false, false, 2.2F, 6, 30);
			case DARK_FOREST -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.OCHRE_FROGLIGHT, false, false, false, false, 2.2F, 7, 28);
			case PALE_GARDEN -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.PEARLESCENT_FROGLIGHT, false, false, false, false, 2.4F, 6, 34);
			case CHERRY -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.PEARLESCENT_FROGLIGHT, false, false, false, false, 2.5F, 5, 48);
			case TAIGA -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, false, false, false, 2.6F, 6, 30);
			case OLD_TAIGA -> new Profile(Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, false, false, false, 2.8F, 6, 28);
			case SNOWY_TAIGA -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, true, false, true, 2.6F, 6, 18);
			case JUNGLE -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.VERDANT_FROGLIGHT, true, false, false, false, 2.6F, 7, 44);
			case BAMBOO_JUNGLE -> new Profile(Blocks.PODZOL, Blocks.DIRT, Blocks.STONE, Blocks.VERDANT_FROGLIGHT, false, false, false, false, 2.3F, 3, 46);
			case SAVANNA -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.OCHRE_FROGLIGHT, false, false, false, false, 2.1F, 4, 26);
			case DESERT -> new Profile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, Blocks.GLOWSTONE, false, false, false, false, 2.0F, 0, 12);
			case BADLANDS -> new Profile(Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.orange(), Blocks.OCHRE_FROGLIGHT, false, false, false, false, 3.0F, 0, 10);
			case SWAMP -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.VERDANT_FROGLIGHT, true, false, false, false, 1.5F, 4, 34);
			case MANGROVE -> new Profile(Blocks.MUD, Blocks.MUD, Blocks.STONE, Blocks.VERDANT_FROGLIGHT, true, false, false, false, 1.5F, 5, 28);
			case MUSHROOM -> new Profile(Blocks.MYCELIUM, Blocks.DIRT, Blocks.STONE, Blocks.PEARLESCENT_FROGLIGHT, false, false, false, false, 2.2F, 5, 24);
			case SNOWY_PLAINS -> new Profile(Blocks.SNOW_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SEA_LANTERN, false, true, false, true, 2.0F, 0, 6);
			case ICE_SPIKES -> new Profile(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SEA_LANTERN, false, true, false, true, 1.8F, 0, 12);
			case PEAKS -> new Profile(Blocks.STONE, Blocks.CALCITE, Blocks.DEEPSLATE, Blocks.SEA_LANTERN, false, true, false, true, 3.6F, 0, 4);
			case STONY_SHORE -> new Profile(Blocks.STONE, Blocks.GRAVEL, Blocks.DEEPSLATE, Blocks.SEA_LANTERN, true, false, false, false, 2.4F, 0, 4);
			case BEACH -> new Profile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, Blocks.SEA_LANTERN, true, false, false, false, 1.3F, 0, 8);
			case RIVER -> new Profile(Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.STONE, Blocks.SEA_LANTERN, true, false, false, false, 1.4F, 1, 22);
			case FROZEN_RIVER -> new Profile(Blocks.SNOW_BLOCK, Blocks.GRAVEL, Blocks.STONE, Blocks.SEA_LANTERN, true, true, false, true, 1.4F, 0, 4);
			case OCEAN -> new Profile(Blocks.GRAVEL, Blocks.SAND, Blocks.STONE, Blocks.SEA_LANTERN, true, false, false, false, 1.4F, 0, 26);
			case WARM_OCEAN -> new Profile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, Blocks.SEA_LANTERN, true, false, false, false, 1.4F, 0, 34);
			case FROZEN_OCEAN -> new Profile(Blocks.GRAVEL, Blocks.PACKED_ICE, Blocks.STONE, Blocks.SEA_LANTERN, true, true, false, true, 1.4F, 0, 10);
			case LUSH_CAVES -> new Profile(Blocks.MOSS_BLOCK, Blocks.CLAY, Blocks.STONE, Blocks.GLOWSTONE, true, false, false, false, 2.0F, 3, 46);
			case DRIPSTONE_CAVES -> new Profile(Blocks.DRIPSTONE_BLOCK, Blocks.STONE, Blocks.DEEPSLATE, Blocks.OCHRE_FROGLIGHT, true, false, false, false, 2.3F, 0, 22);
			case DEEP_DARK -> new Profile(Blocks.SCULK, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.SEA_LANTERN, false, false, false, false, 2.1F, 0, 24);
			case NETHER_WASTES -> new Profile(Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.NETHER_BRICKS, Blocks.GLOWSTONE, false, false, true, false, 2.2F, 0, 10);
			case CRIMSON -> new Profile(Blocks.CRIMSON_NYLIUM, Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.SHROOMLIGHT, false, false, false, false, 2.2F, 5, 32);
			case WARPED -> new Profile(Blocks.WARPED_NYLIUM, Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.SHROOMLIGHT, false, false, false, false, 2.2F, 5, 32);
			case SOUL_VALLEY -> new Profile(Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.BASALT, Blocks.SEA_LANTERN, false, false, false, false, 2.3F, 0, 14);
			case BASALT_DELTAS -> new Profile(Blocks.BASALT, Blocks.BLACKSTONE, Blocks.POLISHED_BASALT, Blocks.SHROOMLIGHT, false, false, true, false, 2.8F, 0, 18);
			case END -> new Profile(Blocks.END_STONE, Blocks.END_STONE, Blocks.OBSIDIAN, Blocks.PEARLESCENT_FROGLIGHT, false, false, false, false, 2.2F, 3, 18);
		};
	}

	private static float hash2D(final long seed, final int x, final int z) {
		long h = mix(seed ^ (x * 0x9e3779b97f4a7c15L) ^ (z * 0xbf58476d1ce4e5b9L));
		return ((h >>> 40) & 0xFFFFFF) / (float) 0xFFFFFF;
	}

	private static float valueNoise(final long seed, final double x, final double z) {
		int ix = Mth.floor(x);
		int iz = Mth.floor(z);
		float fx = (float) (x - ix);
		float fz = (float) (z - iz);
		float sx = fx * fx * (3.0F - 2.0F * fx);
		float sz = fz * fz * (3.0F - 2.0F * fz);
		float n00 = hash2D(seed, ix, iz);
		float n10 = hash2D(seed, ix + 1, iz);
		float n01 = hash2D(seed, ix, iz + 1);
		float n11 = hash2D(seed, ix + 1, iz + 1);
		return Mth.lerp(sz, Mth.lerp(sx, n00, n10), Mth.lerp(sx, n01, n11));
	}

	private static int surfaceYAt(final DomeSpec dome, final Profile prof, final int x, final int z) {
		double dx = x - dome.cx();
		double dz = z - dome.cz();
		float n1 = valueNoise(dome.rngSeed(), dx * 0.11D, dz * 0.11D) * 2.0F - 1.0F;
		float n2 = valueNoise(dome.rngSeed() + 777L, dx * 0.25D, dz * 0.25D) * 2.0F - 1.0F;
		int baseOffset = prof.hasWater() ? -3 : -2;
		float raw = baseOffset + (n1 * 0.72F + n2 * 0.28F) * prof.reliefAmp();
		if (dome.family() == Family.OCEAN || dome.family() == Family.WARM_OCEAN || dome.family() == Family.FROZEN_OCEAN) {
			raw = -5.0F + n1 * 1.4F;
		} else if (dome.family() == Family.RIVER || dome.family() == Family.FROZEN_RIVER) {
			float channel = Math.abs((float) dx) < 4.5F ? -2.4F : 0.8F;
			raw = -2.0F + channel + n1 * 0.8F;
		} else if (dome.family() == Family.SWAMP || dome.family() == Family.MANGROVE) {
			raw = -2.3F + n1 * 1.6F;
		}
		int maxAllowed = dome.radius() - 8;
		int minAllowed = -dome.radius() + 4;
		return dome.cy() + Mth.clamp(Math.round(raw), minAllowed, maxAllowed);
	}

	private static boolean insideInterior(final DomeSpec dome, final int x, final int y, final int z, final double pad) {
		double dx = x - dome.cx();
		double dy = y - dome.cy();
		double dz = z - dome.cz();
		double limit = dome.radius() - pad;
		return dx * dx + dy * dy + dz * dz <= limit * limit;
	}

	private static void setIfInChunk(
		final ChunkAccess chunk,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final DomeSpec dome,
		final int x, final int y, final int z,
		final BlockState state,
		final BlockPos.MutableBlockPos cursor
	) {
		if (x < minX || x > maxX || z < minZ || z > maxZ || y < 2 || y > 253) {
			return;
		}
		if (!insideInterior(dome, x, y, z, 1.35D)) {
			return;
		}
		chunk.setBlockState(cursor.set(x, y, z), state, 0);
	}

	public static void buildDomeSlice(
		final ChunkAccess chunk,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final DomeSpec dome,
		final BlockPos.MutableBlockPos cursor
	) {
		int r = dome.radius();
		int cx = dome.cx();
		int cy = dome.cy();
		int cz = dome.cz();
		if (cx + r < minX || cx - r > maxX || cz + r < minZ || cz - r > maxZ) {
			return;
		}

		Profile prof = profileFor(dome.family());
		int waterLevel = cy - 2;
		boolean usePond = prof.hasWater();
		boolean useLava = prof.hasLava();
		double rSq = r * r;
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
		BlockState lava = Blocks.LAVA.defaultBlockState();

		// 1. Glass outer shell + interior terrain bowl + water/ice/lava + lighting
		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				int hSq = dx * dx + dz * dz;
				if (hSq > rSq) {
					continue;
				}
				int surfY = surfaceYAt(dome, prof, x, z);
				for (int y = y0; y <= y1; y++) {
					int dy = y - cy;
					double dSq = hSq + dy * dy;
					if (dSq > rSq) {
						continue;
					}
					if (dSq > innerRSq) {
						chunk.setBlockState(cursor.set(x, y, z), glass, 0);
						continue;
					}
					if (y <= surfY) {
						BlockState mat;
						if (y == surfY) {
							if (dome.family() == Family.BADLANDS) {
								mat = pickBadlandsBand(y);
							} else if (usePond && y < waterLevel) {
								mat = (dome.family() == Family.MANGROVE || dome.family() == Family.SWAMP)
									? Blocks.MUD.defaultBlockState() : Blocks.SAND.defaultBlockState();
							} else {
								mat = prof.top().defaultBlockState();
							}
						} else if (y >= surfY - 3) {
							mat = dome.family() == Family.BADLANDS ? pickBadlandsBand(y) : prof.filler().defaultBlockState();
						} else {
							mat = prof.base().defaultBlockState();
						}
						chunk.setBlockState(cursor.set(x, y, z), mat, 0);
					} else if (usePond && y <= waterLevel) {
						chunk.setBlockState(cursor.set(x, y, z), (prof.freezeWater() && y == waterLevel) ? ice : water, 0);
					} else if (useLava && y <= cy - 3) {
						chunk.setBlockState(cursor.set(x, y, z), lava, 0);
					} else {
						chunk.setBlockState(cursor.set(x, y, z), air, 0);
					}
				}
			}
		}

		// 2. Subtle rim lighting inside the glass dome (4 cardinal points at equator + center crown lantern)
		BlockState lightState = prof.light().defaultBlockState();
		int rimOffset = Math.max(4, r - 2);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, cx + rimOffset, cy + 1, cz, lightState, cursor);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, cx - rimOffset, cy + 1, cz, lightState, cursor);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, cx, cy + 1, cz + rimOffset, lightState, cursor);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, cx, cy + 1, cz - rimOffset, lightState, cursor);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, cx, cy + r - 2, cz, lightState, cursor);

		// 3. Deterministic trees / giant fungi / spikes / bamboo / chorus / basalt columns
		long[] tRng = {mix(dome.rngSeed() ^ 0x72EE5F00L)};
		int treeSpan = Math.max(4, r - 5);
		for (int i = 0; i < prof.treeCount(); i++) {
			int tx = cx + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
			int tz = cz + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
			if (Math.hypot(tx - cx, tz - cz) > r - 4.5D) {
				continue;
			}
			int ty = surfaceYAt(dome, prof, tx, tz) + 1;
			if (usePond && ty <= waterLevel && dome.family() != Family.MANGROVE) {
				continue;
			}
			if (useLava && ty <= cy - 2) {
				continue;
			}
			placeDomeStructure(chunk, minX, maxX, minZ, maxZ, dome, tx, ty, tz, tRng, cursor);
		}

		// 4. Special terrain props: Ice Spikes, Dripstone stalactites/stalagmites, Basalt columns, Coral reefs
		if (dome.family() == Family.ICE_SPIKES) {
			for (int i = 0; i < 6; i++) {
				int sx = cx + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
				int sz = cz + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
				int sy = surfaceYAt(dome, prof, sx, sz) + 1;
				int h = 4 + nextInt(tRng, 6);
				for (int dy = 0; dy < h; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx, sy + dy, sz, Blocks.PACKED_ICE.defaultBlockState(), cursor);
					if (dy < h / 2) {
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx + 1, sy + dy, sz, Blocks.PACKED_ICE.defaultBlockState(), cursor);
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx - 1, sy + dy, sz, Blocks.PACKED_ICE.defaultBlockState(), cursor);
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx, sy + dy, sz + 1, Blocks.PACKED_ICE.defaultBlockState(), cursor);
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx, sy + dy, sz - 1, Blocks.PACKED_ICE.defaultBlockState(), cursor);
					}
				}
			}
		} else if (dome.family() == Family.BASALT_DELTAS) {
			for (int i = 0; i < 9; i++) {
				int bx = cx + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
				int bz = cz + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
				int by = surfaceYAt(dome, prof, bx, bz) + 1;
				int h = 2 + nextInt(tRng, 5);
				for (int dy = 0; dy < h; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, bx, by + dy, bz, Blocks.BASALT.defaultBlockState(), cursor);
				}
			}
		} else if (dome.family() == Family.WARM_OCEAN) {
			for (int i = 0; i < 8; i++) {
				int bx = cx + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
				int bz = cz + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
				int by = surfaceYAt(dome, prof, bx, bz) + 1;
				if (by >= waterLevel) {
					continue;
				}
				Block coral = CORAL_BLOCKS[nextInt(tRng, CORAL_BLOCKS.length)];
				int h = 1 + nextInt(tRng, 2);
				for (int dy = 0; dy < h && by + dy < waterLevel; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, bx, by + dy, bz, coral.defaultBlockState(), cursor);
				}
			}
		} else if (dome.family() == Family.DEEP_DARK) {
			for (int i = 0; i < 3; i++) {
				int sx = cx + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
				int sz = cz + nextInt(tRng, treeSpan * 2 + 1) - treeSpan;
				int sy = surfaceYAt(dome, prof, sx, sz) + 1;
				BlockState st = (i == 0 ? Blocks.SCULK_CATALYST : Blocks.SCULK_SENSOR).defaultBlockState();
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx, sy, sz, st, cursor);
			}
		}

		// 5. Lush surface flora (grass, ferns, flowers, mushrooms, cactus, sugar cane, kelp, seagrass, snow layers)
		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				if (dx * dx + dz * dz > (r - 2.2D) * (r - 2.2D)) {
					continue;
				}
				int surfY = surfaceYAt(dome, prof, x, z);
				int aboveY = surfY + 1;
				if (!insideInterior(dome, x, aboveY, z, 2.0D)) {
					continue;
				}
				long[] fRng = {mix(dome.rngSeed() ^ (x * 91237L) ^ (z * 49157L) ^ 0xF102A123L)};
				BlockState existing = chunk.getBlockState(cursor.set(x, aboveY, z));

				if (usePond && aboveY <= waterLevel && existing.is(Blocks.WATER)) {
					if (prof.freezeWater()) {
						continue;
					}
					int roll = nextInt(fRng, 100);
					if ((dome.family() == Family.OCEAN || dome.family() == Family.WARM_OCEAN) && roll < 22) {
						chunk.setBlockState(cursor.set(x, aboveY, z), Blocks.SEAGRASS.defaultBlockState(), 0);
					} else if ((dome.family() == Family.OCEAN || dome.family() == Family.WARM_OCEAN) && roll < 30 && aboveY < waterLevel - 1) {
						chunk.setBlockState(cursor.set(x, aboveY, z), Blocks.KELP.defaultBlockState(), 0);
					} else if ((dome.family() == Family.SWAMP || dome.family() == Family.MANGROVE) && aboveY == waterLevel && roll < 16) {
						if (insideInterior(dome, x, waterLevel + 1, z, 2.0D) && chunk.getBlockState(cursor.set(x, waterLevel + 1, z)).isAir()) {
							chunk.setBlockState(cursor.set(x, waterLevel + 1, z), Blocks.LILY_PAD.defaultBlockState(), 0);
						}
					}
					continue;
				}

				if (!existing.isAir()) {
					continue;
				}
				if (prof.snowCap() && nextInt(fRng, 100) < 65) {
					chunk.setBlockState(cursor.set(x, aboveY, z), Blocks.SNOW.defaultBlockState(), 0);
					continue;
				}
				if (nextInt(fRng, 100) >= prof.floraChancePct()) {
					continue;
				}
				placeSurfaceFlora(chunk, minX, maxX, minZ, maxZ, dome, x, aboveY, z, fRng, cursor);
			}
		}
	}

	private static BlockState pickBadlandsBand(final int y) {
		return switch (Math.floorMod(y, 6)) {
			case 0 -> Blocks.DYED_TERRACOTTA.red().defaultBlockState();
			case 1 -> Blocks.DYED_TERRACOTTA.orange().defaultBlockState();
			case 2 -> Blocks.DYED_TERRACOTTA.yellow().defaultBlockState();
			case 3 -> Blocks.TERRACOTTA.defaultBlockState();
			case 4 -> Blocks.DYED_TERRACOTTA.brown().defaultBlockState();
			default -> Blocks.DYED_TERRACOTTA.white().defaultBlockState();
		};
	}

	private static void placeDomeStructure(
		final ChunkAccess chunk,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final DomeSpec dome,
		final int x, final int y, final int z,
		final long[] rng,
		final BlockPos.MutableBlockPos cursor
	) {
		Family f = dome.family();
		switch (f) {
			case BIRCH -> placeStandardTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 4 + nextInt(rng, 2), cursor);
			case CHERRY -> placeBlossomTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4 + nextInt(rng, 2), cursor);
			case DARK_FOREST -> placeDarkOakTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, cursor);
			case PALE_GARDEN -> {
				placeDarkOakTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.PALE_OAK_LOG, Blocks.PALE_OAK_LEAVES, cursor);
				// Hang pale moss gently underneath canopy
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						if (nextInt(rng, 3) == 0) {
							setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 3, z + dz, Blocks.PALE_HANGING_MOSS.defaultBlockState(), cursor);
						}
					}
				}
			}
			case TAIGA, OLD_TAIGA, SNOWY_TAIGA -> placeSpruceTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, 5 + nextInt(rng, 3), cursor);
			case JUNGLE -> {
				placeStandardTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, 6 + nextInt(rng, 2), cursor);
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 2, y + 3, z, Blocks.VINE.defaultBlockState(), cursor);
			}
			case BAMBOO_JUNGLE -> {
				int h = 5 + nextInt(rng, 5);
				for (int dy = 0; dy < h; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.BAMBOO.defaultBlockState(), cursor);
				}
			}
			case SAVANNA -> placeAcaciaTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, cursor);
			case MANGROVE -> placeMangroveTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, rng, cursor);
			case MUSHROOM -> placeGiantMushroom(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, nextInt(rng, 2) == 0, cursor);
			case CRIMSON -> placeNetherFungus(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, true, cursor);
			case WARPED -> placeNetherFungus(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, false, cursor);
			case LUSH_CAVES -> placeStandardTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.OAK_LOG, Blocks.FLOWERING_AZALEA_LEAVES, 4, cursor);
			case END -> {
				int h = 4 + nextInt(rng, 4);
				for (int dy = 0; dy < h; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.CHORUS_PLANT.defaultBlockState(), cursor);
				}
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + h, z, Blocks.CHORUS_FLOWER.defaultBlockState(), cursor);
			}
			default -> placeStandardTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4 + nextInt(rng, 2), cursor);
		}
	}

	private static BlockState persistentLeaves(final Block leaves) {
		BlockState st = leaves.defaultBlockState();
		return st.hasProperty(LeavesBlock.PERSISTENT) ? st.setValue(LeavesBlock.PERSISTENT, true) : st;
	}

	private static void placeStandardTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final Block log, final Block leaves, final int height, final BlockPos.MutableBlockPos cursor
	) {
		BlockState logSt = log.defaultBlockState();
		BlockState leafSt = persistentLeaves(leaves);
		for (int dy = 0; dy < height; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
		}
		for (int dy = height - 2; dy <= height + 1; dy++) {
			int rad = dy <= height - 1 ? 2 : 1;
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					if (dx == 0 && dz == 0 && dy < height) {
						continue;
					}
					if (Math.abs(dx) == rad && Math.abs(dz) == rad && dy > height - 1) {
						continue;
					}
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
				}
			}
		}
	}

	private static void placeBlossomTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final Block log, final Block leaves, final int height, final BlockPos.MutableBlockPos cursor
	) {
		BlockState logSt = log.defaultBlockState();
		BlockState leafSt = persistentLeaves(leaves);
		for (int dy = 0; dy < height; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
		}
		for (int dy = height - 1; dy <= height + 1; dy++) {
			int rad = dy == height + 1 ? 1 : 2;
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					if (dx == 0 && dz == 0 && dy < height) continue;
					if (Math.abs(dx) == 2 && Math.abs(dz) == 2 && dy == height) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
				}
			}
		}
	}

	private static void placeDarkOakTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final Block log, final Block leaves, final BlockPos.MutableBlockPos cursor
	) {
		BlockState logSt = log.defaultBlockState();
		BlockState leafSt = persistentLeaves(leaves);
		for (int dy = 0; dy < 5; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 1, y + dy, z, logSt, cursor);
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z + 1, logSt, cursor);
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 1, y + dy, z + 1, logSt, cursor);
		}
		for (int dy = 4; dy <= 6; dy++) {
			int rad = dy == 6 ? 1 : 2;
			for (int dx = -rad; dx <= rad + 1; dx++) {
				for (int dz = -rad; dz <= rad + 1; dz++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
				}
			}
		}
	}

	private static void placeSpruceTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final int height, final BlockPos.MutableBlockPos cursor
	) {
		BlockState logSt = Blocks.SPRUCE_LOG.defaultBlockState();
		BlockState leafSt = persistentLeaves(Blocks.SPRUCE_LEAVES);
		for (int dy = 0; dy < height; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
		}
		for (int dy = 2; dy <= height; dy++) {
			int rad = Math.max(0, 2 - (dy - 2) / 2);
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					if (dx == 0 && dz == 0 && dy < height) continue;
					if (rad > 0 && Math.abs(dx) == rad && Math.abs(dz) == rad) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
				}
			}
		}
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + height + 1, z, leafSt, cursor);
	}

	private static void placeAcaciaTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final BlockPos.MutableBlockPos cursor
	) {
		BlockState logSt = Blocks.ACACIA_LOG.defaultBlockState();
		BlockState leafSt = persistentLeaves(Blocks.ACACIA_LEAVES);
		for (int dy = 0; dy < 3; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
		}
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 1, y + 3, z, logSt, cursor);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 2, y + 4, z, logSt, cursor);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 2 + dx, y + 5, z + dz, leafSt, cursor);
			}
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 2 + dx, y + 6, z + dz, leafSt, cursor);
			}
		}
	}

	private static void placeMangroveTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final long[] rng, final BlockPos.MutableBlockPos cursor
	) {
		BlockState roots = Blocks.MANGROVE_ROOTS.defaultBlockState();
		BlockState logSt = Blocks.MANGROVE_LOG.defaultBlockState();
		BlockState leafSt = persistentLeaves(Blocks.MANGROVE_LEAVES);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (Math.abs(dx) + Math.abs(dz) == 1) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y, z + dz, roots, cursor);
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 1, z + dz, roots, cursor);
				}
			}
		}
		for (int dy = 2; dy <= 5; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
		}
		for (int dy = 4; dy <= 6; dy++) {
			int rad = dy == 6 ? 1 : 2;
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
				}
			}
		}
		if (nextInt(rng, 2) == 0) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 1, y + 3, z, Blocks.MANGROVE_PROPAGULE.defaultBlockState(), cursor);
		}
	}

	private static void placeGiantMushroom(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final boolean red, final BlockPos.MutableBlockPos cursor
	) {
		BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState();
		BlockState cap = (red ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK).defaultBlockState();
		for (int dy = 0; dy < 4; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, stem, cursor);
		}
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (red && Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 4, z + dz, cap, cursor);
				if (red && Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 5, z + dz, cap, cursor);
				}
			}
		}
	}

	private static void placeNetherFungus(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final boolean crimson, final BlockPos.MutableBlockPos cursor
	) {
		BlockState stem = (crimson ? Blocks.CRIMSON_STEM : Blocks.WARPED_STEM).defaultBlockState();
		BlockState wart = (crimson ? Blocks.NETHER_WART_BLOCK : Blocks.WARPED_WART_BLOCK).defaultBlockState();
		for (int dy = 0; dy < 5; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, stem, cursor);
		}
		for (int dy = 3; dy <= 5; dy++) {
			int rad = dy == 5 ? 1 : 2;
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					if (dx == 0 && dz == 0 && dy < 5) continue;
					if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, wart, cursor);
				}
			}
		}
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 1, y + 3, z, Blocks.SHROOMLIGHT.defaultBlockState(), cursor);
	}

	private static void placeSurfaceFlora(
		final ChunkAccess chunk,
		final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final long[] rng, final BlockPos.MutableBlockPos cursor
	) {
		switch (dome.family()) {
			case DESERT -> {
				if (nextInt(rng, 5) == 0) {
					int h = 1 + nextInt(rng, 3);
					for (int dy = 0; dy < h; dy++) {
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.CACTUS.defaultBlockState(), cursor);
					}
				} else {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.DEAD_BUSH.defaultBlockState(), cursor);
				}
			}
			case BADLANDS -> setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
				(nextInt(rng, 4) == 0 ? Blocks.CACTUS : Blocks.DEAD_BUSH).defaultBlockState(), cursor);
			case SUNFLOWER -> {
				if (nextInt(rng, 3) == 0) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.SUNFLOWER.defaultBlockState(), cursor);
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + 1, z,
						Blocks.SUNFLOWER.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), cursor);
				} else {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.SHORT_GRASS.defaultBlockState(), cursor);
				}
			}
			case FLOWER_FOREST, MEADOW -> {
				Block fl = nextInt(rng, 3) == 0 ? Blocks.SHORT_GRASS : FLOWER_FOREST_FLOWERS[nextInt(rng, FLOWER_FOREST_FLOWERS.length)];
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			case CHERRY -> {
				BlockState st = (nextInt(rng, 3) == 0 ? Blocks.SHORT_GRASS : Blocks.PINK_PETALS).defaultBlockState();
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, st, cursor);
			}
			case PALE_GARDEN -> setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
				(nextInt(rng, 2) == 0 ? Blocks.PALE_MOSS_CARPET : Blocks.SHORT_GRASS).defaultBlockState(), cursor);
			case TAIGA, OLD_TAIGA, SNOWY_TAIGA -> {
				int r = nextInt(rng, 6);
				Block fl = r == 0 ? Blocks.SWEET_BERRY_BUSH : (r <= 2 ? Blocks.FERN : Blocks.SHORT_GRASS);
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			case BAMBOO_JUNGLE -> {
				if (nextInt(rng, 3) == 0) {
					int h = 3 + nextInt(rng, 6);
					for (int dy = 0; dy < h; dy++) {
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.BAMBOO.defaultBlockState(), cursor);
					}
				} else {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.FERN.defaultBlockState(), cursor);
				}
			}
			case SWAMP -> {
				int r = nextInt(rng, 6);
				Block fl = r == 0 ? Blocks.BLUE_ORCHID : (r == 1 ? Blocks.FIREFLY_BUSH : Blocks.SHORT_GRASS);
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			case MUSHROOM -> setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
				(nextInt(rng, 2) == 0 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState(), cursor);
			case LUSH_CAVES -> {
				int r = nextInt(rng, 5);
				Block fl = r == 0 ? Blocks.MOSS_CARPET : (r == 1 ? Blocks.BIG_DRIPLEAF : (r == 2 ? Blocks.SMALL_DRIPLEAF : Blocks.SHORT_GRASS));
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			case DRIPSTONE_CAVES -> {
				if (nextInt(rng, 3) == 0) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
						Blocks.POINTED_DRIPSTONE.defaultBlockState(), cursor);
				}
			}
			case DEEP_DARK -> {
				if (nextInt(rng, 4) == 0) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.SCULK_VEIN.defaultBlockState(), cursor);
				}
			}
			case CRIMSON -> setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
				(nextInt(rng, 3) == 0 ? Blocks.CRIMSON_FUNGUS : Blocks.CRIMSON_ROOTS).defaultBlockState(), cursor);
			case WARPED -> setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
				(nextInt(rng, 3) == 0 ? Blocks.WARPED_FUNGUS : Blocks.WARPED_ROOTS).defaultBlockState(), cursor);
			case SOUL_VALLEY -> setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
				Blocks.CRIMSON_ROOTS.defaultBlockState(), cursor);
			case BASALT_DELTAS -> setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
				Blocks.MAGMA_BLOCK.defaultBlockState(), cursor);
			case END -> {
				if (nextInt(rng, 5) == 0) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.CHORUS_PLANT.defaultBlockState(), cursor);
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + 1, z, Blocks.CHORUS_FLOWER.defaultBlockState(), cursor);
				}
			}
			case BEACH, RIVER -> {
				if (nextInt(rng, 4) == 0) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.SUGAR_CANE.defaultBlockState(), cursor);
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + 1, z, Blocks.SUGAR_CANE.defaultBlockState(), cursor);
				}
			}
			case PLAINS, FOREST, BIRCH, DARK_FOREST, JUNGLE, SAVANNA -> {
				int r = nextInt(rng, 5);
				Block fl = r == 0 ? PLAINS_FLOWERS[nextInt(rng, PLAINS_FLOWERS.length)] : (r == 1 ? Blocks.FERN : Blocks.SHORT_GRASS);
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			default -> {
			}
		}
	}

	/**
	 * Spawns 3..5 authentic non-hostile mobs (plus Slimes inside swamp/mangrove_swamp domes!)
	 * inside a newly loaded glass biodome.
	 */
	public static int populateDomeMobs(final ServerLevel level, final DomeSpec dome) {
		List<EntityType<?>> landPool = new ArrayList<>();
		List<EntityType<?>> waterPool = new ArrayList<>();
		List<EntityType<?>> ambientPool = new ArrayList<>();

		for (Weighted<MobSpawnSettings.SpawnerData> w : filterSpawns(dome.biome(), MobCategory.CREATURE).unwrap()) {
			landPool.add(w.value().type());
		}
		for (Weighted<MobSpawnSettings.SpawnerData> w : filterSpawns(dome.biome(), MobCategory.AMBIENT).unwrap()) {
			ambientPool.add(w.value().type());
		}
		for (MobCategory wc : new MobCategory[]{MobCategory.WATER_CREATURE, MobCategory.WATER_AMBIENT, MobCategory.AXOLOTLS, MobCategory.UNDERGROUND_WATER_CREATURE}) {
			for (Weighted<MobSpawnSettings.SpawnerData> w : filterSpawns(dome.biome(), wc).unwrap()) {
				waterPool.add(w.value().type());
			}
		}
		// Swamp slimes allowed explicitly!
		if (isSwampBiome(dome.biomeId())) {
			landPool.add(EntityTypes.SLIME);
			landPool.add(EntityTypes.FROG);
		}
		// Curated fallback entries for biomes with sparse/no passive lists in vanilla data
		if (landPool.isEmpty() && waterPool.isEmpty() && ambientPool.isEmpty()) {
			addCuratedFallback(dome.family(), landPool, waterPool);
		}

		int spawned = 0;
		// Guarantee at least 1 Slime + 1 Frog in swamp domes
		if (isSwampBiome(dome.biomeId())) {
			if (spawnSingleInDome(level, dome, EntityTypes.SLIME, false)) spawned++;
			if (spawnSingleInDome(level, dome, EntityTypes.FROG, false)) spawned++;
		}

		int desired = 3 + level.getRandom().nextInt(3);
		for (int attempt = 0; attempt < 16 && spawned < desired; attempt++) {
			EntityType<?> pick = null;
			boolean aquatic = false;
			if (!waterPool.isEmpty() && (landPool.isEmpty() || level.getRandom().nextInt(3) == 0)) {
				pick = waterPool.get(level.getRandom().nextInt(waterPool.size()));
				aquatic = true;
			} else if (!landPool.isEmpty()) {
				pick = landPool.get(level.getRandom().nextInt(landPool.size()));
			} else if (!ambientPool.isEmpty()) {
				pick = ambientPool.get(level.getRandom().nextInt(ambientPool.size()));
			}
			if (pick == null) {
				break;
			}
			if (spawnSingleInDome(level, dome, pick, aquatic)) {
				spawned++;
			}
		}
		return spawned;
	}

	private static void addCuratedFallback(final Family f, final List<EntityType<?>> land, final List<EntityType<?>> water) {
		switch (f) {
			case MUSHROOM -> land.add(EntityTypes.MOOSHROOM);
			case CHERRY -> { land.add(EntityTypes.SHEEP); land.add(EntityTypes.PIG); land.add(EntityTypes.BEE); }
			case JUNGLE, BAMBOO_JUNGLE -> { land.add(EntityTypes.PARROT); land.add(EntityTypes.PANDA); land.add(EntityTypes.OCELOT); }
			case DESERT -> { land.add(EntityTypes.RABBIT); land.add(EntityTypes.CAMEL); }
			case SNOWY_PLAINS, ICE_SPIKES -> { land.add(EntityTypes.RABBIT); land.add(EntityTypes.POLAR_BEAR); }
			case PEAKS -> land.add(EntityTypes.GOAT);
			case SAVANNA -> { land.add(EntityTypes.HORSE); land.add(EntityTypes.ARMADILLO); land.add(EntityTypes.LLAMA); }
			case TAIGA, OLD_TAIGA, SNOWY_TAIGA -> { land.add(EntityTypes.FOX); land.add(EntityTypes.WOLF); }
			case LUSH_CAVES -> { water.add(EntityTypes.AXOLOTL); water.add(EntityTypes.GLOW_SQUID); }
			case WARM_OCEAN -> { water.add(EntityTypes.TROPICAL_FISH); water.add(EntityTypes.PUFFERFISH); water.add(EntityTypes.TURTLE); }
			case OCEAN, FROZEN_OCEAN, RIVER -> { water.add(EntityTypes.COD); water.add(EntityTypes.SALMON); }
			case SWAMP, MANGROVE -> { land.add(EntityTypes.FROG); land.add(EntityTypes.SLIME); }
			default -> {
				// Leave nether/deep_dark/end/pale_garden peacefully empty for now (hostile biomes planned separately!)
			}
		}
	}

	private static boolean spawnSingleInDome(
		final ServerLevel level,
		final DomeSpec dome,
		final EntityType<?> type,
		final boolean aquatic
	) {
		int span = Math.max(3, dome.radius() - 5);
		for (int t = 0; t < 10; t++) {
			int x = dome.cx() + level.getRandom().nextInt(span * 2 + 1) - span;
			int z = dome.cz() + level.getRandom().nextInt(span * 2 + 1) - span;
			var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
			if (chunk == null) {
				continue;
			}
			for (int y = dome.cy() + dome.radius() - 4; y >= dome.cy() - dome.radius() + 3; y--) {
				BlockPos pos = new BlockPos(x, y, z);
				BlockState st = chunk.getBlockState(pos);
				BlockState below = chunk.getBlockState(pos.below());
				if (aquatic) {
					if (st.is(Blocks.WATER) && insideInterior(dome, x, y, z, 2.5D)) {
						return instantiateMob(level, type, x + 0.5D, y, z + 0.5D);
					}
				} else {
					if (st.isAir() && !below.isAir() && !below.is(Blocks.WATER) && !below.is(Blocks.LAVA)
						&& !below.is(Blocks.GLASS) && !below.getCollisionShape(level, pos.below()).isEmpty()
						&& insideInterior(dome, x, y, z, 2.5D)) {
						return instantiateMob(level, type, x + 0.5D, y, z + 0.5D);
					}
				}
			}
		}
		return false;
	}

	private static boolean instantiateMob(final ServerLevel level, final EntityType<?> type, final double x, final double y, final double z) {
		var entity = type.create(level, EntitySpawnReason.CHUNK_GENERATION);
		if (!(entity instanceof Mob mob)) {
			if (entity != null) entity.discard();
			return false;
		}
		if (mob instanceof Slime slime) {
			slime.setSize(1 + level.getRandom().nextInt(2), true);
		}
		mob.setPos(x, y, z);
		mob.setYRot(level.getRandom().nextFloat() * 360.0F);
		if (!(mob instanceof AbstractFish) && !(mob instanceof WaterAnimal)) {
			mob.setPersistenceRequired();
		}
		return level.addFreshEntity(mob);
	}
}
