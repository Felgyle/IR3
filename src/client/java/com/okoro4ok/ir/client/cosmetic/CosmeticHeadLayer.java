package com.okoro4ok.ir.client.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Renders the player's equipped glasses, mask, ears, and hat simultaneously on their head.
 */
public final class CosmeticHeadLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public CosmeticHeadLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int lightCoords,
		final AvatarRenderState state,
		final float yRot,
		final float xRot
	) {
		CosmeticHeadRenderData data = state.getData(CosmeticHeadRenderData.KEY);
		if (data == null || data.isEmpty()) {
			return;
		}

		poseStack.pushPose();
		PlayerModel parentModel = this.getParentModel();
		parentModel.root().translateAndRotate(poseStack);
		parentModel.translateToHead(poseStack);
		CustomHeadLayer.translateToHead(poseStack, CustomHeadLayer.Transforms.DEFAULT);

		if (!data.glasses.isEmpty()) {
			data.glasses.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
		if (!data.mask.isEmpty()) {
			data.mask.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
		if (!data.ears.isEmpty()) {
			data.ears.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
		if (!data.hat.isEmpty()) {
			data.hat.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}

		poseStack.popPose();
	}
}
