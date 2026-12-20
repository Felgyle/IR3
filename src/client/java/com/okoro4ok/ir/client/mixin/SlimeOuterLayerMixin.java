package com.okoro4ok.ir.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.okoro4ok.ir.client.model.SludgySlimeModels;
import com.okoro4ok.ir.client.renderer.state.SlimeVariantRenderData;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SlimeOuterLayer.class)
public abstract class SlimeOuterLayerMixin {
	@ModifyExpressionValue(
		method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SlimeRenderState;FF)V",
		at = @At(
			value = "FIELD",
			target = "Lnet/minecraft/client/renderer/entity/SlimeRenderer;SLIME_LOCATION:Lnet/minecraft/resources/Identifier;"
		)
	)
	private Identifier ir$useColoredSlimeOuterTexture(
		final Identifier original,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int packedLight,
		final SlimeRenderState state,
		final float yRot,
		final float xRot
	) {
		return SlimeVariantRenderData.getTextureOrDefault(state, original);
	}

	@ModifyExpressionValue(
		method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/SlimeRenderState;FF)V",
		at = @At(
			value = "FIELD",
			target = "Lnet/minecraft/client/renderer/entity/layers/SlimeOuterLayer;model:Lnet/minecraft/client/model/monster/slime/SlimeModel;"
		)
	)
	private SlimeModel ir$useSludgySlimeOuterModel(
		final SlimeModel original,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int packedLight,
		final SlimeRenderState state,
		final float yRot,
		final float xRot
	) {
		Integer variant = state.getData(SlimeVariantRenderData.KEY);
		if (variant != null && variant >= 0 && variant < SludgySlimeModels.COUNT) {
			return SludgySlimeModels.getOuterModel(variant);
		}
		return original;
	}
}
