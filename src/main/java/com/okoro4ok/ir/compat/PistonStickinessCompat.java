package com.okoro4ok.ir.compat;

import com.okoro4ok.ir.piston.SiliconeStickiness;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Version-specific adapter bridging Minecraft's BlockState piston checks to SiliconeStickiness.
 */
public final class PistonStickinessCompat {
	private PistonStickinessCompat() {
	}

	public static boolean isSiliconeSticky(final BlockState state) {
		return SiliconeStickiness.isSticky(state.getBlock());
	}

	public static boolean canStickToEachOther(
		final boolean vanillaResult,
		final BlockState state1,
		final BlockState state2
	) {
		return SiliconeStickiness.canStickToEachOther(vanillaResult, state1.getBlock(), state2.getBlock());
	}
}
