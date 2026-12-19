package com.okoro4ok.ir.client.model;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.client.renderer.state.CritterRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Vanilla EntityModel ported 1:1 from Critters and Companions' jumping_spider.geo.json,
 * with crisp 8-legged scuttling, climbing gait, mandible wiggle, curious head tilt, and mid-air hop pose.
 */
public class JumpingSpiderModel extends EntityModel<CritterRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("jumping_spider"), "main");

	private final ModelPart main;
	private final ModelPart body;
	private final ModelPart headRotation;
	private final ModelPart head;
	private final ModelPart leftMandible;
	private final ModelPart rightMandible;
	private final ModelPart body2;
	private final ModelPart rightLeg1;
	private final ModelPart leftLeg1;
	private final ModelPart rightLeg2;
	private final ModelPart leftLeg2;
	private final ModelPart rightLeg3;
	private final ModelPart leftLeg3;
	private final ModelPart rightLeg4;
	private final ModelPart leftLeg4;

	public JumpingSpiderModel(final ModelPart root) {
		super(root);
		this.main = root.getChild("main");
		this.body = this.main.getChild("body");
		this.headRotation = this.body.getChild("head_rotation");
		this.head = this.headRotation.getChild("head");
		this.leftMandible = this.head.getChild("left_mandible");
		this.rightMandible = this.head.getChild("right_mandible");
		this.body2 = this.body.getChild("body_2");
		this.rightLeg1 = this.main.getChild("right_leg_1");
		this.leftLeg1 = this.main.getChild("left_leg_1");
		this.rightLeg2 = this.main.getChild("right_leg_2");
		this.leftLeg2 = this.main.getChild("left_leg_2");
		this.rightLeg3 = this.main.getChild("right_leg_3");
		this.leftLeg3 = this.main.getChild("left_leg_3");
		this.rightLeg4 = this.main.getChild("right_leg_4");
		this.leftLeg4 = this.main.getChild("left_leg_4");
	}

	@Override
	public void setupAnim(final CritterRenderState state) {
		super.setupAnim(state);

		float age = state.ageInTicks;
		boolean climbing = state.climbAmount > 0.25F || state.ceilingAmount > 0.25F;
		float movePos = climbing ? state.climbAnimPos * 1.4F : state.walkAnimationPos * 1.65F;
		float moveSpeed = climbing ? Math.min(1.0F, state.climbAnimSpeed * 1.3F) : Math.min(1.0F, state.walkAnimationSpeed);

		// Curious jumping-spider head look & mandible twitch
		if (!climbing) {
			this.headRotation.yRot += Mth.clamp(state.yRot, -35.0F, 35.0F) * Mth.DEG_TO_RAD * 0.55F;
			this.headRotation.xRot += Mth.clamp(state.xRot, -22.0F, 22.0F) * Mth.DEG_TO_RAD * 0.50F;
		} else {
			this.headRotation.xRot -= 0.16F * Math.max(state.climbAmount, state.ceilingAmount);
		}

		float mandibleWave = Mth.sin(age * 0.24F) * 0.12F;
		this.leftMandible.xRot += mandibleWave;
		this.rightMandible.xRot -= mandibleWave;
		this.body2.xRot += Mth.sin(age * 0.14F) * 0.045F;

		// 8-legged alternating tripod/tetrapod spider scuttle
		if (moveSpeed > 0.01F) {
			float s1 = Mth.sin(movePos) * 0.48F * moveSpeed;
			float s2 = Mth.sin(movePos + Mth.PI) * 0.48F * moveSpeed;
			float lift1 = Math.max(0.0F, Mth.cos(movePos)) * 0.32F * moveSpeed;
			float lift2 = Math.max(0.0F, Mth.cos(movePos + Mth.PI)) * 0.32F * moveSpeed;

			this.rightLeg1.yRot += s1;
			this.rightLeg1.xRot -= lift1;
			this.leftLeg1.yRot -= s2;
			this.leftLeg1.xRot -= lift2;

			this.rightLeg2.yRot += s2;
			this.rightLeg2.xRot -= lift2;
			this.leftLeg2.yRot -= s1;
			this.leftLeg2.xRot -= lift1;

			this.rightLeg3.yRot += s1;
			this.rightLeg3.xRot -= lift1;
			this.leftLeg3.yRot -= s2;
			this.leftLeg3.xRot -= lift2;

			this.rightLeg4.yRot += s2;
			this.rightLeg4.xRot -= lift2;
			this.leftLeg4.yRot -= s1;
			this.leftLeg4.xRot -= lift1;

			this.body.y -= Math.abs(Mth.sin(movePos)) * 0.35F * moveSpeed;
			this.body2.zRot += Mth.sin(movePos) * 0.06F * moveSpeed;
		}

		// Cute mid-air hop stretch
		if (state.leapAmount > 0.01F) {
			float leap = state.leapAmount;
			this.body.xRot -= 0.18F * leap;
			this.rightLeg1.xRot -= 0.45F * leap;
			this.leftLeg1.xRot -= 0.45F * leap;
			this.rightLeg4.xRot += 0.35F * leap;
			this.leftLeg4.xRot += 0.35F * leap;
		}

		// Unified classic Minecraft baby proportions: small body + big head!
		if (state.isBaby) {
			this.headRotation.xScale = 1.70F;
			this.headRotation.yScale = 1.70F;
			this.headRotation.zScale = 1.70F;
			this.headRotation.y -= 0.35F;
			this.headRotation.z -= 0.40F;
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition main = partdefinition.addOrReplaceChild("main", CubeListBuilder.create(), PartPose.offset(0.00F, 25.00F, -1.00F));
		PartDefinition body = main.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.00F, -4.00F, 2.00F));
		PartDefinition head_rotation = body.addOrReplaceChild("head_rotation", CubeListBuilder.create(), PartPose.offset(0.00F, -2.00F, -2.10F));
		PartDefinition head = head_rotation.addOrReplaceChild(
			"head",
			CubeListBuilder.create().texOffs(0, 21).mirror(false).addBox(-3.00F, -2.00F, -4.10F, 6.00F, 4.00F, 5.00F),
			PartPose.offset(0.00F, 0.00F, 0.10F)
		);
		head.addOrReplaceChild(
			"left_mandible",
			CubeListBuilder.create().texOffs(23, 29).mirror(false).addBox(-1.00F, -0.10F, -1.00F, 2.00F, 3.00F, 2.00F),
			PartPose.offsetAndRotation(1.50F, 0.80F, -4.10F, -0.2618F, -0.1745F, 0.0000F)
		);
		head.addOrReplaceChild(
			"right_mandible",
			CubeListBuilder.create().texOffs(23, 29).mirror(true).addBox(-1.00F, -0.10F, -1.00F, 2.00F, 3.00F, 2.00F),
			PartPose.offsetAndRotation(-1.50F, 0.80F, -4.10F, -0.2618F, 0.1745F, 0.0000F)
		);
		body.addOrReplaceChild(
			"body_2",
			CubeListBuilder.create()
				.texOffs(0, 8).mirror(false).addBox(-4.00F, -1.90F, -0.10F, 8.00F, 6.00F, 6.00F)
				.texOffs(-7, 0).mirror(false).addBox(-6.00F, 1.10F, 0.90F, 12.00F, 0.00F, 7.00F),
			PartPose.offsetAndRotation(0.00F, -2.50F, -1.10F, 0.2182F, 0.0000F, 0.0000F)
		);
		main.addOrReplaceChild(
			"right_leg_1",
			CubeListBuilder.create().texOffs(23, 21).mirror(false).addBox(-1.00F, -0.40F, -2.00F, 2.00F, 4.00F, 3.00F),
			PartPose.offsetAndRotation(-3.50F, -3.90F, -0.20F, -0.7854F, 0.4800F, 0.1309F)
		);
		main.addOrReplaceChild(
			"left_leg_1",
			CubeListBuilder.create().texOffs(23, 21).mirror(true).addBox(-1.00F, -0.40F, -2.00F, 2.00F, 4.00F, 3.00F),
			PartPose.offsetAndRotation(3.50F, -3.90F, -0.20F, -0.7854F, -0.4800F, -0.1309F)
		);
		main.addOrReplaceChild(
			"right_leg_4",
			CubeListBuilder.create().texOffs(23, 21).mirror(false).addBox(-1.00F, -0.40F, -2.00F, 2.00F, 4.00F, 3.00F),
			PartPose.offsetAndRotation(-3.30F, -3.90F, 3.20F, -0.7854F, 2.5307F, 0.1309F)
		);
		main.addOrReplaceChild(
			"left_leg_4",
			CubeListBuilder.create().texOffs(23, 21).mirror(true).addBox(-1.00F, -0.40F, -2.00F, 2.00F, 4.00F, 3.00F),
			PartPose.offsetAndRotation(3.30F, -3.90F, 3.20F, -0.7854F, -2.5307F, -0.1309F)
		);
		main.addOrReplaceChild(
			"right_leg_3",
			CubeListBuilder.create().texOffs(29, 8).mirror(true).addBox(-1.00F, -0.40F, -2.00F, 2.00F, 4.00F, 3.00F),
			PartPose.offsetAndRotation(-3.60F, -4.00F, 2.30F, -0.6981F, 1.9199F, 0.0000F)
		);
		main.addOrReplaceChild(
			"left_leg_3",
			CubeListBuilder.create().texOffs(29, 8).mirror(false).addBox(-1.00F, -0.40F, -2.00F, 2.00F, 4.00F, 3.00F),
			PartPose.offsetAndRotation(3.60F, -4.00F, 2.30F, -0.6981F, -1.9199F, 0.0000F)
		);
		main.addOrReplaceChild(
			"right_leg_2",
			CubeListBuilder.create().texOffs(29, 8).mirror(false).addBox(-1.00F, -0.40F, -2.00F, 2.00F, 4.00F, 3.00F),
			PartPose.offsetAndRotation(-3.60F, -4.00F, 0.80F, -0.6981F, 1.3963F, 0.0000F)
		);
		main.addOrReplaceChild(
			"left_leg_2",
			CubeListBuilder.create().texOffs(29, 8).mirror(true).addBox(-1.00F, -0.40F, -2.00F, 2.00F, 4.00F, 3.00F),
			PartPose.offsetAndRotation(3.60F, -4.00F, 0.80F, -0.6981F, -1.3963F, 0.0000F)
		);

		return LayerDefinition.create(meshdefinition, 64, 64);
	}
}
