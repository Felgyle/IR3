package com.felgyle.ir.space;

import com.felgyle.ir.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;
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

	// bSpace planetoid shell pool (leaf shells use PERSISTENT=true; ice shells use non-melting PACKED_ICE; wool shells are multi-layer pure wool; ore planetoids use stone shells + mixed rarity ores)
	private static final Block[] SHELL_BLOCKS = {
		Blocks.STONE, Blocks.STONE, Blocks.STONE,
		Blocks.DIRT, Blocks.DIRT,
		Blocks.OAK_LEAVES, Blocks.OAK_LEAVES,
		Blocks.PACKED_ICE,
		Blocks.SNOW_BLOCK,
		Blocks.GLOWSTONE,
		Blocks.BRICKS,
		Blocks.SANDSTONE,
		Blocks.OBSIDIAN,
		Blocks.MOSSY_COBBLESTONE,
		Blocks.WOOL.white(), Blocks.WOOL.lightBlue(), Blocks.WOOL.orange(),
		Blocks.GLASS
	};

	private static final List<Block> ALL_WOOL_BLOCKS = Blocks.WOOL.asList();

	// Non-ore planetoid cores (no single-ore cores, no pumpkins; ore planetoids use mixed stone/deepslate + rarity-weighted ore veins!)
	private static final Block[] NON_ORE_CORE_BLOCKS = {
		Blocks.LAVA,
		Blocks.WATER,
		Blocks.CLAY,
		Blocks.OAK_LOG,
		Blocks.SAND,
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
				BlockState solidBlock = dome.family() == BiomeDomeBuilder.Family.SOUL_VALLEY
					? Blocks.SOUL_SAND.defaultBlockState()
					: Blocks.STONE.defaultBlockState();
				for (int i = 0; i < height; i++) {
					int y = minY + i;
					if (!BiomeDomeBuilder.insideInterior(dome, x, y, z, 1.1D)) {
						column[i] = Blocks.AIR.defaultBlockState();
					} else if (y <= surfY) {
						column[i] = solidBlock;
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
		ChunkPos chunkPos = chunk.getPos();
		int midX = chunkPos.getMiddleBlockX();
		int midZ = chunkPos.getMiddleBlockZ();
		BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.findHorizontalDome(this.worldSeed, this.worldSalt, midX, midZ, this.domeBiomes);
		if (dome == null || dome.radius() < 20) {
			return;
		}
		// Generate biome-matched structures right from the sphere's center chunk so structures
		// reliably appear inside biome spheres instead of being skipped by 32-chunk Overworld spacing!
		int centerChunkX = dome.cx() >> 4;
		int centerChunkZ = dome.cz() >> 4;
		boolean isSoulValley = dome.family() == BiomeDomeBuilder.Family.SOUL_VALLEY;
		boolean isCenterChunk = centerChunkX == chunkPos.x() && centerChunkZ == chunkPos.z();
		boolean isSecondaryFossilChunk = isSoulValley && dome.showcase()
			&& chunkPos.x() == centerChunkX + 1 && chunkPos.z() == centerChunkZ;
		if (!isCenterChunk && !isSecondaryFossilChunk) {
			return;
		}
		long[] rng = {mix(dome.rngSeed() ^ 0x5720C702L ^ (chunkPos.x() * 341873128712L) ^ (chunkPos.z() * 132897987541L))};
		// Soul Sand Valley spheres always generate giant Nether bone fossils (like vanilla Soul Sand Valley!)
		double chance = isSoulValley
			? (isCenterChunk ? 1.0D : 0.75D)
			: (dome.showcase() ? cfg.domeStructureChance : Math.min(1.0D, cfg.domeStructureChance * 0.72D));
		if (nextDouble(rng) > chance) {
			return;
		}

		Registry<Structure> structureRegistry = registries.lookupOrThrow(Registries.STRUCTURE);
		List<Holder<Structure>> matching = new ArrayList<>();
		structureRegistry.listElements().forEach(holder -> {
			if (holder.is(SpaceWorldgenContext.SPACE_DOME_ALLOWED_STRUCTURES) && holder.value().biomes().contains(dome.biome())) {
				matching.add(holder);
			}
		});
		if (matching.isEmpty()) {
			return;
		}

		RandomState randomState = state.randomState();
		Climate.Sampler climateSampler = randomState.createClimateSampler(SamplerContext.builder().enableCaches().build());
		long baseSeed = state.getLevelSeed() ^ this.worldSalt;

		if (isSoulValley) {
			// Prioritize minecraft:nether_fossil and retry seed offsets because NetherFossilStructure samples
			// a random Y in 32..254 and returns empty when the rolled Y falls below the sphere's terrain surface!
			Holder<Structure> fossilHolder = null;
			for (Holder<Structure> h : matching) {
				if (h.unwrapKey().map(k -> k.identifier().getPath().equals("nether_fossil")).orElse(false)) {
					fossilHolder = h;
					break;
				}
			}
			if (fossilHolder != null) {
				Structure fossil = fossilHolder.value();
				for (int attempt = 0; attempt < 24; attempt++) {
					long attemptSeed = baseSeed + attempt * 0x9E3779B97F4A7C15L;
					try {
						StructureStart start = fossil.generate(
							fossilHolder,
							dimension,
							registries,
							this,
							this.biomeSource,
							climateSampler,
							randomState,
							templateManager,
							attemptSeed,
							chunkPos,
							0,
							chunk,
							fossil.biomes()::contains
						);
						if (start.isValid()) {
							structureManager.setStartForStructure(fossil, start, chunk);
							return;
						}
					} catch (RuntimeException ignored) {
					}
				}
			}
		}

		// Separate biome-native structures from ruined_portal* so ruined portals stay genuinely rare
		// instead of spamming every single sphere!
		List<Holder<Structure>> primary = new ArrayList<>();
		List<Holder<Structure>> ruinedPortals = new ArrayList<>();
		for (Holder<Structure> h : matching) {
			Identifier sid = h.unwrapKey().map(ResourceKey::identifier).orElse(Identifier.withDefaultNamespace("unknown"));
			if (sid.getPath().startsWith("ruined_portal")) {
				ruinedPortals.add(h);
			} else {
				primary.add(h);
			}
		}

		// Try primary biome-matched structures first in deterministic shuffled order
		if (!primary.isEmpty()) {
			int startOffset = nextInt(rng, primary.size());
			for (int i = 0; i < primary.size(); i++) {
				Holder<Structure> candidate = primary.get((startOffset + i) % primary.size());
				Identifier structId = candidate.unwrapKey().map(ResourceKey::identifier)
					.orElse(Identifier.withDefaultNamespace("unknown"));
				if (isHugeShowcaseStructure(structId) && (!dome.showcase() || dome.radius() < 36)) {
					continue;
				}
				if (isLargeDomeStructure(structId) && dome.radius() < 32) {
					continue;
				}
				Structure structure = candidate.value();
				try {
					StructureStart start = structure.generate(
						candidate,
						dimension,
						registries,
						this,
						this.biomeSource,
						climateSampler,
						randomState,
						templateManager,
						baseSeed,
						chunkPos,
						0,
						chunk,
						structure.biomes()::contains
					);
					if (start.isValid() && structureFitsInDome(dome, start, structId)) {
						structureManager.setStartForStructure(structure, start, chunk);
						return;
					}
				} catch (RuntimeException ignored) {
				}
			}
		}

		// Ruined Nether portals are now strictly rare fallback (~12% chance) when no native biome structure placed!
		if (!ruinedPortals.isEmpty() && nextDouble(rng) < 0.12D) {
			Holder<Structure> portalHolder = ruinedPortals.get(nextInt(rng, ruinedPortals.size()));
			Identifier portalId = portalHolder.unwrapKey().map(ResourceKey::identifier)
				.orElse(Identifier.withDefaultNamespace("ruined_portal"));
			Structure portal = portalHolder.value();
			try {
				StructureStart start = portal.generate(
					portalHolder,
					dimension,
					registries,
					this,
					this.biomeSource,
					climateSampler,
					randomState,
					templateManager,
					baseSeed,
					chunkPos,
					0,
					chunk,
					portal.biomes()::contains
				);
				if (start.isValid() && structureFitsInDome(dome, start, portalId)) {
					structureManager.setStartForStructure(portal, start, chunk);
				}
			} catch (RuntimeException ignored) {
			}
		}
	}

	private static boolean isLargeDomeStructure(final Identifier id) {
		String p = id.getPath();
		return p.equals("pillager_outpost")
			|| p.equals("desert_pyramid")
			|| p.equals("jungle_pyramid")
			|| p.equals("trail_ruins");
	}

	private static boolean isHugeShowcaseStructure(final Identifier id) {
		String p = id.getPath();
		return p.startsWith("village_")
			|| p.equals("mineshaft")
			|| p.equals("mineshaft_mesa")
			|| p.equals("fortress")
			|| p.equals("bastion_remnant")
			|| p.equals("end_city");
	}

	private static boolean structureFitsInDome(
		final BiomeDomeBuilder.DomeSpec dome,
		final StructureStart start,
		final Identifier structId
	) {
		if (structId.getPath().equals("nether_fossil")) {
			return true;
		}
		BoundingBox bb = start.getBoundingBox();
		double pad = 3.0D;
		int[] xs = {bb.minX(), bb.maxX()};
		int[] ys = {bb.minY(), bb.maxY()};
		int[] zs = {bb.minZ(), bb.maxZ()};
		for (int x : xs) {
			for (int y : ys) {
				for (int z : zs) {
					if (!BiomeDomeBuilder.insideInterior(dome, x, y, z, pad)) {
						return false;
					}
				}
			}
		}
		return true;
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
		// Enforce balanced per-dome mob caps so Minecraft's void-concentrated global cap never overfills a single sphere!
		List<Holder<Biome>> biomes = this.domeBiomes;
		BiomeDomeBuilder.DomeSpec dome = null;
		if (!biomes.isEmpty()) {
			dome = BiomeDomeBuilder.findContainingDome(
				this.worldSeed, this.worldSalt, pos.getX(), pos.getY(), pos.getZ(), biomes
			);
			if (dome != null) {
				int cap = perDomeMobCap(dome, category);
				if (cap <= 0) {
					return MobSpawnSettings.EMPTY_MOB_LIST;
				}
				int r = dome.radius();
				AABB box = new AABB(
					dome.cx() - r, dome.cy() - r, dome.cz() - r,
					dome.cx() + r, dome.cy() + r, dome.cz() + r
				);
				int current = level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && m.getType().getCategory() == category).size();
				if (current >= cap) {
					return MobSpawnSettings.EMPTY_MOB_LIST;
				}
			}
		}

		// Honor vanilla StructureSpawnOverride entries (e.g. Pillager Outpost -> Pillager, Swamp Hut -> Witch/Cat, Fortress -> Blaze)
		if (structures.shouldGenerateStructures()) {
			for (var entry : structures.getAllStructuresAt(pos).entrySet()) {
				Structure structure = entry.getKey();
				var override = structure.spawnOverrides().get(category);
				if (override == null) {
					continue;
				}
				org.apache.commons.lang3.mutable.MutableBoolean matched = new org.apache.commons.lang3.mutable.MutableBoolean(false);
				java.util.function.Predicate<StructureStart> predicate =
					override.boundingBox() == net.minecraft.world.level.levelgen.structure.StructureSpawnOverride.BoundingBoxType.PIECE
						? start -> structures.structureHasPieceAt(pos, start)
						: start -> start.getBoundingBox().isInside(pos);
				structures.fillStartsForStructure(structure, entry.getValue(), start -> {
					if (matched.isFalse() && start.isValid() && predicate.test(start)) {
						matched.setTrue();
					}
				});
				if (matched.isTrue()) {
					return override.spawns();
				}
			}
		}

		Holder<Biome> here = level.getBiome(pos);
		return BiomeDomeBuilder.getNaturalSpawns(here, category);
	}

	public static int perDomeMobCap(final BiomeDomeBuilder.DomeSpec dome, final MobCategory category) {
		boolean large = dome.showcase();
		return switch (category) {
			case CREATURE -> large ? 14 : 9;
			case WATER_AMBIENT -> large ? 14 : 9;
			case WATER_CREATURE, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> large ? 9 : 6;
			case MONSTER -> large ? 12 : 7;
			case AMBIENT -> large ? 6 : 4;
			default -> large ? 9 : 6;
		};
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
				Block shellBlock = SHELL_BLOCKS[nextInt(rng, SHELL_BLOCKS.length)];
				boolean leafPlanetoid = shellBlock == Blocks.OAK_LEAVES;
				boolean woolPlanetoid = isWoolBlock(shellBlock);
				boolean icePlanetoid = shellBlock == Blocks.PACKED_ICE || shellBlock == Blocks.SNOW_BLOCK;
				// ~48% of non-leaf, non-wool, non-ice planetoids are realistic mixed-ore stone planetoids
				boolean orePlanetoid = !leafPlanetoid && !woolPlanetoid && !icePlanetoid
					&& (shellBlock == Blocks.STONE || shellBlock == Blocks.MOSSY_COBBLESTONE || nextDouble(rng) < 0.48D);
				if (orePlanetoid) {
					shellBlock = Blocks.STONE;
				}
				BlockState shellState = leafPlanetoid
					? Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)
					: shellBlock.defaultBlockState();
				BlockState nonOreCore = NON_ORE_CORE_BLOCKS[nextInt(rng, NON_ORE_CORE_BLOCKS.length)].defaultBlockState();
				BlockState[] woolLayers = woolPlanetoid ? buildWoolLayerPalette(shellBlock, rng) : null;
				int woolLayerThickness = radius >= 11 ? 3 : 2;
				BlockState iceCore = shellBlock == Blocks.PACKED_ICE
					? (nextInt(rng, 2) == 0 ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.SNOW_BLOCK.defaultBlockState())
					: Blocks.PACKED_ICE.defaultBlockState();

				int shellThickness;
				int innerR;
				if (leafPlanetoid) {
					// Leaf-covered planetoids have a thicker persistent-leaf canopy and a smaller deepslate core with sparse ores!
					innerR = Math.max(2, Math.round(radius * 0.48F));
				} else {
					shellThickness = 2 + nextInt(rng, Math.max(2, Math.min(5, radius / 4)));
					innerR = Math.max(2, radius - shellThickness);
				}
				int deepInnerR = Math.max(2, Math.round(innerR * 0.55F));
				int rSq = radius * radius;
				int innerSq = innerR * innerR;
				int deepInnerSq = deepInnerR * deepInnerR;
				long planetSeed = mix(worldSeed ^ salt ^ (px * 73856093L) ^ (py * 19349663L) ^ (pz * 83492791L));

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
							BlockState chosen;
							if (woolPlanetoid && woolLayers != null) {
								// Pure multi-layered wool sphere: concentric spherical shells of distinct wool colors all the way to the core!
								double distFromSurface = Math.max(0.0D, radius - Math.sqrt(dSq));
								int layerIdx = (int) (distFromSurface / woolLayerThickness);
								chosen = woolLayers[layerIdx % woolLayers.length];
							} else if (icePlanetoid) {
								// Non-melting ice/snow planetoids: strictly PACKED_ICE, BLUE_ICE, and SNOW_BLOCK (zero melting ICE or LAVA!)
								if (dSq <= innerSq) {
									chosen = iceCore;
								} else if (shellBlock == Blocks.PACKED_ICE) {
									long iceHash = mix(planetSeed ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L));
									chosen = ((iceHash & 7L) == 0L ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState();
								} else {
									chosen = shellState;
								}
							} else if (leafPlanetoid) {
								if (dSq <= innerSq) {
									// Smaller deepslate core with sparse rarity-weighted deepslate ores (~10% total)
									chosen = pickMixedOreBlock(planetSeed, x, y, z, true, 0.10D);
								} else {
									chosen = shellState;
								}
							} else if (orePlanetoid) {
								if (dSq <= innerSq) {
									// Mixed ore interior: plenty of stone/deepslate (~80%) + rarity-weighted mixed ore clusters (~20%)
									boolean deep = dSq <= deepInnerSq;
									chosen = pickMixedOreBlock(planetSeed, x, y, z, deep, 0.20D);
								} else {
									// Exterior shell: almost all stone/cobblestone, only rare ores peeking through (~3.5%)
									chosen = pickSurfaceStoneOrRareOre(planetSeed, x, y, z);
								}
							} else {
								chosen = dSq <= innerSq ? nonOreCore : shellState;
							}
							chunk.setBlockState(cursor.set(x, y, z), chosen, 0);
						}
					}
				}
			}
		}

		// 3. Asteroids (strictly kept clear of biodomes, planetoids, starter pad, AND chunk edges!)
		long[] aRng = {cellSeed(worldSeed, salt, chunkX, chunkZ, 0xA57E201DL)};
		if (nextDouble(aRng) < cfg.asteroidChance && Math.hypot(minX + 8, minZ + 8) > 26) {
			int ar = 2 + nextInt(aRng, 3); // 2..4
			int margin = ar + 1;
			int spanFree = Math.max(1, 16 - margin * 2);
			int ax = minX + margin + nextInt(aRng, spanFree);
			int az = minZ + margin + nextInt(aRng, spanFree);
			int ay = 40 + nextInt(aRng, 175);
			if (Math.hypot(ax, az) > ar + 26
				&& !BiomeDomeBuilder.overlapsAnyDome(worldSeed, salt, ax, ay, az, ar + 8, biomes)
				&& !overlapsAnyPlanetoid(worldSeed, salt, ax, ay, az, ar + 6, biomes)) {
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
							if (n <= ar && chunk.getBlockState(cursor.set(bx, by, bz)).isAir()) {
								chunk.setBlockState(cursor.set(bx, by, bz), mat, 0);
							}
						}
					}
				}
			}
		}

		// 4. Rare Orbiting Satellites (kept clear of biodomes AND planetoids!)
		long[] sRng = {cellSeed(worldSeed, salt, chunkX, chunkZ, 0x5A7E1117L)};
		if (nextDouble(sRng) < cfg.satelliteChance && Math.hypot(minX + 8, minZ + 8) > 28) {
			int sx = minX + 8;
			int sz = minZ + 8;
			int sy = 100 + nextInt(sRng, 110);
			if (!BiomeDomeBuilder.overlapsAnyDome(worldSeed, salt, sx, sy, sz, 8, biomes)
				&& !overlapsAnyPlanetoid(worldSeed, salt, sx, sy, sz, 8, biomes)) {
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

		// 5. Rare Cosmic Black Holes (kept clear of spawn, biodomes, AND planetoids!)
		if (cfg.blackHolesEnabled) {
			long[] bRng = {cellSeed(worldSeed, salt, chunkX, chunkZ, 0xB1AC401EL)};
			if (nextDouble(bRng) < cfg.blackHoleChance && Math.hypot(minX + 8, minZ + 8) > 42) {
				int bx = minX + 4 + nextInt(bRng, 8);
				int bz = minZ + 4 + nextInt(bRng, 8);
				int by = 65 + nextInt(bRng, 120);
				if (!BiomeDomeBuilder.overlapsAnyDome(worldSeed, salt, bx, by, bz, cfg.blackHolePullRadius, biomes)
					&& !overlapsAnyPlanetoid(worldSeed, salt, bx, by, bz, cfg.blackHolePullRadius, biomes)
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

	public static boolean isWoolBlock(final Block block) {
		return ALL_WOOL_BLOCKS.contains(block);
	}

	/**
	 * Checks whether a sphere centered at (x, y, z) with given radius overlaps any bSpace planetoid.
	 * Prevents asteroids, satellites, and black holes from punching into or spawning inside planetoids.
	 */
	public static boolean overlapsAnyPlanetoid(
		final long worldSeed,
		final long salt,
		final int x,
		final int y,
		final int z,
		final int radius,
		final List<Holder<Biome>> biomes
	) {
		SpaceConfig cfg = SpaceConfig.get();
		int grid = cfg.planetGridChunks;
		int span = grid * 16;
		int cellX = Math.floorDiv(x, span);
		int cellZ = Math.floorDiv(z, span);
		for (int gx = cellX - 1; gx <= cellX + 1; gx++) {
			for (int gz = cellZ - 1; gz <= cellZ + 1; gz++) {
				long[] rng = {cellSeed(worldSeed, salt, gx, gz, 0xB59A1E7L)};
				if (nextDouble(rng) > cfg.planetSpawnChance) {
					continue;
				}
				int pRadius = cfg.planetRadiusMin + nextInt(rng, Math.max(1, cfg.planetRadiusMax - cfg.planetRadiusMin + 1));
				int px = gx * span + pRadius + nextInt(rng, Math.max(1, span - pRadius * 2));
				int pz = gz * span + pRadius + nextInt(rng, Math.max(1, span - pRadius * 2));
				int py = 54 + nextInt(rng, 148);
				if (Math.hypot(px, pz) < pRadius + 22) {
					continue;
				}
				if (BiomeDomeBuilder.overlapsAnyDome(worldSeed, salt, px, py, pz, pRadius, biomes)) {
					continue;
				}
				double minSep = radius + pRadius;
				double dx = x - px;
				double dy = y - py;
				double dz = z - pz;
				if (dx * dx + dy * dy + dz * dz <= minSep * minSep) {
					return true;
				}
			}
		}
		return false;
	}

	private static BlockState[] buildWoolLayerPalette(final Block outerWool, final long[] rng) {
		List<Block> pool = new ArrayList<>(ALL_WOOL_BLOCKS);
		pool.remove(outerWool);
		for (int i = pool.size() - 1; i > 0; i--) {
			int j = nextInt(rng, i + 1);
			Block tmp = pool.get(i);
			pool.set(i, pool.get(j));
			pool.set(j, tmp);
		}
		int count = 4 + nextInt(rng, 4); // 4..7 distinct concentric wool colors per wool planetoid
		BlockState[] palette = new BlockState[Math.min(count, pool.size() + 1)];
		palette[0] = outerWool.defaultBlockState();
		for (int i = 1; i < palette.length; i++) {
			palette[i] = pool.get(i - 1).defaultBlockState();
		}
		return palette;
	}

	/**
	 * Deterministic 3D clustered ore selector: mostly stone/deepslate with mixed ore veins weighted by value
	 * (common coal/copper/iron -> medium tin/redstone/lapis/silver -> rare gold/diamond/emerald).
	 */
	private static BlockState pickMixedOreBlock(
		final long planetSeed,
		final int x,
		final int y,
		final int z,
		final boolean deepslate,
		final double oreDensity
	) {
		// Group into small 2x2x2 vein cells so ores form natural small pockets instead of uniform noise
		int vx = x >> 1;
		int vy = y >> 1;
		int vz = z >> 1;
		long veinHash = mix(planetSeed ^ (vx * 0x9e3779b97f4a7c15L) ^ (vy * 0x94d049bb133111ebL) ^ (vz * 0xbf58476d1ce4e5b9L));
		long blockHash = mix(planetSeed ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L));

		double veinRoll = ((veinHash >>> 40) & 0xFFFFFF) / (double) 0xFFFFFF;
		double blockRoll = ((blockHash >>> 40) & 0xFFFFFF) / (double) 0xFFFFFF;
		if (veinRoll >= oreDensity * 1.45D || blockRoll >= 0.72D) {
			if (deepslate) {
				return Blocks.DEEPSLATE.defaultBlockState();
			}
			return ((blockHash & 7L) == 0L ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
		}

		// Rarity-weighted ore roll (0..999): common ores frequent, valuable ores progressively rarer!
		int tier = Math.floorMod((int) (veinHash >>> 16), 1000);
		if (tier < 280) {
			return (deepslate ? Blocks.DEEPSLATE_COAL_ORE : Blocks.COAL_ORE).defaultBlockState();
		}
		if (tier < 480) {
			return (deepslate ? Blocks.DEEPSLATE_COPPER_ORE : Blocks.COPPER_ORE).defaultBlockState();
		}
		if (tier < 680) {
			return (deepslate ? Blocks.DEEPSLATE_IRON_ORE : Blocks.IRON_ORE).defaultBlockState();
		}
		if (tier < 770) {
			return (deepslate ? ModBlocks.DEEPSLATE_TIN_ORE : ModBlocks.TIN_ORE).defaultBlockState();
		}
		if (tier < 840) {
			return (deepslate ? Blocks.DEEPSLATE_REDSTONE_ORE : Blocks.REDSTONE_ORE).defaultBlockState();
		}
		if (tier < 900) {
			return (deepslate ? Blocks.DEEPSLATE_LAPIS_ORE : Blocks.LAPIS_ORE).defaultBlockState();
		}
		if (tier < 945) {
			return (deepslate ? ModBlocks.DEEPSLATE_SILVER_ORE : ModBlocks.SILVER_ORE).defaultBlockState();
		}
		if (tier < 980) {
			return (deepslate ? Blocks.DEEPSLATE_GOLD_ORE : Blocks.GOLD_ORE).defaultBlockState();
		}
		if (tier < 993) {
			return (deepslate ? Blocks.DEEPSLATE_DIAMOND_ORE : Blocks.DIAMOND_ORE).defaultBlockState();
		}
		return (deepslate ? Blocks.DEEPSLATE_EMERALD_ORE : Blocks.EMERALD_ORE).defaultBlockState();
	}

	/**
	 * Exterior shell of rocky ore planetoids: almost entirely stone/cobblestone with only rare peeking ores (~3.5%).
	 */
	private static BlockState pickSurfaceStoneOrRareOre(
		final long planetSeed,
		final int x,
		final int y,
		final int z
	) {
		long h = mix(planetSeed ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L) ^ 0x502FACEL);
		int roll = Math.floorMod((int) (h >>> 16), 1000);
		if (roll < 18) {
			return Blocks.COAL_ORE.defaultBlockState();
		}
		if (roll < 28) {
			return Blocks.COPPER_ORE.defaultBlockState();
		}
		if (roll < 35) {
			return Blocks.IRON_ORE.defaultBlockState();
		}
		if (roll < 150) {
			return Blocks.COBBLESTONE.defaultBlockState();
		}
		if (roll < 220) {
			return Blocks.ANDESITE.defaultBlockState();
		}
		return Blocks.STONE.defaultBlockState();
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
