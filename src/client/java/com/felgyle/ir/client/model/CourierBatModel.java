package com.felgyle.ir.client.model;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.renderer.state.PigeonRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.ambient.BatModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Envelope Night/Cave Courier Bat model using vanilla MC 26.3 BatModel geometry/UVs (32x32 bat/bat.png)
 * plus separate Envelope BatBackpack and 3D Letter-in-claws layers!
 */
public class CourierBatModel extends EntityModel<PigeonRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("courier_bat"), "main");
	public static final ModelLayerLocation BACKPACK_LAYER = new ModelLayerLocation(IndustrialReNew.id("courier_bat_backpack"), "main");
	public static final ModelLayerLocation LETTER_LAYER = new ModelLayerLocation(IndustrialReNew.id("courier_bat_letter"), "main");

	private final ModelPart head;
	private final ModelPart rightWing;
	private final ModelPart rightWingTip;
	private final ModelPart leftWing;
	private final ModelPart leftWingTip;

	public CourierBatModel(final ModelPart root) {
		super(root);
		this.head = root.getChild("head");
		ModelPart body = root.getChild("body");
		this.rightWing = body.getChild("right_wing");
		this.rightWingTip = this.rightWing.getChild("right_wing_tip");
		this.leftWing = body.getChild("left_wing");
		this.leftWingTip = this.leftWing.getChild("left_wing_tip");
	}

	public static LayerDefinition createBodyLayer() {
		return BatModel.createBodyLayer();
	}

	/**
	 * Exact BatBackpackModel geometry ported from Envelope (32x32 bat_backpack.png).
	 */
	public static LayerDefinition createBackpackLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 17.0F, 0.0F));
		body.addOrReplaceChild(
			"backpack",
			CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -1.0F, 0.999F, 6.0F, 7.0F, 5.0F),
			PartPose.ZERO
		);
		body.addOrReplaceChild(
			"strap",
			CubeListBuilder.create().texOffs(0, 12).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, 0.01F)),
			PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.0F, 0.0F, 0.567232F)
		);
		return LayerDefinition.create(mesh, 32, 32);
	}

	/**
	 * 3D letter held in the night bat's mouth/claws (16x16 courier_letter.png).
	 */
	public static LayerDefinition createLetterLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild(
			"letter",
			CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, 0.0F, -3.5F, 5.0F, 1.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 21.5F, -1.0F, 0.25F, 0.0F, 0.0F)
		);
		return LayerDefinition.create(mesh, 16, 16);
	}

	@Override
	public void setupAnim(final PigeonRenderState state) {
		super.setupAnim(state);
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		float flap = Mth.cos(state.ageInTicks * 1.45F) * 0.85F;
		this.rightWing.yRot = flap;
		this.leftWing.yRot = -flap;
		this.rightWingTip.yRot = flap * 0.55F;
		this.leftWingTip.yRot = -flap * 0.55F;
	}
}
