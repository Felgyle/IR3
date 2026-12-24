package com.felgyle.ir.space;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Predictable, concentric sphere lighting using ONLY ir:space_light_0..15 (never vanilla light_block or torches).
 * - Center core emits domeLightMaxLevel (default 15), stepping smoothly down across concentric shells
 *   toward domeLightMinLevel (default 8) near the outer glass perimeter.
 * - Underwater nodes in ocean/lagoon/river domes use waterlogged space_light_* with gentle concentric falloff.
 * - Cave spheres and underground carved caverns below the terrain surface receive ZERO space_light_* so they stay dark.
 * - Spacing, levels, and height bounds are all driven by SpaceConfig.
 */
public final class SpaceDomeLighting {
	private SpaceDomeLighting() {
	}

	public static void placeConcentricLights(
		final WorldGenLevel level,
		final int minX,
		final int maxX,
		final int minZ,
		final int maxZ,
		final BiomeDomeBuilder.DomeSpec dome,
		final SpaceWorldgenContext ctx,
		final BlockPos.MutableBlockPos cursor
	) {
		SpaceConfig cfg = SpaceConfig.get();
		if (!cfg.domeLightingEnabled) {
			return;
		}
		// Cave biomes remain genuinely dark for authentic underground ambiance and monster spawning.
		if (BiomeDomeBuilder.isCaveFamily(dome.family()) || BiomeDomeBuilder.isCaveBiome(dome.biomeId())) {
			return;
		}

		int r = dome.radius();
		int cx = dome.cx();
		int cy = dome.cy();
		int cz = dome.cz();
		if (cx + r < minX || cx - r > maxX || cz + r < minZ || cz - r > maxZ) {
			return;
		}

		int spacing = cfg.domeLightSpacing;
		int vSpacing = cfg.domeLightVerticalSpacing;
		int minHeightOffset = cfg.domeLightMinHeightOffset;
		int maxHeightOffset = cfg.domeLightMaxHeightOffset;
		int maxAirLight = cfg.domeLightMaxLevel;
		int minAirLight = cfg.domeLightMinLevel;
		int maxWaterLight = cfg.domeLightUnderwaterMaxLevel;
		int minWaterLight = cfg.domeLightUnderwaterMinLevel;

		int waterLevel = dome.waterLevel();
		boolean isOcean = BiomeDomeBuilder.isOceanFamily(dome.family());
		double effectiveRadius = Math.max(1.0D, r - 2.4D);

		int x0 = Math.max(minX, cx - r + 2);
		int x1 = Math.min(maxX, cx + r - 2);
		int z0 = Math.max(minZ, cz - r + 2);
		int z1 = Math.min(maxZ, cz + r - 2);
		int yMin = Math.max(level.getMinY() + 2, cy - r + 2);
		int yMax = Math.min(level.getMaxY() - 2, cy + r - 2);

		// Align the first lattice coordinate cleanly to the sphere's center (cx, cy, cz) for symmetric concentric shells.
		int startX = alignToGrid(x0, cx, spacing);
		int startZ = alignToGrid(z0, cz, spacing);
		int startY = alignToGrid(yMin, cy, vSpacing);

		for (int x = startX; x <= x1; x += spacing) {
			int dx = x - cx;
			for (int z = startZ; z <= z1; z += spacing) {
				int dz = z - cz;
				int hSq = dx * dx + dz * dz;
				if (hSq > effectiveRadius * effectiveRadius) {
					continue;
				}
				int terrainY = BiomeDomeBuilder.estimateTerrainSurfaceY(dome, ctx, x, z);
				int airFloorY = Math.max(terrainY, isOcean ? waterLevel : terrainY) + minHeightOffset;
				int airCeilY = Math.min(yMax, airFloorY + maxHeightOffset);

				for (int y = startY; y <= yMax; y += vSpacing) {
					int dy = y - cy;
					double distSq = hSq + (double) dy * dy;
					if (distSq > effectiveRadius * effectiveRadius) {
						continue;
					}
					cursor.set(x, y, z);
					if (!level.ensureCanWrite(cursor)) {
						continue;
					}
					BlockState existing = level.getBlockState(cursor);

					// 1. Air concentric lighting strictly ABOVE terrain/water surface (never inside underground caves!)
					if (existing.isAir()) {
						if (y < airFloorY || y > airCeilY) {
							continue;
						}
						double radial = Math.sqrt(distSq) / effectiveRadius;
						int lightLvl = concentricLevel(radial, maxAirLight, minAirLight);
						level.setBlock(cursor, SpaceLightBlock.stateForLevel(lightLvl, false), 2);
						continue;
					}

					// 2. Underwater concentric lighting (waterlogged space_light_*) for ocean/lagoon spheres
					if (
						existing.is(Blocks.WATER)
						&& existing.getFluidState().is(Fluids.WATER)
						&& existing.getFluidState().isSource()
						&& y <= waterLevel
						&& y >= terrainY + 2
					) {
						// Keep deep ocean trenches slightly dimmer than the bright upper shelf
						double radial = Math.sqrt(distSq) / effectiveRadius;
						double depthBias = Mth.clamp((waterLevel - y) / Math.max(8.0D, r * 0.75D), 0.0D, 1.0D);
						double combinedFalloff = Mth.clamp(radial * 0.72D + depthBias * 0.35D, 0.0D, 1.0D);
						int waterLight = concentricLevel(combinedFalloff, maxWaterLight, minWaterLight);
						if (waterLight > 0) {
							level.setBlock(cursor, SpaceLightBlock.stateForLevel(waterLight, true), 2);
						}
					}
				}
			}
		}
	}

	private static int alignToGrid(final int start, final int origin, final int step) {
		int rem = Math.floorMod(start - origin, step);
		return rem == 0 ? start : start + (step - rem);
	}

	/**
	 * Smooth concentric falloff: center (t=0) -> maxLevel, outer shell (t=1) -> minLevel.
	 */
	public static int concentricLevel(final double normalizedDist, final int maxLevel, final int minLevel) {
		double t = Mth.clamp(normalizedDist, 0.0D, 1.0D);
		int raw = (int) Math.round(Mth.lerp(t, maxLevel, minLevel));
		return Mth.clamp(raw, Math.min(minLevel, maxLevel), Math.max(minLevel, maxLevel));
	}
}
