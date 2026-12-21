package com.felgyle.ir.client.renderer;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.model.CourierBatModel;
import com.felgyle.ir.client.renderer.state.PigeonRenderState;
import com.felgyle.ir.world.entity.CourierBatEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/**
 * Renders Envelope's Night Courier Bat using vanilla bat.png + separate BatBackpackModel (for packages)
 * or 3D envelope (for letters)!
 */
public class CourierBatRenderer extends MobRenderer<CourierBatEntity, PigeonRenderState, CourierBatModel> {
	private static final Identifier VANILLA_BAT_TEX = Identifier.withDefaultNamespace("textures/entity/bat/bat.png");
	private static final Identifier BACKPACK_TEX = IndustrialReNew.id("textures/entity/bat/misc/bat_backpack.png");
	private static final Identifier LETTER_TEX = IndustrialReNew.id("textures/entity/pigeon/misc/courier_letter.png");

	public CourierBatRenderer(final EntityRendererProvider.Context context) {
		super(context, new CourierBatModel(context.bakeLayer(CourierBatModel.LAYER_LOCATION)), 0.25F);
		this.addLayer(new BatCargoLayer(
			this,
			context.bakeLayer(CourierBatModel.BACKPACK_LAYER),
			context.bakeLayer(CourierBatModel.LETTER_LAYER)
		));
	}

	@Override
	public PigeonRenderState createRenderState() {
		return new PigeonRenderState();
	}

	@Override
	public void extractRenderState(final CourierBatEntity entity, final PigeonRenderState state, final float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.cargoType = entity.getCargoType();
		state.flying = true;
	}

	@Override
	public Identifier getTextureLocation(final PigeonRenderState state) {
		return VANILLA_BAT_TEX;
	}

	private static final class BatCargoLayer extends RenderLayer<PigeonRenderState, CourierBatModel> {
		private final SimplePartModel backpackModel;
		private final SimplePartModel letterModel;

		BatCargoLayer(final RenderLayerParent<PigeonRenderState, CourierBatModel> parent, final ModelPart backpackRoot, final ModelPart letterRoot) {
			super(parent);
			this.backpackModel = new SimplePartModel(backpackRoot);
			this.letterModel = new SimplePartModel(letterRoot);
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
			int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
			if (state.cargoType == PigeonRenderState.CARGO_PACKAGE) {
				submitNodeCollector.order(1).submitModel(
					this.backpackModel,
					state,
					poseStack,
					this.backpackModel.renderType(BACKPACK_TEX),
					packedLight,
					overlay,
					state.outlineColor
				);
			} else if (state.cargoType == PigeonRenderState.CARGO_LETTER) {
				submitNodeCollector.order(1).submitModel(
					this.letterModel,
					state,
					poseStack,
					this.letterModel.renderType(LETTER_TEX),
					packedLight,
					overlay,
					state.outlineColor
				);
			}
		}
	}

	private static final class SimplePartModel extends EntityModel<PigeonRenderState> {
		SimplePartModel(final ModelPart root) {
			super(root);
		}
	}
}
