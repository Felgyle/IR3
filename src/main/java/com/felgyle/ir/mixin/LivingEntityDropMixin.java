package com.felgyle.ir.mixin;

import com.felgyle.ir.holddrop.mc.LootSource;
import com.felgyle.ir.trident.LoyalDropsHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Unified death-drop mixin supporting:
 * 1) Hold Drop to Throw KKP: tracks active kill DamageSource for Looting on thrown weapons.
 * 2) Better Tridents: captures death item drops & experience orbs as LoyalItemEntity / LoyalExperienceOrb
 *    when the killer used Loyalty.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityDropMixin {
	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
	private void ir$beginDeathLootTracking(final ServerLevel level, final DamageSource source, final CallbackInfo ci) {
		LootSource.push(source);
		LoyalDropsHandler.pushCapture(level, source);
	}

	@Inject(method = "dropAllDeathLoot", at = @At("RETURN"))
	private void ir$endDeathLootTracking(final ServerLevel level, final DamageSource source, final CallbackInfo ci) {
		LoyalDropsHandler.popCapture();
		LootSource.pop();
	}

	@WrapOperation(
		method = "dropExperience",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"
		)
	)
	private void ir$captureLoyalExperience(
		final ServerLevel level,
		final Vec3 pos,
		final int amount,
		final Operation<Void> original
	) {
		LoyalDropsHandler.Capture capture = LoyalDropsHandler.activeCapture();
		if (capture != null && capture.level() == level && amount > 0) {
			LoyalDropsHandler.awardExperienceOrbs(level, pos, amount, capture.owner(), capture.loyaltyLevel());
			return;
		}
		original.call(level, pos, amount);
	}
}
