package com.okoro4ok.ir.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.okoro4ok.ir.client.model.SludgySlimeModels;
import com.okoro4ok.ir.client.renderer.state.SlimeVariantRenderData;
import com.okoro4ok.ir.world.entity.SlimeVariantHelper;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.cubemob.Slime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SlimeRenderer.class)
public abstract class SlimeRendererMixin extends AbstractCubeMobRenderer<Slime, SlimeRenderState, SlimeModel> {
	@Unique
	private SlimeModel ir$vanillaModel;

	protected SlimeRendererMixin(final EntityRendererProvider.Context context, final SlimeModel model) {
		super(context, model);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void ir$captureVanillaSlimeModel(final EntityRendererProvider.Context context, final CallbackInfo ci) {
		this.ir$vanillaModel = this.model;
	}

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
		at = @At("HEAD")
	)
	private void ir$selectSludgyInnerModel(final SlimeRenderState state, final PoseStack poseStack, final CallbackInfo ci) {
		Integer variant = state.getData(SlimeVariantRenderData.KEY);
		Boolean hasTnt = state.getData(SlimeVariantRenderData.HAS_TNT_KEY);
		int v = variant != null ? variant : -1;
		if (v >= 0 && v < SludgySlimeModels.COUNT) {
			if (Boolean.TRUE.equals(hasTnt) && SlimeVariantHelper.isTransparent(v)) {
				this.model = this.ir$vanillaModel;
			} else {
				this.model = SludgySlimeModels.getInnerModel(v);
			}
		} else if (this.ir$vanillaModel != null) {
			this.model = this.ir$vanillaModel;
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
