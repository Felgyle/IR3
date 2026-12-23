package com.felgyle.ir.space;

import java.util.ArrayList;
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
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jspecify.annotations.Nullable;

/**
 * Generates natural Glass Biome Spheres covering ALL registered vanilla & modded biomes:
 * - Organic 3-octave terrain bowls with natural shoreline blending and undulating Badlands strata
 * - Spacing-enforced, rounded Minecraft-authentic trees & flora obeying strict placement rules
 *   (no popping cacti, sugar cane only next to water, full kelp columns, directed vines, safe double plants)
 * - Carved 3D Cave Biomes (Lush Caves, Dripstone Caves, Deep Dark, modded caves): genuinely DARK
 *   with overhanging rock arches, pillars, stalactites/stalagmites, and MONSTERS spawning inside!
 * - Ocean Biomes with varied water fill levels (shallow lagoon, classic half-sphere, deep abyssal orb)
 * - Swamps guaranteed to generate Slimes (+ Frogs)
 * - Invisible Blocks.LIGHT (air & waterlogged) lights non-cave spheres brightly with ZERO visible lamps!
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
		boolean hasWater,
		boolean freezeWater,
		boolean hasLava,
		boolean snowCap,
		float reliefAmp,
		int maxTrees,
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

	private static final BlockState INVISIBLE_LIGHT = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);
	private static final BlockState INVISIBLE_WATER_LIGHT = Blocks.LIGHT.defaultBlockState()
		.setValue(LightBlock.LEVEL, 14)
		.setValue(LightBlock.WATERLOGGED, true);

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
		return Math.floorMod((int) (mix(s[0] += 0x9e3779b97f4a7c15L) >>> 16), bound);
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
		if (!SpaceConfig.get().enableBiomeDomes || biomes.isEmpty()) {
			return null;
		}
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

	public static boolean isHostileAllowedInDome(final Identifier biomeId, final EntityType<?> type) {
		if (type == EntityTypes.SLIME && isSwampBiome(biomeId)) {
			return true;
		}
		if (isCaveBiome(biomeId)) {
			return type == EntityTypes.ZOMBIE
				|| type == EntityTypes.SKELETON
				|| type == EntityTypes.CREEPER
				|| type == EntityTypes.SPIDER
				|| type == EntityTypes.CAVE_SPIDER
				|| type == EntityTypes.ENDERMAN
				|| type == EntityTypes.WITCH;
		}
		return false;
	}

	public static WeightedList<MobSpawnSettings.SpawnerData> filterSpawns(
		final Holder<Biome> biome,
		final MobCategory category
	) {
		Identifier id = biome.unwrapKey().map(k -> k.identifier()).orElse(SpaceDimensions.SPACE_BIOME.identifier());
		if (category == MobCategory.MONSTER) {
			if (isSwampBiome(id)) {
				return WeightedList.of(new MobSpawnSettings.SpawnerData(EntityTypes.SLIME, ConstantInt.of(2)));
			}
			if (isCaveBiome(id)) {
				return WeightedList.of(
					new MobSpawnSettings.SpawnerData(EntityTypes.ZOMBIE, ConstantInt.of(2)),
					new MobSpawnSettings.SpawnerData(EntityTypes.SKELETON, ConstantInt.of(2)),
					new MobSpawnSettings.SpawnerData(EntityTypes.SPIDER, ConstantInt.of(2)),
					new MobSpawnSettings.SpawnerData(EntityTypes.CREEPER, ConstantInt.of(1)),
					new MobSpawnSettings.SpawnerData(EntityTypes.CAVE_SPIDER, ConstantInt.of(1))
				);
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
		float temp = biome.getBaseTemperature();
		if (temp <= 0.1F) return Family.SNOWY_PLAINS;
		if (temp >= 1.5F) return biome.hasPrecipitation() ? Family.JUNGLE : Family.DESERT;
		if (temp >= 1.0F) return Family.SAVANNA;
		return Family.FOREST;
	}

	private static Profile profileFor(final Family f) {
		return switch (f) {
			case PLAINS -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.0F, 2, 28);
			case SUNFLOWER -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 1.8F, 0, 38);
			case MEADOW -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.8F, 1, 44);
			case FOREST -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.5F, 5, 30);
			case FLOWER_FOREST -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.5F, 4, 52);
			case BIRCH -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.3F, 5, 28);
			case DARK_FOREST -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.3F, 5, 26);
			case PALE_GARDEN -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.5F, 5, 30);
			case CHERRY -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.7F, 4, 46);
			case TAIGA -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.8F, 5, 28);
			case OLD_TAIGA -> new Profile(Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.STONE, false, false, false, false, 3.0F, 5, 24);
			case SNOWY_TAIGA -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, true, false, true, 2.8F, 5, 10);
			case JUNGLE -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, true, false, false, false, 2.6F, 5, 42);
			case BAMBOO_JUNGLE -> new Profile(Blocks.PODZOL, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.2F, 2, 42);
			case SAVANNA -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.1F, 3, 24);
			case DESERT -> new Profile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, false, false, false, false, 2.2F, 0, 10);
			case BADLANDS -> new Profile(Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.orange(), false, false, false, false, 3.4F, 0, 8);
			case SWAMP -> new Profile(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, true, false, false, false, 1.5F, 4, 34);
			case MANGROVE -> new Profile(Blocks.MUD, Blocks.MUD, Blocks.STONE, true, false, false, false, 1.5F, 4, 24);
			case MUSHROOM -> new Profile(Blocks.MYCELIUM, Blocks.DIRT, Blocks.STONE, false, false, false, false, 2.3F, 4, 22);
			case SNOWY_PLAINS -> new Profile(Blocks.SNOW_BLOCK, Blocks.DIRT, Blocks.STONE, false, true, false, true, 2.0F, 0, 0);
			case ICE_SPIKES -> new Profile(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE, false, true, false, true, 1.9F, 0, 0);
			case PEAKS -> new Profile(Blocks.STONE, Blocks.CALCITE, Blocks.DEEPSLATE, false, true, false, true, 4.4F, 0, 0);
			case STONY_SHORE -> new Profile(Blocks.STONE, Blocks.GRAVEL, Blocks.DEEPSLATE, true, false, false, false, 2.4F, 0, 0);
			case BEACH -> new Profile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, true, false, false, false, 1.5F, 0, 10);
			case RIVER -> new Profile(Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.STONE, true, false, false, false, 1.7F, 1, 22);
			case FROZEN_RIVER -> new Profile(Blocks.SNOW_BLOCK, Blocks.GRAVEL, Blocks.STONE, true, true, false, true, 1.7F, 0, 0);
			case OCEAN -> new Profile(Blocks.GRAVEL, Blocks.SAND, Blocks.STONE, true, false, false, false, 2.0F, 0, 32);
			case WARM_OCEAN -> new Profile(Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, true, false, false, false, 2.0F, 0, 38);
			case FROZEN_OCEAN -> new Profile(Blocks.GRAVEL, Blocks.PACKED_ICE, Blocks.STONE, true, true, false, true, 1.8F, 0, 10);
			case LUSH_CAVES -> new Profile(Blocks.MOSS_BLOCK, Blocks.CLAY, Blocks.STONE, false, false, false, false, 2.2F, 0, 42);
			case DRIPSTONE_CAVES -> new Profile(Blocks.DRIPSTONE_BLOCK, Blocks.STONE, Blocks.DEEPSLATE, false, false, false, false, 2.4F, 0, 16);
			case DEEP_DARK -> new Profile(Blocks.SCULK, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, false, false, false, false, 2.2F, 0, 18);
			case NETHER_WASTES -> new Profile(Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, true, false, 2.5F, 0, 8);
			case CRIMSON -> new Profile(Blocks.CRIMSON_NYLIUM, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, false, false, 2.3F, 4, 28);
			case WARPED -> new Profile(Blocks.WARPED_NYLIUM, Blocks.NETHERRACK, Blocks.NETHERRACK, false, false, false, false, 2.3F, 4, 28);
			case SOUL_VALLEY -> new Profile(Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.BASALT, false, false, false, false, 2.5F, 0, 10);
			case BASALT_DELTAS -> new Profile(Blocks.BASALT, Blocks.BLACKSTONE, Blocks.POLISHED_BASALT, false, false, true, false, 2.9F, 0, 10);
			case END -> new Profile(Blocks.END_STONE, Blocks.END_STONE, Blocks.END_STONE, false, false, false, false, 2.3F, 3, 14);
		};
	}

	/**
	 * Deterministic ocean fill level: shallow lagoon (~25-35%), half sphere (~48-56%), or deep full orb (~72-86%)!
	 */
	public static int oceanWaterLevel(final DomeSpec dome) {
		long[] rng = {mix(dome.rngSeed() ^ 0x0CE4F111L)};
		int bucket = nextInt(rng, 3);
		int r = dome.radius();
		return switch (bucket) {
			case 0 -> dome.cy() - Math.round(r * 0.28F); // Shallow lagoon
			case 1 -> dome.cy() + Math.round(r * 0.04F); // Classic half-sphere ocean
			default -> dome.cy() + Math.round(r * 0.44F); // Deep nearly-full aquarium orb!
		};
	}

	private static float hash2D(final long seed, final int x, final int z) {
		long h = mix(seed ^ (x * 0x9e3779b97f4a7c15L) ^ (z * 0xbf58476d1ce4e5b9L));
		return ((h >>> 40) & 0xFFFFFF) / (float) 0xFFFFFF;
	}

	private static float hash3D(final long seed, final int x, final int y, final int z) {
		long h = mix(seed ^ (x * 0x9e3779b97f4a7c15L) ^ (y * 0x94d049bb133111ebL) ^ (z * 0xbf58476d1ce4e5b9L));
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

	private static float valueNoise3D(final long seed, final double x, final double y, final double z) {
		int ix = Mth.floor(x);
		int iy = Mth.floor(y);
		int iz = Mth.floor(z);
		float fx = (float) (x - ix);
		float fy = (float) (y - iy);
		float fz = (float) (z - iz);
		float sx = fx * fx * (3.0F - 2.0F * fx);
		float sy = fy * fy * (3.0F - 2.0F * fy);
		float sz = fz * fz * (3.0F - 2.0F * fz);
		float c000 = hash3D(seed, ix, iy, iz);
		float c100 = hash3D(seed, ix + 1, iy, iz);
		float c010 = hash3D(seed, ix, iy + 1, iz);
		float c110 = hash3D(seed, ix + 1, iy + 1, iz);
		float c001 = hash3D(seed, ix, iy, iz + 1);
		float c101 = hash3D(seed, ix + 1, iy, iz + 1);
		float c011 = hash3D(seed, ix, iy + 1, iz + 1);
		float c111 = hash3D(seed, ix + 1, iy + 1, iz + 1);
		float x00 = Mth.lerp(sx, c000, c100);
		float x10 = Mth.lerp(sx, c010, c110);
		float x01 = Mth.lerp(sx, c001, c101);
		float x11 = Mth.lerp(sx, c011, c111);
		return Mth.lerp(sz, Mth.lerp(sy, x00, x10), Mth.lerp(sy, x01, x11));
	}

	private static boolean isAirOrLight(final BlockState st) {
		return st.isAir() || st.is(Blocks.LIGHT);
	}

	private static int surfaceYAt(final DomeSpec dome, final Profile prof, final int x, final int z) {
		double dx = x - dome.cx();
		double dz = z - dome.cz();
		double radial = Math.hypot(dx, dz) / Math.max(1.0D, dome.radius());
		float edgeFade = (float) Mth.clamp(1.0D - Math.max(0.0D, radial - 0.55D) * 1.4D, 0.25D, 1.0D);

		float n1 = valueNoise(dome.rngSeed(), dx * 0.065D, dz * 0.065D) * 2.0F - 1.0F;
		float n2 = valueNoise(dome.rngSeed() + 777L, dx * 0.145D, dz * 0.145D) * 2.0F - 1.0F;
		float n3 = valueNoise(dome.rngSeed() + 1999L, dx * 0.29D, dz * 0.29D) * 2.0F - 1.0F;
		float combined = (n1 * 0.60F + n2 * 0.28F + n3 * 0.12F) * prof.reliefAmp() * edgeFade;

		int baseOffset = prof.hasWater() ? -3 : -2;
		float raw = baseOffset + combined;
		if (isOceanFamily(dome.family())) {
			raw = -dome.radius() * 0.42F + n1 * 2.2F + n2 * 0.9F;
		} else if (dome.family() == Family.RIVER || dome.family() == Family.FROZEN_RIVER) {
			double bend = Math.sin(dz * 0.14D + dome.rngSeed() * 0.001D) * 3.5D;
			double channelDist = Math.abs(dx - bend);
			float channel = channelDist < 4.5D ? -3.4F : (channelDist < 6.5D ? -1.0F : 1.0F);
			raw = -1.6F + channel + combined * 0.45F;
		} else if (dome.family() == Family.SWAMP || dome.family() == Family.MANGROVE) {
			raw = -2.2F + combined * 0.85F;
		} else if (dome.family() == Family.BEACH) {
			raw = -1.8F + (float) (dx / dome.radius()) * 2.4F + combined * 0.5F;
		}
		int maxAllowed = isOceanFamily(dome.family()) ? -2 : dome.radius() - 9;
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

	private static BlockState getSafeState(
		final ChunkAccess chunk,
		final int minX, final int maxX,
		final int minZ, final int maxZ,
		final int x, final int y, final int z,
		final BlockPos.MutableBlockPos cursor
	) {
		if (x < minX || x > maxX || z < minZ || z > maxZ || y < 0 || y > 255) {
			return Blocks.AIR.defaultBlockState();
		}
		return chunk.getBlockState(cursor.set(x, y, z));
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
		if (isCaveFamily(dome.family())) {
			buildCarvedCaveDome(chunk, minX, maxX, minZ, maxZ, dome, cursor);
			return;
		}

		Profile prof = profileFor(dome.family());
		int waterLevel = isOceanFamily(dome.family()) ? oceanWaterLevel(dome) : (cy - 2);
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

		// 1. Clear Glass shell + stratified organic terrain + water/ice/lava + INVISIBLE lighting!
		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				int hSq = dx * dx + dz * dz;
				if (hSq > rSq) {
					continue;
				}
				int surfY = surfaceYAt(dome, prof, x, z);
				float badlandsShift = dome.family() == Family.BADLANDS
					? valueNoise(dome.rngSeed() + 404L, dx * 0.09D, dz * 0.09D) * 3.0F : 0.0F;
				boolean latticeXZ = Math.floorMod(x - cx, 5) == 0 && Math.floorMod(z - cz, 5) == 0;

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
						if (dome.family() == Family.BADLANDS) {
							mat = pickBadlandsBand(y + Math.round(badlandsShift));
						} else if (y == surfY) {
							if (usePond && y < waterLevel) {
								mat = (dome.family() == Family.MANGROVE || dome.family() == Family.SWAMP)
									? Blocks.MUD.defaultBlockState()
									: ((dome.family() == Family.OCEAN && ((x + z) & 3) == 0) ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState());
							} else if (usePond && y == waterLevel && dome.family() != Family.MANGROVE && dome.family() != Family.SWAMP) {
								mat = Blocks.SAND.defaultBlockState();
							} else {
								mat = prof.top().defaultBlockState();
							}
						} else if (y >= surfY - 3) {
							mat = prof.filler().defaultBlockState();
						} else {
							mat = prof.base().defaultBlockState();
						}
						chunk.setBlockState(cursor.set(x, y, z), mat, 0);
					} else if (usePond && y <= waterLevel) {
						if (prof.freezeWater() && y == waterLevel) {
							chunk.setBlockState(cursor.set(x, y, z), ice, 0);
						} else {
							boolean wantLight = latticeXZ && Math.floorMod(y - cy, 6) == 0 && y < waterLevel;
							chunk.setBlockState(cursor.set(x, y, z), wantLight ? INVISIBLE_WATER_LIGHT : water, 0);
						}
					} else if (useLava && y <= cy - 4) {
						chunk.setBlockState(cursor.set(x, y, z), lava, 0);
					} else {
						// Invisible light lattice keeps non-cave spheres sunlit-bright with ZERO visible lamps!
						boolean wantLight = latticeXZ && Math.floorMod(y - cy, 5) == 0 && insideInterior(dome, x, y, z, 2.1D);
						chunk.setBlockState(cursor.set(x, y, z), wantLight ? INVISIBLE_LIGHT : air, 0);
					}
				}
			}
		}

		// 2. Natural terrain props (Ice Spikes, Basalt Columns, Coral Reefs, Frozen Ocean mini-icebergs)
		long[] tRng = {mix(dome.rngSeed() ^ 0x72EE5F00L)};
		int propSpan = Math.max(4, r - 6);
		if (dome.family() == Family.ICE_SPIKES) {
			for (int i = 0; i < 6; i++) {
				int sx = cx + nextInt(tRng, propSpan * 2 + 1) - propSpan;
				int sz = cz + nextInt(tRng, propSpan * 2 + 1) - propSpan;
				int sy = surfaceYAt(dome, prof, sx, sz) + 1;
				int h = 5 + nextInt(tRng, 7);
				for (int dy = 0; dy < h; dy++) {
					BlockState iceMat = (dy > h - 3 ? Blocks.PACKED_ICE : Blocks.BLUE_ICE).defaultBlockState();
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx, sy + dy, sz, iceMat, cursor);
					if (dy < h / 3) {
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx + 1, sy + dy, sz, Blocks.PACKED_ICE.defaultBlockState(), cursor);
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx - 1, sy + dy, sz, Blocks.PACKED_ICE.defaultBlockState(), cursor);
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx, sy + dy, sz + 1, Blocks.PACKED_ICE.defaultBlockState(), cursor);
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, sx, sy + dy, sz - 1, Blocks.PACKED_ICE.defaultBlockState(), cursor);
					}
				}
			}
		} else if (dome.family() == Family.BASALT_DELTAS) {
			for (int i = 0; i < 10; i++) {
				int bx = cx + nextInt(tRng, propSpan * 2 + 1) - propSpan;
				int bz = cz + nextInt(tRng, propSpan * 2 + 1) - propSpan;
				int by = surfaceYAt(dome, prof, bx, bz) + 1;
				int h = 2 + nextInt(tRng, 6);
				for (int dy = 0; dy < h; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, bx, by + dy, bz, Blocks.BASALT.defaultBlockState(), cursor);
				}
			}
		} else if (dome.family() == Family.WARM_OCEAN) {
			for (int i = 0; i < 12; i++) {
				int bx = cx + nextInt(tRng, propSpan * 2 + 1) - propSpan;
				int bz = cz + nextInt(tRng, propSpan * 2 + 1) - propSpan;
				int by = surfaceYAt(dome, prof, bx, bz) + 1;
				if (by >= waterLevel) continue;
				Block coral = CORAL_BLOCKS[nextInt(tRng, CORAL_BLOCKS.length)];
				int h = 1 + nextInt(tRng, Math.max(1, Math.min(4, waterLevel - by)));
				for (int dy = 0; dy < h && by + dy < waterLevel; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, bx, by + dy, bz, coral.defaultBlockState(), cursor);
					if (dy > 0 && nextInt(tRng, 2) == 0) {
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, bx + 1, by + dy, bz, coral.defaultBlockState(), cursor);
					}
				}
			}
		}

		// 3. Natural spacing-enforced trees / fungi / bamboo / chorus (never overlapping, never cut by glass!)
		List<int[]> placedTrees = new ArrayList<>();
		int minTreeGap = (dome.family() == Family.DARK_FOREST || dome.family() == Family.PALE_GARDEN) ? 6 : 5;
		for (int attempt = 0; attempt < prof.maxTrees() * 8 && placedTrees.size() < prof.maxTrees(); attempt++) {
			int tx = cx + nextInt(tRng, propSpan * 2 + 1) - propSpan;
			int tz = cz + nextInt(tRng, propSpan * 2 + 1) - propSpan;
			if (Math.hypot(tx - cx, tz - cz) > r - 5.2D) {
				continue;
			}
			boolean tooClose = false;
			for (int[] p : placedTrees) {
				if (Math.hypot(tx - p[0], tz - p[1]) < minTreeGap) {
					tooClose = true;
					break;
				}
			}
			if (tooClose) continue;
			int ty = surfaceYAt(dome, prof, tx, tz) + 1;
			if (usePond && ty <= waterLevel && dome.family() != Family.MANGROVE) {
				continue;
			}
			if (useLava && ty <= cy - 3) {
				continue;
			}
			// Ensure headroom inside glass sphere for full rounded canopy
			if (!insideInterior(dome, tx, ty + 7, tz, 2.2D)) {
				continue;
			}
			placedTrees.add(new int[]{tx, tz});
			placeDomeStructure(chunk, minX, maxX, minZ, maxZ, dome, tx, ty, tz, tRng, cursor);
		}

		// 4. Strict Minecraft-valid surface flora (zero floating/popping blocks!)
		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				if (dx * dx + dz * dz > (r - 2.3D) * (r - 2.3D)) {
					continue;
				}
				int surfY = surfaceYAt(dome, prof, x, z);
				int aboveY = surfY + 1;
				if (!insideInterior(dome, x, aboveY, z, 2.0D)) {
					continue;
				}
				long[] fRng = {mix(dome.rngSeed() ^ (x * 91237L) ^ (z * 49157L) ^ 0xF102A123L)};
				BlockState existing = chunk.getBlockState(cursor.set(x, aboveY, z));
				BlockState ground = chunk.getBlockState(cursor.set(x, surfY, z));

				if (usePond && aboveY <= waterLevel && (existing.is(Blocks.WATER) || existing.is(Blocks.LIGHT))) {
					if (prof.freezeWater()) continue;
					int roll = nextInt(fRng, 100);
					if (isOceanFamily(dome.family())) {
						if (roll < 28) {
							chunk.setBlockState(cursor.set(x, aboveY, z), Blocks.SEAGRASS.defaultBlockState(), 0);
						} else if (roll < 38 && aboveY + 2 < waterLevel) {
							int maxH = Math.min(8, waterLevel - aboveY - 1);
							int kh = 2 + nextInt(fRng, Math.max(1, maxH - 1));
							for (int dy = 0; dy < kh; dy++) {
								BlockState kSt = (dy == kh - 1 ? Blocks.KELP : Blocks.KELP_PLANT).defaultBlockState();
								chunk.setBlockState(cursor.set(x, aboveY + dy, z), kSt, 0);
							}
						}
					} else if ((dome.family() == Family.SWAMP || dome.family() == Family.MANGROVE) && aboveY == waterLevel && roll < 16) {
						if (insideInterior(dome, x, waterLevel + 1, z, 2.0D) && isAirOrLight(chunk.getBlockState(cursor.set(x, waterLevel + 1, z)))) {
							chunk.setBlockState(cursor.set(x, waterLevel + 1, z), Blocks.LILY_PAD.defaultBlockState(), 0);
						}
					}
					continue;
				}

				if (!isAirOrLight(existing)) {
					continue;
				}
				if (prof.snowCap()) {
					if (ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.STONE) || ground.is(Blocks.PACKED_ICE)) {
						if (nextInt(fRng, 100) < 72) {
							chunk.setBlockState(cursor.set(x, aboveY, z), Blocks.SNOW.defaultBlockState(), 0);
						}
					}
					continue;
				}
				if (nextInt(fRng, 100) >= prof.floraChancePct()) {
					continue;
				}
				placeSurfaceFlora(chunk, minX, maxX, minZ, maxZ, dome, prof, waterLevel, x, aboveY, z, ground, fRng, cursor);
			}
		}
	}

	/**
	 * Carved, genuinely DARK 3D underground cave sphere (Lush Caves, Dripstone Caves, Deep Dark, modded caves).
	 * Features winding arches, rock pillars, overhanging ledges, stalactites/stalagmites, and monsters!
	 * Zero Blocks.LIGHT placed so caves stay naturally dark and atmospheric.
	 */
	private static void buildCarvedCaveDome(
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
		BlockState rock = switch (dome.family()) {
			case DRIPSTONE_CAVES -> Blocks.DRIPSTONE_BLOCK.defaultBlockState();
			case DEEP_DARK -> Blocks.DEEPSLATE.defaultBlockState();
			default -> Blocks.STONE.defaultBlockState();
		};
		BlockState accent = switch (dome.family()) {
			case LUSH_CAVES -> Blocks.MOSS_BLOCK.defaultBlockState();
			case DEEP_DARK -> Blocks.SCULK.defaultBlockState();
			default -> Blocks.COBBLESTONE.defaultBlockState();
		};

		// 1. Carve authentic 3D cave arches, pillars, floor ledges, and open side viewing windows!
		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				int hSq = dx * dx + dz * dz;
				if (hSq > rSq) continue;
				for (int y = y0; y <= y1; y++) {
					int dy = y - cy;
					double dSq = hSq + dy * dy;
					if (dSq > rSq) continue;
					if (dSq > innerRSq) {
						chunk.setBlockState(cursor.set(x, y, z), glass, 0);
						continue;
					}
					double distNorm = Math.sqrt(dSq) / r;
					// Normalized vertical bias: floor solid at bottom, arched roof at top, cavernous carved middle!
					double yn = (double) dy / r;
					float n1 = valueNoise3D(dome.rngSeed() + 111L, dx * 0.095D, dy * 0.115D, dz * 0.095D);
					float n2 = valueNoise3D(dome.rngSeed() + 555L, dx * 0.21D, dy * 0.21D, dz * 0.21D);
					float density = n1 * 0.72F + n2 * 0.28F;

					// Floor bowl + ceiling cap + carved horizontal chamber cavity in the middle
					double carveBoost = 0.0D;
					if (yn < -0.35D) {
						carveBoost = (-0.35D - yn) * 1.45D; // solid ground
					} else if (yn > 0.45D) {
						carveBoost = (yn - 0.45D) * 0.85D; // carved rocky ceiling overhangs
					} else if (Math.abs(yn) < 0.28D && distNorm > 0.65D) {
						carveBoost = -0.18D; // open pockets facing glass so caves look dramatic from outside!
					}
					boolean solid = (density + carveBoost) > 0.56D;
					if (solid) {
						BlockState mat = (yn < -0.25D && density > 0.64D) ? accent : rock;
						if (dome.family() == Family.LUSH_CAVES && yn > 0.30D && n2 > 0.58F) {
							mat = Blocks.MOSS_BLOCK.defaultBlockState();
						} else if (dome.family() == Family.DEEP_DARK && yn < -0.20D && n2 > 0.50F) {
							mat = Blocks.SCULK.defaultBlockState();
						}
						chunk.setBlockState(cursor.set(x, y, z), mat, 0);
					} else {
						chunk.setBlockState(cursor.set(x, y, z), air, 0);
					}
				}
			}
		}

		// 2. Cave surface dressing: Dripstone stalactites/stalagmites, Lush moss/vines/dripleaf, Deep Dark sculk
		for (int x = x0; x <= x1; x++) {
			int dx = x - cx;
			for (int z = z0; z <= z1; z++) {
				int dz = z - cz;
				if (dx * dx + dz * dz > (r - 2.0D) * (r - 2.0D)) continue;
				for (int y = y0 + 1; y < y1 - 1; y++) {
					if (!insideInterior(dome, x, y, z, 1.8D)) continue;
					BlockState cur = chunk.getBlockState(cursor.set(x, y, z));
					if (!cur.isAir()) continue;
					BlockState below = chunk.getBlockState(cursor.set(x, y - 1, z));
					BlockState above = chunk.getBlockState(cursor.set(x, y + 1, z));
					long[] rng = {mix(dome.rngSeed() ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L))};

					if (dome.family() == Family.DRIPSTONE_CAVES) {
						if (!above.isAir() && !above.is(Blocks.GLASS) && !above.is(Blocks.POINTED_DRIPSTONE) && nextInt(rng, 100) < 16) {
							int len = 1 + nextInt(rng, 3);
							for (int k = 0; k < len; k++) {
								BlockState belowK = getSafeState(chunk, minX, maxX, minZ, maxZ, x, y - k, z, cursor);
								if (belowK.isAir() && insideInterior(dome, x, y - k, z, 1.8D)) {
									chunk.setBlockState(cursor.set(x, y - k, z),
										Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.DOWN), 0);
								}
							}
						} else if (!below.isAir() && !below.is(Blocks.GLASS) && !below.is(Blocks.POINTED_DRIPSTONE) && nextInt(rng, 100) < 14) {
							int len = 1 + nextInt(rng, 3);
							for (int k = 0; k < len; k++) {
								BlockState upK = getSafeState(chunk, minX, maxX, minZ, maxZ, x, y + k, z, cursor);
								if (upK.isAir() && insideInterior(dome, x, y + k, z, 1.8D)) {
									chunk.setBlockState(cursor.set(x, y + k, z),
										Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.UP), 0);
								}
							}
						}
					} else if (dome.family() == Family.LUSH_CAVES) {
						if (!above.isAir() && above.is(Blocks.MOSS_BLOCK) && nextInt(rng, 100) < 18) {
							int len = 1 + nextInt(rng, 3);
							for (int k = 0; k < len; k++) {
								if (getSafeState(chunk, minX, maxX, minZ, maxZ, x, y - k, z, cursor).isAir() && insideInterior(dome, x, y - k, z, 1.8D)) {
									chunk.setBlockState(cursor.set(x, y - k, z),
										(k == len - 1 ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState(), 0);
								}
							}
						} else if (below.is(Blocks.MOSS_BLOCK) && nextInt(rng, 100) < 30) {
							Block fl = nextInt(rng, 3) == 0 ? Blocks.MOSS_CARPET : (nextInt(rng, 2) == 0 ? Blocks.BIG_DRIPLEAF : Blocks.SHORT_GRASS);
							chunk.setBlockState(cursor.set(x, y, z), fl.defaultBlockState(), 0);
						}
					} else if (dome.family() == Family.DEEP_DARK) {
						if (below.is(Blocks.SCULK) && nextInt(rng, 100) < 8) {
							chunk.setBlockState(cursor.set(x, y, z),
								(nextInt(rng, 2) == 0 ? Blocks.SCULK_SENSOR : Blocks.SCULK_CATALYST).defaultBlockState(), 0);
						} else if (below.is(Blocks.DEEPSLATE) && nextInt(rng, 100) < 18) {
							chunk.setBlockState(cursor.set(x, y, z), Blocks.SCULK_VEIN.defaultBlockState(), 0);
						}
					}
				}
			}
		}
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
			case BIRCH -> placeRoundedTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 4 + nextInt(rng, 2), rng, cursor);
			case CHERRY -> placeBlossomTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4 + nextInt(rng, 2), rng, cursor);
			case DARK_FOREST -> placeThickTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, false, rng, cursor);
			case PALE_GARDEN -> placeThickTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.PALE_OAK_LOG, Blocks.PALE_OAK_LEAVES, true, rng, cursor);
			case TAIGA, OLD_TAIGA, SNOWY_TAIGA -> placeSpruceTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, 5 + nextInt(rng, 3), cursor);
			case JUNGLE -> {
				int h = 6 + nextInt(rng, 2);
				placeRoundedTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, h, rng, cursor);
				// Attach vines properly facing the trunk!
				BlockState vineEast = Blocks.VINE.defaultBlockState().setValue(VineBlock.WEST, true);
				for (int dy = 1; dy < h - 1; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 1, y + dy, z, vineEast, cursor);
				}
			}
			case BAMBOO_JUNGLE -> {
				int h = 5 + nextInt(rng, 5);
				for (int dy = 0; dy < h; dy++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.BAMBOO.defaultBlockState(), cursor);
				}
			}
			case SAVANNA -> placeAcaciaTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, rng, cursor);
			case MANGROVE -> placeMangroveTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, rng, cursor);
			case MUSHROOM -> placeGiantMushroom(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, nextInt(rng, 2) == 0, cursor);
			case CRIMSON -> placeNetherFungus(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, true, rng, cursor);
			case WARPED -> placeNetherFungus(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, false, rng, cursor);
			case END -> placeChorusCluster(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, rng, cursor);
			default -> placeRoundedTree(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4 + nextInt(rng, 2), rng, cursor);
		}
	}

	private static BlockState persistentLeaves(final Block leaves) {
		BlockState st = leaves.defaultBlockState();
		return st.hasProperty(LeavesBlock.PERSISTENT) ? st.setValue(LeavesBlock.PERSISTENT, true) : st;
	}

	private static void placeRoundedTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final Block log, final Block leaves, final int height, final long[] rng, final BlockPos.MutableBlockPos cursor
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
					if (dx == 0 && dz == 0 && dy < height) continue;
					if (Math.abs(dx) == rad && Math.abs(dz) == rad) {
						if (dy >= height) continue;
						if (nextInt(rng, 2) == 0) continue;
					}
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
				}
			}
		}
	}

	private static void placeBlossomTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final Block log, final Block leaves, final int height, final long[] rng, final BlockPos.MutableBlockPos cursor
	) {
		BlockState logSt = log.defaultBlockState();
		BlockState leafSt = persistentLeaves(leaves);
		for (int dy = 0; dy < height; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
		}
		int branchDir = nextInt(rng, 4);
		int bx = branchDir == 0 ? 1 : (branchDir == 1 ? -1 : 0);
		int bz = branchDir == 2 ? 1 : (branchDir == 3 ? -1 : 0);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + bx, y + height - 1, z + bz, logSt, cursor);
		for (int dy = height - 1; dy <= height + 2; dy++) {
			int rad = dy == height + 2 ? 1 : 2;
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					if (Math.abs(dx) == 2 && Math.abs(dz) == 2 && (dy > height || nextInt(rng, 2) == 0)) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
				}
			}
		}
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + bx * 2, y + height - 2, z + bz * 2, leafSt, cursor);
	}

	private static void placeThickTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final Block log, final Block leaves, final boolean paleMoss, final long[] rng, final BlockPos.MutableBlockPos cursor
	) {
		BlockState logSt = log.defaultBlockState();
		BlockState leafSt = persistentLeaves(leaves);
		for (int dy = 0; dy < 5; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 1, y + dy, z, logSt, cursor);
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z + 1, logSt, cursor);
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + 1, y + dy, z + 1, logSt, cursor);
		}
		for (int dy = 4; dy <= 7; dy++) {
			int rad = dy == 7 ? 1 : (dy == 6 ? 2 : 3);
			for (int dx = -rad; dx <= rad + 1; dx++) {
				for (int dz = -rad; dz <= rad + 1; dz++) {
					if ((dx == -rad || dx == rad + 1) && (dz == -rad || dz == rad + 1) && dy >= 5) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
					if (paleMoss && dy == 4 && nextInt(rng, 4) == 0) {
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 3, z + dz, Blocks.PALE_HANGING_MOSS.defaultBlockState(), cursor);
					}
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
		for (int dy = 2; dy <= height + 1; dy++) {
			int rad = (dy == height + 1) ? 0 : ((dy - 2) % 2 == 0 ? Math.max(1, 2 - (dy - 2) / 3) : Math.max(0, 1 - (dy - 2) / 4));
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					if (dx == 0 && dz == 0 && dy < height) continue;
					if (rad >= 2 && Math.abs(dx) == rad && Math.abs(dz) == rad) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, leafSt, cursor);
				}
			}
		}
	}

	private static void placeAcaciaTree(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final long[] rng, final BlockPos.MutableBlockPos cursor
	) {
		BlockState logSt = Blocks.ACACIA_LOG.defaultBlockState();
		BlockState leafSt = persistentLeaves(Blocks.ACACIA_LEAVES);
		int dxDir = nextInt(rng, 2) == 0 ? 1 : -1;
		int dzDir = nextInt(rng, 2) == 0 ? 1 : -1;
		for (int dy = 0; dy < 3; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, logSt, cursor);
		}
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dxDir, y + 3, z, logSt, cursor);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dxDir * 2, y + 4, z + dzDir, logSt, cursor);
		int cxTop = x + dxDir * 2;
		int czTop = z + dzDir;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, cxTop + dx, y + 5, czTop + dz, leafSt, cursor);
			}
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, cxTop + dx, y + 6, czTop + dz, leafSt, cursor);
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
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx * 2, y, z + dz * 2, roots, cursor);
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
					if (Math.abs(dx) == 2 && Math.abs(dz) == 2 && dy == 5) continue;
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
		if (red) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 3, z + dz, cap, cursor);
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 4, z + dz, cap, cursor);
				}
			}
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 5, z + dz, cap, cursor);
				}
			}
		} else {
			for (int dx = -3; dx <= 3; dx++) {
				for (int dz = -3; dz <= 3; dz++) {
					if (Math.abs(dx) == 3 && Math.abs(dz) == 3) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + 4, z + dz, cap, cursor);
				}
			}
		}
	}

	private static void placeNetherFungus(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final boolean crimson, final long[] rng, final BlockPos.MutableBlockPos cursor
	) {
		BlockState stem = (crimson ? Blocks.CRIMSON_STEM : Blocks.WARPED_STEM).defaultBlockState();
		BlockState wart = (crimson ? Blocks.NETHER_WART_BLOCK : Blocks.WARPED_WART_BLOCK).defaultBlockState();
		int h = 4 + nextInt(rng, 2);
		for (int dy = 0; dy < h; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, stem, cursor);
		}
		for (int dy = h - 2; dy <= h; dy++) {
			int rad = dy == h ? 1 : 2;
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + dx, y + dy, z + dz, wart, cursor);
				}
			}
		}
	}

	private static void placeChorusCluster(
		final ChunkAccess chunk, final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome, final int x, final int y, final int z,
		final long[] rng, final BlockPos.MutableBlockPos cursor
	) {
		int h = 3 + nextInt(rng, 3);
		for (int dy = 0; dy < h; dy++) {
			setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.CHORUS_PLANT.defaultBlockState(), cursor);
		}
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + h, z, Blocks.CHORUS_FLOWER.defaultBlockState(), cursor);
		int bx = nextInt(rng, 2) == 0 ? 1 : -1;
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + bx, y + h - 1, z, Blocks.CHORUS_PLANT.defaultBlockState(), cursor);
		setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x + bx, y + h, z, Blocks.CHORUS_FLOWER.defaultBlockState(), cursor);
	}

	private static void placeSurfaceFlora(
		final ChunkAccess chunk,
		final int minX, final int maxX, final int minZ, final int maxZ,
		final DomeSpec dome,
		final Profile prof,
		final int waterLevel,
		final int x, final int y, final int z,
		final BlockState ground,
		final long[] rng,
		final BlockPos.MutableBlockPos cursor
	) {
		switch (dome.family()) {
			case DESERT, BADLANDS -> {
				boolean onSand = ground.is(Blocks.SAND) || ground.is(Blocks.RED_SAND);
				if (onSand && nextInt(rng, 4) == 0) {
					// Strict Minecraft cactus placement: NO solid horizontal neighbors!
					boolean clear = true;
					for (Direction d : Direction.Plane.HORIZONTAL) {
						BlockState nb = getSafeState(chunk, minX, maxX, minZ, maxZ, x + d.getStepX(), y, z + d.getStepZ(), cursor);
						if (!isAirOrLight(nb)) {
							clear = false;
							break;
						}
					}
					if (clear) {
						int h = 1 + nextInt(rng, 3);
						for (int dy = 0; dy < h; dy++) {
							setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.CACTUS.defaultBlockState(), cursor);
						}
					}
				} else if (onSand || ground.is(Blocks.TERRACOTTA)) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.DEAD_BUSH.defaultBlockState(), cursor);
				}
			}
			case BEACH, RIVER -> {
				if (ground.is(Blocks.SAND) || ground.is(Blocks.GRASS_BLOCK)) {
					boolean nearWater = false;
					for (Direction d : Direction.Plane.HORIZONTAL) {
						if (getSafeState(chunk, minX, maxX, minZ, maxZ, x + d.getStepX(), y - 1, z + d.getStepZ(), cursor).is(Blocks.WATER)) {
							nearWater = true;
							break;
						}
					}
					if (nearWater && y - 1 <= waterLevel + 1) {
						int h = 1 + nextInt(rng, 3);
						for (int dy = 0; dy < h; dy++) {
							setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.SUGAR_CANE.defaultBlockState(), cursor);
						}
					} else if (ground.is(Blocks.GRASS_BLOCK)) {
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.SHORT_GRASS.defaultBlockState(), cursor);
					}
				}
			}
			case SUNFLOWER -> {
				if (!ground.is(Blocks.GRASS_BLOCK)) return;
				if (nextInt(rng, 3) == 0 && insideInterior(dome, x, y + 1, z, 2.0D)
					&& isAirOrLight(getSafeState(chunk, minX, maxX, minZ, maxZ, x, y + 1, z, cursor))) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.SUNFLOWER.defaultBlockState(), cursor);
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + 1, z,
						Blocks.SUNFLOWER.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), cursor);
				} else {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.SHORT_GRASS.defaultBlockState(), cursor);
				}
			}
			case FLOWER_FOREST, MEADOW -> {
				if (!ground.is(Blocks.GRASS_BLOCK)) return;
				Block fl = nextInt(rng, 3) == 0 ? Blocks.SHORT_GRASS : FLOWER_FOREST_FLOWERS[nextInt(rng, FLOWER_FOREST_FLOWERS.length)];
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			case CHERRY -> {
				if (!ground.is(Blocks.GRASS_BLOCK)) return;
				if (nextInt(rng, 3) == 0) {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.SHORT_GRASS.defaultBlockState(), cursor);
				} else {
					BlockState petals = Blocks.PINK_PETALS.defaultBlockState()
						.setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + nextInt(rng, 4));
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, petals, cursor);
				}
			}
			case PALE_GARDEN -> {
				if (!ground.is(Blocks.GRASS_BLOCK)) return;
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
					(nextInt(rng, 2) == 0 ? Blocks.PALE_MOSS_CARPET : Blocks.SHORT_GRASS).defaultBlockState(), cursor);
			}
			case TAIGA, OLD_TAIGA -> {
				if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.PODZOL)) return;
				int r = nextInt(rng, 6);
				Block fl = r == 0 ? Blocks.SWEET_BERRY_BUSH : (r <= 2 ? Blocks.FERN : Blocks.SHORT_GRASS);
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			case BAMBOO_JUNGLE -> {
				if (!ground.is(Blocks.PODZOL) && !ground.is(Blocks.GRASS_BLOCK)) return;
				if (nextInt(rng, 3) == 0) {
					int h = 3 + nextInt(rng, 5);
					for (int dy = 0; dy < h; dy++) {
						setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y + dy, z, Blocks.BAMBOO.defaultBlockState(), cursor);
					}
				} else {
					setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, Blocks.FERN.defaultBlockState(), cursor);
				}
			}
			case SWAMP -> {
				if (!ground.is(Blocks.GRASS_BLOCK)) return;
				int r = nextInt(rng, 6);
				Block fl = r == 0 ? Blocks.BLUE_ORCHID : (r == 1 ? Blocks.FIREFLY_BUSH : Blocks.SHORT_GRASS);
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			case MUSHROOM -> {
				if (!ground.is(Blocks.MYCELIUM)) return;
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
					(nextInt(rng, 2) == 0 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState(), cursor);
			}
			case CRIMSON -> {
				if (!ground.is(Blocks.CRIMSON_NYLIUM)) return;
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
					(nextInt(rng, 3) == 0 ? Blocks.CRIMSON_FUNGUS : Blocks.CRIMSON_ROOTS).defaultBlockState(), cursor);
			}
			case WARPED -> {
				if (!ground.is(Blocks.WARPED_NYLIUM)) return;
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z,
					(nextInt(rng, 3) == 0 ? Blocks.WARPED_FUNGUS : Blocks.WARPED_ROOTS).defaultBlockState(), cursor);
			}
			case PLAINS, FOREST, BIRCH, DARK_FOREST, JUNGLE, SAVANNA -> {
				if (!ground.is(Blocks.GRASS_BLOCK)) return;
				int r = nextInt(rng, 5);
				Block fl = r == 0 ? PLAINS_FLOWERS[nextInt(rng, PLAINS_FLOWERS.length)] : (r == 1 ? Blocks.FERN : Blocks.SHORT_GRASS);
				setIfInChunk(chunk, minX, maxX, minZ, maxZ, dome, x, y, z, fl.defaultBlockState(), cursor);
			}
			default -> {
			}
		}
	}

	/**
	 * Spawns biome-authentic mobs inside a Glass Biodome:
	 * - Swamps: GUARANTEED 2..4 Slimes (+ Frogs)!
	 * - Dark Carved Caves (Lush Caves, Dripstone Caves, Deep Dark, modded caves): 3..5 Monsters (+ Bats)!
	 * - All other surface/ocean biomes: passive/ambient/aquatic mobs only (zero hostiles!).
	 */
	public static int populateDomeMobs(final ServerLevel level, final DomeSpec dome) {
		List<EntityType<?>> landPool = new ArrayList<>();
		List<EntityType<?>> waterPool = new ArrayList<>();
		List<EntityType<?>> ambientPool = new ArrayList<>();
		List<EntityType<?>> monsterPool = new ArrayList<>();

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
		for (Weighted<MobSpawnSettings.SpawnerData> w : filterSpawns(dome.biome(), MobCategory.MONSTER).unwrap()) {
			monsterPool.add(w.value().type());
		}

		int spawned = 0;

		// 1. Swamp / Mangrove Swamp: GUARANTEED 2..4 Slimes + 1 Frog!
		if (isSwampBiome(dome.biomeId())) {
			int slimeTarget = 2 + level.getRandom().nextInt(3);
			for (int i = 0; i < slimeTarget; i++) {
				if (spawnSingleInDome(level, dome, EntityTypes.SLIME, false, 36)) spawned++;
			}
			if (spawnSingleInDome(level, dome, EntityTypes.FROG, false, 24)) spawned++;
		}

		// 2. Dark Carved Cave Biomes: spawn 3..5 cave monsters + 1..2 bats!
		if (isCaveFamily(dome.family()) || isCaveBiome(dome.biomeId())) {
			if (monsterPool.isEmpty()) {
				monsterPool.add(EntityTypes.ZOMBIE);
				monsterPool.add(EntityTypes.SKELETON);
				monsterPool.add(EntityTypes.SPIDER);
				monsterPool.add(EntityTypes.CREEPER);
			}
			int monsterTarget = 3 + level.getRandom().nextInt(3);
			for (int attempt = 0; attempt < 36 && spawned < monsterTarget; attempt++) {
				EntityType<?> pick = monsterPool.get(level.getRandom().nextInt(monsterPool.size()));
				if (spawnSingleInDome(level, dome, pick, false, 4)) spawned++;
			}
			spawnSingleInDome(level, dome, EntityTypes.BAT, false, 16);
			return spawned;
		}

		if (landPool.isEmpty() && waterPool.isEmpty() && ambientPool.isEmpty()) {
			addCuratedFallback(dome.family(), landPool, waterPool);
		}

		int desired = isOceanFamily(dome.family()) ? (5 + level.getRandom().nextInt(4)) : (3 + level.getRandom().nextInt(3));
		for (int attempt = 0; attempt < 24 && spawned < desired; attempt++) {
			EntityType<?> pick = null;
			boolean aquatic = false;
			if (!waterPool.isEmpty() && (landPool.isEmpty() || level.getRandom().nextInt(2) == 0)) {
				pick = waterPool.get(level.getRandom().nextInt(waterPool.size()));
				aquatic = true;
			} else if (!landPool.isEmpty()) {
				pick = landPool.get(level.getRandom().nextInt(landPool.size()));
			} else if (!ambientPool.isEmpty()) {
				pick = ambientPool.get(level.getRandom().nextInt(ambientPool.size()));
			}
			if (pick == null) break;
			if (spawnSingleInDome(level, dome, pick, aquatic, 6)) spawned++;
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
			case WARM_OCEAN -> { water.add(EntityTypes.TROPICAL_FISH); water.add(EntityTypes.PUFFERFISH); water.add(EntityTypes.TURTLE); }
			case OCEAN, FROZEN_OCEAN, RIVER -> { water.add(EntityTypes.COD); water.add(EntityTypes.SALMON); water.add(EntityTypes.DOLPHIN); }
			case SWAMP, MANGROVE -> { land.add(EntityTypes.FROG); land.add(EntityTypes.SLIME); }
			default -> {
			}
		}
	}

	private static boolean spawnSingleInDome(
		final ServerLevel level,
		final DomeSpec dome,
		final EntityType<?> type,
		final boolean aquatic,
		final int maxAttempts
	) {
		int span = Math.max(3, dome.radius() - 4);
		for (int t = 0; t < maxAttempts; t++) {
			int x = dome.cx() + level.getRandom().nextInt(span * 2 + 1) - span;
			int z = dome.cz() + level.getRandom().nextInt(span * 2 + 1) - span;
			var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
			if (chunk == null) {
				continue;
			}
			for (int y = dome.cy() + dome.radius() - 4; y >= dome.cy() - dome.radius() + 3; y--) {
				BlockPos pos = new BlockPos(x, y, z);
				BlockState st = chunk.getBlockState(pos);
				BlockState above = chunk.getBlockState(pos.above());
				BlockState below = chunk.getBlockState(pos.below());
				if (aquatic) {
					if (st.is(Blocks.WATER) && insideInterior(dome, x, y, z, 2.5D)) {
						return instantiateMob(level, type, x + 0.5D, y, z + 0.5D);
					}
				} else {
					boolean open = isAirOrLight(st) && isAirOrLight(above);
					boolean solidGround = !below.isAir() && !below.is(Blocks.LIGHT) && !below.is(Blocks.WATER)
						&& !below.is(Blocks.LAVA) && !below.is(Blocks.GLASS)
						&& !below.getCollisionShape(level, pos.below()).isEmpty();
					if (open && solidGround && insideInterior(dome, x, y, z, 2.5D)) {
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
