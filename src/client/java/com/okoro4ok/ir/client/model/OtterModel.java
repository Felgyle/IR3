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
 * Vanilla EntityModel ported 1:1 from Critters and Companions' otter.geo.json,
 * with land walk, aquatic swimming, back-floating, cat-like upright begging,
 * visible exact-shape held pebbles in right (89%) or left (11%) paw, and classic big-head baby proportions.
 */
public class OtterModel extends EntityModel<CritterRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("otter"), "main");

	private final ModelPart main;
	private final ModelPart body;
	private final ModelPart body2;
	private final ModelPart headRotation;
	private final ModelPart head;
	private final ModelPart headRight;
	private final ModelPart headLeft;
	private final ModelPart tail;
	private final ModelPart leftArm;
	private final ModelPart leftArm2;
	private final ModelPart rightArm;
	private final ModelPart rightArm2;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	// 4 exact pebble shape sub-parts + 1 stored stone cube attached to BOTH left and right paws
	private final ModelPart[] leftPebbles = new ModelPart[5];
	private final ModelPart[] rightPebbles = new ModelPart[5];

	public OtterModel(final ModelPart root) {
		super(root);
		this.main = root.getChild("main");
		this.body = this.main.getChild("body");
		this.body2 = this.body.getChild("body_2");
		this.headRotation = this.body2.getChild("head_rotation");
		this.head = this.headRotation.getChild("head");
		this.headRight = this.head.getChild("head_right");
		this.headLeft = this.head.getChild("head_left");
		this.tail = this.body2.getChild("tail");
		this.leftArm = this.body.getChild("left_arm");
		this.leftArm2 = this.leftArm.getChild("left_arm_2");
		this.rightArm = this.body.getChild("right_arm");
		this.rightArm2 = this.rightArm.getChild("right_arm_2");
		this.leftLeg = this.main.getChild("left_leg");
		this.rightLeg = this.main.getChild("right_leg");

		ModelPart leftHeld = this.leftArm2.getChild("held_item");
		ModelPart rightHeld = this.rightArm2.getChild("held_item_right");
		String[] names = { "pebble_small", "pebble_thick", "pebble_flat", "pebble_elongated", "stored_stone" };
		for (int i = 0; i < 5; i++) {
			this.leftPebbles[i] = leftHeld.getChild(names[i]);
			this.rightPebbles[i] = rightHeld.getChild(names[i]);
		}
	}

	@Override
	public void setupAnim(final CritterRenderState state) {
		super.setupAnim(state);

		float age = state.ageInTicks;
		float swim = state.swimAmount;
		float land = 1.0F - swim;
		float walkPos = state.walkAnimationPos;
		float walkSpeed = Math.min(1.0F, state.walkAnimationSpeed);

		// Show the pebble (1st trade) or stored stone cube (2nd trade) ONLY when begging to trade with the player!
		boolean begging = state.begAmount > 0.05F;
		int activeIndex = -1;
		if (begging) {
			if (state.hasPebble) {
				activeIndex = Mth.clamp(state.pebbleVariant, 0, 3);
			} else if (state.hasStoredStone) {
				activeIndex = 4;
			}
		}
		for (int i = 0; i < 5; i++) {
			this.leftPebbles[i].visible = state.leftHanded && i == activeIndex;
			this.rightPebbles[i].visible = !state.leftHanded && i == activeIndex;
		}

		// Head look (gentler while swimming)
		float lookScale = 0.65F - 0.35F * swim;
		this.headRotation.yRot += Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD * lookScale;
		this.headRotation.xRot += Mth.clamp(state.xRot, -25.0F, 25.0F) * Mth.DEG_TO_RAD * lookScale;

		// Subtle breathing & playful whisker twitching
		float idleWave = Mth.sin(age * 0.14F);
		float whiskerTwitch = Mth.sin(age * 0.42F) * 0.08F;
		this.headLeft.yRot += whiskerTwitch;
		this.headRight.yRot -= whiskerTwitch;
		this.body2.y += idleWave * 0.15F * land;
		this.tail.yRot += Mth.sin(age * 0.16F) * 0.14F * land;

		// Land walking / bounding gait
		if (land > 0.01F && walkSpeed > 0.01F) {
			float stride = walkPos * 0.95F;
			float amp = walkSpeed * land;
			this.leftArm.xRot += Mth.cos(stride) * 0.85F * amp;
			this.rightArm.xRot += Mth.cos(stride + Mth.PI) * 0.85F * amp;
			this.leftLeg.xRot += Mth.cos(stride) * 0.85F * amp;
			this.rightLeg.xRot += Mth.cos(stride + Mth.PI) * 0.85F * amp;
			this.body2.y -= Math.abs(Mth.sin(stride)) * 0.45F * amp;
			this.body2.xRot += Mth.sin(stride * 2.0F) * 0.05F * amp;
			this.tail.yRot += Mth.sin(stride) * 0.28F * amp;
			this.tail.xRot += 0.12F * amp;
		}

		// Aquatic swimming & playful back-floating
		if (swim > 0.01F) {
			float swimWave = age * 0.48F;
			if (state.floating) {
				this.main.zRot += Mth.PI * swim;
				this.main.y -= 1.2F * swim;
				this.main.y += Mth.sin(age * 0.18F) * 0.45F * swim;
				this.head.xRot -= 0.35F * swim;
				this.leftArm.xRot -= 0.95F * swim;
				this.rightArm.xRot -= 0.95F * swim;
				this.leftArm.zRot -= 0.25F * swim;
				this.rightArm.zRot += 0.25F * swim;
				this.leftLeg.xRot += (0.55F + Mth.sin(age * 0.22F) * 0.25F) * swim;
				this.rightLeg.xRot += (0.55F - Mth.sin(age * 0.22F) * 0.25F) * swim;
				this.tail.xRot += Mth.sin(age * 0.20F) * 0.22F * swim;
			} else {
				this.main.y += 1.0F * swim;
				this.body2.xRot += Mth.sin(swimWave) * 0.12F * swim;
				this.body2.yRot += Mth.cos(swimWave) * 0.10F * swim;
				this.tail.xRot += Mth.sin(swimWave - 1.1F) * 0.42F * swim;
				this.tail.yRot += Mth.cos(swimWave - 0.8F) * 0.30F * swim;
				this.leftArm.xRot += (0.75F + Mth.sin(swimWave) * 0.45F) * swim;
				this.rightArm.xRot += (0.75F - Mth.sin(swimWave) * 0.45F) * swim;
				this.leftLeg.xRot += (1.15F + Mth.sin(swimWave + 1.4F) * 0.45F) * swim;
				this.rightLeg.xRot += (1.15F - Mth.sin(swimWave + 1.4F) * 0.45F) * swim;
			}
		}

		// Cute eating animation (bringing paws up & nibbling fish)
		if (state.eatAmount > 0.01F) {
			float eat = state.eatAmount;
			float chew = Mth.sin(age * 1.15F);
			this.body.xRot -= 0.32F * eat * land;
			this.head.xRot += (0.28F + chew * 0.14F) * eat;
			this.leftArm2.xRot -= (1.15F + chew * 0.12F) * eat;
			this.rightArm2.xRot -= (1.15F - chew * 0.12F) * eat;
			this.leftArm2.zRot -= 0.28F * eat;
			this.rightArm2.zRot += 0.28F * eat;
		}

		// Adorable cat-like begging animation: stands upright on two hind legs, proudly holding out its pebble & waving paws!
		if (state.begAmount > 0.01F) {
			float beg = state.begAmount * land;
			float pawWave = Mth.sin(age * 0.55F);
			this.body.xRot -= 1.08F * beg;
			this.body.y -= 1.55F * beg;
			this.tail.xRot += 0.85F * beg;
			this.head.xRot += 0.88F * beg;
			this.head.zRot += Mth.sin(age * 0.16F) * 0.14F * beg;
			this.leftArm.xRot += (-0.30F + pawWave * 0.40F) * beg;
			this.rightArm.xRot += (-0.30F - pawWave * 0.40F) * beg;
			this.leftArm2.zRot -= 0.18F * beg;
			this.rightArm2.zRot += 0.18F * beg;
		}

		// Unified classic Minecraft baby proportions: small body + big head!
		if (state.isBaby) {
			this.headRotation.xScale = 1.70F;
			this.headRotation.yScale = 1.70F;
			this.headRotation.zScale = 1.70F;
			this.headRotation.y -= 0.50F;
		}
	}

	private static void addPebbleSubParts(final PartDefinition parent) {
		// All 4 pebble models have ZERO overlapping/coplanar faces and sit snugly 0.15px clear in front of the paw (ZERO Z-fighting, ZERO air gap!)
		// 0: Small pebble (compact 2.0x1.0x2.0 stone)
		parent.addOrReplaceChild(
			"pebble_small",
			CubeListBuilder.create().texOffs(0, 50).addBox(-1.00F, -0.50F, -1.00F, 2.00F, 1.00F, 2.00F),
			PartPose.offset(0.00F, 0.00F, -1.15F)
		);
		// 1: Thick pebble (clean smooth 2.6x1.8x2.4 stone, no bump on top)
		parent.addOrReplaceChild(
			"pebble_thick",
			CubeListBuilder.create().texOffs(0, 48).addBox(-1.30F, -0.90F, -1.20F, 2.60F, 1.80F, 2.40F),
			PartPose.offset(0.00F, 0.00F, -1.35F)
		);
		// 2: Flat pancake pebble (3 strictly non-overlapping slabs -> ZERO coplanar Z-fighting!)
		parent.addOrReplaceChild(
			"pebble_flat",
			CubeListBuilder.create()
				.texOffs(16, 48).addBox(-1.30F, -0.40F, -1.30F, 2.60F, 0.80F, 2.60F)
				.texOffs(16, 52).addBox(-1.80F, -0.40F, -0.95F, 0.50F, 0.80F, 1.90F)
				.texOffs(20, 52).addBox(1.30F, -0.40F, -0.95F, 0.50F, 0.80F, 1.90F),
			PartPose.offset(0.00F, 0.00F, -1.45F)
		);
		// 3: Elongated pebble (clean smooth 4.0x0.9x1.8 river stone held across the paw, no bump on top)
		parent.addOrReplaceChild(
			"pebble_elongated",
			CubeListBuilder.create().texOffs(0, 50).addBox(-2.00F, -0.45F, -0.90F, 4.00F, 0.90F, 1.80F),
			PartPose.offset(0.00F, 0.00F, -1.05F)
		);
		// 4: Stored stone block cube (shown on 2nd trade when returning the stone block the player gave!)
		parent.addOrReplaceChild(
			"stored_stone",
			CubeListBuilder.create().texOffs(0, 48).addBox(-1.20F, -1.20F, -1.20F, 2.40F, 2.40F, 2.40F),
			PartPose.offset(0.00F, 0.00F, -1.35F)
		);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition main = partdefinition.addOrReplaceChild("main", CubeListBuilder.create(), PartPose.offset(0.50F, 20.00F, 0.00F));
		PartDefinition body = main.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.00F, 0.00F, 4.00F));
		PartDefinition body_2 = body.addOrReplaceChild(
			"body_2",
			CubeListBuilder.create().texOffs(0, 0).mirror(false).addBox(-3.00F, -4.00F, -11.00F, 5.00F, 5.00F, 13.00F),
			PartPose.offset(0.00F, 0.00F, 0.00F)
		);
		PartDefinition head_rotation = body_2.addOrReplaceChild("head_rotation", CubeListBuilder.create(), PartPose.offset(0.00F, -3.00F, -10.00F));
		PartDefinition head = head_rotation.addOrReplaceChild(
			"head",
			CubeListBuilder.create()
				.texOffs(25, 19).mirror(false).addBox(-3.50F, -5.00F, -5.00F, 6.00F, 6.00F, 6.00F)
				.texOffs(20, 38).mirror(false).addBox(-4.50F, -4.00F, -1.00F, 1.00F, 2.00F, 1.00F)
				.texOffs(38, 32).mirror(false).addBox(2.50F, -4.00F, -1.00F, 1.00F, 2.00F, 1.00F)
				.texOffs(13, 33).mirror(false).addBox(-2.50F, -2.00F, -6.00F, 4.00F, 3.00F, 1.00F),
			PartPose.offset(0.00F, 0.00F, 0.00F)
		);
		head.addOrReplaceChild(
			"head_right",
			CubeListBuilder.create().texOffs(13, 38).mirror(false).addBox(-3.00F, 0.00F, 0.00F, 3.00F, 3.00F, 0.00F),
			PartPose.offset(-3.50F, -1.00F, -3.00F)
		);
		head.addOrReplaceChild(
			"head_left",
			CubeListBuilder.create().texOffs(13, 38).mirror(true).addBox(0.00F, 0.00F, 0.00F, 3.00F, 3.00F, 0.00F),
			PartPose.offset(2.50F, -1.00F, -3.00F)
		);
		body_2.addOrReplaceChild(
			"tail",
			CubeListBuilder.create().texOffs(0, 19).mirror(false).addBox(-1.00F, -1.00F, 0.00F, 2.00F, 3.00F, 10.00F),
			PartPose.offset(-0.50F, -2.00F, 2.00F)
		);
		PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(1.50F, 0.00F, -8.50F));
		PartDefinition left_arm_2 = left_arm.addOrReplaceChild(
			"left_arm_2",
			CubeListBuilder.create().texOffs(37, 9).mirror(false).addBox(-1.50F, -1.00F, -1.50F, 3.00F, 5.00F, 3.00F),
			PartPose.offset(0.00F, 0.00F, 0.00F)
		);
		PartDefinition held_item = left_arm_2.addOrReplaceChild("held_item", CubeListBuilder.create(), PartPose.offset(0.00F, 3.00F, -1.50F));
		addPebbleSubParts(held_item);

		PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-2.50F, 0.00F, -8.50F));
		PartDefinition right_arm_2 = right_arm.addOrReplaceChild(
			"right_arm_2",
			CubeListBuilder.create().texOffs(25, 32).mirror(false).addBox(-1.50F, -1.00F, -1.50F, 3.00F, 5.00F, 3.00F),
			PartPose.offset(0.00F, 0.00F, 0.00F)
		);
		PartDefinition held_item_right = right_arm_2.addOrReplaceChild("held_item_right", CubeListBuilder.create(), PartPose.offset(0.00F, 3.00F, -1.50F));
		addPebbleSubParts(held_item_right);

		main.addOrReplaceChild(
			"left_leg",
			CubeListBuilder.create().texOffs(0, 33).mirror(false).addBox(-1.50F, -1.00F, -1.50F, 3.00F, 5.00F, 3.00F),
			PartPose.offset(-2.50F, 0.00F, 4.00F)
		);
		main.addOrReplaceChild(
			"right_leg",
			CubeListBuilder.create().texOffs(37, 0).mirror(false).addBox(-1.50F, -1.00F, -1.50F, 3.00F, 5.00F, 3.00F),
			PartPose.offset(1.50F, 0.00F, 4.00F)
		);

		return LayerDefinition.create(meshdefinition, 64, 64);
	}
}
