package com.okoro4ok.ir.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.okoro4ok.ir.client.renderer.state.SlimeVariantRenderData;
import com.okoro4ok.ir.world.entity.SlimeVariantHelper;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SlimeRenderer.class)
public abstract class SlimeRendererMixin {
	@Inject(
		method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/SlimeRenderState;)Lnet/minecraft/resources/Identifier;",
		at = @At("HEAD"),
		cancellable = true
	)
	private void ir$useSludgyOrTntInnerTexture(final SlimeRenderState state, final CallbackInfoReturnable<Identifier> cir) {
		Identifier tex = SlimeVariantRenderData.getInnerTextureOrDefault(state, SlimeRenderer.SLIME_LOCATION);
		if (tex != SlimeRenderer.SLIME_LOCATION) {
			cir.setReturnValue(tex);
		}
	}

	@Inject(
		method = "scale(Lnet/minecraft/client/renderer/entity/state/SlimeRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
		at = @At("TAIL")
	)
	private void ir$swellIgnitedTntSlime(final SlimeRenderState state, final PoseStack poseStack, final CallbackInfo ci) {
		Integer fuse = state.getData(SlimeVariantRenderData.TNT_FUSE_KEY);
		if (fuse != null && fuse >= 0) {
			float progress = 1.0F - Mth.clamp(fuse / (float) SlimeVariantHelper.TNT_FUSE_TICKS, 0.0F, 1.0F);
			float swell = 1.0F + Mth.sin(progress * 26.0F) * 0.06F + progress * 0.22F;
			poseStack.scale(swell, 1.0F + progress * 0.14F, swell);
		}
	}
}
