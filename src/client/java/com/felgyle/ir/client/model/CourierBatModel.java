package com.felgyle.ir.client.model;

import com.felgyle.ir.IndustrialReNew;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * Envelope Courier Bat model with animated wings and tiny mail courier backpack.
 */
public class CourierBatModel extends EntityModel<LivingEntityRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("courier_bat"), "main");

	private final ModelPart head;
	private final ModelPart rightWing;
	private final ModelPart leftWing;

	public CourierBatModel(final ModelPart root) {
		super(root);
		this.head = root.getChild("head");
		ModelPart body = root.getChild("body");
		this.rightWing = body.getChild("right_wing");
		this.leftWing = body.getChild("left_wing");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition head = root.addOrReplaceChild(
			"head",
			CubeListBuilder.create().texOffs(0, 7).addBox(-2.0F, -3.0F, -1.0F, 4.0F, 3.0F, 2.0F),
			PartPose.offset(0.0F, 17.0F, 0.0F)
		);
		head.addOrReplaceChild(
			"right_ear",
			CubeListBuilder.create().texOffs(1, 15).addBox(-2.5F, -4.0F, 0.0F, 3.0F, 5.0F, 0.0F),
			PartPose.offset(-1.5F, -2.0F, 0.0F)
		);
		head.addOrReplaceChild(
			"left_ear",
			CubeListBuilder.create().texOffs(8, 15).addBox(-0.5F, -4.0F, 0.0F, 3.0F, 5.0F, 0.0F),
			PartPose.offset(1.5F, -2.0F, 0.0F)
		);

		PartDefinition body = root.addOrReplaceChild(
			"body",
			CubeListBuilder.create()
				.texOffs(0, 0).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 5.0F, 2.0F)
				.texOffs(16, 16).addBox(-2.5F, 0.5F, 1.0F, 5.0F, 4.0F, 3.0F),
			PartPose.offset(0.0F, 17.0F, 0.0F)
		);
		body.addOrReplaceChild(
			"right_wing",
			CubeListBuilder.create().texOffs(12, 0).addBox(-6.0F, -2.0F, 0.0F, 6.0F, 7.0F, 0.0F),
			PartPose.offset(-1.5F, 0.0F, 0.0F)
		);
		body.addOrReplaceChild(
			"left_wing",
			CubeListBuilder.create().texOffs(12, 7).addBox(0.0F, -2.0F, 0.0F, 6.0F, 7.0F, 0.0F),
			PartPose.offset(1.5F, 0.0F, 0.0F)
		);

		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(final LivingEntityRenderState state) {
		super.setupAnim(state);
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		float flap = Mth.cos(state.ageInTicks * 1.4F) * 0.9F;
		this.rightWing.yRot = flap;
		this.leftWing.yRot = -flap;
	}
}
