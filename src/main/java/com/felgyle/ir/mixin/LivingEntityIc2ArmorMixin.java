package com.felgyle.ir.mixin;

import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks {@link LivingEntity#hurtServer} to apply EU-powered damage absorption for IC2 NanoSuit, QuantumSuit,
 * Hazmat Suit, and Rubber Boots without damaging unbreakable electric armor durability.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityIc2ArmorMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, index = 3)
	private float ir$applyIc2ArmorReduction(final float amount, final ServerLevel level, final DamageSource source) {
		return Ic2ArmorHandler.modifyIncomingDamage((LivingEntity) (Object) this, level, source, amount);
	}

	@Inject(
		method = "hurtServer",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;isInvulnerableTo(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)Z"
		),
		cancellable = true
	)
	private void ir$cancelFullyAbsorbedIc2Damage(
		final ServerLevel level,
		final DamageSource source,
		final float amount,
		final CallbackInfoReturnable<Boolean> cir
	) {
		if (amount <= 0.0F) {
			cir.setReturnValue(false);
		}
	}
}
