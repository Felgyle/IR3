package com.felgyle.ir.mixin;

import com.felgyle.ir.compat.SpaceLightMeltingCompat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Why: SnowLayerBlock.randomTick melts snow layers whenever block light exceeds 11.
 * Fabric API has no event for snow melting ticks; this thin hook delegates to SpaceLightMeltingCompat
 * so ir:space_light_0..15 illuminate snowy biomes without melting snow, while real torches/lava still melt it.
 * Fallback: If SnowLayerBlock.randomTick changes signature, re-target the LightLayer.BLOCK brightness check.
 */
@Mixin(SnowLayerBlock.class)
public abstract class SnowLayerBlockSpaceLightMixin {
	@ModifyExpressionValue(
		method = "randomTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerLevel;getBrightness(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I"
		)
	)
	private int ir$preventSpaceLightSnowMelting(
		final int originalBlockLight,
		final BlockState state,
		final ServerLevel level,
		final BlockPos pos,
		final RandomSource random
	) {
		return SpaceLightMeltingCompat.adjustSnowBlockLight(level, pos, originalBlockLight);
	}
}
