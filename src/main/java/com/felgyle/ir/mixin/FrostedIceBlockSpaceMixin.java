package com.felgyle.ir.mixin;

import com.felgyle.ir.compat.SpaceLightMeltingCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FrostedIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Why: FrostedIceBlock ages and melts via slightlyMelt() from its own scheduled tick(), bypassing IceBlock.randomTick().
 * In ir:space, NO type of ice (including frosted ice from Frost Walker) may crack, age, or melt.
 */
@Mixin(FrostedIceBlock.class)
public abstract class FrostedIceBlockSpaceMixin {
	@Inject(method = "slightlyMelt", at = @At("HEAD"), cancellable = true)
	private void ir$cancelFrostedIceMeltingInSpace(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final CallbackInfoReturnable<Boolean> cir
	) {
		if (SpaceLightMeltingCompat.isIceMeltingDisabled(level)) {
			cir.setReturnValue(false);
		}
	}
}
