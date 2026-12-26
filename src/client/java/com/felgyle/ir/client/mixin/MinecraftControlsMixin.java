package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.holddrop.ClientThrow;
import com.felgyle.ir.client.holddrop.HoldDropClient;
import com.felgyle.ir.client.trident.TridentMeleeJabHandler;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Unified Minecraft client controls mixin:
 * 1) Hold Drop to Throw KKP: blocks attacks while charging, prevents punching thrown items,
 *    handles right-click charge/cancel/stuck-weapon pickup.
 * 2) Better Tridents: keeps melee jab pose without equip dip on air/block swings.
 */
@Mixin(Minecraft.class)
abstract class MinecraftControlsMixin {
	@Shadow
	public @Nullable LocalPlayer player;

	@Shadow
	public @Nullable MultiPlayerGameMode gameMode;

	@Shadow
	private int rightClickDelay;

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void ir$holdDropStartAttack(final CallbackInfoReturnable<Boolean> cir) {
		if (HoldDropClient.isBlockingAttack() || ClientThrow.useKey(false, true, InteractionHand.MAIN_HAND)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
	private void ir$holdDropContinueAttack(final boolean leftClick, final CallbackInfo ci) {
		if (leftClick && HoldDropClient.isBlockingAttack()) {
			ci.cancel();
		}
	}

	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void ir$holdDropStartUseItem(final CallbackInfo ci) {
		if (this.gameMode != null && !this.gameMode.isDestroying() && this.player != null && !this.player.isHandsBusy()) {
			if (ClientThrow.useKey(true, false, InteractionHand.MAIN_HAND)) {
				this.rightClickDelay = 4;
				ci.cancel();
			}
		}
	}

	@WrapWithCondition(
		method = "startAttack",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;resetAttackStrengthTicker()V")
	)
	private boolean ir$betterTridentsKeepJabPose(final LocalPlayer player) {
		if (!TridentMeleeJabHandler.isMeleeJabItem(player.getMainHandItem())) {
			return true;
		}
		player.resetOnlyAttackStrengthTicker();
		return false;
	}
}
