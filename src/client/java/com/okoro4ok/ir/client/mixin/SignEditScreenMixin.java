package com.okoro4ok.ir.client.mixin;

import com.okoro4ok.ir.client.sign.RubberSignEditRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SignEditScreen.class)
public abstract class SignEditScreenMixin extends AbstractSignEditScreen {
	@Shadow
	@Final
	private int displayedHeight;

	protected SignEditScreenMixin(final SignBlockEntity sign, final SignTextSlot slot, final boolean shouldFilter) {
		super(sign, slot, shouldFilter);
	}

	// Why: Vanilla SignEditScreen hardcodes minecraft:textures/gui/signs/<woodType.name()>.png,
	// which breaks for namespaced mod WoodTypes like ir:rubber. Fallback: remove if Fabric adds sign GUI hooks.
	@Inject(method = "extractSignBackground", at = @At("HEAD"), cancellable = true)
	private void ir$renderRubberSignBackground(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if (RubberSignEditRenderer.isRubberWood(this.woodType)) {
			RubberSignEditRenderer.renderSignBackground(graphics, this.displayedHeight);
			ci.cancel();
		}
	}
}
