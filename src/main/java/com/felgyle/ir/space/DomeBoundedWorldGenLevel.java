package com.felgyle.ir.space;

import com.felgyle.ir.world.level.block.PebbleBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.LevelTickAccess;
import org.jspecify.annotations.Nullable;

/**
 * WorldGenLevel wrapper scoped strictly to the interior of a Glass Biome Sphere AND the
 * currently loaded 3x3 WorldGenRegion window around the decorating chunk.
 * - Clips all feature/structure block placements to inside the glass shell (dist <= radius - 1.45),
 *   inside WorldGenRegion's writable zone, and outside the starter station protection zone.
 * - Guards all block/fluid/biome/height reads so features with wide offsets (e.g. seagrass -7..7,
 *   trees, coral) NEVER trigger WorldGenRegion "Exception generating new chunk" out-of-bounds crashes.
 * - Computes interior heightmaps skipping the outer glass roof, space_light_* blocks, and frozen-ocean
 *   surface ice (for OCEAN_FLOOR queries) so vanilla & modded PlacedFeatures land cleanly on interior terrain.
 */
public final class DomeBoundedWorldGenLevel implements WorldGenLevel {
	private final WorldGenLevel delegate;
	private final BiomeDomeBuilder.DomeSpec dome;
	private final int centerChunkX;
	private final int centerChunkZ;
	private final int minRegionBlockX;
	private final int maxRegionBlockX;
	private final int minRegionBlockZ;
	private final int maxRegionBlockZ;
	private final double maxInteriorRadiusSq;
	private final double maxTreeTrunkRadiusSq;
	private final double maxTreeCanopyRadiusSq;
	private final BiomeManager safeBiomeManager;
	private final boolean allowSculk;
	private final boolean allowAzalea;
	private final boolean allowTrees;
	private final boolean allowPebbles;
	private final List<BoundingBox> structureExclusionBoxes = new ArrayList<>();
	private boolean structureMode = false;
	private boolean treePlacementMode = false;
	private int treeCheckCanopyR = 4;
	private int treeCheckHeight = 10;
	private double treeCheckGlassPad = 2.2D;

	public DomeBoundedWorldGenLevel(
		final WorldGenLevel delegate,
		final ChunkPos centerChunk,
		final BiomeDomeBuilder.DomeSpec dome
	) {
		this.delegate = delegate;
		this.dome = dome;
		this.centerChunkX = centerChunk.x();
		this.centerChunkZ = centerChunk.z();
		this.minRegionBlockX = (this.centerChunkX - 1) << 4;
		this.maxRegionBlockX = ((this.centerChunkX + 1) << 4) + 15;
		this.minRegionBlockZ = (this.centerChunkZ - 1) << 4;
		this.maxRegionBlockZ = ((this.centerChunkZ + 1) << 4) + 15;
		double innerLimit = Math.max(2.0D, dome.radius() - 1.45D);
		double trunkLimit = Math.max(2.0D, dome.radius() - 4.2D);
		double canopyLimit = Math.max(2.0D, dome.radius() - 2.0D);
		this.maxInteriorRadiusSq = innerLimit * innerLimit;
		this.maxTreeTrunkRadiusSq = trunkLimit * trunkLimit;
		this.maxTreeCanopyRadiusSq = canopyLimit * canopyLimit;
		this.safeBiomeManager = new BiomeManager(this, BiomeManager.obfuscateSeed(delegate.getSeed()));
		this.allowSculk = dome.family() == BiomeDomeBuilder.Family.DEEP_DARK
			|| dome.biomeId().getPath().contains("deep_dark");
		this.allowTrees = dome.family() != BiomeDomeBuilder.Family.MUSHROOM
			&& !dome.biomeId().getPath().contains("mushroom");
		this.allowAzalea = this.allowTrees
			&& dome.family() != BiomeDomeBuilder.Family.PALE_GARDEN
			&& !dome.biomeId().getPath().contains("pale_garden");
		this.allowPebbles = isPebbleFriendlyFamily(dome.family());
	}

	private static boolean isPebbleFriendlyFamily(final BiomeDomeBuilder.Family f) {
		return switch (f) {
			case RIVER, BEACH, STONY_SHORE, TAIGA, OLD_TAIGA, PLAINS, MEADOW, FOREST, BIRCH,
				LUSH_CAVES, DRIPSTONE_CAVES -> true;
			default -> false;
		};
	}

	public void setStructureMode(final boolean structureMode) {
		this.structureMode = structureMode;
	}

	public void setTreePlacementMode(final boolean treePlacementMode) {
		this.treePlacementMode = treePlacementMode;
		if (treePlacementMode) {
			this.treeCheckCanopyR = 4;
			this.treeCheckHeight = 10;
			this.treeCheckGlassPad = 2.2D;
		}
	}

	/**
	 * Configures exact per-feature bounding-cylinder clearance checks against the curved glass dome
	 * so trees and giant mushrooms NEVER start growing where their trunk, leaves, or cap would clip glass.
	 */
	public void setTreePlacementProfile(final boolean enabled, final net.minecraft.resources.@Nullable Identifier featureKey) {
		this.treePlacementMode = enabled;
		if (!enabled) {
			return;
		}
		String p = featureKey != null ? featureKey.getPath() : "";
		if (p.contains("mega") || p.contains("dark_forest") || p.contains("dark_oak") || p.contains("pale_garden") || p.contains("pale_oak")) {
			this.treeCheckCanopyR = 5;
			this.treeCheckHeight = 13;
			this.treeCheckGlassPad = 2.2D;
		} else if (p.contains("jungle") || p.contains("spruce") || p.contains("pine") || p.contains("old_growth") || p.contains("rubber")) {
			this.treeCheckCanopyR = 4;
			this.treeCheckHeight = 14;
			this.treeCheckGlassPad = 2.2D;
		} else if (p.contains("cherry") || p.contains("acacia") || p.contains("savanna")) {
			this.treeCheckCanopyR = 5;
			this.treeCheckHeight = 10;
			this.treeCheckGlassPad = 2.2D;
		} else if (p.contains("mushroom") || p.contains("fungi")) {
			this.treeCheckCanopyR = 4;
			this.treeCheckHeight = 9;
			this.treeCheckGlassPad = 2.2D;
		} else if (p.contains("chorus")) {
			this.treeCheckCanopyR = 3;
			this.treeCheckHeight = 10;
			this.treeCheckGlassPad = 2.2D;
		} else {
			this.treeCheckCanopyR = 3;
			this.treeCheckHeight = 9;
			this.treeCheckGlassPad = 2.2D;
		}
	}

	public void addStructureExclusionBox(final BoundingBox box) {
		this.structureExclusionBoxes.add(box);
	}

	public boolean isAllowPebbles() {
		return this.allowPebbles;
	}

	public boolean isAllowTrees() {
		return this.allowTrees;
	}

	public boolean isInsideAnyStructureBox(final int x, final int y, final int z) {
		for (BoundingBox bb : this.structureExclusionBoxes) {
			if (x >= bb.minX() && x <= bb.maxX()
				&& y >= bb.minY() && y <= bb.maxY()
				&& z >= bb.minZ() && z <= bb.maxZ()) {
				return true;
			}
		}
		return false;
	}

	public boolean isHorizontallyInsideAnyStructureBox(final int x, final int z, final int extraPad) {
		for (BoundingBox bb : this.structureExclusionBoxes) {
			if (x >= bb.minX() - extraPad && x <= bb.maxX() + extraPad
				&& z >= bb.minZ() - extraPad && z <= bb.maxZ() + extraPad) {
				return true;
			}
		}
		return false;
	}

	private static boolean isSculkBlock(final BlockState state) {
		return state.is(Blocks.SCULK)
			|| state.is(Blocks.SCULK_VEIN)
			|| state.is(Blocks.SCULK_CATALYST)
			|| state.is(Blocks.SCULK_SENSOR)
			|| state.is(Blocks.CALIBRATED_SCULK_SENSOR)
			|| state.is(Blocks.SCULK_SHRIEKER);
	}

	private static boolean isAzaleaBlock(final BlockState state) {
		return state.is(Blocks.AZALEA)
			|| state.is(Blocks.FLOWERING_AZALEA)
			|| state.is(Blocks.AZALEA_LEAVES)
			|| state.is(Blocks.FLOWERING_AZALEA_LEAVES);
	}

	private static boolean isTreeBlock(final BlockState state) {
		return state.is(BlockTags.LOGS)
			|| state.is(BlockTags.LEAVES)
			|| state.is(BlockTags.SAPLINGS);
	}

	private static boolean isStructureOrManmadeBlock(final BlockState state) {
		return state.is(BlockTags.PLANKS)
			|| state.is(BlockTags.WOODEN_STAIRS)
			|| state.is(BlockTags.WOODEN_SLABS)
			|| state.is(BlockTags.WOODEN_FENCES)
			|| state.is(BlockTags.FENCE_GATES)
			|| state.is(BlockTags.STAIRS)
			|| state.is(BlockTags.SLABS)
			|| state.is(BlockTags.WALLS)
			|| state.is(BlockTags.STONE_BRICKS)
			|| state.is(BlockTags.WOOL)
			|| state.is(Blocks.COBBLESTONE)
			|| state.is(Blocks.MOSSY_COBBLESTONE)
			|| state.is(Blocks.BRICKS)
			|| state.is(Blocks.CHISELED_SANDSTONE)
			|| state.is(Blocks.CUT_SANDSTONE)
			|| state.is(Blocks.IRON_BARS)
			|| state.is(Blocks.CRAFTING_TABLE)
			|| state.is(Blocks.CHEST)
			|| state.is(Blocks.BARREL)
			|| state.is(Blocks.HAY_BLOCK);
	}

	private static boolean isNaturalSoilForTrees(final BlockState state) {
		return state.is(BlockTags.DIRT)
			|| state.is(Blocks.GRASS_BLOCK)
			|| state.is(Blocks.DIRT)
			|| state.is(Blocks.COARSE_DIRT)
			|| state.is(Blocks.PODZOL)
			|| state.is(Blocks.ROOTED_DIRT)
			|| state.is(Blocks.MUD)
			|| state.is(Blocks.MUDDY_MANGROVE_ROOTS)
			|| state.is(Blocks.MOSS_BLOCK)
			|| state.is(Blocks.MYCELIUM)
			|| state.is(Blocks.SNOW_BLOCK)
			|| state.is(Blocks.POWDER_SNOW)
			|| state.is(Blocks.CRIMSON_NYLIUM)
			|| state.is(Blocks.WARPED_NYLIUM)
			|| state.is(Blocks.END_STONE);
	}

	private static boolean isCanopyBlock(final BlockState state) {
		return state.is(BlockTags.LEAVES)
			|| state.is(BlockTags.LOGS)
			|| state.is(Blocks.MUSHROOM_STEM)
			|| state.is(Blocks.RED_MUSHROOM_BLOCK)
			|| state.is(Blocks.BROWN_MUSHROOM_BLOCK)
			|| state.is(Blocks.NETHER_WART_BLOCK)
			|| state.is(Blocks.WARPED_WART_BLOCK)
			|| state.is(Blocks.SHROOMLIGHT)
			|| state.is(Blocks.MANGROVE_ROOTS);
	}

	private static boolean isLooseSoilBlock(final BlockState state) {
		return state.is(Blocks.DIRT)
			|| state.is(Blocks.GRASS_BLOCK)
			|| state.is(Blocks.COARSE_DIRT)
			|| state.is(Blocks.PODZOL)
			|| state.is(Blocks.ROOTED_DIRT)
			|| state.is(Blocks.SAND)
			|| state.is(Blocks.RED_SAND)
			|| state.is(Blocks.GRAVEL)
			|| state.is(Blocks.CLAY)
			|| state.is(Blocks.MUD)
			|| state.is(Blocks.MOSS_BLOCK);
	}

	private static boolean isGroundFloraBlock(final BlockState state) {
		return state.is(BlockTags.FLOWERS)
			|| state.is(BlockTags.SMALL_FLOWERS)
			|| state.is(Blocks.SHORT_GRASS)
			|| state.is(Blocks.TALL_GRASS)
			|| state.is(Blocks.FERN)
			|| state.is(Blocks.LARGE_FERN)
			|| state.is(Blocks.BUSH)
			|| state.is(Blocks.DEAD_BUSH)
			|| state.is(Blocks.PUMPKIN)
			|| state.is(Blocks.PINK_PETALS)
			|| state.is(Blocks.WILDFLOWERS)
			|| state.is(Blocks.LEAF_LITTER);
	}

	public boolean isChunkInRegion(final int chunkX, final int chunkZ) {
		return Math.abs(chunkX - this.centerChunkX) <= 1 && Math.abs(chunkZ - this.centerChunkZ) <= 1;
	}

	public boolean isBlockInRegion(final int x, final int z) {
		return x >= this.minRegionBlockX && x <= this.maxRegionBlockX
			&& z >= this.minRegionBlockZ && z <= this.maxRegionBlockZ;
	}

	public boolean isInsideWritableInterior(final BlockPos pos) {
		int x = pos.getX();
		int y = pos.getY();
		int z = pos.getZ();
		if (!this.isBlockInRegion(x, z)) {
			return false;
		}
		if (y <= this.delegate.getMinY() + 1 || y >= this.delegate.getMaxY() - 1) {
			return false;
		}
		// Never overwrite the starter station at (0, 128, 0)
		if (Math.abs(x) <= 5 && Math.abs(z) <= 5 && y >= SpaceDimensions.SPAWN_Y - 2 && y <= SpaceDimensions.SPAWN_Y + 6) {
			return false;
		}
		double dx = x - this.dome.cx();
		double dy = y - this.dome.cy();
		double dz = z - this.dome.cz();
		return dx * dx + dy * dy + dz * dz <= this.maxInteriorRadiusSq;
	}

	@Override
	public long getSeed() {
		return this.delegate.getSeed();
	}

	@Override
	public boolean ensureCanWrite(final BlockPos pos) {
		return this.isInsideWritableInterior(pos) && this.delegate.ensureCanWrite(pos);
	}

	@Override
	public void setCurrentlyGenerating(final @Nullable Supplier<String> currentlyGenerating) {
		this.delegate.setCurrentlyGenerating(currentlyGenerating);
	}

	@Override
	public boolean setBlock(final BlockPos pos, final BlockState state, final int flags, final int recursionLeft) {
		if (!this.isInsideWritableInterior(pos) || !this.delegate.ensureCanWrite(pos)) {
			return false;
		}
		// Never allow vanilla light blocks or bedrock to overwrite sphere interiors
		if (state.is(Blocks.LIGHT) || state.is(Blocks.BEDROCK)) {
			return false;
		}
		// Sculk is strictly allowed ONLY inside deep_dark spheres!
		if (!this.allowSculk && isSculkBlock(state)) {
			return false;
		}
		// Azalea is strictly forbidden inside Pale Garden and Mushroom Fields spheres!
		if (!this.allowAzalea && isAzaleaBlock(state)) {
			return false;
		}
		if (!this.structureMode) {
			// Mushroom Fields spheres must NEVER grow wood trees (only giant mushrooms & mycelium flora!)
			if (!this.allowTrees && isTreeBlock(state)) {
				return false;
			}
			// Pebbles only spawn in appropriate rocky/river/forest biomes and NEVER inside/on structures, underwater, in snow/mushroom domes, or tightly clumped
			if (state.getBlock() instanceof PebbleBlock) {
				if (!this.allowPebbles || this.isInsideAnyStructureBox(pos.getX(), pos.getY(), pos.getZ())) {
					return false;
				}
				if (!this.delegate.getFluidState(pos).isEmpty()) {
					return false;
				}
				BlockState below = this.delegate.getBlockState(pos.below());
				if (isStructureOrManmadeBlock(below) || isCanopyBlock(below)
					|| below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.SNOW)
					|| below.is(Blocks.ICE) || below.is(Blocks.PACKED_ICE) || below.is(Blocks.BLUE_ICE)
					|| !below.isFaceSturdy(this.delegate, pos.below(), net.minecraft.core.Direction.UP)) {
					return false;
				}
				if (hasNearbyPebble(pos.getX(), pos.getY(), pos.getZ(), 2)) {
					return false;
				}
			}
			// Prevent stray out-of-place pumpkins from vegetation features
			if (state.is(Blocks.PUMPKIN)) {
				return false;
			}
			// Keep trees, flora, soil, and pebbles strictly clear of generated structures (allow snow layers on roofs!)
			if (this.isInsideAnyStructureBox(pos.getX(), pos.getY(), pos.getZ()) && !state.is(Blocks.SNOW) && !state.is(Blocks.ICE)) {
				if (isCanopyBlock(state) || isTreeBlock(state) || isGroundFloraBlock(state) || isLooseSoilBlock(state)) {
					return false;
				}
			}
			// Keep tree trunks & canopies safely back from the glass sphere shell so trees never get stuck in glass!
			if (isCanopyBlock(state) || isTreeBlock(state)) {
				double dx = pos.getX() - this.dome.cx();
				double dy = pos.getY() - this.dome.cy();
				double dz = pos.getZ() - this.dome.cz();
				double dSq = dx * dx + dy * dy + dz * dz;
				boolean isTrunk = state.is(BlockTags.LOGS) || state.is(Blocks.MUSHROOM_STEM);
				double limitSq = isTrunk ? this.maxTreeTrunkRadiusSq : this.maxTreeCanopyRadiusSq;
				if (dSq > limitSq) {
					return false;
				}
			}
			BlockState existing = this.delegate.getBlockState(pos);
			// Never let trees or foliage overwrite man-made structure blocks or spawn trunks atop existing canopies
			if (isStructureOrManmadeBlock(existing) && (isCanopyBlock(state) || isTreeBlock(state) || isGroundFloraBlock(state) || isLooseSoilBlock(state))) {
				return false;
			}
			if (state.is(BlockTags.LOGS) && existing.is(BlockTags.LEAVES)) {
				return false;
			}
			// Prevent dirt clumps, grass blocks, flowers, or ground flora from spawning inside or atop tree canopies!
			if (isCanopyBlock(existing) && (isLooseSoilBlock(state) || isGroundFloraBlock(state))) {
				return false;
			}
			if (isLooseSoilBlock(state) && pos.getY() > this.delegate.getMinY() + 1) {
				BlockState below = this.delegate.getBlockState(pos.below());
				if (below.isAir() || SpaceLightBlock.isSpaceLightState(below) || below.is(BlockTags.LEAVES) || isStructureOrManmadeBlock(below)) {
					return false;
				}
			}
			if (isGroundFloraBlock(state) && pos.getY() > this.delegate.getMinY() + 1) {
				BlockState below = this.delegate.getBlockState(pos.below());
				if (isCanopyBlock(below) || isStructureOrManmadeBlock(below)) {
					return false;
				}
			}
		}
		return this.delegate.setBlock(pos, state, flags, recursionLeft);
	}

	@Override
	public boolean removeBlock(final BlockPos pos, final boolean isMoving) {
		if (!this.isInsideWritableInterior(pos) || !this.delegate.ensureCanWrite(pos)) {
			return false;
		}
		return this.delegate.removeBlock(pos, isMoving);
	}

	@Override
	public boolean destroyBlock(final BlockPos pos, final boolean dropBlock, final @Nullable Entity entity, final int recursionLeft) {
		if (!this.isInsideWritableInterior(pos) || !this.delegate.ensureCanWrite(pos)) {
			return false;
		}
		return this.delegate.destroyBlock(pos, dropBlock, entity, recursionLeft);
	}

	@Override
	public boolean addFreshEntity(final Entity entity) {
		BlockPos pos = entity.blockPosition();
		if (!this.isInsideWritableInterior(pos)) {
			return false;
		}
		return this.delegate.addFreshEntity(entity);
	}

	private boolean hasNearbyPebble(final int x, final int y, final int z, final int radius) {
		BlockPos.MutableBlockPos scan = new BlockPos.MutableBlockPos();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -1; dy <= 1; dy++) {
					if (dx == 0 && dy == 0 && dz == 0) {
						continue;
					}
					int nx = x + dx;
					int ny = y + dy;
					int nz = z + dz;
					if (!this.isBlockInRegion(nx, nz)) {
						continue;
					}
					if (this.delegate.getBlockState(scan.set(nx, ny, nz)).getBlock() instanceof PebbleBlock) {
						return true;
					}
				}
			}
		}
		return false;
	}

	@Override
	public int getHeight(final Heightmap.Types type, final int x, final int z) {
		if (!this.isBlockInRegion(x, z)) {
			return this.delegate.getMinY();
		}
		double dx = x - this.dome.cx();
		double dz = z - this.dome.cz();
		double maxR = this.dome.radius() - 1.5D;
		double remSq = maxR * maxR - (dx * dx + dz * dz);
		if (remSq <= 0.0D) {
			return this.delegate.getMinY();
		}
		int halfH = (int) Math.floor(Math.sqrt(remSq));
		int topY = Math.min(this.delegate.getMaxY() - 2, this.dome.cy() + halfH);
		int botY = Math.max(this.delegate.getMinY() + 2, this.dome.cy() - halfH);

		// In tree/mushroom placement mode: reject positions too close to the glass rim or structures
		// BEFORE the trunk/cap even begins generating!
		if (this.treePlacementMode) {
			double horizDist = Math.hypot(dx, dz);
			if (horizDist > this.dome.radius() - (this.treeCheckCanopyR + 2.5D)) {
				return this.delegate.getMinY();
			}
			if (this.isHorizontallyInsideAnyStructureBox(x, z, 2)) {
				return this.delegate.getMinY();
			}
		}

		boolean oceanFloorMode = (type == Heightmap.Types.OCEAN_FLOOR || type == Heightmap.Types.OCEAN_FLOOR_WG);
		boolean skipCanopy = (this.treePlacementMode
			|| type == Heightmap.Types.WORLD_SURFACE_WG
			|| type == Heightmap.Types.WORLD_SURFACE
			|| type == Heightmap.Types.OCEAN_FLOOR_WG
			|| type == Heightmap.Types.OCEAN_FLOOR
			|| type == Heightmap.Types.MOTION_BLOCKING
			|| type == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);
		Predicate<BlockState> predicate = type.isOpaque();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int y = topY; y >= botY; y--) {
			cursor.set(x, y, z);
			BlockState state = this.delegate.getBlockState(cursor);
			if (state.isAir() || SpaceLightBlock.isSpaceLightState(state) || state.is(Blocks.GLASS)) {
				continue;
			}
			// Never let heightmap-driven soil/flora/trees/pebbles land on top of tree leaves, logs, or giant mushroom caps!
			if (state.is(BlockTags.LEAVES)) {
				continue;
			}
			if (skipCanopy && isCanopyBlock(state)) {
				continue;
			}
			// For OCEAN_FLOOR heightmaps inside frozen oceans, look beneath surface ice sheets to reach the real seabed!
			if (oceanFloorMode && (state.is(Blocks.ICE) || state.is(Blocks.SNOW)) && y >= this.dome.waterLevel() - 1) {
				continue;
			}
			if (predicate.test(state)) {
				int resultY = y + 1;
				if (this.treePlacementMode) {
					// Verify entire bounding cylinder (trunk + canopy width + full height) fits cleanly inside the glass sphere!
					if (!treeFitsUnderGlassDome(x, resultY, z) || !isNaturalSoilForTrees(state) || isStructureOrManmadeBlock(state)) {
						return this.delegate.getMinY();
					}
					// Reject if another tree trunk/canopy already occupies this exact column right above ground
					for (int cy = resultY; cy <= Math.min(topY, resultY + 4); cy++) {
						BlockState above = this.delegate.getBlockState(cursor.set(x, cy, z));
						if (above.is(BlockTags.LOGS) || above.is(Blocks.MUSHROOM_STEM) || isStructureOrManmadeBlock(above)) {
							return this.delegate.getMinY();
						}
					}
				}
				return resultY;
			}
		}
		return botY;
	}

	private boolean treeFitsUnderGlassDome(final int x, final int baseY, final int z) {
		int cr = this.treeCheckCanopyR;
		int h = this.treeCheckHeight;
		double pad = this.treeCheckGlassPad;
		int midY = baseY + Math.max(3, h / 2);
		int topY = baseY + h;
		if (!BiomeDomeBuilder.insideInterior(this.dome, x, topY, z, pad)) {
			return false;
		}
		int[][] offsets = {
			{cr, 0}, {-cr, 0}, {0, cr}, {0, -cr},
			{cr - 1, cr - 1}, {cr - 1, -(cr - 1)}, {-(cr - 1), cr - 1}, {-(cr - 1), -(cr - 1)}
		};
		for (int[] off : offsets) {
			if (!BiomeDomeBuilder.insideInterior(this.dome, x + off[0], midY, z + off[1], pad)
				|| !BiomeDomeBuilder.insideInterior(this.dome, x + off[0], topY, z + off[1], pad)) {
				return false;
			}
		}
		return true;
	}

	@Override
	public int getSeaLevel() {
		return this.dome.waterLevel();
	}

	@Override
	public ServerLevel getLevel() {
		return this.delegate.getLevel();
	}

	@Override
	public DifficultyInstance getCurrentDifficultyAt(final BlockPos pos) {
		return this.delegate.getCurrentDifficultyAt(pos);
	}

	@Override
	public long nextSubTickCount() {
		return this.delegate.nextSubTickCount();
	}

	@Override
	public LevelData getLevelData() {
		return this.delegate.getLevelData();
	}

	@Override
	public @Nullable MinecraftServer getServer() {
		return this.delegate.getServer();
	}

	@Override
	public ChunkSource getChunkSource() {
		return this.delegate.getChunkSource();
	}

	@Override
	public RandomSource getRandom() {
		return this.delegate.getRandom();
	}

	@Override
	public void playSound(
		final @Nullable Entity entity,
		final BlockPos pos,
		final SoundEvent sound,
		final SoundSource source,
		final float volume,
		final float pitch
	) {
		this.delegate.playSound(entity, pos, sound, source, volume, pitch);
	}

	@Override
	public void addParticle(
		final ParticleOptions options,
		final double x,
		final double y,
		final double z,
		final double xd,
		final double yd,
		final double zd
	) {
		this.delegate.addParticle(options, x, y, z, xd, yd, zd);
	}

	@Override
	public void levelEvent(final @Nullable Entity entity, final int type, final BlockPos pos, final int data) {
		this.delegate.levelEvent(entity, type, pos, data);
	}

	@Override
	public void gameEvent(final Holder<GameEvent> event, final Vec3 pos, final GameEvent.Context context) {
		this.delegate.gameEvent(event, pos, context);
	}

	@Override
	public ChunkAccess getChunk(final int x, final int z) {
		int cx = Mth.clamp(x, this.centerChunkX - 1, this.centerChunkX + 1);
		int cz = Mth.clamp(z, this.centerChunkZ - 1, this.centerChunkZ + 1);
		return this.delegate.getChunk(cx, cz, ChunkStatus.EMPTY, true);
	}

	@Override
	public @Nullable ChunkAccess getChunk(final int x, final int z, final ChunkStatus status, final boolean load) {
		if (!this.isChunkInRegion(x, z)) {
			return null;
		}
		ChunkStatus safeStatus = status.isOrAfter(ChunkStatus.FEATURES) ? ChunkStatus.EMPTY : status;
		return this.delegate.getChunk(x, z, safeStatus, load);
	}

	@Override
	public boolean hasChunk(final int x, final int z) {
		return this.isChunkInRegion(x, z) && this.delegate.hasChunk(x, z);
	}

	@Override
	public int getSkyDarken() {
		return this.delegate.getSkyDarken();
	}

	@Override
	public BiomeManager getBiomeManager() {
		return this.safeBiomeManager;
	}

	@Override
	public Holder<Biome> getUncachedNoiseBiome(final int qx, final int qy, final int qz) {
		int clampedQx = Mth.clamp(qx, (this.centerChunkX - 1) << 2, ((this.centerChunkX + 1) << 2) + 3);
		int clampedQz = Mth.clamp(qz, (this.centerChunkZ - 1) << 2, ((this.centerChunkZ + 1) << 2) + 3);
		return this.delegate.getUncachedNoiseBiome(clampedQx, qy, clampedQz);
	}

	@Override
	public boolean isClientSide() {
		return this.delegate.isClientSide();
	}

	@Override
	public DimensionType dimensionType() {
		return this.delegate.dimensionType();
	}

	@Override
	public RegistryAccess registryAccess() {
		return this.delegate.registryAccess();
	}

	@Override
	public FeatureFlagSet enabledFeatures() {
		return this.delegate.enabledFeatures();
	}

	@Override
	public EnvironmentAttributeReader environmentAttributes() {
		return this.delegate.environmentAttributes();
	}

	@Override
	public LevelLightEngine getLightEngine() {
		return this.delegate.getLightEngine();
	}

	@Override
	public WorldBorder getWorldBorder() {
		return this.delegate.getWorldBorder();
	}

	@Override
	public @Nullable BlockGetter getChunkForCollisions(final int chunkX, final int chunkZ) {
		if (!this.isChunkInRegion(chunkX, chunkZ)) {
			return null;
		}
		return this.delegate.getChunkForCollisions(chunkX, chunkZ);
	}

	@Override
	public List<VoxelShape> getEntityCollisions(final @Nullable Entity entity, final AABB box) {
		return this.delegate.getEntityCollisions(entity, box);
	}

	@Override
	public List<Entity> getEntities(final @Nullable Entity except, final AABB box, final Predicate<? super Entity> predicate) {
		return this.delegate.getEntities(except, box, predicate);
	}

	@Override
	public <T extends Entity> List<T> getEntities(final EntityTypeTest<Entity, T> test, final AABB box, final Predicate<? super T> predicate) {
		return this.delegate.getEntities(test, box, predicate);
	}

	@Override
	public List<? extends Player> players() {
		return this.delegate.players();
	}

	@Override
	public @Nullable BlockEntity getBlockEntity(final BlockPos pos) {
		if (!this.isBlockInRegion(pos.getX(), pos.getZ())) {
			return null;
		}
		return this.delegate.getBlockEntity(pos);
	}

	@Override
	public BlockState getBlockState(final BlockPos pos) {
		if (!this.isBlockInRegion(pos.getX(), pos.getZ()) || pos.getY() < this.delegate.getMinY() || pos.getY() > this.delegate.getMaxY()) {
			return Blocks.AIR.defaultBlockState();
		}
		return this.delegate.getBlockState(pos);
	}

	@Override
	public FluidState getFluidState(final BlockPos pos) {
		if (!this.isBlockInRegion(pos.getX(), pos.getZ()) || pos.getY() < this.delegate.getMinY() || pos.getY() > this.delegate.getMaxY()) {
			return Fluids.EMPTY.defaultFluidState();
		}
		return this.delegate.getFluidState(pos);
	}

	@Override
	public LevelTickAccess<Block> getBlockTicks() {
		return this.delegate.getBlockTicks();
	}

	@Override
	public LevelTickAccess<Fluid> getFluidTicks() {
		return this.delegate.getFluidTicks();
	}

	@Override
	public int getMinY() {
		return this.delegate.getMinY();
	}

	@Override
	public int getHeight() {
		return this.delegate.getHeight();
	}

	@Override
	public boolean isStateAtPosition(final BlockPos pos, final Predicate<BlockState> predicate) {
		return predicate.test(this.getBlockState(pos));
	}

	@Override
	public boolean isFluidAtPosition(final BlockPos pos, final Predicate<FluidState> predicate) {
		return predicate.test(this.getFluidState(pos));
	}

	@Override
	public BlockPos getHeightmapPos(final Heightmap.Types type, final BlockPos pos) {
		return new BlockPos(pos.getX(), this.getHeight(type, pos.getX(), pos.getZ()), pos.getZ());
	}

	@Override
	public <T extends BlockEntity> java.util.Optional<T> getBlockEntity(
		final BlockPos pos,
		final net.minecraft.world.level.block.entity.BlockEntityType<T> type
	) {
		if (!this.isBlockInRegion(pos.getX(), pos.getZ())) {
			return java.util.Optional.empty();
		}
		return this.delegate.getBlockEntity(pos, type);
	}
}
