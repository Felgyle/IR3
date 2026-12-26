package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.holddrop.ClientThrow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hold Drop to Throw KKP: slows walking & cancels sprinting while charging a throw when slowCharge rule is enabled.
 */
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void ir$holdDropSlowWhileCharging(final CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			ClientThrow.slow((KeyboardInput) (Object) this, mc.player);
		}
	}
}
