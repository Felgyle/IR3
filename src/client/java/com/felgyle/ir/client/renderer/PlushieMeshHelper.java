package com.felgyle.ir.client.renderer;

import com.felgyle.ir.world.level.block.PlushiePose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * Shared mathematically verified 64x64 player-skin + 64x32 cape geometry builder used by both
 * the placed {@link PlushieBlockEntityRenderer} and the item/head/dropped {@code PlushieItemModel},
 * ensuring identical crisp textures, slim arm proportions, and cape rendering everywhere.
 */
public final class PlushieMeshHelper {
	private static final float PX = 1.0F / 16.0F;
	private static final float TEX_SKIN = 1.0F / 64.0F;
	private static final float TEX_CAPE_U = 1.0F / 64.0F;
	private static final float TEX_CAPE_V = 1.0F / 32.0F;
	private static final Identifier SHADOW_TEXTURE = Identifier.withDefaultNamespace("textures/misc/shadow.png");
	private static final float SHADOW_Y = 0.0035F;
	private static final float SHADOW_ALPHA = 0.45F;
	private static final int FULL_BRIGHT = 15728880;

	private PlushieMeshHelper() {
	}

	public static void submitShadow(
		final PoseStack poseStack,
		final SubmitNodeCollector collector,
		final float centerZ,
		final float radius
	) {
		final int color = ARGB.white(SHADOW_ALPHA);
		final float minX = -radius;
		final float maxX = radius;
		final float minZ = centerZ - radius;
		final float maxZ = centerZ + radius;
		collector.submitCustomGeometry(poseStack, RenderTypes.entityShadow(SHADOW_TEXTURE), (pose, consumer) -> {
			consumer.addVertex(pose, minX, SHADOW_Y, minZ)
				.setColor(color).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
			consumer.addVertex(pose, minX, SHADOW_Y, maxZ)
				.setColor(color).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
			consumer.addVertex(pose, maxX, SHADOW_Y, maxZ)
				.setColor(color).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
			consumer.addVertex(pose, maxX, SHADOW_Y, minZ)
				.setColor(color).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
		});
	}

	/**
	 * Submits a complete mini-player plushie centered at (0, 0, 0) on the current poseStack, facing North (-Z).
	 */
	public static void submitDoll(
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final Identifier skin,
		final @Nullable Identifier capeTexture,
		final boolean isSlim,
		final boolean showCape,
		final PlushiePose poseType,
		final int light,
		final int overlay
	) {
		final float torsoBottomPx = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 1.25F;
			case STAND -> 6.0F;
			case STAR -> 5.1F;
		};
		final float torsoTopPx = torsoBottomPx + 6.0F;

		// 1. Torso (4x6x2 px, full vanilla 8x12x4 UV region) + jacket overlay
		submitPart(poseStack, submitNodeCollector, skin, light, overlay, 0.0F, torsoBottomPx, 0.0F, 0.0F, 0.0F, 0.0F,
			-2.0F, 0.0F, -1.0F, 4.0F, 6.0F, 2.0F, 16, 16, 16, 32, 0.125F, 8, 12, 4);

		// 2. Head (6x6x6 px, full vanilla 8x8x8 UV region) + hat overlay pivoted at neck
		float headPitchDeg = switch (poseType) {
			case SIT_DOWN -> -22.0F;
			case SIT_UP -> 22.0F;
			case STAND -> 0.0F;
			case STAR -> 14.0F;
		};
		submitPart(poseStack, submitNodeCollector, skin, light, overlay, 0.0F, torsoTopPx - 0.1F, 0.0F, headPitchDeg, 0.0F, 0.0F,
			-3.0F, 0.0F, -3.0F, 6.0F, 6.0F, 6.0F, 0, 0, 32, 0, 0.375F, 8, 8, 8);

		// 3. Right Arm (+X) & Left Arm (-X) facing North (-Z): Right = +X, Left = -X
		float armZ = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 16.0F;
			case STAND -> 20.0F;
			case STAR -> 136.0F;
		};
		float armX = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 18.0F;
			case STAND -> 6.0F;
			case STAR -> 0.0F;
		};
		float armW = isSlim ? 1.5F : 2.0F;
		int armUvW = isSlim ? 3 : 4;
		// Right Arm (+X): base (40, 16), overlay (40, 32)
		submitPart(poseStack, submitNodeCollector, skin, light, overlay, 2.0F, torsoTopPx - 0.5F, 0.0F, armX, 0.0F, armZ,
			0.0F, -5.5F, -1.0F, armW, 6.0F, 2.0F, 40, 16, 40, 32, 0.125F, armUvW, 12, 4);
		// Left Arm (-X): base (32, 48), overlay (48, 48)
		submitPart(poseStack, submitNodeCollector, skin, light, overlay, -2.0F, torsoTopPx - 0.5F, 0.0F, armX, 0.0F, -armZ,
			-armW, -5.5F, -1.0F, armW, 6.0F, 2.0F, 32, 48, 48, 48, 0.125F, armUvW, 12, 4);

		// 4. Right Leg (+X) & Left Leg (-X) pivoted at hips
		float legPivotY = torsoBottomPx;
		float legPivotZ = 0.0F;
		float legX = 0.0F;
		float legY = 0.0F;
		float legZ = 0.0F;
		switch (poseType) {
			case SIT_DOWN, SIT_UP -> {
				legPivotY = 1.0F;
				legPivotZ = -0.65F;
				legX = 90.0F;
				legY = 22.0F;
				legZ = 0.0F;
			}
			case STAND -> {
				legX = 0.0F;
				legY = 0.0F;
				legZ = 4.0F;
			}
			case STAR -> {
				legX = 0.0F;
				legY = 0.0F;
				legZ = 34.0F;
			}
		}
		// Right Leg (+X): base (0, 16), overlay (0, 32)
		submitPart(poseStack, submitNodeCollector, skin, light, overlay, 1.0F, legPivotY, legPivotZ, legX, -legY, legZ,
			-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, 0, 16, 0, 32, 0.125F, 4, 12, 4);
		// Left Leg (-X): base (16, 48), overlay (0, 48)
		submitPart(poseStack, submitNodeCollector, skin, light, overlay, -1.0F, legPivotY, legPivotZ, legX, legY, -legZ,
			-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, 16, 48, 0, 48, 0.125F, 4, 12, 4);

		// 5. Optional mini cape (64x32 texture) at exact 0.5x vanilla player proportions (10x16x1 -> 5.0x8.0x0.5 px)
		if (showCape && capeTexture != null) {
			float pivotOffsetY = (poseType == PlushiePose.SIT_DOWN || poseType == PlushiePose.SIT_UP) ? 0.10F : 0.20F;
			float capeSwingDeg = switch (poseType) {
				case SIT_DOWN, SIT_UP -> 32.0F; // Draped cleanly backward, bottom sits ~0.37 px above the floor
				case STAND -> 10.0F;
				case STAR -> 18.0F;
			};
			submitCape(poseStack, submitNodeCollector, capeTexture, light, overlay, torsoTopPx - pivotOffsetY, 5.0F, 8.0F, capeSwingDeg);
		}
	}

	private static void submitCape(
		final PoseStack poseStack,
		final SubmitNodeCollector collector,
		final Identifier capeTexture,
		final int light,
		final int overlay,
		final float pivotYPx,
		final float widthPx,
		final float heightPx,
		final float swingOutDeg
	) {
		poseStack.pushPose();
		poseStack.translate(0.0F, pivotYPx * PX, 1.15F * PX);
		// Rotate 180 deg around Y so the cape's outer design faces backward (+Z), matching PlayerCapeModel.
		poseStack.rotateDegrees(Axis.YP, 180.0F);
		poseStack.rotateDegrees(Axis.XP, swingOutDeg);
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(capeTexture), (pose, consumer) ->
			emitBox(pose, consumer, light, overlay, -widthPx * 0.5F, -heightPx, -0.5F, widthPx, heightPx, 0.5F, 0, 0, 10, 16, 1, 0.0F, TEX_CAPE_U, TEX_CAPE_V)
		);
		poseStack.popPose();
	}

	private static void submitPart(
		final PoseStack poseStack,
		final SubmitNodeCollector collector,
		final Identifier skin,
		final int light,
		final int overlay,
		final float pivotX, final float pivotY, final float pivotZ,
		final float rotXDeg, final float rotYDeg, final float rotZDeg,
		final float boxX, final float boxY, final float boxZ,
		final float sizeX, final float sizeY, final float sizeZ,
		final int baseU, final int baseV,
		final int overU, final int overV,
		final float inflate,
		final int uvW, final int uvH, final int uvD
	) {
		poseStack.pushPose();
		poseStack.translate(pivotX * PX, pivotY * PX, pivotZ * PX);
		if (rotYDeg != 0.0F) {
			poseStack.rotateDegrees(Axis.YP, rotYDeg);
		}
		if (rotXDeg != 0.0F) {
			poseStack.rotateDegrees(Axis.XP, rotXDeg);
		}
		if (rotZDeg != 0.0F) {
			poseStack.rotateDegrees(Axis.ZP, rotZDeg);
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(skin), (pose, consumer) -> {
			emitBox(pose, consumer, light, overlay, boxX, boxY, boxZ, sizeX, sizeY, sizeZ, baseU, baseV, uvW, uvH, uvD, 0.0F, TEX_SKIN, TEX_SKIN);
			emitBox(pose, consumer, light, overlay, boxX, boxY, boxZ, sizeX, sizeY, sizeZ, overU, overV, uvW, uvH, uvD, inflate, TEX_SKIN, TEX_SKIN);
		});
		poseStack.popPose();
	}

	public static void emitBox(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int light,
		final int overlay,
		final float xPx, final float yPx, final float zPx,
		final float wPx, final float hPx, final float dPx,
		final int u, final int v,
		final int uw, final int uh, final int ud,
		final float inf,
		final float texU, final float texV
	) {
		float x0 = (xPx - inf) * PX;
		float y0 = (yPx - inf) * PX;
		float z0 = (zPx - inf) * PX;
		float x1 = (xPx + wPx + inf) * PX;
		float y1 = (yPx + hPx + inf) * PX;
		float z1 = (zPx + dPx + inf) * PX;

		// Front / North (-Z)
		quad(pose, consumer, light, overlay,
			x1, y1, z0, (u + ud) * texU, (v + ud) * texV,
			x1, y0, z0, (u + ud) * texU, (v + ud + uh) * texV,
			x0, y0, z0, (u + ud + uw) * texU, (v + ud + uh) * texV,
			x0, y1, z0, (u + ud + uw) * texU, (v + ud) * texV,
			0.0F, 0.0F, -1.0F);
		// Back / South (+Z)
		quad(pose, consumer, light, overlay,
			x0, y1, z1, (u + ud + uw + ud) * texU, (v + ud) * texV,
			x0, y0, z1, (u + ud + uw + ud) * texU, (v + ud + uh) * texV,
			x1, y0, z1, (u + ud + uw + ud + uw) * texU, (v + ud + uh) * texV,
			x1, y1, z1, (u + ud + uw + ud + uw) * texU, (v + ud) * texV,
			0.0F, 0.0F, 1.0F);
		// Right / East (+X)
		quad(pose, consumer, light, overlay,
			x1, y1, z1, u * texU, (v + ud) * texV,
			x1, y0, z1, u * texU, (v + ud + uh) * texV,
			x1, y0, z0, (u + ud) * texU, (v + ud + uh) * texV,
			x1, y1, z0, (u + ud) * texU, (v + ud) * texV,
			1.0F, 0.0F, 0.0F);
		// Left / West (-X)
		quad(pose, consumer, light, overlay,
			x0, y1, z0, (u + ud + uw) * texU, (v + ud) * texV,
			x0, y0, z0, (u + ud + uw) * texU, (v + ud + uh) * texV,
			x0, y0, z1, (u + ud + uw + ud) * texU, (v + ud + uh) * texV,
			x0, y1, z1, (u + ud + uw + ud) * texU, (v + ud) * texV,
			-1.0F, 0.0F, 0.0F);
		// Top / Up (+Y)
		quad(pose, consumer, light, overlay,
			x1, y1, z1, (u + ud) * texU, v * texV,
			x1, y1, z0, (u + ud) * texU, (v + ud) * texV,
			x0, y1, z0, (u + ud + uw) * texU, (v + ud) * texV,
			x0, y1, z1, (u + ud + uw) * texU, v * texV,
			0.0F, 1.0F, 0.0F);
		// Bottom / Down (-Y)
		quad(pose, consumer, light, overlay,
			x1, y0, z0, (u + ud + uw) * texU, (v + ud) * texV,
			x1, y0, z1, (u + ud + uw) * texU, v * texV,
			x0, y0, z1, (u + ud + uw + uw) * texU, v * texV,
			x0, y0, z0, (u + ud + uw + uw) * texU, (v + ud) * texV,
			0.0F, -1.0F, 0.0F);
	}

	private static void quad(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int light,
		final int overlay,
		final float x0, final float y0, final float z0, final float u0, final float v0,
		final float x1, final float y1, final float z1, final float u1, final float v1,
		final float x2, final float y2, final float z2, final float u2, final float v2,
		final float x3, final float y3, final float z3, final float u3, final float v3,
		final float nx, final float ny, final float nz
	) {
		vertex(pose, consumer, light, overlay, x0, y0, z0, u0, v0, nx, ny, nz);
		vertex(pose, consumer, light, overlay, x1, y1, z1, u1, v1, nx, ny, nz);
		vertex(pose, consumer, light, overlay, x2, y2, z2, u2, v2, nx, ny, nz);
		vertex(pose, consumer, light, overlay, x3, y3, z3, u3, v3, nx, ny, nz);
	}

	private static void vertex(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int light,
		final int overlay,
		final float x, final float y, final float z,
		final float u, final float v,
		final float nx, final float ny, final float nz
	) {
		consumer.addVertex(pose, x, y, z)
			.setColor(0xFFFFFFFF)
			.setUv(u, v)
			.setOverlay(overlay)
			.setLight(light)
			.setNormal(pose, nx, ny, nz);
	}
}
