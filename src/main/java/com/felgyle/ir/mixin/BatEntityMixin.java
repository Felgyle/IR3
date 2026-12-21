package com.felgyle.ir.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Ported from Nocturnal Bats (MIT, Estecka):
 * Allows bats to spawn above sea level and come out naturally on the surface at night!
 */
@Mixin(Bat.class)
public abstract class BatEntityMixin {
	@Redirect(
		method = "checkBatSpawnRules",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getY()I", ordinal = 0)
	)
	private static int ir$spawnAtAllAltitudes(final BlockPos spawnPos) {
		return Integer.MIN_VALUE;
	}

	@Redirect(
		method = "checkBatSpawnRules",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/LevelAccessor;getMaxLocalRawBrightness(Lnet/minecraft/core/BlockPos;)I"
		)
	)
	private static int ir$fearNotSkylight(final LevelAccessor level, final BlockPos pos) {
		int darkness = level.getSkyDarken() * 12 / 6;
		return level.getMaxLocalRawBrightness(pos, darkness);
	}
}
