package com.felgyle.ir.client.renderer.layer;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.model.PigeonModel;
import com.felgyle.ir.client.renderer.state.PigeonRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders Envelope's overlay layers on Pigeons and Charred Pigeons:
 * - Charred fire glow (charred_pigeon_fire.png) on Charred Pigeons
 * - Mailman cap (pigeon_hat.png) on any delivering pigeon
 * - Leather courier backpack (pigeon_backpack.png / charred_pigeon_backpack.png) when carrying a PACKAGE
 * - 3D Envelope held right in the beak (courier_letter.png) when carrying a LETTER!
 */
public final class PigeonAccessoryLayer extends RenderLayer<PigeonRenderState, PigeonModel> {
	private static final Identifier PIGEON_HAT_TEX = IndustrialReNew.id("textures/entity/pigeon/misc/pigeon_hat.png");
	private static final Identifier PIGEON_BACKPACK_TEX = IndustrialReNew.id("textures/entity/pigeon/misc/pigeon_backpack.png");
	private static final Identifier CHARRED_BACKPACK_TEX = IndustrialReNew.id("textures/entity/charred_pigeon/charred_pigeon_backpack.png");
	private static final Identifier CHARRED_FIRE_TEX = IndustrialReNew.id("textures/entity/charred_pigeon/charred_pigeon_fire.png");
	private static final Identifier COURIER_LETTER_TEX = IndustrialReNew.id("textures/entity/pigeon/misc/courier_letter.png");

	private final LetterInBeakModel letterModel;

	public PigeonAccessoryLayer(final RenderLayerParent<PigeonRenderState, PigeonModel> parent, final ModelPart letterRoot) {
		super(parent);
		this.letterModel = new LetterInBeakModel(letterRoot);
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
		if (state.cargoType == PigeonRenderState.CARGO_PACKAGE) {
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
		}
		if (state.cargoType != PigeonRenderState.CARGO_NONE) {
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
		if (state.cargoType == PigeonRenderState.CARGO_LETTER) {
			submitNodeCollector.order(4).submitModel(
				this.letterModel,
				state,
				poseStack,
				this.letterModel.renderType(COURIER_LETTER_TEX),
				packedLight,
				overlay,
				state.outlineColor
			);
		}
	}

	private static final class LetterInBeakModel extends EntityModel<PigeonRenderState> {
		private final ModelPart head;

		LetterInBeakModel(final ModelPart root) {
			super(root);
			this.head = root.getChild("head");
		}

		@Override
		public void setupAnim(final PigeonRenderState state) {
			super.setupAnim(state);
			this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
			this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
			if (!state.flying) {
				this.head.z = -3.0F - Mth.abs(Mth.sin(state.walkAnimationPos * 1.4F)) * 1.1F * state.walkAnimationSpeed;
			}
		}
	}
}
