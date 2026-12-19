package com.okoro4ok.ir.client.mixin;

import com.okoro4ok.ir.client.sign.RubberSignEditRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.HangingSignEditScreen;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HangingSignEditScreen.class)
public abstract class HangingSignEditScreenMixin extends AbstractSignEditScreen {
	protected HangingSignEditScreenMixin(final SignBlockEntity sign, final SignTextSlot slot, final boolean shouldFilter) {
		super(sign, slot, shouldFilter);
	}

	// Why: Vanilla HangingSignEditScreen hardcodes minecraft:textures/gui/hanging_signs/<woodType.name()>.png,
	// which breaks for namespaced mod WoodTypes like ir:rubber. Fallback: remove if Fabric adds sign GUI hooks.
	@Inject(method = "extractSignBackground", at = @At("HEAD"), cancellable = true)
	private void ir$renderRubberHangingSignBackground(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if (RubberSignEditRenderer.isRubberWood(this.woodType)) {
			RubberSignEditRenderer.renderHangingSignBackground(graphics);
			ci.cancel();
		}
	}
}
