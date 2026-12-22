package com.felgyle.ir.client.model;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.renderer.state.SnailRenderState;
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
 * Faithful 180x128 SnailMail SnailMan model adapted for IR³:
 * - Wild variant hides harness, bags, seat, flagpole, and banner (paired with clean snail_wild.png)
 * - Mail variant shows full courier saddlebags, harness, seat, and animated flagpole banner (snail_mail.png)
 * - Smooth crawling accordion bob, gentle shell tilt, slow eyestalk sway, and lower nub wiggle
 */
public class SnailModel extends EntityModel<SnailRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(IndustrialReNew.id("snail"), "main");

	private final ModelPart body1;
	private final ModelPart shell;
	private final ModelPart harness;
	private final ModelPart chestLeftSmall;
	private final ModelPart chestLeftBig;
	private final ModelPart chestRightSmall;
	private final ModelPart chestRightBig;
	private final ModelPart chestBack;
	private final ModelPart chestFront;
	private final ModelPart seat;
	private final ModelPart flagPole;
	private final ModelPart tail;
	private final ModelPart body2;
	private final ModelPart head;
	private final ModelPart eyeLeft;
	private final ModelPart eyeRight;
	private final ModelPart nubRight;
	private final ModelPart nubLeft;

	public SnailModel(final ModelPart root) {
		super(root);
		this.body1 = root.getChild("body1");
		this.shell = this.body1.getChild("shell");
		this.harness = this.shell.getChild("harness");
		this.chestLeftSmall = this.shell.getChild("chest_left_small");
		this.chestLeftBig = this.shell.getChild("chest_left_big");
		this.chestRightSmall = this.shell.getChild("chest_right_small");
		this.chestRightBig = this.shell.getChild("chest_right_big");
		this.chestBack = this.shell.getChild("chest_back");
		this.chestFront = this.shell.getChild("chest_front");
		this.seat = this.shell.getChild("seat");
		this.flagPole = this.seat.getChild("flag_pole");
		this.tail = this.body1.getChild("tail");
		this.body2 = this.body1.getChild("body2");
		this.head = this.body2.getChild("head");
		this.eyeLeft = this.head.getChild("eye_left");
		this.eyeRight = this.head.getChild("eye_right");
		this.nubRight = this.head.getChild("nub_right");
		this.nubLeft = this.head.getChild("nub_left");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition body1 = root.addOrReplaceChild(
			"body1",
			CubeListBuilder.create().texOffs(0, 0).addBox(-5.5F, -3.5F, -7.5F, 11.0F, 7.0F, 15.0F),
			PartPose.offset(0.0F, 20.5F, 0.0F)
		);

		PartDefinition shell = body1.addOrReplaceChild(
			"shell",
			CubeListBuilder.create().texOffs(27, 0).addBox(-9.0F, -23.0F, -12.5F, 18.0F, 25.0F, 25.0F),
			PartPose.offsetAndRotation(0.0F, -3.5F, 3.0F, -0.1222F, 0.0F, 0.0F)
		);

		shell.addOrReplaceChild(
			"harness",
			CubeListBuilder.create().texOffs(0, 69).addBox(-9.5F, -13.0F, -13.0F, 19.0F, 26.0F, 26.0F),
			PartPose.offset(0.0F, -10.5F, 0.0F)
		);
		shell.addOrReplaceChild(
			"chest_left_small",
			CubeListBuilder.create().texOffs(132, 22).mirror().addBox(-5.0F, 0.0F, -6.0F, 5.0F, 7.0F, 12.0F).mirror(false),
			PartPose.offsetAndRotation(-9.0F, -17.0F, 0.0F, 0.0873F, 0.0F, 0.0F)
		);
		shell.addOrReplaceChild(
			"chest_left_big",
			CubeListBuilder.create().texOffs(124, 80).mirror().addBox(-7.0F, 0.0F, -8.0F, 7.0F, 10.0F, 16.0F).mirror(false),
			PartPose.offsetAndRotation(-9.0F, -7.5F, 0.5F, 0.1222F, 0.0F, 0.0F)
		);
		shell.addOrReplaceChild(
			"chest_right_small",
			CubeListBuilder.create().texOffs(110, 38).mirror().addBox(0.0F, 0.0F, -6.0F, 5.0F, 7.0F, 12.0F).mirror(false),
			PartPose.offsetAndRotation(9.0F, -17.0F, 0.0F, 0.0873F, 0.0F, 0.0F)
		);
		shell.addOrReplaceChild(
			"chest_right_big",
			CubeListBuilder.create().texOffs(128, 41).mirror().addBox(0.0F, 0.0F, -8.0F, 7.0F, 10.0F, 16.0F).mirror(false),
			PartPose.offsetAndRotation(9.0F, -7.5F, 0.5F, 0.1222F, 0.0F, 0.0F)
		);
		shell.addOrReplaceChild(
			"chest_back",
			CubeListBuilder.create().texOffs(120, 67).addBox(-8.0F, -3.0F, 0.0F, 16.0F, 7.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, -13.5F, 12.5F, 0.0698F, 0.0F, 0.0F)
		);
		shell.addOrReplaceChild(
			"chest_front",
			CubeListBuilder.create().texOffs(96, 82).addBox(-8.0F, -3.0F, -6.0F, 16.0F, 7.0F, 6.0F),
			PartPose.offset(0.0F, -17.0F, -12.5F)
		);

		PartDefinition seat = shell.addOrReplaceChild(
			"seat",
			CubeListBuilder.create().texOffs(73, 54).addBox(-6.0F, -1.5F, -11.0F, 12.0F, 2.0F, 13.0F),
			PartPose.offset(0.0F, -23.0F, 6.0F)
		);
		PartDefinition flagPole = seat.addOrReplaceChild(
			"flag_pole",
			CubeListBuilder.create().texOffs(8, 0).addBox(-0.5F, -13.5F, -0.5F, 1.0F, 14.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, -1.5F, -9.0F, 0.1745F, 0.0F, 0.0F)
		);
		flagPole.addOrReplaceChild(
			"flag",
			CubeListBuilder.create().texOffs(64, 51).addBox(0.0F, -5.0F, 0.0F, 0.0F, 10.0F, 21.0F),
			PartPose.offset(0.0F, -7.5F, 0.5F)
		);

		body1.addOrReplaceChild(
			"tail",
			CubeListBuilder.create().texOffs(0, 50).addBox(-4.5F, -2.5F, 0.0F, 9.0F, 5.0F, 14.0F),
			PartPose.offset(0.0F, 1.0F, 7.5F)
		);

		PartDefinition body2 = body1.addOrReplaceChild(
			"body2",
			CubeListBuilder.create().texOffs(46, 50).addBox(-5.0F, -3.5F, -10.0F, 10.0F, 7.0F, 10.0F),
			PartPose.offset(0.0F, 0.0F, -7.5F)
		);
		PartDefinition head = body2.addOrReplaceChild(
			"head",
			CubeListBuilder.create().texOffs(88, 0).addBox(-4.0F, -3.0F, -10.0F, 8.0F, 6.0F, 10.0F),
			PartPose.offset(0.0F, 0.5F, -10.0F)
		);
		head.addOrReplaceChild(
			"eye_left",
			CubeListBuilder.create().texOffs(0, 33).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 9.0F),
			PartPose.offsetAndRotation(-3.0F, -3.0F, -10.0F, -0.8727F, 0.4363F, 0.0F)
		);
		head.addOrReplaceChild(
			"eye_right",
			CubeListBuilder.create().texOffs(0, 22).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 9.0F),
			PartPose.offsetAndRotation(3.0F, -3.0F, -10.0F, -0.8727F, -0.4363F, 0.0F)
		);
		head.addOrReplaceChild(
			"nub_right",
			CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F),
			PartPose.offset(3.0F, 1.0F, -10.0F)
		);
		head.addOrReplaceChild(
			"nub_left",
			CubeListBuilder.create().texOffs(0, 4).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F),
			PartPose.offset(-3.0F, 1.0F, -10.0F)
		);

		return LayerDefinition.create(mesh, 180, 128);
	}

	@Override
	public void setupAnim(final SnailRenderState state) {
		super.setupAnim(state);

		boolean mail = state.mailCourier;
		this.harness.visible = mail;
		this.chestLeftSmall.visible = mail;
		this.chestLeftBig.visible = mail;
		this.chestRightSmall.visible = mail;
		this.chestRightBig.visible = mail;
		this.chestBack.visible = mail;
		this.chestFront.visible = mail;
		this.seat.visible = mail;

		float t = state.ageInTicks * 0.09F;
		float walk = state.walkAnimationPos;
		float speed = state.walkAnimationSpeed;
		float crawlWave = Mth.sin(walk * 1.4F) * 0.65F * speed + Mth.sin(t) * 0.16F;

		this.body1.z = crawlWave * 0.35F;
		this.shell.xRot = -0.1222F + Mth.sin(t) * 0.025F + Mth.sin(walk * 1.4F) * 0.03F * speed;
		this.tail.z = 7.5F + crawlWave * 0.45F;
		this.tail.yRot = Mth.sin(t * 0.9F) * 0.05F;
		this.body2.z = -7.5F - crawlWave * 0.45F;
		this.body2.xRot = Mth.sin(t - 0.5F) * 0.035F;

		this.head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.35F - this.body2.xRot * 0.5F;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.35F;

		float eyeSway = Mth.sin(t * 1.8F) * 0.14F;
		float eyeNod = Mth.cos(t * 1.8F) * 0.09F;
		this.eyeLeft.xRot = -0.8727F + eyeNod;
		this.eyeLeft.yRot = 0.4363F + eyeSway;
		this.eyeRight.xRot = -0.8727F - eyeNod;
		this.eyeRight.yRot = -0.4363F - eyeSway;

		float nubWave = Mth.sin(t * 2.0F + 0.6F) * 0.18F;
		this.nubRight.xRot = nubWave;
		this.nubLeft.xRot = -nubWave;

		if (mail) {
			this.flagPole.xRot = 0.1745F + Mth.sin(t * 2.2F) * 0.06F + speed * 0.08F;
		}
	}
}
