package com.felgyle.ir.space;

import com.felgyle.ir.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jspecify.annotations.Nullable;

/**
 * MC 26.3 bSpace ChunkGenerator combining:
 * - Authentic Glass Biome Spheres (standard + large showcase spheres) covering ALL registered vanilla & modded biomes
 *   using real Minecraft NormalNoise, Multi-Noise ocean & cave biomes, WorldCarvers, Aquifers, PlacedFeatures, and StructureSets
 * - Predictable concentric lighting using ONLY ir:space_light_0..15
 * - Original bSpace Planetoids (shells + cores from planets.yml)
 * - Floating stone & glowstone Asteroids
 * - Rare orbiting Satellites & cosmic Black Holes (kept clear of spawn & biodomes)
 * - Identical starter Launch Pad + sealed O2-safe Glass Airlock Cabin at (0, 128, 0)
 * - Authentic Minecraft biome-driven mob spawning inside spheres (zero spawning in outer space vacuum)
 */
public class SpaceChunkGenerator extends ChunkGenerator {
	public static final int SEA_LEVEL = 63;

	public static final MapCodec<SpaceChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
		instance.group(
			Biome.CODEC.fieldOf("biome").forGetter(gen -> gen.biome)
		).apply(instance, SpaceChunkGenerator::new)
	);

	// Exact bSpace planets.yml shell & core block pools!
	private static final Block[] SHELL_BLOCKS = {
		Blocks.STONE, Blocks.STONE,
		Blocks.DIRT, Blocks.DIRT,
		Blocks.OAK_LEAVES,
		Blocks.ICE,
		Blocks.SNOW_BLOCK,
		Blocks.GLOWSTONE,
		Blocks.BRICKS,
		Blocks.SANDSTONE,
		Blocks.OBSIDIAN,
		Blocks.MOSSY_COBBLESTONE,
		Blocks.WOOL.white(), Blocks.WOOL.lightBlue(), Blocks.WOOL.orange(),
		Blocks.GLASS
	};

	private static final Block[] CORE_BLOCKS = {
		Blocks.PUMPKIN,
		Blocks.LAVA,
		Blocks.WATER,
		Blocks.COAL_ORE,
		Blocks.IRON_ORE,
		Blocks.DIAMOND_ORE,
		Blocks.CLAY,
		Blocks.LAPIS_ORE,
		Blocks.OAK_LOG,
		Blocks.GOLD_ORE,
		Blocks.REDSTONE_ORE,
		Blocks.SAND,
		Blocks.BEDROCK,
		Blocks.AIR
	};

	private final Holder<Biome> biome;
	private final SpaceBiomeSource spaceBiomeSource;
	private volatile List<Holder<Biome>> domeBiomes = List.of();
	private volatile long worldSeed = 1337L;
	private volatile long worldSalt = 0L;
	private volatile @Nullable SpaceWorldgenContext worldgenContext;

	public SpaceChunkGenerator(final Holder<Biome> biome) {
		this(biome, new SpaceBiomeSource(biome));
	}

	private SpaceChunkGenerator(final Holder<Biome> biome, final SpaceBiomeSource source) {
		super(source);
		this.biome = biome;
		this.spaceBiomeSource = source;
	}

	public void configureDomes(
		final RegistryAccess access,
		final List<Holder<Biome>> biomes,
		final long worldSeed,
		final long salt
	) {
		this.domeBiomes = List.copyOf(biomes);
		this.worldSeed = worldSeed;
		this.worldSalt = salt;
		SpaceWorldgenContext ctx = SpaceWorldgenContext.create(access, worldSeed, salt);
		this.worldgenContext = ctx;
		this.spaceBiomeSource.configure(biomes, worldSeed, salt, ctx);
	}

	public List<Holder<Biome>> getDomeBiomes() {
		return this.domeBiomes;
	}

	public long getWorldSalt() {
		return this.worldSalt;
	}

	public @Nullable SpaceWorldgenContext getWorldgenContext() {
		return this.worldgenContext;
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public int getMinY() {
		return 0;
	}

	@Override
	public int getGenDepth() {
		return 256;
	}

	@Override
	public int getSeaLevel() {
		return SpaceConfig.get().generateFloor ? Math.max(SEA_LEVEL, SpaceConfig.get().floorHeight) : SEA_LEVEL;
	}

	@Override
	public int getBaseHeight(
		final int x,
		final int z,
		final Heightmap.Types type,
		final LevelHeightAccessor heightAccessor,
		final RandomState randomState
	) {
		List<Holder<Biome>> biomes = this.domeBiomes;
		if (SpaceConfig.get().enableBiomeDomes && !biomes.isEmpty()) {
			BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.findHorizontalDome(this.worldSeed, this.worldSalt, x, z, biomes);
			if (dome != null) {
				int surfY = BiomeDomeBuilder.estimateTerrainSurfaceY(dome, this.worldgenContext, x, z);
				if (type == Heightmap.Types.OCEAN_FLOOR_WG || type == Heightmap.Types.OCEAN_FLOOR) {
					return surfY + 1;
				}
				return Math.max(surfY, BiomeDomeBuilder.isOceanFamily(dome.family()) ? dome.waterLevel() : surfY) + 1;
			}
		}
		return this.getMinY();
	}

	@Override
	public NoiseColumn getBaseColumn(
		final int x,
		final int z,
		final LevelHeightAccessor heightAccessor,
		final RandomState randomState
	) {
		List<Holder<Biome>> biomes = this.domeBiomes;
		if (SpaceConfig.get().enableBiomeDomes && !biomes.isEmpty()) {
			BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.findHorizontalDome(this.worldSeed, this.worldSalt, x, z, biomes);
			if (dome != null) {
				int minY = heightAccessor.getMinY();
				int height = heightAccessor.getHeight();
				BlockState[] column = new BlockState[height];
				int surfY = BiomeDomeBuilder.estimateTerrainSurfaceY(dome, this.worldgenContext, x, z);
				int waterY = BiomeDomeBuilder.isOceanFamily(dome.family()) ? dome.waterLevel() : Integer.MIN_VALUE;
				for (int i = 0; i < height; i++) {
					int y = minY + i;
					if (!BiomeDomeBuilder.insideInterior(dome, x, y, z, 1.1D)) {
						column[i] = Blocks.AIR.defaultBlockState();
					} else if (y <= surfY) {
						column[i] = Blocks.STONE.defaultBlockState();
					} else if (y <= waterY) {
						column[i] = Blocks.WATER.defaultBlockState();
					} else {
						column[i] = Blocks.AIR.defaultBlockState();
					}
				}
				return new NoiseColumn(minY, column);
			}
		}
		return new NoiseColumn(this.getMinY(), new BlockState[0]);
	}

	@Override
	public void addDebugScreenInfo(
		final List<String> info,
		final RandomState randomState,
		final BlockPos pos,
		final SamplerContext context
	) {
		info.add("bSpace Worldgen (ir:space) | Biodomes: " + this.domeBiomes.size());
	}

	@Override
	public void createStructures(
		final RegistryAccess registries,
		final ChunkGeneratorStructureState state,
		final StructureManager structureManager,
		final ChunkAccess chunk,
		final StructureTemplateManager templateManager,
		final ResourceKey<Level> dimension
	) {
		SpaceConfig cfg = SpaceConfig.get();
		if (!cfg.enableBiomeDomes || !cfg.enableDomeStructures || this.domeBiomes.isEmpty()) {
			return;
		}
		// Only allow structures to start in chunks whose center lies inside a large showcase sphere
		// (so structures never spawn in space vacuum or poke out of tiny spheres).
		int midX = chunk.getPos().getMiddleBlockX();
		int midZ = chunk.getPos().getMiddleBlockZ();
		BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.findHorizontalDome(this.worldSeed, this.worldSalt, midX, midZ, this.domeBiomes);
		if (dome == null || !dome.showcase()) {
			return;
		}
		double distFromCenter = Math.hypot(midX - dome.cx(), midZ - dome.cz());
		if (distFromCenter > dome.radius() * 0.45D) {
			return;
		}
		super.createStructures(registries, state, structureManager, chunk, templateManager, dimension);
	}

	@Override
	public void applyBiomeDecoration(final WorldGenLevel level, final ChunkAccess chunk, final StructureManager structures) {
		SpaceConfig cfg = SpaceConfig.get();
		List<Holder<Biome>> biomes = this.domeBiomes;
		if (!cfg.enableBiomeDomes || biomes.isEmpty()) {
			return;
		}
		long seed = level.getSeed();
		long salt = this.worldSalt;
		int chunkX = chunk.getPos().x();
		int chunkZ = chunk.getPos().z();
		int dGrid = cfg.domeGridChunks;
		int dcx = Math.floorDiv(chunkX, dGrid);
		int dcz = Math.floorDiv(chunkZ, dGrid);
		for (int gx = dcx - 1; gx <= dcx + 1; gx++) {
			for (int gz = dcz - 1; gz <= dcz + 1; gz++) {
				BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.domeForCell(seed, salt, gx, gz, biomes);
				if (dome != null) {
					BiomeDomeBuilder.decorateDomeChunk(level, chunk, this, structures, dome, this.worldgenContext);
				}
			}
		}
	}

	@Override
	public void spawnOriginalMobs(final WorldGenRegion region) {
		// Dome wildlife is populated safely on the next server tick after chunk load using authentic
		// Minecraft biome MobSpawnSettings & SpawnPlacements (SpaceManager + BiomeDomeBuilder).
	}

	@Override
	public WeightedList<MobSpawnSettings.SpawnerData> getMobsAt(
		final Level level,
		final StructureManager structures,
		final MobCategory category,
		final BlockPos pos
	) {
		Holder<Biome> here = level.getBiome(pos);
		return BiomeDomeBuilder.getNaturalSpawns(here, category);
	}

	private static long mix(long h) {
		h ^= (h >>> 33);
		h *= 0xff51afd7ed558ccdL;
		h ^= (h >>> 33);
		h *= 0xc4ceb9fe1a85ec53L;
		h ^= (h >>> 33);
		return h;
	}

	private static long cellSeed(final long worldSeed, final long salt, final int cx, final int cz, final long tag) {
		return mix(worldSeed ^ salt ^ (cx * 341873128712L) ^ (cz * 132897987541L) ^ tag);
	}

	private static double nextDouble(final long[] state) {
		state[0] = mix(state[0] + 0x9e3779b97f4a7c15L);
		return ((state[0] >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
	}

	private static int nextInt(final long[] state, final int bound) {
		return Math.floorMod((int) (mix(state[0] += 0x9e3779b97f4a7c15L) >>> 16), bound);
	}

	@Override
	public CompletableFuture<ChunkAccess> buildTerrain(
		final ChunkAccess chunk,
		final Blender blender,
		final RandomState randomState,
		final StructureManager structureManager,
		final BiomeManager biomeManager,
		final WorldGenRegion region,
		final Set<Holder<Biome>> possibleBiomes
	) {
		SpaceConfig cfg = SpaceConfig.get();
		long worldSeed = region != null ? region.getSeed() : this.worldSeed;
		long salt = this.worldSalt;
		List<Holder<Biome>> biomes = this.domeBiomes;

		int chunkX = chunk.getPos().x();
		int chunkZ = chunk.getPos().z();
		int minX = chunkX << 4;
		int minZ = chunkZ << 4;
		int maxX = minX + 15;
		int maxZ = minZ + 15;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		// 1. Optional space ocean/floor (config.generateFloor, false by default for pure starry void)
		if (cfg.generateFloor) {
			BlockState water = Blocks.WATER.defaultBlockState();
			BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
			int fh = Math.max(0, Math.min(64, cfg.floorHeight));
			for (int x = minX; x <= maxX; x++) {
				for (int z = minZ; z <= maxZ; z++) {
					chunk.setBlockState(cursor.set(x, 0, z), bedrock, 0);
					for (int y = 1; y <= fh; y++) {
						chunk.setBlockState(cursor.set(x, y, z), water, 0);
					}
				}
			}
		}

		// 2. Classic bSpace Planetoids (kept clear of starter pad AND glass biodomes!)
		int grid = cfg.planetGridChunks;
		int cellX = Math.floorDiv(chunkX, grid);
		int cellZ = Math.floorDiv(chunkZ, grid);
		for (int gx = cellX - 1; gx <= cellX + 1; gx++) {
			for (int gz = cellZ - 1; gz <= cellZ + 1; gz++) {
				long[] rng = {cellSeed(worldSeed, salt, gx, gz, 0xB59A1E7L)};
				if (nextDouble(rng) > cfg.planetSpawnChance) {
					continue;
				}
				int radius = cfg.planetRadiusMin + nextInt(rng, Math.max(1, cfg.planetRadiusMax - cfg.planetRadiusMin + 1));
				int span = grid * 16;
				int px = gx * span + radius + nextInt(rng, Math.max(1, span - radius * 2));
				int pz = gz * span + radius + nextInt(rng, Math.max(1, span - radius * 2));
				int py = 54 + nextInt(rng, 148);
				if (Math.hypot(px, pz) < radius + 22) {
					continue;
				}
				if (px + radius < minX || px - radius > maxX || pz + radius < minZ || pz - radius > maxZ) {
					continue;
				}
				if (BiomeDomeBuilder.overlapsAnyDome(worldSeed, salt, px, py, pz, radius, biomes)) {
					continue;
				}
				BlockState shell = SHELL_BLOCKS[nextInt(rng, SHELL_BLOCKS.length)].defaultBlockState();
				BlockState core = CORE_BLOCKS[nextInt(rng, CORE_BLOCKS.length)].defaultBlockState();
				int shellThickness = 2 + nextInt(rng, Math.max(2, Math.min(5, radius / 4)));
				int innerR = Math.max(2, radius - shellThickness);
				int rSq = radius * radius;
				int innerSq = innerR * innerR;

				int x0 = Math.max(minX, px - radius);
				int x1 = Math.min(maxX, px + radius);
				int z0 = Math.max(minZ, pz - radius);
				int z1 = Math.min(maxZ, pz + radius);
				int y0 = Math.max(4, py - radius);
				int y1 = Math.min(250, py + radius);

				for (int x = x0; x <= x1; x++) {
					int dx = x - px;
					for (int z = z0; z <= z1; z++) {
						int dz = z - pz;
						int hSq = dx * dx + dz * dz;
						if (hSq > rSq) {
							continue;
						}
						for (int y = y0; y <= y1; y++) {
							int dy = y - py;
							int dSq = hSq + dy * dy;
							if (dSq > rSq) {
								continue;
							}
							chunk.setBlockState(cursor.set(x, y, z), dSq <= innerSq ? core : shell, 0);
						}
					}
				}
			}
		}

		// 3. Asteroids (kept clear of biodomes!)
		long[] aRng = {cellSeed(worldSeed, salt, chunkX, chunkZ, 0xA57E201DL)};
		if (nextDouble(aRng) < cfg.asteroidChance && Math.hypot(minX + 8, minZ + 8) > 22) {
			int ax = minX + 4 + nextInt(aRng, 8);
			int az = minZ + 4 + nextInt(aRng, 8);
			int ay = 40 + nextInt(aRng, 175);
			int ar = 2 + nextInt(aRng, 3);
			if (!BiomeDomeBuilder.overlapsAnyDome(worldSeed, salt, ax, ay, az, ar, biomes)) {
				boolean glow = nextInt(aRng, 4) == 0;
				BlockState mat = (glow ? Blocks.GLOWSTONE : (nextInt(aRng, 2) == 0 ? Blocks.STONE : Blocks.COBBLESTONE)).defaultBlockState();
				for (int dx = -ar; dx <= ar; dx++) {
					for (int dy = -ar; dy <= ar; dy++) {
						for (int dz = -ar; dz <= ar; dz++) {
							int bx = ax + dx;
							int by = ay + dy;
							int bz = az + dz;
							if (bx < minX || bx > maxX || bz < minZ || bz > maxZ || by < 2 || by > 252) {
								continue;
							}
							double n = Math.sqrt(dx * dx + dy * dy + dz * dz) + (nextDouble(aRng) - 0.5D) * 0.9D;
							if (n <= ar) {
								chunk.setBlockState(cursor.set(bx, by, bz), mat, 0);
							}
						}
					}
				}
			}
		}

		// 4. Rare Orbiting Satellites
		long[] sRng = {cellSeed(worldSeed, salt, chunkX, chunkZ, 0x5A7E1117L)};
		if (nextDouble(sRng) < cfg.satelliteChance && Math.hypot(minX + 8, minZ + 8) > 28) {
			int sx = minX + 8;
			int sz = minZ + 8;
			int sy = 100 + nextInt(sRng, 110);
			if (!BiomeDomeBuilder.overlapsAnyDome(worldSeed, salt, sx, sy, sz, 6, biomes)) {
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = 0; dy <= 1; dy++) {
						chunk.setBlockState(cursor.set(sx + dx, sy + dy, sz), Blocks.IRON_BLOCK.defaultBlockState(), 0);
					}
				}
				for (int dx = 2; dx <= 5; dx++) {
					chunk.setBlockState(cursor.set(sx + dx, sy, sz), Blocks.LAPIS_BLOCK.defaultBlockState(), 0);
					chunk.setBlockState(cursor.set(sx - dx, sy, sz), Blocks.LAPIS_BLOCK.defaultBlockState(), 0);
					chunk.setBlockState(cursor.set(sx + dx, sy, sz + 1), Blocks.STAINED_GLASS.blue().defaultBlockState(), 0);
					chunk.setBlockState(cursor.set(sx - dx, sy, sz + 1), Blocks.STAINED_GLASS.blue().defaultBlockState(), 0);
					chunk.setBlockState(cursor.set(sx + dx, sy, sz - 1), Blocks.STAINED_GLASS.blue().defaultBlockState(), 0);
					chunk.setBlockState(cursor.set(sx - dx, sy, sz - 1), Blocks.STAINED_GLASS.blue().defaultBlockState(), 0);
				}
				chunk.setBlockState(cursor.set(sx, sy + 2, sz), Blocks.IRON_BARS.defaultBlockState(), 0);
				chunk.setBlockState(cursor.set(sx, sy + 3, sz), Blocks.SEA_LANTERN.defaultBlockState(), 0);
			}
		}

		// 5. Rare Cosmic Black Holes (kept clear of spawn AND glass biodomes!)
		if (cfg.blackHolesEnabled) {
			long[] bRng = {cellSeed(worldSeed, salt, chunkX, chunkZ, 0xB1AC401EL)};
			if (nextDouble(bRng) < cfg.blackHoleChance && Math.hypot(minX + 8, minZ + 8) > 42) {
				int bx = minX + 4 + nextInt(bRng, 8);
				int bz = minZ + 4 + nextInt(bRng, 8);
				int by = 65 + nextInt(bRng, 120);
				if (!BiomeDomeBuilder.overlapsAnyDome(worldSeed, salt, bx, by, bz, cfg.blackHolePullRadius, biomes)
					&& chunk.getBlockState(cursor.set(bx, by, bz)).isAir()) {
					chunk.setBlockState(cursor.set(bx, by, bz), ModBlocks.BLACK_HOLE.defaultBlockState(), 0);
				}
			}
		}

		// 6. Glass Biome Spheres: authentic noise terrain + carvers + aquifers (full glass shell + features + concentric space_light_* run in applyBiomeDecoration!)
		if (cfg.enableBiomeDomes && !biomes.isEmpty()) {
			int dGrid = cfg.domeGridChunks;
			int dcx = Math.floorDiv(chunkX, dGrid);
			int dcz = Math.floorDiv(chunkZ, dGrid);
			for (int gx = dcx - 1; gx <= dcx + 1; gx++) {
				for (int gz = dcz - 1; gz <= dcz + 1; gz++) {
					BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.domeForCell(worldSeed, salt, gx, gz, biomes);
					if (dome != null) {
						BiomeDomeBuilder.buildDomeTerrainSlice(chunk, this, minX, maxX, minZ, maxZ, dome, this.worldgenContext, cursor);
					}
				}
			}
		}

		// 7. Identical Starter Landing Pad + Sealed Glass Airlock Cabin (x=-4..4, z=-4..4, y=128) — NEVER changes on wipe!
		if (minX <= 4 && maxX >= -4 && minZ <= 4 && maxZ >= -4) {
			buildStarterStationInChunk(chunk, minX, maxX, minZ, maxZ, cursor);
		}

		return CompletableFuture.completedFuture(chunk);
	}

	private static void buildStarterStationInChunk(
		final ChunkAccess chunk,
		final int minX,
		final int maxX,
		final int minZ,
		final int maxZ,
		final BlockPos.MutableBlockPos cursor
	) {
		int y = SpaceDimensions.SPAWN_Y - 1; // 128
		for (int x = -4; x <= 4; x++) {
			if (x < minX || x > maxX) {
				continue;
			}
			for (int z = -4; z <= 4; z++) {
				if (z < minZ || z > maxZ) {
					continue;
				}
				boolean border = Math.abs(x) == 4 || Math.abs(z) == 4;
				boolean corner = Math.abs(x) == 4 && Math.abs(z) == 4;
				BlockState floor = corner ? Blocks.SEA_LANTERN.defaultBlockState()
					: (border ? Blocks.IRON_BLOCK.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
				chunk.setBlockState(cursor.set(x, y, z), floor, 0);
				for (int dy = 1; dy <= 5; dy++) {
					chunk.setBlockState(cursor.set(x, y + dy, z), Blocks.AIR.defaultBlockState(), 0);
				}
			}
		}
		for (int x = -2; x <= 2; x++) {
			if (x < minX || x > maxX) {
				continue;
			}
			for (int z = -4; z <= -1; z++) {
				if (z < minZ || z > maxZ) {
					continue;
				}
				boolean wall = (Math.abs(x) == 2 || z == -4 || z == -1);
				chunk.setBlockState(cursor.set(x, y + 4, z), Blocks.IRON_BLOCK.defaultBlockState(), 0);
				if (wall) {
					for (int dy = 1; dy <= 3; dy++) {
						if (x == 0 && z == -1 && dy == 1) {
							chunk.setBlockState(cursor.set(x, y + dy, z),
								Blocks.OAK_DOOR.defaultBlockState()
									.setValue(DoorBlock.FACING, Direction.SOUTH)
									.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
									.setValue(DoorBlock.OPEN, false), 0);
						} else if (x == 0 && z == -1 && dy == 2) {
							chunk.setBlockState(cursor.set(x, y + dy, z),
								Blocks.OAK_DOOR.defaultBlockState()
									.setValue(DoorBlock.FACING, Direction.SOUTH)
									.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER)
									.setValue(DoorBlock.OPEN, false), 0);
						} else {
							boolean frame = Math.abs(x) == 2 && (z == -4 || z == -1);
							chunk.setBlockState(cursor.set(x, y + dy, z),
								frame ? Blocks.IRON_BLOCK.defaultBlockState() : Blocks.GLASS.defaultBlockState(), 0);
						}
					}
				}
			}
		}
		if (0 >= minX && 0 <= maxX && -2 >= minZ && -2 <= maxZ) {
			chunk.setBlockState(cursor.set(0, y + 4, -2), Blocks.SEA_LANTERN.defaultBlockState(), 0);
		}
	}

	/**
	 * Ensures the identical starter platform & sealed glass airlock cabin exist at (0, 128, 0).
	 */
	public static void ensureStarterPlatform(final net.minecraft.server.level.ServerLevel spaceLevel) {
		BlockPos center = new BlockPos(0, SpaceDimensions.SPAWN_Y - 1, 0);
		if (!spaceLevel.getBlockState(center).isAir()) {
			return;
		}
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				boolean border = Math.abs(x) == 4 || Math.abs(z) == 4;
				boolean corner = Math.abs(x) == 4 && Math.abs(z) == 4;
				BlockState floor = corner ? Blocks.SEA_LANTERN.defaultBlockState()
					: (border ? Blocks.IRON_BLOCK.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
				spaceLevel.setBlockAndUpdate(new BlockPos(x, SpaceDimensions.SPAWN_Y - 1, z), floor);
			}
		}
		for (int x = -2; x <= 2; x++) {
			for (int z = -4; z <= -1; z++) {
				spaceLevel.setBlockAndUpdate(new BlockPos(x, SpaceDimensions.SPAWN_Y + 3, z), Blocks.IRON_BLOCK.defaultBlockState());
				boolean wall = Math.abs(x) == 2 || z == -4 || z == -1;
				if (wall) {
					for (int dy = 0; dy <= 2; dy++) {
						if (x == 0 && z == -1 && dy == 0) {
							spaceLevel.setBlockAndUpdate(
								new BlockPos(x, SpaceDimensions.SPAWN_Y + dy, z),
								Blocks.OAK_DOOR.defaultBlockState()
									.setValue(DoorBlock.FACING, Direction.SOUTH)
									.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
									.setValue(DoorBlock.OPEN, false)
							);
							continue;
						}
						if (x == 0 && z == -1 && dy == 1) {
							spaceLevel.setBlockAndUpdate(
								new BlockPos(x, SpaceDimensions.SPAWN_Y + dy, z),
								Blocks.OAK_DOOR.defaultBlockState()
									.setValue(DoorBlock.FACING, Direction.SOUTH)
									.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER)
									.setValue(DoorBlock.OPEN, false)
							);
							continue;
						}
						boolean frame = Math.abs(x) == 2 && (z == -4 || z == -1);
						spaceLevel.setBlockAndUpdate(
							new BlockPos(x, SpaceDimensions.SPAWN_Y + dy, z),
							frame ? Blocks.IRON_BLOCK.defaultBlockState() : Blocks.GLASS.defaultBlockState()
						);
					}
				}
			}
		}
		spaceLevel.setBlockAndUpdate(new BlockPos(0, SpaceDimensions.SPAWN_Y + 3, -2), Blocks.SEA_LANTERN.defaultBlockState());
	}
}
