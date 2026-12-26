package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.trident.TridentMeleeJabHandler;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Better Tridents: prevents melee Trident jab from re-triggering the item equip dip animation.
 */
@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
	@WrapWithCondition(
		method = "attack",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;resetAttackStrengthTicker()V")
	)
	private boolean ir$keepJabPoseOnEntityAttack(final Player player) {
		if (!TridentMeleeJabHandler.isMeleeJabItem(player.getMainHandItem())) {
			return true;
		}
		player.resetOnlyAttackStrengthTicker();
		return false;
	}
}
