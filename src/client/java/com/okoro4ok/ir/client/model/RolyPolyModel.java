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
 * Vanilla EntityModel ported 1:1 from Critters and Companions' roly_poly.geo.json,
 * with animated walking/climbing legs, twitching antennae, and defensive pillbug ball-curling.
 */
public class RolyPolyModel extends EntityModel<CritterRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("roly_poly"), "main");

	private final ModelPart main;
	private final ModelPart body;
	private final ModelPart rightAntennae;
	private final ModelPart leftAntennae;
	private final ModelPart leftLegsWalk;
	private final ModelPart leftLegs;
	private final ModelPart rightLegsWalk;
	private final ModelPart rightLegs;

	public RolyPolyModel(final ModelPart root) {
		super(root);
		this.main = root.getChild("main");
		this.body = this.main.getChild("body");
		this.rightAntennae = this.body.getChild("right_antennae");
		this.leftAntennae = this.body.getChild("left_antennae");
		this.leftLegsWalk = this.main.getChild("left_legs_walk");
		this.leftLegs = this.main.getChild("left_legs");
		this.rightLegsWalk = this.main.getChild("right_legs_walk");
		this.rightLegs = this.main.getChild("right_legs");
	}

	@Override
	public void setupAnim(final CritterRenderState state) {
		super.setupAnim(state);

		float age = state.ageInTicks;
		float curl = state.curlAmount;
		boolean climbing = state.climbAmount > 0.25F || state.ceilingAmount > 0.25F;
		float movePos = climbing ? state.climbAnimPos * 1.2F : state.walkAnimationPos * 1.4F;
		float moveSpeed = climbing ? Math.min(1.0F, state.climbAnimSpeed * 1.2F) : Math.min(1.0F, state.walkAnimationSpeed);
		boolean moving = moveSpeed > 0.04F && curl < 0.35F;

		// Swap static vs animated walking-leg planes, hide both when curled up into a ball
		boolean showLegs = curl < 0.55F;
		this.leftLegsWalk.visible = showLegs && moving;
		this.rightLegsWalk.visible = showLegs && moving;
		this.leftLegs.visible = showLegs && !moving;
		this.rightLegs.visible = showLegs && !moving;

		// Curious antenna sensing
		float antWave = Mth.sin(age * 0.28F) * 0.18F * (1.0F - curl);
		float antSweep = Mth.cos(age * 0.21F) * 0.14F * (1.0F - curl);
		this.leftAntennae.xRot += antWave;
		this.rightAntennae.xRot -= antWave;
		this.leftAntennae.yRot += antSweep;
		this.rightAntennae.yRot -= antSweep;

		// Cute pillbug scurry waddle
		if (moving) {
			float waddle = Mth.sin(movePos * 1.5F);
			this.body.zRot += waddle * 0.075F * moveSpeed;
			this.body.y -= Math.abs(waddle) * 0.22F * moveSpeed;
			this.leftLegsWalk.zRot += waddle * 0.14F * moveSpeed;
			this.rightLegsWalk.zRot -= waddle * 0.14F * moveSpeed;
		} else if (curl < 0.2F) {
			this.body.y += Mth.sin(age * 0.14F) * 0.12F;
		}

		// Defensive ball-curl animation (tucks antennae & legs, rounds carapace into a cozy pillbug ball)
		if (curl > 0.01F) {
			this.body.y += 0.95F * curl;
			this.body.zScale = 1.0F - 0.34F * curl;
			this.body.yScale = 1.0F + 0.16F * curl;
			this.body.xScale = 1.0F + 0.06F * curl;
			this.leftAntennae.xRot += 1.45F * curl;
			this.rightAntennae.xRot += 1.45F * curl;
			this.leftAntennae.z += 2.1F * curl;
			this.rightAntennae.z += 2.1F * curl;
			this.leftAntennae.visible = curl < 0.85F;
			this.rightAntennae.visible = curl < 0.85F;
		} else {
			this.leftAntennae.visible = true;
			this.rightAntennae.visible = true;
		}

		// Classic Minecraft baby proportions: chubby rounded baby pillbug with big antennae!
		if (state.isBaby) {
			this.body.xScale *= 1.15F;
			this.body.yScale *= 1.18F;
			this.body.zScale *= 0.84F;
			this.leftAntennae.xScale = 1.45F;
			this.leftAntennae.yScale = 1.45F;
			this.leftAntennae.zScale = 1.45F;
			this.rightAntennae.xScale = 1.45F;
			this.rightAntennae.yScale = 1.45F;
			this.rightAntennae.zScale = 1.45F;
		}
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition main = partdefinition.addOrReplaceChild("main", CubeListBuilder.create(), PartPose.offset(0.00F, 22.90F, 0.00F));
		PartDefinition body = main.addOrReplaceChild(
			"body",
			CubeListBuilder.create()
				.texOffs(0, 0).mirror(false).addBox(-3.50F, -4.90F, -5.00F, 7.00F, 5.00F, 10.00F)
				.texOffs(-12, 29).mirror(false).addBox(-4.50F, 0.10F, -6.00F, 9.00F, 0.00F, 12.00F),
			PartPose.offset(0.00F, 0.00F, 0.00F)
		);
		body.addOrReplaceChild(
			"right_antennae",
			CubeListBuilder.create().texOffs(21, 17).mirror(false).addBox(-4.00F, -1.00F, -3.00F, 4.00F, 1.00F, 3.00F),
			PartPose.offsetAndRotation(-1.00F, -1.90F, -5.00F, -0.3927F, 0.3927F, 0.0000F)
		);
		body.addOrReplaceChild(
			"left_antennae",
			CubeListBuilder.create().texOffs(21, 17).mirror(true).addBox(0.00F, -1.00F, -3.00F, 4.00F, 1.00F, 3.00F),
			PartPose.offsetAndRotation(1.00F, -1.90F, -5.00F, -0.3927F, -0.3927F, 0.0000F)
		);
		main.addOrReplaceChild(
			"left_legs_walk",
			CubeListBuilder.create().texOffs(0, 16).mirror(false).addBox(0.00F, 0.00F, -5.00F, 0.00F, 2.00F, 10.00F),
			PartPose.offsetAndRotation(2.50F, 0.10F, 0.00F, 0.0000F, 0.0000F, -1.0472F)
		);
		main.addOrReplaceChild(
			"left_legs",
			CubeListBuilder.create().texOffs(0, 13).mirror(false).addBox(0.00F, 0.00F, -5.00F, 0.00F, 2.00F, 10.00F),
			PartPose.offsetAndRotation(2.50F, 0.10F, 0.00F, 0.0000F, 0.0000F, -1.0472F)
		);
		main.addOrReplaceChild(
			"right_legs_walk",
			CubeListBuilder.create().texOffs(0, 16).mirror(true).addBox(0.00F, 0.00F, -5.00F, 0.00F, 2.00F, 10.00F),
			PartPose.offsetAndRotation(-2.50F, 0.10F, 0.00F, 0.0000F, 0.0000F, 1.0472F)
		);
		main.addOrReplaceChild(
			"right_legs",
			CubeListBuilder.create().texOffs(0, 13).mirror(true).addBox(0.00F, 0.00F, -5.00F, 0.00F, 2.00F, 10.00F),
			PartPose.offsetAndRotation(-2.50F, 0.10F, 0.00F, 0.0000F, 0.0000F, 1.0472F)
		);

		return LayerDefinition.create(meshdefinition, 64, 64);
	}
}
