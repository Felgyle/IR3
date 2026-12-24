package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.AfkReturnSoundController;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds raw keyboard input into {@link AfkReturnSoundController} so any key press resets the 5-minute AFK timer.
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	@Inject(method = "keyPress", at = @At("HEAD"))
	private void ir$recordKeyActivity(final long window, final int action, final KeyEvent event, final CallbackInfo ci) {
		AfkReturnSoundController.onKeyOrButtonInput();
	}
}
