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

public class ToucanModel extends EntityModel<CritterRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("toucan"), "main");

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart beakLower;
	private final ModelPart tongue;
	private final ModelPart legLeft;
	private final ModelPart footLeft;
	private final ModelPart legRight;
	private final ModelPart footRight;
	private final KeyframeAnimation idleAnimation;
	private final KeyframeAnimation walkAnimation;
	private final KeyframeAnimation flyAnimation;

	public ToucanModel(final ModelPart root) {
		super(root);
		ModelPart rootPart = root.getChild("root");
		this.body = rootPart.getChild("body");
		this.head = this.body.getChild("head");
		this.beakLower = this.head.getChild("beak_lower");
		this.tongue = this.beakLower.getChild("tongue");
		this.legLeft = rootPart.getChild("leg_left");
		this.footLeft = this.legLeft.getChild("foot_left");
		this.legRight = rootPart.getChild("leg_right");
		this.footRight = this.legRight.getChild("foot_right");
		this.idleAnimation = ToucanAnimations.IDLE.bake(root);
		this.walkAnimation = ToucanAnimations.WALK.bake(root);
		this.flyAnimation = ToucanAnimations.FLY.bake(root);
	}

	@Override
	public void setupAnim(final CritterRenderState state) {
		super.setupAnim(state);
		if (state.flyAnimationState.isStarted()) {
			this.flyAnimation.apply(state.flyAnimationState, state.ageInTicks);
		} else {
			this.idleAnimation.apply(state.idleAnimationState, state.ageInTicks);
			this.walkAnimation.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 8.5F, 5.5F);
		}

		// Smoothly transition legs & feet between flat full-sole perched stance (flyAmount=0)
		// and extended downward/backward talons ONLY while flying (flyAmount=1)!
		float f = Mth.clamp(state.flyAmount, 0.0F, 1.0F);
		float s = f * f * (3.0F - 2.0F * f);
		if (s > 0.001F) {
			this.body.y -= 1.40F * s;
			this.body.xRot += 4.0F * Mth.DEG_TO_RAD * s;
			this.head.xRot -= 4.0F * Mth.DEG_TO_RAD * s;

			this.legLeft.y -= 1.75F * s;
			this.legLeft.z -= 0.55F * s;
			this.legLeft.xRot += 16.0F * Mth.DEG_TO_RAD * s;
			this.footLeft.y -= 1.15F * s;
			this.footLeft.z -= 0.15F * s;
			this.footLeft.xRot += 82.0F * Mth.DEG_TO_RAD * s;

			this.legRight.y -= 1.75F * s;
			this.legRight.z -= 0.55F * s;
			this.legRight.xRot += 16.0F * Mth.DEG_TO_RAD * s;
			this.footRight.y -= 1.15F * s;
			this.footRight.z -= 0.15F * s;
			this.footRight.xRot += 82.0F * Mth.DEG_TO_RAD * s;
		}

		this.tongue.visible = this.beakLower.xRot > 0.03F;
		this.head.yRot += Mth.clamp(state.yRot, -45.0F, 45.0F) * Mth.DEG_TO_RAD * 0.65F;
		this.head.xRot += Mth.clamp(state.xRot, -30.0F, 30.0F) * Mth.DEG_TO_RAD * 0.65F;

		// Unified classic Minecraft baby proportions: small body + big head!
		if (state.isBaby) {
			this.head.xScale = 1.70F;
			this.head.yScale = 1.70F;
			this.head.zScale = 1.70F;
			this.head.y -= 0.45F;
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.00F, 24.00F, 0.00F));

		// Neutral charcoal-black feathered body with crisp 6-column V-shaped white chest bib
		CubeListBuilder bodyCubes = CubeListBuilder.create();
		bodyCubes.texOffs(0, 0).addBox(-3.00F, -3.10F, -3.00F, 6.00F, 6.00F, 6.00F, CubeDeformation.NONE);
		PartDefinition body = root.addOrReplaceChild("body", bodyCubes, PartPose.offsetAndRotation(0.00F, -6.55F, 0.60F, 0.3142F, 0.00F, 0.00F));

		// Feathered tail: 3D covert base + 3 separated stepped tail feather tips matching wings
		CubeListBuilder tailCubes = CubeListBuilder.create();
		tailCubes.texOffs(38, 16).addBox(-2.00F, -0.50F, 0.00F, 4.00F, 1.00F, 3.00F, new CubeDeformation(0.00F, -0.05F, 0.00F));
		tailCubes.texOffs(30, 59).addBox(-2.50F, 0.00F, 2.85F, 5.00F, 0.00F, 4.00F, CubeDeformation.NONE);
		body.addOrReplaceChild("tail", tailCubes, PartPose.offsetAndRotation(0.00F, 2.15F, 2.80F, -0.3142F, 0.00F, 0.00F));

		CubeDeformation wingSlabDeform = new CubeDeformation(-0.05F, 0.00F, 0.00F);

		// Span-along-+Y wings: 1px-thick 3D feathered slab + 3 separated 0-thick primary feather fingers
		CubeListBuilder wingLeftCubes = CubeListBuilder.create();
		wingLeftCubes.texOffs(0, 49).addBox(-0.95F, -0.50F, -0.80F, 1.00F, 7.00F, 6.00F, wingSlabDeform);
		wingLeftCubes.texOffs(30, 49).addBox(-0.45F, 6.50F, -0.80F, 0.00F, 4.00F, 6.00F, CubeDeformation.NONE);
		body.addOrReplaceChild("wing_left", wingLeftCubes, PartPose.offsetAndRotation(-3.02F, -2.25F, -2.10F, 0.5760F, 0.00F, 0.1222F));

		CubeListBuilder wingRightCubes = CubeListBuilder.create();
		wingRightCubes.texOffs(15, 49).addBox(-0.05F, -0.50F, -0.80F, 1.00F, 7.00F, 6.00F, wingSlabDeform);
		wingRightCubes.texOffs(43, 49).addBox(0.45F, 6.50F, -0.80F, 0.00F, 4.00F, 6.00F, CubeDeformation.NONE);
		body.addOrReplaceChild("wing_right", wingRightCubes, PartPose.offsetAndRotation(3.02F, -2.25F, -2.10F, 0.5760F, 0.00F, -0.1222F));

		// Flush video-accurate head (5x7x8, flush with 5-wide beak) + flat 3-feather crest
		CubeListBuilder headCubes = CubeListBuilder.create();
		headCubes.texOffs(26, 0).addBox(-2.50F, -7.00F, -4.00F, 5.00F, 7.00F, 8.00F, CubeDeformation.NONE);
		headCubes.texOffs(36, 37).addBox(0.00F, -8.45F, -4.00F, 0.00F, 2.00F, 8.00F, CubeDeformation.NONE);
		PartDefinition head = body.addOrReplaceChild("head", headCubes, PartPose.offsetAndRotation(0.00F, -3.00F, -1.15F, -0.3142F, 0.00F, 0.00F));

		// Bold blocky toucan upper beak (5x6x13) with stepped black tip and crimson-rose palate cavity underneath
		CubeListBuilder beakUpperCubes = CubeListBuilder.create();
		beakUpperCubes.texOffs(0, 16).addBox(-2.50F, -3.00F, -13.00F, 5.00F, 6.00F, 13.00F, CubeDeformation.NONE);
		head.addOrReplaceChild("beak_upper", beakUpperCubes, PartPose.offset(0.00F, -4.00F, -4.00F));

		// Luminous lower mandible (5x1x12, recessed 1px under upper beak tip) + crimson cavity + 3D coral-pink tongue
		CubeListBuilder beakLowerCubes = CubeListBuilder.create();
		beakLowerCubes.texOffs(0, 35).addBox(-2.50F, 0.00F, -12.00F, 5.00F, 1.00F, 12.00F, new CubeDeformation(-0.02F, 0.00F, 0.00F));
		PartDefinition beakLower = head.addOrReplaceChild("beak_lower", beakLowerCubes, PartPose.offset(0.00F, -1.00F, -4.00F));
		beakLower.addOrReplaceChild(
			"tongue",
			CubeListBuilder.create().texOffs(38, 28).addBox(-1.00F, -0.45F, -7.00F, 2.00F, 1.00F, 7.00F, new CubeDeformation(-0.18F, -0.22F, 0.00F)),
			PartPose.offset(0.00F, -0.15F, -2.20F)
		);

		// Seamless ankles + full flat-sole cobalt-blue 2-toed feet (resting flat on y=24 when perched; extending downward/back in flight)
		CubeDeformation ankleDeform = new CubeDeformation(-0.10F, 0.45F, -0.20F);
		CubeDeformation footDeform = new CubeDeformation(-0.06F, 0.20F, -0.25F);

		PartDefinition legLeft = root.addOrReplaceChild(
			"leg_left",
			CubeListBuilder.create().texOffs(38, 22).addBox(-1.00F, -0.55F, -0.80F, 2.00F, 2.00F, 2.00F, ankleDeform),
			PartPose.offset(-1.52F, -3.40F, 0.55F)
		);
		legLeft.addOrReplaceChild(
			"foot_left",
			CubeListBuilder.create().texOffs(48, 22).addBox(-1.50F, 0.00F, -3.95F, 3.00F, 1.00F, 5.00F, footDeform),
			PartPose.offset(0.00F, 2.20F, 0.15F)
		);

		PartDefinition legRight = root.addOrReplaceChild(
			"leg_right",
			CubeListBuilder.create().texOffs(38, 22).addBox(-1.00F, -0.55F, -0.80F, 2.00F, 2.00F, 2.00F, ankleDeform),
			PartPose.offset(1.52F, -3.40F, 0.55F)
		);
		legRight.addOrReplaceChild(
			"foot_right",
			CubeListBuilder.create().texOffs(48, 22).addBox(-1.50F, 0.00F, -3.95F, 3.00F, 1.00F, 5.00F, footDeform),
			PartPose.offset(0.00F, 2.20F, 0.15F)
		);

		return LayerDefinition.create(meshdefinition, 64, 64);
	}
}
