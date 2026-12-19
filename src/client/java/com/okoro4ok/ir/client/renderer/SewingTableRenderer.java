package com.okoro4ok.ir.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.world.level.block.SewingTableBlock;
import com.okoro4ok.ir.world.level.block.entity.SewingTableBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders the three thread spools on the Sewing Table's vertical rod and spins them while the table is active.
 */
public class SewingTableRenderer implements BlockEntityRenderer<SewingTableBlockEntity, SewingTableRenderState> {
	private static final Identifier SEWING_TABLE_ATLAS = IndustrialReNew.id("textures/block/sewing_table_atlas.png");
	private static final float SPOOL_AXIS_X = 12.2F / 16.0F;
	private static final float SPOOL_AXIS_Z = 12.2F / 16.0F;

	public SewingTableRenderer(final BlockEntityRendererProvider.Context context) {
	}

	@Override
	public SewingTableRenderState createRenderState() {
		return new SewingTableRenderState();
	}

	@Override
	public void extractRenderState(
		final SewingTableBlockEntity blockEntity,
		final SewingTableRenderState state,
		final float partialTick,
		final Vec3 cameraPos,
		final @Nullable CrumblingOverlay crumblingOverlay
	) {
		BlockEntityRenderState.extractBase(blockEntity, state, crumblingOverlay);
		state.facing = blockEntity.getBlockState().hasProperty(SewingTableBlock.FACING)
			? blockEntity.getBlockState().getValue(SewingTableBlock.FACING)
			: Direction.NORTH;
		state.spinAngle = blockEntity.getSpinAngle(partialTick);
	}

	@Override
	public void submit(
		final SewingTableRenderState state,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final CameraRenderState cameraRenderState
	) {
		poseStack.pushPose();
		// Align with blockstate facing rotation around block center (0.5, 0, 0.5)
		poseStack.translate(0.5F, 0.0F, 0.5F);
		poseStack.rotateDegrees(Axis.YP, -facingToYDegrees(state.facing));
		poseStack.translate(-0.5F, 0.0F, -0.5F);

		// Move to the vertical spool rod axis (12.2, 0, 12.2)
		poseStack.translate(SPOOL_AXIS_X, 0.0F, SPOOL_AXIS_Z);

		submitSpool(poseStack, submitNodeCollector, state.lightCoords, state.spinAngle, 2.0F, 12.5F, 15.8F, 0.5F, 1.65F, 12.0F, 0.0F, 13.5F, 1.25F);
		submitSpool(poseStack, submitNodeCollector, state.lightCoords, -state.spinAngle * 1.25F, 1.6F, 16.0F, 18.6F, 0.4F, 1.3F, 14.0F, 0.0F, 15.25F, 1.0F);
		submitSpool(poseStack, submitNodeCollector, state.lightCoords, state.spinAngle * 1.5F, 1.2F, 18.8F, 20.95F, 0.35F, 0.95F, 12.0F, 2.0F, 13.0F, 3.0F);

		poseStack.popPose();
	}

	private static void submitSpool(
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int lightCoords,
		final float angleDegrees,
		final float flangeHalfWidthPx,
		final float bottomYPx,
		final float topYPx,
		final float flangeHeightPx,
		final float threadHalfWidthPx,
		final float threadU0,
		final float threadV0,
		final float threadU1,
		final float threadV1
	) {
		poseStack.pushPose();
		poseStack.rotateDegrees(Axis.YP, angleDegrees);
		submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(SEWING_TABLE_ATLAS), (pose, consumer) -> {
			// Bottom wooden flange
			drawCenteredBox(pose, consumer, lightCoords, flangeHalfWidthPx, bottomYPx, bottomYPx + flangeHeightPx,
				14.0F, 2.0F, 15.0F, 3.0F, 14.0F, 3.5F, 15.5F, 5.0F);
			// Thread core
			drawCenteredBox(pose, consumer, lightCoords, threadHalfWidthPx, bottomYPx + flangeHeightPx, topYPx - flangeHeightPx,
				threadU0, threadV0, threadU1, threadV1, threadU0, threadV0, threadU1, threadV1);
			// Top wooden flange
			drawCenteredBox(pose, consumer, lightCoords, flangeHalfWidthPx, topYPx - flangeHeightPx, topYPx,
				14.0F, 2.0F, 15.0F, 3.0F, 14.0F, 3.5F, 15.5F, 5.0F);
		});
		poseStack.popPose();
	}

	private static void drawCenteredBox(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int lightCoords,
		final float halfWidthPx,
		final float minYPx,
		final float maxYPx,
		final float sideU0,
		final float sideV0,
		final float sideU1,
		final float sideV1,
		final float capU0,
		final float capV0,
		final float capU1,
		final float capV1
	) {
		float minX = -halfWidthPx / 16.0F;
		float maxX = halfWidthPx / 16.0F;
		float minY = minYPx / 16.0F;
		float maxY = maxYPx / 16.0F;
		float minZ = minX;
		float maxZ = maxX;

		float su0 = sideU0 / 16.0F;
		float sv0 = sideV0 / 16.0F;
		float su1 = sideU1 / 16.0F;
		float sv1 = sideV1 / 16.0F;

		float cu0 = capU0 / 16.0F;
		float cv0 = capV0 / 16.0F;
		float cu1 = capU1 / 16.0F;
		float cv1 = capV1 / 16.0F;

		// North (-Z)
		quad(pose, consumer, lightCoords,
			maxX, maxY, minZ, su0, sv0,
			maxX, minY, minZ, su0, sv1,
			minX, minY, minZ, su1, sv1,
			minX, maxY, minZ, su1, sv0,
			0.0F, 0.0F, -1.0F);
		// South (+Z)
		quad(pose, consumer, lightCoords,
			minX, maxY, maxZ, su0, sv0,
			minX, minY, maxZ, su0, sv1,
			maxX, minY, maxZ, su1, sv1,
			maxX, maxY, maxZ, su1, sv0,
			0.0F, 0.0F, 1.0F);
		// West (-X)
		quad(pose, consumer, lightCoords,
			minX, maxY, minZ, su0, sv0,
			minX, minY, minZ, su0, sv1,
			minX, minY, maxZ, su1, sv1,
			minX, maxY, maxZ, su1, sv0,
			-1.0F, 0.0F, 0.0F);
		// East (+X)
		quad(pose, consumer, lightCoords,
			maxX, maxY, maxZ, su0, sv0,
			maxX, minY, maxZ, su0, sv1,
			maxX, minY, minZ, su1, sv1,
			maxX, maxY, minZ, su1, sv0,
			1.0F, 0.0F, 0.0F);
		// Up (+Y)
		quad(pose, consumer, lightCoords,
			minX, maxY, minZ, cu0, cv0,
			minX, maxY, maxZ, cu0, cv1,
			maxX, maxY, maxZ, cu1, cv1,
			maxX, maxY, minZ, cu1, cv0,
			0.0F, 1.0F, 0.0F);
		// Down (-Y)
		quad(pose, consumer, lightCoords,
			minX, minY, maxZ, cu0, cv0,
			minX, minY, minZ, cu0, cv1,
			maxX, minY, minZ, cu1, cv1,
			maxX, minY, maxZ, cu1, cv0,
			0.0F, -1.0F, 0.0F);
	}

	private static void quad(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int lightCoords,
		final float x0, final float y0, final float z0, final float u0, final float v0,
		final float x1, final float y1, final float z1, final float u1, final float v1,
		final float x2, final float y2, final float z2, final float u2, final float v2,
		final float x3, final float y3, final float z3, final float u3, final float v3,
		final float nx, final float ny, final float nz
	) {
		vertex(pose, consumer, lightCoords, x0, y0, z0, u0, v0, nx, ny, nz);
		vertex(pose, consumer, lightCoords, x1, y1, z1, u1, v1, nx, ny, nz);
		vertex(pose, consumer, lightCoords, x2, y2, z2, u2, v2, nx, ny, nz);
		vertex(pose, consumer, lightCoords, x3, y3, z3, u3, v3, nx, ny, nz);
	}

	private static void vertex(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int lightCoords,
		final float x,
		final float y,
		final float z,
		final float u,
		final float v,
		final float nx,
		final float ny,
		final float nz
	) {
		consumer.addVertex(pose, x, y, z)
			.setColor(0xFFFFFFFF)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(lightCoords)
			.setNormal(pose, nx, ny, nz);
	}

	private static float facingToYDegrees(final Direction facing) {
		return switch (facing) {
			case EAST -> 90.0F;
			case SOUTH -> 180.0F;
			case WEST -> 270.0F;
			default -> 0.0F;
		};
	}
}
