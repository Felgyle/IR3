package com.felgyle.ir.mixin;

import com.felgyle.ir.compat.SpaceLightMeltingCompat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Why: IceBlock.randomTick melts ice whenever block light exceeds (11 - lightDampening), and IceBlock.melt
 * converts any IceBlock subclass (ICE, FROSTED_ICE, etc.) into water or air.
 * In ir:space, NO type of ice may melt under ANY light or heat source. Outside ir:space, ir:space_light_0..15
 * still avoid melting ice while real torches/lava continue to work normally.
 */
@Mixin(IceBlock.class)
public abstract class IceBlockSpaceLightMixin {
	@ModifyExpressionValue(
		method = "randomTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerLevel;getBrightness(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I"
		)
	)
	private int ir$preventSpaceLightIceMelting(
		final int originalBlockLight,
		final BlockState state,
		final ServerLevel level,
		final BlockPos pos,
		final RandomSource random
	) {
		return SpaceLightMeltingCompat.adjustIceBlockLight(level, pos, state, originalBlockLight);
	}

	@Inject(method = "melt", at = @At("HEAD"), cancellable = true)
	private void ir$cancelAllIceMeltingInSpace(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final CallbackInfo ci
	) {
		if (SpaceLightMeltingCompat.isIceMeltingDisabled(level)) {
			ci.cancel();
		}
	}
}
