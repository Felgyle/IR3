package com.felgyle.ir.mixin;

import com.felgyle.ir.holddrop.mc.Stun;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hold Drop to Throw KKP: stunned mobs cannot re-acquire targets until their headshot stun ends.
 */
@Mixin(Mob.class)
abstract class MobStunMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void ir$blockTargetWhileStunned(final @Nullable LivingEntity target, final CallbackInfo ci) {
		if (target != null && Stun.blocksTarget((Mob) (Object) this)) {
			ci.cancel();
		}
	}
}
