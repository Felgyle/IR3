package com.felgyle.ir.compat;

import com.felgyle.ir.space.SpaceDimensions;
import com.felgyle.ir.space.SpaceLightMeltingHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Version-isolated adapter for IceBlock / FrostedIceBlock / SnowLayerBlock melting hooks (MC 26.3).
 * In ir:space, NO type of ice may ever melt under any condition (torch, lava, glowstone, skylight, or space_light_*).
 */
public final class SpaceLightMeltingCompat {
	private static final int SNOW_MELT_THRESHOLD = 11;
	private static final int ICE_BASE_MELT_THRESHOLD = 11;

	private SpaceLightMeltingCompat() {
	}

	public static boolean isIceMeltingDisabled(final Level level) {
		return SpaceDimensions.isSpace(level);
	}

	public static int adjustSnowBlockLight(final ServerLevel level, final BlockPos pos, final int rawBlockLight) {
		return SpaceLightMeltingHelper.effectiveMeltingBlockLight(level, pos, rawBlockLight, SNOW_MELT_THRESHOLD);
	}

	public static int adjustIceBlockLight(final ServerLevel level, final BlockPos pos, final BlockState iceState, final int rawBlockLight) {
		if (SpaceDimensions.isSpace(level)) {
			return 0;
		}
		int threshold = ICE_BASE_MELT_THRESHOLD - iceState.getLightDampening();
		return SpaceLightMeltingHelper.effectiveMeltingBlockLight(level, pos, rawBlockLight, threshold);
	}
}
