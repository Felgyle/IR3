package com.felgyle.ir.mixin;

import com.felgyle.ir.network.ExtraMechanicsNetworking;
import com.felgyle.ir.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Broadcasts a pancake squish animation whenever any LivingEntity takes a Mace smash hit from height,
 * and plays one random meme/impact sound when that smash hit is fatal.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPancakeMaceMixin {
	@Inject(method = "hurtServer", at = @At("RETURN"))
	private void ir$onMaceSmashHurt(
		final ServerLevel level,
		final DamageSource source,
		final float amount,
		final CallbackInfoReturnable<Boolean> cir
	) {
		if (!Boolean.TRUE.equals(cir.getReturnValue())) {
			return;
		}
		if (!source.is(DamageTypes.MACE_SMASH)) {
			return;
		}
		LivingEntity self = (LivingEntity) (Object) this;
		boolean fatal = !self.isAlive() || self.getHealth() <= 0.0F;
		ExtraMechanicsNetworking.broadcastPancakeSquish(self, fatal);
		if (fatal) {
			float pitch = 0.97F + level.getRandom().nextFloat() * 0.06F;
			level.playSound(null, self.getX(), self.getY(), self.getZ(), ModSounds.MACE_ONESHOT, SoundSource.PLAYERS, 1.0F, pitch);
		}
	}
}
