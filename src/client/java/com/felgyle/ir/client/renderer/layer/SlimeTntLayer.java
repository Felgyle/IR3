package com.felgyle.ir.client.renderer.layer;

import com.felgyle.ir.client.renderer.state.SlimeVariantRenderData;
import com.felgyle.ir.world.entity.SlimeVariantHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;

/**
 * Renders the 6x6x6 3D TNT core inside transparent TNT-loaded slimes without overriding
 * their Sludgy Slimes 3D inner/outer accessory layers (glass bottles, corks, sprouts, moss, mushrooms).
 */
public final class SlimeTntLayer extends RenderLayer<SlimeRenderState, SlimeModel> {
	private final SlimeModel tntCoreModel;

	public SlimeTntLayer(final RenderLayerParent<SlimeRenderState, SlimeModel> parent) {
		super(parent);
		this.tntCoreModel = new SlimeModel(createTntCoreLayer().bakeRoot());
	}

	private static LayerDefinition createTntCoreLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild(
			"tnt_core",
			CubeListBuilder.create().texOffs(0, 16).addBox(-3.0F, 17.0F, -3.0F, 6.0F, 6.0F, 6.0F),
			PartPose.ZERO
		);
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void submit(
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int packedLight,
		final SlimeRenderState state,
		final float yRot,
		final float xRot
	) {
		if (state.isInvisible) {
			return;
		}
		Boolean hasTnt = state.getData(SlimeVariantRenderData.HAS_TNT_KEY);
		if (!Boolean.TRUE.equals(hasTnt)) {
			return;
		}
		Integer variant = state.getData(SlimeVariantRenderData.KEY);
		int v = variant != null ? variant : 0;
		if (!SlimeVariantHelper.isTransparent(v)) {
			return;
		}

		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
		submitNodeCollector.order(0).submitModel(
			this.tntCoreModel,
			state,
			poseStack,
			this.tntCoreModel.renderType(SlimeVariantRenderData.TNT_CORE_TEXTURE),
			packedLight,
			overlay,
			state.outlineColor
		);
	}
}
