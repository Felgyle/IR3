package com.felgyle.ir.client.model;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.renderer.state.PigeonRenderState;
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

/**
 * Exact 64x64 3D Pigeon model faithfully ported from Envelope (including animated wings, legs,
 * head-bob, mailman cap, courier backpack for packages, and 3D envelope in beak for letters!).
 */
public class PigeonModel extends EntityModel<PigeonRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("pigeon"), "main");
	public static final ModelLayerLocation LETTER_BEAK_LAYER = new ModelLayerLocation(IndustrialReNew.id("pigeon_letter"), "main");

	private final ModelPart head;
	private final ModelPart hat;
	private final ModelPart body;
	private final ModelPart backpackStraps;
	private final ModelPart backpackBag;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;
	private final ModelPart tail;
	private final ModelPart leftWing;
	private final ModelPart rightWing;

	public PigeonModel(final ModelPart root) {
		super(root);
		this.head = root.getChild("head");
		this.hat = this.head.getChild("hat");
		this.body = root.getChild("body");
		this.backpackStraps = this.body.getChild("backpack_straps");
		this.backpackBag = this.body.getChild("backpack_bag");
		this.leftLeg = root.getChild("left_leg");
		this.rightLeg = root.getChild("right_leg");
		this.tail = root.getChild("tail");
		this.leftWing = root.getChild("left_wing");
		this.rightWing = root.getChild("right_wing");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition head = root.addOrReplaceChild(
			"head",
			CubeListBuilder.create().texOffs(0, 14).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F),
			PartPose.offset(0.0F, 18.0F, -3.0F)
		);
		head.addOrReplaceChild(
			"beak",
			CubeListBuilder.create()
				.texOffs(0, 14).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.01F))
				.texOffs(0, 16).addBox(0.0F, 0.0F, -2.0F, 0.0F, 1.0F, 1.0F),
			PartPose.offset(0.0F, -3.0F, -3.0F)
		);
		head.addOrReplaceChild(
			"hat",
			CubeListBuilder.create()
				.texOffs(1, 46).addBox(-3.5F, -2.0F, -3.5F, 7.0F, 2.0F, 7.0F)
				.texOffs(0, 55).addBox(-3.5F, 0.0F, -4.5F, 7.0F, 1.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, -5.75F, 0.0F, -0.1745F, 0.0F, 0.0F)
		);

		PartDefinition body = root.addOrReplaceChild(
			"body",
			CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 6.0F, 8.0F),
			PartPose.offset(0.0F, 24.05F, 0.0F)
		);
		body.addOrReplaceChild(
			"backpack_straps",
			CubeListBuilder.create().texOffs(32, 50).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.0F, 0.01F, 0.01F)),
			PartPose.offset(0.0F, -5.0F, 0.0F)
		);
		body.addOrReplaceChild(
			"backpack_bag",
			CubeListBuilder.create().texOffs(32, 38).addBox(-5.0F, -3.0F, -3.0F, 10.0F, 6.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, -9.0F, 2.0F, 0.7854F, 0.0F, 0.0F)
		);

		root.addOrReplaceChild(
			"left_leg",
			CubeListBuilder.create()
				.texOffs(9, 26).addBox(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F)
				.texOffs(6, 28).addBox(-1.0F, 2.0F, -3.0F, 3.0F, 0.0F, 3.0F),
			PartPose.offset(1.0F, 22.0F, 1.0F)
		);
		root.addOrReplaceChild(
			"right_leg",
			CubeListBuilder.create()
				.texOffs(7, 26).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F)
				.texOffs(0, 28).addBox(-2.0F, 2.0F, -3.0F, 3.0F, 0.0F, 3.0F),
			PartPose.offset(-1.0F, 22.0F, 1.0F)
		);

		root.addOrReplaceChild(
			"tail",
			CubeListBuilder.create().texOffs(24, 0).addBox(-3.0F, 0.0F, -1.0F, 6.0F, 5.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 19.0F, 4.0F, 0.7854F, 0.0F, 0.0F)
		);

		root.addOrReplaceChild(
			"left_wing",
			CubeListBuilder.create().texOffs(46, 3).mirror().addBox(-1.0F, 0.0F, -3.0F, 1.0F, 4.0F, 6.0F).mirror(false),
			PartPose.offsetAndRotation(4.0F, 17.0F, 0.0F, 0.0F, 0.0F, -0.3927F)
		);
		root.addOrReplaceChild(
			"right_wing",
			CubeListBuilder.create().texOffs(32, 3).addBox(0.0F, 0.0F, -3.0F, 1.0F, 4.0F, 6.0F),
			PartPose.offsetAndRotation(-4.0F, 17.0F, 0.0F, 0.0F, 0.0F, 0.3927F)
		);

		return LayerDefinition.create(mesh, 64, 64);
	}

	/**
	 * Separate 16x16-UV model for the 3D envelope held in the pigeon's beak when carrying a Letter!
	 */
	public static LayerDefinition createLetterInBeakLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.addOrReplaceChild(
			"head",
			CubeListBuilder.create(),
			PartPose.offset(0.0F, 18.0F, -3.0F)
		);
		head.addOrReplaceChild(
			"letter_envelope",
			CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -0.5F, -4.2F, 5.0F, 1.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -2.6F, -3.8F, 0.18F, 0.0F, 0.0F)
		);
		return LayerDefinition.create(mesh, 16, 16);
	}

	@Override
	public void setupAnim(final PigeonRenderState state) {
		super.setupAnim(state);

		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;

		// Distinct visuals:
		// - Package (1): mailman cap + courier backpack
		// - Letter (2): mailman cap only here (3D letter in beak rendered by PigeonAccessoryLayer!)
		this.hat.visible = state.cargoType != PigeonRenderState.CARGO_NONE;
		this.backpackStraps.visible = state.cargoType == PigeonRenderState.CARGO_PACKAGE;
		this.backpackBag.visible = state.cargoType == PigeonRenderState.CARGO_PACKAGE;

		if (state.flying) {
			float flap = Mth.sin(state.ageInTicks * 1.15F) * 1.15F;
			this.leftWing.zRot = -1.2F + flap;
			this.rightWing.zRot = 1.2F - flap;
			this.leftLeg.xRot = 0.7F;
			this.rightLeg.xRot = 0.7F;
			this.tail.xRot = 1.15F + Mth.sin(state.ageInTicks * 0.5F) * 0.1F;
		} else {
			float walk = state.walkAnimationPos;
			float speed = state.walkAnimationSpeed;
			this.leftLeg.xRot = Mth.cos(walk * 1.4F) * 1.1F * speed;
			this.rightLeg.xRot = Mth.cos(walk * 1.4F + Mth.PI) * 1.1F * speed;
			this.head.z = -3.0F - Mth.abs(Mth.sin(walk * 1.4F)) * 1.1F * speed;
			this.leftWing.zRot = -0.3927F;
			this.rightWing.zRot = 0.3927F;
			this.tail.xRot = 0.7854F + Mth.sin(state.ageInTicks * 0.12F) * 0.06F;
		}
	}

	public ModelPart getHeadPart() {
		return this.head;
	}
}
