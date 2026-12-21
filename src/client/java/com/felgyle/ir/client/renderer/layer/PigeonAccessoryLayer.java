package com.felgyle.ir.client.renderer.layer;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.model.PigeonModel;
import com.felgyle.ir.client.renderer.state.PigeonRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/**
 * Renders Envelope's separate overlay textures on Pigeons and Charred Pigeons:
 * - Mailman cap (pigeon_hat.png) and courier mailbag (pigeon_backpack.png / charred_pigeon_backpack.png) when delivering mail!
 * - Smoldering fire overlay (charred_pigeon_fire.png) on Charred Pigeons!
 */
public final class PigeonAccessoryLayer extends RenderLayer<PigeonRenderState, PigeonModel> {
	private static final Identifier PIGEON_HAT_TEX = IndustrialReNew.id("textures/entity/pigeon/misc/pigeon_hat.png");
	private static final Identifier PIGEON_BACKPACK_TEX = IndustrialReNew.id("textures/entity/pigeon/misc/pigeon_backpack.png");
	private static final Identifier CHARRED_BACKPACK_TEX = IndustrialReNew.id("textures/entity/charred_pigeon/charred_pigeon_backpack.png");
	private static final Identifier CHARRED_FIRE_TEX = IndustrialReNew.id("textures/entity/charred_pigeon/charred_pigeon_fire.png");

	public PigeonAccessoryLayer(final RenderLayerParent<PigeonRenderState, PigeonModel> parent) {
		super(parent);
	}

	@Override
	public void submit(
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int packedLight,
		final PigeonRenderState state,
		final float yRot,
		final float xRot
	) {
		if (state.isInvisible) {
			return;
		}
		PigeonModel model = this.getParentModel();
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);

		if (state.charred) {
			submitNodeCollector.order(1).submitModel(
				model,
				state,
				poseStack,
				model.renderType(CHARRED_FIRE_TEX),
				0xF000F0,
				overlay,
				state.outlineColor
			);
		}
		if (state.delivering) {
			Identifier backpackTex = state.charred ? CHARRED_BACKPACK_TEX : PIGEON_BACKPACK_TEX;
			submitNodeCollector.order(2).submitModel(
				model,
				state,
				poseStack,
				model.renderType(backpackTex),
				packedLight,
				overlay,
				state.outlineColor
			);
			if (!state.charred) {
				submitNodeCollector.order(3).submitModel(
					model,
					state,
					poseStack,
					model.renderType(PIGEON_HAT_TEX),
					packedLight,
					overlay,
					state.outlineColor
				);
			}
		}
	}
}
