package com.okoro4ok.ir.client.model;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.client.renderer.state.CritterRenderState;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class GeckoModel extends EntityModel<CritterRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("gecko"), "main");

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart eyeLeft;
	private final ModelPart eyeRight;
	private final ModelPart jaw;
	private final ModelPart tongue;
	private final ModelPart tailBase;
	private final ModelPart tailTip;
	private final ModelPart legFrontLeft;
	private final ModelPart legFrontRight;
	private final ModelPart legBackLeft;
	private final ModelPart legBackRight;
	private final KeyframeAnimation idleAnimation;
	private final KeyframeAnimation walkAnimation;
	private final KeyframeAnimation climbAnimation;

	public GeckoModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("root").getChild("body");
		this.head = this.body.getChild("head");
		this.eyeLeft = this.head.getChild("eye_left");
		this.eyeRight = this.head.getChild("eye_right");
		this.jaw = this.head.getChild("jaw");
		this.tongue = this.jaw.getChild("tongue");
		this.tailBase = this.body.getChild("tail_base");
		this.tailTip = this.tailBase.getChild("tail_tip");
		this.legFrontLeft = this.body.getChild("leg_front_left");
		this.legFrontRight = this.body.getChild("leg_front_right");
		this.legBackLeft = this.body.getChild("leg_back_left");
		this.legBackRight = this.body.getChild("leg_back_right");
		this.idleAnimation = GeckoAnimations.IDLE.bake(root);
		this.walkAnimation = GeckoAnimations.WALK.bake(root);
		this.climbAnimation = GeckoAnimations.CLIMB.bake(root);
	}

	@Override
	public void setupAnim(final CritterRenderState state) {
		super.setupAnim(state);
		if (state.climbAmount > 0.25F || state.ceilingAmount > 0.25F) {
			this.climbAnimation.applyWalk(state.climbAnimPos, state.climbAnimSpeed, 5.8F, 4.5F);
			this.head.xRot -= 0.20F * Math.max(state.climbAmount, state.ceilingAmount);
		} else {
			this.idleAnimation.apply(state.idleAnimationState, state.ageInTicks);
			this.walkAnimation.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 8.0F, 5.5F);
			this.head.yRot += Mth.clamp(state.yRot, -28.0F, 28.0F) * Mth.DEG_TO_RAD * 0.45F;
			this.head.xRot += Mth.clamp(state.xRot, -18.0F, 18.0F) * Mth.DEG_TO_RAD * 0.45F;
		}

		// Comical mudskipper-style blinking: independent eye turrets roll inward and retract into golden socket!
		applyMudskipperEyeBlink(this.eyeLeft, state.leftEyeBlink, 1.0F);
		applyMudskipperEyeBlink(this.eyeRight, state.rightEyeBlink, -1.0F);

		// Fox-like pounce sneak/crouch + expressive S-wave tail wiggle before lunging at slimes
		if (state.pounceCrouch > 0.01F) {
			this.body.y += state.pounceCrouch * 0.45F;
			this.body.xRot += state.pounceCrouch * 0.10F;
			this.head.xRot -= state.pounceCrouch * 0.14F;
			if (state.pounceWiggle > 0.01F) {
				float wiggle = Mth.sin(state.pounceWiggle);
				float tipWiggle = Mth.sin(state.pounceWiggle - 0.85F);
				this.body.zRot += wiggle * 0.12F * state.pounceCrouch;
				this.tailBase.yRot += wiggle * 0.55F * state.pounceCrouch;
				this.tailTip.yRot += tipWiggle * 0.72F * state.pounceCrouch;
				this.tailBase.xRot += 0.12F * state.pounceCrouch;
			}
		}

		// Keep all 4 feet cleanly ON TOP of ground/bark so paws never sink into blocks during walk, idle, or crouch!
		if (state.climbAmount <= 0.25F && state.ceilingAmount <= 0.25F) {
			float bodyDeltaY = this.body.y - (-2.55F);
			float lift = (Math.abs(bodyDeltaY) > 0.001F && state.walkAnimationSpeed < 0.05F)
				? bodyDeltaY
				: Math.max(0.0F, bodyDeltaY);
			float padLift = lift + 0.08F;
			this.legFrontLeft.y -= padLift;
			this.legFrontRight.y -= padLift;
			this.legBackLeft.y -= padLift;
			this.legBackRight.y -= padLift;
		} else {
			// While climbing walls/ceilings, keep paws slightly proud of the belly plane so toes never clip into bark
			this.legFrontLeft.y -= 0.14F;
			this.legFrontRight.y -= 0.14F;
			this.legBackLeft.y -= 0.14F;
			this.legBackRight.y -= 0.14F;
		}

		// Mid-air pounce arc stretch
		if (state.pouncing) {
			this.body.xRot -= 0.22F;
			this.tailBase.xRot -= 0.15F;
		}

		// Lift head slightly while opening jaw moderately so the chin NEVER clips into or eats the ground!
		if (state.mouthOpen > 0.01F) {
			this.head.xRot -= state.mouthOpen * 0.24F;
			this.head.y -= state.mouthOpen * 0.45F;
		}
		this.jaw.xRot = state.mouthOpen * 0.26F;
		boolean showTongue = state.mouthOpen > 0.08F;
		this.tongue.visible = showTongue;
		if (showTongue) {
			this.tongue.xRot = -state.mouthOpen * 0.10F;
			this.tongue.z = -1.60F - state.mouthOpen * 0.40F;
		}
		// Unified classic Minecraft baby proportions: small body + big head!
		if (state.isBaby) {
			this.head.xScale = 1.70F;
			this.head.yScale = 1.70F;
			this.head.zScale = 1.70F;
			this.head.y -= 0.40F;
		}
	}

	private static void applyMudskipperEyeBlink(final ModelPart eye, final float blinkValue, final float inwardSign) {
		if (Math.abs(blinkValue) <= 0.001F) {
			return;
		}
		float retract = Math.max(0.0F, blinkValue);
		float pop = Math.min(0.0F, blinkValue);
		eye.x += inwardSign * 0.68F * retract;
		eye.y += 1.62F * retract + 0.35F * pop;
		eye.zRot += inwardSign * (68.0F * Mth.DEG_TO_RAD) * retract;
		eye.xScale = 1.0F - 0.24F * retract;
		eye.yScale = 1.0F - 0.38F * retract - 0.14F * pop;
		eye.zScale = 1.0F - 0.12F * retract;
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.00F, 24.00F, 0.00F));

		// Compact cute Critters-and-Companions torso (5x3.8x6)
		CubeListBuilder bodyCubes = CubeListBuilder.create();
		bodyCubes.texOffs(0, 0).addBox(-2.50F, -2.10F, -3.00F, 5.00F, 4.00F, 6.00F, new CubeDeformation(0.00F, -0.10F, 0.00F));
		PartDefinition body = root.addOrReplaceChild("body", bodyCubes, PartPose.offset(0.00F, -2.55F, 0.00F));

		// Wide flattened golden snout + recessed cranium core (ZERO coplanar faces with eye turrets or jaw -> ZERO Z-fighting!)
		CubeListBuilder headCubes = CubeListBuilder.create();
		headCubes.texOffs(24, 0).addBox(-3.00F, -2.10F, -6.90F, 6.00F, 3.00F, 3.00F, new CubeDeformation(0.00F, -0.22F, 0.00F));
		headCubes.texOffs(44, 0).addBox(-2.00F, -2.50F, -4.00F, 4.00F, 3.00F, 4.00F, new CubeDeformation(0.62F, 0.16F, 0.14F));
		PartDefinition head = body.addOrReplaceChild("head", headCubes, PartPose.offset(0.00F, 0.05F, -2.85F));

		// Independent expressive side eye turrets (roll inward & retract into golden skull for mudskipper blinking!)
		CubeDeformation eyeTurretDeform = new CubeDeformation(-0.02F, -0.22F, -0.45F);
		head.addOrReplaceChild(
			"eye_left",
			CubeListBuilder.create().texOffs(0, 11).addBox(-1.00F, -2.50F, -2.50F, 2.00F, 5.00F, 5.00F, eyeTurretDeform),
			PartPose.offset(-2.12F, -1.72F, -2.02F)
		);
		head.addOrReplaceChild(
			"eye_right",
			CubeListBuilder.create().texOffs(15, 11).addBox(-1.00F, -2.50F, -2.50F, 2.00F, 5.00F, 5.00F, eyeTurretDeform),
			PartPose.offset(2.12F, -1.72F, -2.02F)
		);

		// Hinged ivory-cream lower jaw + compact pink inner tongue
		CubeListBuilder jawCubes = CubeListBuilder.create();
		jawCubes.texOffs(30, 11).addBox(-3.00F, 0.00F, -6.20F, 6.00F, 1.00F, 6.00F, new CubeDeformation(-0.08F, 0.00F, 0.18F));
		PartDefinition jaw = head.addOrReplaceChild("jaw", jawCubes, PartPose.offset(0.00F, 0.62F, -0.45F));
		jaw.addOrReplaceChild(
			"tongue",
			CubeListBuilder.create().texOffs(54, 11).addBox(-1.00F, -0.45F, -3.00F, 2.00F, 1.00F, 3.00F, new CubeDeformation(-0.15F, -0.15F, 0.00F)),
			PartPose.offset(0.00F, 0.05F, -1.60F)
		);

		// Deeply nested plump leopard-gecko fat tail -> ZERO gap in static OR animated bending!
		CubeListBuilder tailBaseCubes = CubeListBuilder.create();
		tailBaseCubes.texOffs(0, 22).addBox(-3.00F, -2.00F, -0.85F, 6.00F, 4.00F, 4.00F, new CubeDeformation(-0.22F, -0.16F, 0.00F));
		PartDefinition tailBase = body.addOrReplaceChild("tail_base", tailBaseCubes, PartPose.offsetAndRotation(0.00F, -0.15F, 2.35F, 0.1047F, 0.00F, 0.00F));

		CubeListBuilder tailTipCubes = CubeListBuilder.create();
		tailTipCubes.texOffs(22, 22).addBox(-3.00F, -2.00F, -1.15F, 6.00F, 4.00F, 5.00F, CubeDeformation.NONE);
		tailTipCubes.texOffs(46, 22).addBox(-2.00F, -1.50F, 3.20F, 4.00F, 3.00F, 2.00F, CubeDeformation.NONE);
		tailBase.addOrReplaceChild("tail_tip", tailTipCubes, PartPose.offsetAndRotation(0.00F, -0.05F, 2.55F, 0.1396F, 0.00F, 0.00F));

		CubeDeformation slimLegDeform = new CubeDeformation(0.00F, -0.12F, -0.12F);

		CubeListBuilder legFlCubes = CubeListBuilder.create();
		legFlCubes.texOffs(42, 34).addBox(-3.55F, 1.05F, -1.50F, 3.00F, 0.00F, 3.00F, CubeDeformation.NONE);
		PartDefinition legFrontLeft = body.addOrReplaceChild("leg_front_left", legFlCubes, PartPose.offset(-2.40F, 1.45F, -1.75F));
		legFrontLeft.addOrReplaceChild(
			"arm_fl_upper",
			CubeListBuilder.create().texOffs(0, 34).addBox(-2.40F, -0.45F, -0.50F, 3.00F, 1.00F, 1.00F, slimLegDeform),
			PartPose.offsetAndRotation(0.00F, 0.00F, 0.00F, 0.00F, 0.00F, -0.1920F)
		);

		CubeListBuilder legFrCubes = CubeListBuilder.create();
		legFrCubes.texOffs(42, 34).addBox(0.55F, 1.05F, -1.50F, 3.00F, 0.00F, 3.00F, CubeDeformation.NONE);
		PartDefinition legFrontRight = body.addOrReplaceChild("leg_front_right", legFrCubes, PartPose.offset(2.40F, 1.45F, -1.75F));
		legFrontRight.addOrReplaceChild(
			"arm_fr_upper",
			CubeListBuilder.create().texOffs(10, 34).addBox(-0.60F, -0.45F, -0.50F, 3.00F, 1.00F, 1.00F, slimLegDeform),
			PartPose.offsetAndRotation(0.00F, 0.00F, 0.00F, 0.00F, 0.00F, 0.1920F)
		);

		CubeListBuilder legBlCubes = CubeListBuilder.create();
		legBlCubes.texOffs(42, 34).addBox(-3.55F, 1.05F, -1.50F, 3.00F, 0.00F, 3.00F, CubeDeformation.NONE);
		PartDefinition legBackLeft = body.addOrReplaceChild("leg_back_left", legBlCubes, PartPose.offset(-2.40F, 1.45F, 1.60F));
		legBackLeft.addOrReplaceChild(
			"arm_bl_upper",
			CubeListBuilder.create().texOffs(20, 34).addBox(-2.40F, -0.45F, -0.50F, 3.00F, 1.00F, 1.00F, slimLegDeform),
			PartPose.offsetAndRotation(0.00F, 0.00F, 0.00F, 0.00F, 0.00F, -0.1920F)
		);

		CubeListBuilder legBrCubes = CubeListBuilder.create();
		legBrCubes.texOffs(42, 34).addBox(0.55F, 1.05F, -1.50F, 3.00F, 0.00F, 3.00F, CubeDeformation.NONE);
		PartDefinition legBackRight = body.addOrReplaceChild("leg_back_right", legBrCubes, PartPose.offset(2.40F, 1.45F, 1.60F));
		legBackRight.addOrReplaceChild(
			"arm_br_upper",
			CubeListBuilder.create().texOffs(30, 34).addBox(-0.60F, -0.45F, -0.50F, 3.00F, 1.00F, 1.00F, slimLegDeform),
			PartPose.offsetAndRotation(0.00F, 0.00F, 0.00F, 0.00F, 0.00F, 0.1920F)
		);

		return LayerDefinition.create(meshdefinition, 64, 64);
	}
}
