package com.okoro4ok.ir.piston;

import com.okoro4ok.ir.registry.ModBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Pure stickiness rules for silicone blocks when moved by pistons.
 */
public final class SiliconeStickiness {
	private SiliconeStickiness() {
	}

	public static boolean isSticky(final Block block) {
		return block == ModBlocks.SILICONE_BLOCK;
	}

	public static boolean canStickToEachOther(final boolean vanillaResult, final Block first, final Block second) {
		if (isMutuallyNonSticky(first, second)) {
			return false;
		}
		if (isSticky(first) || isSticky(second)) {
			return true;
		}
		return vanillaResult;
	}

	private static boolean isMutuallyNonSticky(final Block first, final Block second) {
		return (isSticky(first) && isVanillaNonCompatibleSticky(second))
			|| (isSticky(second) && isVanillaNonCompatibleSticky(first));
	}

	private static boolean isVanillaNonCompatibleSticky(final Block block) {
		return block == Blocks.SLIME_BLOCK || block == Blocks.HONEY_BLOCK;
	}
}
