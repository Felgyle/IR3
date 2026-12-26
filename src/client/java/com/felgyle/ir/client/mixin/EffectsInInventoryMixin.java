package com.felgyle.ir.client.mixin;

import com.google.common.collect.Ordering;
import com.felgyle.ir.client.inventory.ContainerScreenBounds;
import com.felgyle.ir.client.inventory.ExpandableInventoryController;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Smoothly slides inventory potion effects from the right edge of the inventory
 * to the left edge whenever the expandable accessory bar opens, preventing any overlap
 * with the Creative side accessory drawer and smoothly returning them on close.
 */
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
	@Shadow
	@Final
	private AbstractContainerScreen<?> screen;

	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	protected abstract Component getEffectName(MobEffectInstance effect);

	@Shadow
	protected abstract int extractBackground(
		GuiGraphicsExtractor graphics,
		Font font,
		Component name,
		Component duration,
		int x,
		int y,
		boolean ambient,
		int maxWidth
	);

	@Shadow
	protected abstract void extractText(
		GuiGraphicsExtractor graphics,
		Component name,
		Component duration,
		Font font,
		int x,
		int y,
		int width,
		int spacing,
		int mouseX,
		int mouseY
	);

	@Inject(method = "canSeeEffects", at = @At("HEAD"), cancellable = true)
	private void ir$canSeeEffectsOnLeft(final CallbackInfoReturnable<Boolean> cir) {
		if (ExpandableInventoryController.shouldShowEffectsOnLeft(this.screen)
			&& this.screen instanceof ContainerScreenBounds bounds) {
			cir.setReturnValue(bounds.ir$getLeftPos() >= 32);
		}
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void ir$extractAnimatedEffects(
		final GuiGraphicsExtractor graphics,
		final int mouseX,
		final int mouseY,
		final CallbackInfo ci
	) {
		if (!(this.screen instanceof ContainerScreenBounds bounds)) {
			return;
		}
		float progress = ExpandableInventoryController.updateAndGetEffectsSlideProgress(this.screen);
		if (progress <= 0.001F) {
			return;
		}
		ci.cancel();

		if (this.minecraft == null || this.minecraft.player == null || this.minecraft.level == null) {
			return;
		}
		Collection<MobEffectInstance> activeEffects = this.minecraft.player.getActiveEffects();
		if (activeEffects.isEmpty()) {
			return;
		}

		List<MobEffectInstance> sorted = Ordering.natural().sortedCopy(activeEffects);
		int spacing = activeEffects.size() > 5 ? 132 / (activeEffects.size() - 1) : 33;
		int leftPos = bounds.ir$getLeftPos();
		int topPos = bounds.ir$getTopPos();
		int imageWidth = bounds.ir$getImageWidth();
		Font font = this.screen.getFont();
		float tickRate = this.minecraft.level.tickRateManager().tickrate();

		if (progress < 0.5F) {
			// Phase 1: smoothly tuck rightward effects behind the right border of the inventory panel
			float p = progress * 2.0F;
			float eased = p * p;
			int rightAnchor = leftPos + imageWidth;
			int rightStart = rightAnchor + 2;
			int rightAvail = this.screen.width - rightStart;
			if (rightAvail < 32) {
				return;
			}
			int maxWidth = rightAvail >= 120 ? rightAvail - 7 : 32;
			int safeMouseX = mouseX >= rightAnchor ? mouseX : -10000;

			graphics.enableScissor(rightAnchor, 0, this.screen.width, this.screen.height);
			try {
				int y = topPos;
				for (MobEffectInstance effect : sorted) {
					Component name = this.getEffectName(effect);
					Component duration = MobEffectUtil.formatDuration(effect, 1.0F, tickRate);
					int cardW = Math.min(maxWidth, Math.max(32 + font.width(name) + 7, 32 + font.width(duration) + 7));
					int drawX = Math.round(Mth.lerp(eased, (float) rightStart, (float) (rightAnchor - cardW)));
					int renderedW = this.extractBackground(graphics, font, name, duration, drawX, y, effect.isAmbient(), maxWidth);
					this.extractText(graphics, name, duration, font, drawX, y, renderedW, spacing, safeMouseX, mouseY);
					graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), drawX + 7, y + 7, 18, 18);
					y += spacing;
				}
			} finally {
				graphics.disableScissor();
			}
		} else {
			// Phase 2: smoothly emerge from behind the left border of the inventory panel
			float q = (progress - 0.5F) * 2.0F;
			float inv = 1.0F - q;
			float eased = 1.0F - inv * inv;
			int leftEdge = leftPos;
			int leftAvail = Math.max(0, leftEdge - 2);
			if (leftEdge < 32) {
				return;
			}
			int maxWidth = leftAvail >= 120 ? leftAvail - 7 : 32;
			int safeMouseX = mouseX < leftEdge ? mouseX : -10000;

			graphics.enableScissor(0, 0, leftEdge, this.screen.height);
			try {
				int y = topPos;
				for (MobEffectInstance effect : sorted) {
					Component name = this.getEffectName(effect);
					Component duration = MobEffectUtil.formatDuration(effect, 1.0F, tickRate);
					int cardW = Math.min(maxWidth, Math.max(32 + font.width(name) + 7, 32 + font.width(duration) + 7));
					int restX = Math.max(0, leftEdge - 2 - cardW);
					int drawX = Math.round(Mth.lerp(eased, (float) leftEdge, (float) restX));
					int renderedW = this.extractBackground(graphics, font, name, duration, drawX, y, effect.isAmbient(), maxWidth);
					this.extractText(graphics, name, duration, font, drawX, y, renderedW, spacing, safeMouseX, mouseY);
					graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), drawX + 7, y + 7, 18, 18);
					y += spacing;
				}
			} finally {
				graphics.disableScissor();
			}
		}
	}
}
