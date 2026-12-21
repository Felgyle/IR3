package com.felgyle.ir.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.slime.SlimeModel;

/**
 * Auto-generated native Minecraft 3D models for all 30 Sludgy Slimes variants (inner + outer CEM layers).
 */
public final class SludgySlimeModels {
	public static final int COUNT = 30;
	private static SlimeModel[] innerModels;
	private static SlimeModel[] outerModels;
	private static SlimeModel[] tntAccessoryModels;

	private SludgySlimeModels() {}

	private static void ensureBuilt() {
		if (innerModels != null) return;
		innerModels = new SlimeModel[COUNT];
		outerModels = new SlimeModel[COUNT];
		tntAccessoryModels = new SlimeModel[COUNT];
		innerModels[0] = new SlimeModel(buildInner0().bakeRoot());
		outerModels[0] = new SlimeModel(buildOuter0().bakeRoot());
		tntAccessoryModels[0] = new SlimeModel(buildTntAccessories0().bakeRoot());
		innerModels[1] = new SlimeModel(buildInner1().bakeRoot());
		outerModels[1] = new SlimeModel(buildOuter1().bakeRoot());
		tntAccessoryModels[1] = new SlimeModel(buildTntAccessories1().bakeRoot());
		innerModels[2] = new SlimeModel(buildInner2().bakeRoot());
		outerModels[2] = new SlimeModel(buildOuter2().bakeRoot());
		tntAccessoryModels[2] = new SlimeModel(buildTntAccessories2().bakeRoot());
		innerModels[3] = new SlimeModel(buildInner3().bakeRoot());
		outerModels[3] = new SlimeModel(buildOuter3().bakeRoot());
		tntAccessoryModels[3] = new SlimeModel(buildTntAccessories3().bakeRoot());
		innerModels[4] = new SlimeModel(buildInner4().bakeRoot());
		outerModels[4] = new SlimeModel(buildOuter4().bakeRoot());
		tntAccessoryModels[4] = new SlimeModel(buildTntAccessories4().bakeRoot());
		innerModels[5] = new SlimeModel(buildInner5().bakeRoot());
		outerModels[5] = new SlimeModel(buildOuter5().bakeRoot());
		tntAccessoryModels[5] = new SlimeModel(buildTntAccessories5().bakeRoot());
		innerModels[6] = new SlimeModel(buildInner6().bakeRoot());
		outerModels[6] = new SlimeModel(buildOuter6().bakeRoot());
		tntAccessoryModels[6] = new SlimeModel(buildTntAccessories6().bakeRoot());
		innerModels[7] = new SlimeModel(buildInner7().bakeRoot());
		outerModels[7] = new SlimeModel(buildOuter7().bakeRoot());
		tntAccessoryModels[7] = new SlimeModel(buildTntAccessories7().bakeRoot());
		innerModels[8] = new SlimeModel(buildInner8().bakeRoot());
		outerModels[8] = new SlimeModel(buildOuter8().bakeRoot());
		tntAccessoryModels[8] = new SlimeModel(buildTntAccessories8().bakeRoot());
		innerModels[9] = new SlimeModel(buildInner9().bakeRoot());
		outerModels[9] = new SlimeModel(buildOuter9().bakeRoot());
		tntAccessoryModels[9] = new SlimeModel(buildTntAccessories9().bakeRoot());
		innerModels[10] = new SlimeModel(buildInner10().bakeRoot());
		outerModels[10] = new SlimeModel(buildOuter10().bakeRoot());
		tntAccessoryModels[10] = new SlimeModel(buildTntAccessories10().bakeRoot());
		innerModels[11] = new SlimeModel(buildInner11().bakeRoot());
		outerModels[11] = new SlimeModel(buildOuter11().bakeRoot());
		tntAccessoryModels[11] = new SlimeModel(buildTntAccessories11().bakeRoot());
		innerModels[12] = new SlimeModel(buildInner12().bakeRoot());
		outerModels[12] = new SlimeModel(buildOuter12().bakeRoot());
		tntAccessoryModels[12] = new SlimeModel(buildTntAccessories12().bakeRoot());
		innerModels[13] = new SlimeModel(buildInner13().bakeRoot());
		outerModels[13] = new SlimeModel(buildOuter13().bakeRoot());
		tntAccessoryModels[13] = new SlimeModel(buildTntAccessories13().bakeRoot());
		innerModels[14] = new SlimeModel(buildInner14().bakeRoot());
		outerModels[14] = new SlimeModel(buildOuter14().bakeRoot());
		tntAccessoryModels[14] = new SlimeModel(buildTntAccessories14().bakeRoot());
		innerModels[15] = new SlimeModel(buildInner15().bakeRoot());
		outerModels[15] = new SlimeModel(buildOuter15().bakeRoot());
		tntAccessoryModels[15] = new SlimeModel(buildTntAccessories15().bakeRoot());
		innerModels[16] = new SlimeModel(buildInner16().bakeRoot());
		outerModels[16] = new SlimeModel(buildOuter16().bakeRoot());
		tntAccessoryModels[16] = new SlimeModel(buildTntAccessories16().bakeRoot());
		innerModels[17] = new SlimeModel(buildInner17().bakeRoot());
		outerModels[17] = new SlimeModel(buildOuter17().bakeRoot());
		tntAccessoryModels[17] = new SlimeModel(buildTntAccessories17().bakeRoot());
		innerModels[18] = new SlimeModel(buildInner18().bakeRoot());
		outerModels[18] = new SlimeModel(buildOuter18().bakeRoot());
		tntAccessoryModels[18] = new SlimeModel(buildTntAccessories18().bakeRoot());
		innerModels[19] = new SlimeModel(buildInner19().bakeRoot());
		outerModels[19] = new SlimeModel(buildOuter19().bakeRoot());
		tntAccessoryModels[19] = new SlimeModel(buildTntAccessories19().bakeRoot());
		innerModels[20] = new SlimeModel(buildInner20().bakeRoot());
		outerModels[20] = new SlimeModel(buildOuter20().bakeRoot());
		tntAccessoryModels[20] = new SlimeModel(buildTntAccessories20().bakeRoot());
		innerModels[21] = new SlimeModel(buildInner21().bakeRoot());
		outerModels[21] = new SlimeModel(buildOuter21().bakeRoot());
		tntAccessoryModels[21] = new SlimeModel(buildTntAccessories21().bakeRoot());
		innerModels[22] = new SlimeModel(buildInner22().bakeRoot());
		outerModels[22] = new SlimeModel(buildOuter22().bakeRoot());
		tntAccessoryModels[22] = new SlimeModel(buildTntAccessories22().bakeRoot());
		innerModels[23] = new SlimeModel(buildInner23().bakeRoot());
		outerModels[23] = new SlimeModel(buildOuter23().bakeRoot());
		tntAccessoryModels[23] = new SlimeModel(buildTntAccessories23().bakeRoot());
		innerModels[24] = new SlimeModel(buildInner24().bakeRoot());
		outerModels[24] = new SlimeModel(buildOuter24().bakeRoot());
		tntAccessoryModels[24] = new SlimeModel(buildTntAccessories24().bakeRoot());
		innerModels[25] = new SlimeModel(buildInner25().bakeRoot());
		outerModels[25] = new SlimeModel(buildOuter25().bakeRoot());
		tntAccessoryModels[25] = new SlimeModel(buildTntAccessories25().bakeRoot());
		innerModels[26] = new SlimeModel(buildInner26().bakeRoot());
		outerModels[26] = new SlimeModel(buildOuter26().bakeRoot());
		tntAccessoryModels[26] = new SlimeModel(buildTntAccessories26().bakeRoot());
		innerModels[27] = new SlimeModel(buildInner27().bakeRoot());
		outerModels[27] = new SlimeModel(buildOuter27().bakeRoot());
		tntAccessoryModels[27] = new SlimeModel(buildTntAccessories27().bakeRoot());
		innerModels[28] = new SlimeModel(buildInner28().bakeRoot());
		outerModels[28] = new SlimeModel(buildOuter28().bakeRoot());
		tntAccessoryModels[28] = new SlimeModel(buildTntAccessories28().bakeRoot());
		innerModels[29] = new SlimeModel(buildInner29().bakeRoot());
		outerModels[29] = new SlimeModel(buildOuter29().bakeRoot());
		tntAccessoryModels[29] = new SlimeModel(buildTntAccessories29().bakeRoot());
	}

	public static SlimeModel getInnerModel(final int variant) {
		ensureBuilt();
		return (variant >= 0 && variant < COUNT) ? innerModels[variant] : innerModels[0];
	}

	public static SlimeModel getOuterModel(final int variant) {
		ensureBuilt();
		return (variant >= 0 && variant < COUNT) ? outerModels[variant] : outerModels[0];
	}

	public static SlimeModel getTntAccessoriesModel(final int variant) {
		ensureBuilt();
		return (variant >= 0 && variant < COUNT) ? tntAccessoryModels[variant] : tntAccessoryModels[0];
	}

	private static LayerDefinition buildInner0() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter0() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner1() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter1() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner2() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter2() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner3() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter3() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner4() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter4() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner5() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter5() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner6() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(20, 28).addBox(-11.0F, -17.0F, 0.0F, 22.0F, 17.0F, 0.0F);
		b1.texOffs(20, 6).addBox(0.0F, -17.0F, -11.0F, 0.0F, 17.0F, 22.0F);
		b1.texOffs(33, 8).addBox(0.0F, -24.0F, -6.5F, 0.0F, 7.0F, 13.0F);
		b1.texOffs(33, 21).addBox(-6.5F, -24.0F, 0.0F, 13.0F, 7.0F, 0.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildOuter6() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildInner7() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter7() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner8() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		b0.texOffs(24, 16).addBox(1.0F, -13.0F, -1.0F, 6.0F, 8.0F, 0.0F);
		b0.texOffs(48, 16).addBox(-9.0F, -7.0F, 3.0F, 5.0F, 6.0F, 0.0F);
		b0.texOffs(36, 10).addBox(-1.0F, -10.0F, 2.0F, 0.0F, 7.0F, 6.0F);
		b0.texOffs(48, 17).addBox(2.0F, -5.0F, -8.0F, 0.0F, 7.0F, 5.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter8() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner9() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		b0.texOffs(24, 16).addBox(1.0F, -13.0F, -1.0F, 6.0F, 8.0F, 0.0F);
		b0.texOffs(48, 16).addBox(-9.0F, -7.0F, 3.0F, 5.0F, 6.0F, 0.0F);
		b0.texOffs(36, 10).addBox(-1.0F, -10.0F, 2.0F, 0.0F, 7.0F, 6.0F);
		b0.texOffs(48, 17).addBox(2.0F, -5.0F, -8.0F, 0.0F, 7.0F, 5.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter9() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner10() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter10() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner11() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 16).addBox(-4.0F, -0.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.35F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -8.0F, -0.1F, 0.052360F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(24, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(24, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(4, 6).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter11() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner12() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(20, 28).addBox(-11.0F, -17.0F, 0.0F, 22.0F, 17.0F, 0.0F);
		b1.texOffs(20, 6).addBox(0.0F, -17.0F, -11.0F, 0.0F, 17.0F, 22.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildOuter12() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildInner13() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		b0.texOffs(24, 16).addBox(1.0F, -13.0F, -1.0F, 6.0F, 8.0F, 0.0F);
		b0.texOffs(48, 16).addBox(-9.0F, -7.0F, 3.0F, 5.0F, 6.0F, 0.0F);
		b0.texOffs(36, 10).addBox(-1.0F, -10.0F, 2.0F, 0.0F, 7.0F, 6.0F);
		b0.texOffs(48, 17).addBox(2.0F, -5.0F, -8.0F, 0.0F, 7.0F, 5.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter13() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner14() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(48, 0).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 8.0F, 0.0F);
		b1.texOffs(48, -8).addBox(0.0F, -8.0F, -4.0F, 0.0F, 8.0F, 8.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(2.0F, -6.0F, 0.0F, 0.043633F, 1.221730F, -0.261799F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(48, 8).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 8.0F, 0.0F);
		b2.texOffs(48, 0).addBox(0.0F, -8.0F, -4.0F, 0.0F, 8.0F, 8.0F);
		PartDefinition p2 = p0.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(-2.0F, -5.0F, 2.0F, -0.436332F, -0.261799F, 0.698132F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b5 = CubeListBuilder.create();
		b5.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p5 = root.addOrReplaceChild("part_5", b5, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter14() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner15() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(0, 16).addBox(-4.0F, -6.0F, 0.0F, 8.0F, 6.0F, 0.0F);
		b1.texOffs(0, 8).addBox(0.0F, -6.0F, -4.0F, 0.0F, 6.0F, 8.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildOuter15() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildInner16() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(0, 16).addBox(-4.0F, -6.0F, 0.0F, 8.0F, 6.0F, 0.0F);
		b1.texOffs(0, 8).addBox(0.0F, -6.0F, -4.0F, 0.0F, 6.0F, 8.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildOuter16() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildInner17() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 16);
	}

	private static LayerDefinition buildOuter17() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 16);
	}

	private static LayerDefinition buildInner18() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter18() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner19() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(0, 28).addBox(-8.0F, -0.0F, -8.0F, 16.0F, 2.0F, 16.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(38, 11).addBox(-4.0F, -12.0F, -2.5F, 8.0F, 12.0F, 5.0F);
		PartDefinition p2 = p1.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 0.75F, 0.0F, -0.087266F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 0).addBox(-4.0F, -0.0F, 0.0F, 8.0F, 4.0F, 7.0F, new CubeDeformation(-0.01F));
		PartDefinition p3 = p2.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, -12.0F, 2.5F, -0.436332F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p5 = root.addOrReplaceChild("part_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p6 = root.addOrReplaceChild("part_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildOuter19() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildInner20() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(0, 28).addBox(-8.0F, -0.0F, -8.0F, 16.0F, 2.0F, 16.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(38, 11).addBox(-4.0F, -12.0F, -2.5F, 8.0F, 12.0F, 5.0F);
		PartDefinition p2 = p1.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 0.75F, 0.0F, -0.087266F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 0).addBox(-4.0F, -0.0F, 0.0F, 8.0F, 4.0F, 7.0F, new CubeDeformation(-0.01F));
		PartDefinition p3 = p2.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, -12.0F, 2.5F, -0.436332F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p5 = root.addOrReplaceChild("part_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p6 = root.addOrReplaceChild("part_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildOuter20() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildInner21() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 16);
	}

	private static LayerDefinition buildOuter21() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 16);
	}

	private static LayerDefinition buildInner22() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildOuter22() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildInner23() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildOuter23() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildInner24() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildOuter24() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildInner25() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(18, 16).addBox(-4.0F, -6.0F, 0.0F, 8.0F, 6.0F, 0.0F);
		b1.texOffs(18, 8).addBox(0.0F, -6.0F, -4.0F, 0.0F, 6.0F, 8.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter25() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner26() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(48, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F);
		b1.texOffs(36, 20).addBox(-2.0F, -12.25F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter26() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(24, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner27() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(48, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F);
		b1.texOffs(36, 20).addBox(-2.0F, -12.25F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(0, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(0, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(0, 16).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter27() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(24, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner28() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 6.0F, 6.0F);
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(48, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F);
		b1.texOffs(36, 20).addBox(-2.0F, -12.25F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(0, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(0, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(0, 16).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildOuter28() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(24, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildInner29() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildOuter29() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}


	private static LayerDefinition buildTntAccessories0() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories1() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories2() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories3() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories4() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories5() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories6() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(20, 28).addBox(-11.0F, -17.0F, 0.0F, 22.0F, 17.0F, 0.0F);
		b1.texOffs(20, 6).addBox(0.0F, -17.0F, -11.0F, 0.0F, 17.0F, 22.0F);
		b1.texOffs(33, 8).addBox(0.0F, -24.0F, -6.5F, 0.0F, 7.0F, 13.0F);
		b1.texOffs(33, 21).addBox(-6.5F, -24.0F, 0.0F, 13.0F, 7.0F, 0.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildTntAccessories7() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories8() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		b0.texOffs(24, 16).addBox(1.0F, -13.0F, -1.0F, 6.0F, 8.0F, 0.0F);
		b0.texOffs(48, 16).addBox(-9.0F, -7.0F, 3.0F, 5.0F, 6.0F, 0.0F);
		b0.texOffs(36, 10).addBox(-1.0F, -10.0F, 2.0F, 0.0F, 7.0F, 6.0F);
		b0.texOffs(48, 17).addBox(2.0F, -5.0F, -8.0F, 0.0F, 7.0F, 5.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories9() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		b0.texOffs(24, 16).addBox(1.0F, -13.0F, -1.0F, 6.0F, 8.0F, 0.0F);
		b0.texOffs(48, 16).addBox(-9.0F, -7.0F, 3.0F, 5.0F, 6.0F, 0.0F);
		b0.texOffs(36, 10).addBox(-1.0F, -10.0F, 2.0F, 0.0F, 7.0F, 6.0F);
		b0.texOffs(48, 17).addBox(2.0F, -5.0F, -8.0F, 0.0F, 7.0F, 5.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories10() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories11() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 16).addBox(-4.0F, -0.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.35F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -8.0F, -0.1F, 0.052360F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(24, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(24, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(4, 6).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories12() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(20, 28).addBox(-11.0F, -17.0F, 0.0F, 22.0F, 17.0F, 0.0F);
		b1.texOffs(20, 6).addBox(0.0F, -17.0F, -11.0F, 0.0F, 17.0F, 22.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(32, 8).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildTntAccessories13() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		b0.texOffs(24, 16).addBox(1.0F, -13.0F, -1.0F, 6.0F, 8.0F, 0.0F);
		b0.texOffs(48, 16).addBox(-9.0F, -7.0F, 3.0F, 5.0F, 6.0F, 0.0F);
		b0.texOffs(36, 10).addBox(-1.0F, -10.0F, 2.0F, 0.0F, 7.0F, 6.0F);
		b0.texOffs(48, 17).addBox(2.0F, -5.0F, -8.0F, 0.0F, 7.0F, 5.0F);
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p1 = root.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories14() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(48, 0).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 8.0F, 0.0F);
		b1.texOffs(48, -8).addBox(0.0F, -8.0F, -4.0F, 0.0F, 8.0F, 8.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(2.0F, -6.0F, 0.0F, 0.043633F, 1.221730F, -0.261799F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(48, 8).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 8.0F, 0.0F);
		b2.texOffs(48, 0).addBox(0.0F, -8.0F, -4.0F, 0.0F, 8.0F, 8.0F);
		PartDefinition p2 = p0.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(-2.0F, -5.0F, 2.0F, -0.436332F, -0.261799F, 0.698132F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(32, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b5 = CubeListBuilder.create();
		b5.texOffs(30, 4).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p5 = root.addOrReplaceChild("part_5", b5, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories15() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(0, 16).addBox(-4.0F, -6.0F, 0.0F, 8.0F, 6.0F, 0.0F);
		b1.texOffs(0, 8).addBox(0.0F, -6.0F, -4.0F, 0.0F, 6.0F, 8.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildTntAccessories16() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(0, 16).addBox(-4.0F, -6.0F, 0.0F, 8.0F, 6.0F, 0.0F);
		b1.texOffs(0, 8).addBox(0.0F, -6.0F, -4.0F, 0.0F, 6.0F, 8.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildTntAccessories17() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 16);
	}

	private static LayerDefinition buildTntAccessories18() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories19() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(0, 28).addBox(-8.0F, -0.0F, -8.0F, 16.0F, 2.0F, 16.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(38, 11).addBox(-4.0F, -12.0F, -2.5F, 8.0F, 12.0F, 5.0F);
		PartDefinition p2 = p1.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 0.75F, 0.0F, -0.087266F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 0).addBox(-4.0F, -0.0F, 0.0F, 8.0F, 4.0F, 7.0F, new CubeDeformation(-0.01F));
		PartDefinition p3 = p2.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, -12.0F, 2.5F, -0.436332F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p5 = root.addOrReplaceChild("part_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p6 = root.addOrReplaceChild("part_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildTntAccessories20() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(0, 28).addBox(-8.0F, -0.0F, -8.0F, 16.0F, 2.0F, 16.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(38, 11).addBox(-4.0F, -12.0F, -2.5F, 8.0F, 12.0F, 5.0F);
		PartDefinition p2 = p1.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 0.75F, 0.0F, -0.087266F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(32, 0).addBox(-4.0F, -0.0F, 0.0F, 8.0F, 4.0F, 7.0F, new CubeDeformation(-0.01F));
		PartDefinition p3 = p2.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, -12.0F, 2.5F, -0.436332F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p5 = root.addOrReplaceChild("part_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p6 = root.addOrReplaceChild("part_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static LayerDefinition buildTntAccessories21() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition p0 = root.addOrReplaceChild("part_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 16);
	}

	private static LayerDefinition buildTntAccessories22() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildTntAccessories23() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildTntAccessories24() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	private static LayerDefinition buildTntAccessories25() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(18, 16).addBox(-4.0F, -6.0F, 0.0F, 8.0F, 6.0F, 0.0F);
		b1.texOffs(18, 8).addBox(0.0F, -6.0F, -4.0F, 0.0F, 6.0F, 8.0F);
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.000000F, 0.785398F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories26() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(48, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F);
		b1.texOffs(36, 20).addBox(-2.0F, -12.25F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p4 = root.addOrReplaceChild("part_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories27() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(48, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F);
		b1.texOffs(36, 20).addBox(-2.0F, -12.25F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(0, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(0, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(0, 16).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories28() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b1 = CubeListBuilder.create();
		b1.texOffs(48, 16).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F);
		b1.texOffs(36, 20).addBox(-2.0F, -12.25F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.25F));
		PartDefinition p1 = p0.addOrReplaceChild("part_1", b1, PartPose.offsetAndRotation(0.0F, -0.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b2 = CubeListBuilder.create();
		b2.texOffs(0, 0).addBox(-3.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p2 = root.addOrReplaceChild("part_2", b2, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b3 = CubeListBuilder.create();
		b3.texOffs(0, 4).addBox(1.3F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F);
		PartDefinition p3 = root.addOrReplaceChild("part_3", b3, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		CubeListBuilder b4 = CubeListBuilder.create();
		b4.texOffs(0, 16).addBox(0.0F, -3.0F, -3.5F, 1.0F, 1.0F, 1.0F);
		PartDefinition p4 = root.addOrReplaceChild("part_4", b4, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition buildTntAccessories29() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder b0 = CubeListBuilder.create();
		b0.texOffs(0, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.25F));
		PartDefinition p0 = root.addOrReplaceChild("part_0", b0, PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p1 = root.addOrReplaceChild("part_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p2 = root.addOrReplaceChild("part_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		PartDefinition p3 = root.addOrReplaceChild("part_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.000000F, -0.000000F, 0.000000F));
		return LayerDefinition.create(mesh, 32, 32);
	}
}
