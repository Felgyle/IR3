package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.gui.CustomScrollbarControl;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractScrollArea.class)
public abstract class AbstractScrollAreaMixin implements CustomScrollbarControl {
	@Unique
	private boolean ir$hideDefaultScrollbar = false;

	@Override
	public void ir$setHideDefaultScrollbar(final boolean hide) {
		this.ir$hideDefaultScrollbar = hide;
	}

	@Inject(method = "extractScrollbar", at = @At("HEAD"), cancellable = true)
	private void ir$cancelDefaultScrollbar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final CallbackInfo ci) {
		if (this.ir$hideDefaultScrollbar) {
			ci.cancel();
		}
	}

	@Inject(method = "isOverScrollbar", at = @At("HEAD"), cancellable = true)
	private void ir$disableDefaultScrollbarHitbox(final double mouseX, final double mouseY, final CallbackInfoReturnable<Boolean> cir) {
		if (this.ir$hideDefaultScrollbar) {
			cir.setReturnValue(false);
		}
	}
}
