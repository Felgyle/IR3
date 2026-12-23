package com.felgyle.ir.space;

import com.felgyle.ir.IndustrialReNew;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pure gameplay rules preventing ir:space_light_0..15 (and any block in #ir:non_melting_light_sources)
 * from melting snow layers or ice blocks, while preserving normal melting from torches, lava, etc.
 */
public final class SpaceLightMeltingHelper {
	public static final TagKey<Block> NON_MELTING_LIGHT_SOURCES = TagKey.create(
		Registries.BLOCK,
		IndustrialReNew.id("non_melting_light_sources")
	);

	private static final int MAX_LIGHT = 15;

	private SpaceLightMeltingHelper() {
	}

	public static boolean isNonMeltingLightSource(final BlockState state) {
		return state.getBlock() instanceof SpaceLightBlock || state.is(NON_MELTING_LIGHT_SOURCES);
	}

	/**
	 * Adjusts the effective block-light brightness seen by IceBlock / SnowLayerBlock randomTick melting checks.
	 * Only scans the small Manhattan neighborhood (radius <= 4) when rawBlockLight already exceeds threshold.
	 * If a real melting light source (torch, glowstone, lava, etc.) can reach > threshold at pos, melting still happens.
	 * If ONLY non-melting light sources (ir:space_light_*) cause the light level, returns 0 so snow/ice never melts.
	 */
	public static int effectiveMeltingBlockLight(
		final ServerLevel level,
		final BlockPos pos,
		final int rawBlockLight,
		final int meltThreshold
	) {
		if (rawBlockLight <= meltThreshold) {
			return rawBlockLight;
		}
		int maxRange = MAX_LIGHT - meltThreshold - 1;
		if (maxRange < 0) {
			return rawBlockLight;
		}
		int cx = pos.getX();
		int cy = pos.getY();
		int cz = pos.getZ();
		int minY = level.getMinY();
		int maxY = level.getMaxY();

		boolean sawNonMeltingLight = false;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dx = -maxRange; dx <= maxRange; dx++) {
			int remX = maxRange - Math.abs(dx);
			for (int dy = -remX; dy <= remX; dy++) {
				int y = cy + dy;
				if (y < minY || y > maxY) {
					continue;
				}
				int remXY = remX - Math.abs(dy);
				for (int dz = -remXY; dz <= remXY; dz++) {
					cursor.set(cx + dx, y, cz + dz);
					if (!level.isLoaded(cursor)) {
						continue;
					}
					BlockState neighbor = level.getBlockState(cursor);
					int emission = neighbor.getLightEmission();
					if (emission <= meltThreshold) {
						continue;
					}
					int manhattan = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
					if (emission - manhattan <= meltThreshold) {
						continue;
					}
					if (isNonMeltingLightSource(neighbor)) {
						sawNonMeltingLight = true;
					} else {
						// A normal heat/light source (torch, lava, lantern, etc.) can legitimately melt this block.
						return rawBlockLight;
					}
				}
			}
		}

		return sawNonMeltingLight ? 0 : rawBlockLight;
	}
}
