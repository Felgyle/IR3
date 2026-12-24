package com.felgyle.ir.client.renderer;

import com.felgyle.ir.world.level.block.PlushieBlock;
import com.felgyle.ir.world.level.block.PlushiePose;
import com.felgyle.ir.world.level.block.entity.PlushieBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders a placed mini-player Plushie using the owner's live 64x64 player skin (base + all 6 second-layer overlays),
 * 4 selectable poses (SIT_DOWN, SIT_UP, STAND, STAR), and a springy squash-and-stretch deformation animation on tap.
 */
public class PlushieBlockEntityRenderer implements BlockEntityRenderer<PlushieBlockEntity, PlushieRenderState> {
	private static final float ANIM_DURATION_MS = 520.0F;
	private static final float PX = 1.0F / 16.0F;
	private static final float TEX = 1.0F / 64.0F;

	private final PlayerSkinRenderCache skinCache;

	public PlushieBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
		this.skinCache = context.playerSkinRenderCache();
	}

	@Override
	public PlushieRenderState createRenderState() {
		return new PlushieRenderState();
	}

	@Override
	public void extractRenderState(
		final PlushieBlockEntity blockEntity,
		final PlushieRenderState state,
		final float partialTick,
		final Vec3 cameraPos,
		final @Nullable CrumblingOverlay crumblingOverlay
	) {
		BlockEntityRenderState.extractBase(blockEntity, state, crumblingOverlay);
		if (blockEntity.getBlockState().hasProperty(PlushieBlock.FACING)) {
			state.facing = blockEntity.getBlockState().getValue(PlushieBlock.FACING);
		} else {
			state.facing = Direction.NORTH;
		}
		if (blockEntity.getBlockState().hasProperty(PlushieBlock.POSE)) {
			state.pose = blockEntity.getBlockState().getValue(PlushieBlock.POSE);
		} else {
			state.pose = PlushiePose.SIT_DOWN;
		}
		state.ownerProfile = blockEntity.getOwnerProfile();
		state.lastTapClientMs = blockEntity.getLastTapClientMs();
	}

	@Override
	public void submit(
		final PlushieRenderState state,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final CameraRenderState cameraRenderState
	) {
		Identifier skin = resolveSkin(state);
		float scaleY = 1.0F;
		float scaleXZ = 1.0F;
		if (state.lastTapClientMs > 0L) {
			long elapsed = System.currentTimeMillis() - state.lastTapClientMs;
			if (elapsed >= 0L && elapsed < ANIM_DURATION_MS) {
				float t = elapsed / ANIM_DURATION_MS;
				float decay = (float) Math.exp(-5.0D * t);
				float wave = (float) Math.sin(t * Math.PI * 3.5D);
				scaleY = Mth.clamp(1.0F - 0.56F * wave * decay, 0.36F, 1.42F);
				scaleXZ = 1.0F / (float) Math.sqrt(scaleY);
			}
		}

		poseStack.pushPose();
		// Anchor strictly at floor center (0.5, 0.0, 0.5) so squash-and-stretch presses down into the floor!
		poseStack.translate(0.5F, 0.0F, 0.5F);
		poseStack.rotateDegrees(Axis.YP, -facingToYDegrees(state.facing));
		poseStack.scale(scaleXZ, scaleY, scaleXZ);

		final PlushiePose poseType = state.pose;
		final int light = state.lightCoords;
		final float torsoBottomPx = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 2.0F;
			case STAND -> 6.0F;
			case STAR -> 5.2F;
		};
		final float torsoTopPx = torsoBottomPx + 6.0F;

		// 1. Torso (4x6x2) + jacket overlay
		submitPart(poseStack, submitNodeCollector, skin, light, 0.0F, torsoBottomPx, 0.0F, 0.0F, 0.0F, 0.0F,
			-2.0F, 0.0F, -1.0F, 4.0F, 6.0F, 2.0F, 16, 16, 16, 32, 0.14F, 4, 6, 2);

		// 2. Head (6x6x6) + hat overlay pivoted at neck
		float headPitchDeg = switch (poseType) {
			case SIT_DOWN -> -22.0F; // Tilted down
			case SIT_UP -> 22.0F;    // Tilted up
			case STAND -> 0.0F;
			case STAR -> 14.0F;      // Happily tilted up
		};
		submitPart(poseStack, submitNodeCollector, skin, light, 0.0F, torsoTopPx, 0.0F, headPitchDeg, 0.0F, 0.0F,
			-3.0F, 0.0F, -3.0F, 6.0F, 6.0F, 6.0F, 0, 0, 32, 0, 0.35F, 8, 8, 8);

		// 3. Left Arm (+X) & Right Arm (-X) pivoted at shoulders
		float armZ = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 16.0F;
			case STAND -> 20.0F;   // Relaxed natural arms (not glued to torso!)
			case STAR -> 136.0F;   // Joyfully raised high up!
		};
		float armX = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 18.0F; // Slightly forward
			case STAND -> 6.0F;
			case STAR -> 0.0F;
		};
		submitPart(poseStack, submitNodeCollector, skin, light, 2.0F, torsoTopPx - 0.5F, 0.0F, armX, 0.0F, armZ,
			0.0F, -5.5F, -1.0F, 2.0F, 6.0F, 2.0F, 32, 48, 48, 48, 0.14F, 4, 12, 4);
		submitPart(poseStack, submitNodeCollector, skin, light, -2.0F, torsoTopPx - 0.5F, 0.0F, armX, 0.0F, -armZ,
			-2.0F, -5.5F, -1.0F, 2.0F, 6.0F, 2.0F, 40, 16, 40, 32, 0.14F, 4, 12, 4);

		// 4. Left Leg (+X) & Right Leg (-X) pivoted at hips
		float legX = 0.0F;
		float legY = 0.0F;
		float legZ = 0.0F;
		switch (poseType) {
			case SIT_DOWN, SIT_UP -> {
				// Legs resting flat forward (-Z) and splayed nicely outward!
				legX = 90.0F;
				legY = 24.0F;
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
		// Note: +Y yaw rotates -Z toward -X (outward for right leg), -Y yaw rotates -Z toward +X (outward for left leg)
		submitPart(poseStack, submitNodeCollector, skin, light, 1.0F, torsoBottomPx, 0.0F, legX, -legY, legZ,
			-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, 16, 48, 0, 48, 0.14F, 4, 12, 4);
		submitPart(poseStack, submitNodeCollector, skin, light, -1.0F, torsoBottomPx, 0.0F, legX, legY, -legZ,
			-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, 0, 16, 0, 32, 0.14F, 4, 12, 4);

		poseStack.popPose();
	}

	private Identifier resolveSkin(final PlushieRenderState state) {
		if (state.ownerProfile != null) {
			return this.skinCache.getOrDefault(state.ownerProfile).playerSkin().body().texturePath();
		}
		AbstractClientPlayer local = Minecraft.getInstance().player;
		if (local != null) {
			return local.getSkin().body().texturePath();
		}
		return DefaultPlayerSkin.getDefaultSkin().body().texturePath();
	}

	private static void submitPart(
		final PoseStack poseStack,
		final SubmitNodeCollector collector,
		final Identifier skin,
		final int light,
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
			emitSkinBox(pose, consumer, light, boxX, boxY, boxZ, sizeX, sizeY, sizeZ, baseU, baseV, uvW, uvH, uvD, 0.0F);
			emitSkinBox(pose, consumer, light, boxX, boxY, boxZ, sizeX, sizeY, sizeZ, overU, overV, uvW, uvH, uvD, inflate);
		});
		poseStack.popPose();
	}

	/**
	 * Emits a standard Minecraft 64x64 player-skin UV-mapped cuboid facing North (-Z).
	 */
	private static void emitSkinBox(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int light,
		final float xPx, final float yPx, final float zPx,
		final float wPx, final float hPx, final float dPx,
		final int u, final int v,
		final int uw, final int uh, final int ud,
		final float inf
	) {
		float x0 = (xPx - inf) * PX;
		float y0 = (yPx - inf) * PX;
		float z0 = (zPx - inf) * PX;
		float x1 = (xPx + wPx + inf) * PX;
		float y1 = (yPx + hPx + inf) * PX;
		float z1 = (zPx + dPx + inf) * PX;

		// Standard MC 64x64 box unwrap (front faces -Z)
		// Front (-Z): (u + ud, v + ud) size (uw, uh)
		quad(pose, consumer, light,
			x0, y1, z0, (u + ud) * TEX, (v + ud) * TEX,
			x0, y0, z0, (u + ud) * TEX, (v + ud + uh) * TEX,
			x1, y0, z0, (u + ud + uw) * TEX, (v + ud + uh) * TEX,
			x1, y1, z0, (u + ud + uw) * TEX, (v + ud) * TEX,
			0.0F, 0.0F, -1.0F);
		// Back (+Z): (u + ud + uw + ud, v + ud) size (uw, uh)
		quad(pose, consumer, light,
			x1, y1, z1, (u + ud + uw + ud) * TEX, (v + ud) * TEX,
			x1, y0, z1, (u + ud + uw + ud) * TEX, (v + ud + uh) * TEX,
			x0, y0, z1, (u + ud + uw + ud + uw) * TEX, (v + ud + uh) * TEX,
			x0, y1, z1, (u + ud + uw + ud + uw) * TEX, (v + ud) * TEX,
			0.0F, 0.0F, 1.0F);
		// Right (-X): (u, v + ud) size (ud, uh)
		quad(pose, consumer, light,
			x0, y1, z1, u * TEX, (v + ud) * TEX,
			x0, y0, z1, u * TEX, (v + ud + uh) * TEX,
			x0, y0, z0, (u + ud) * TEX, (v + ud + uh) * TEX,
			x0, y1, z0, (u + ud) * TEX, (v + ud) * TEX,
			-1.0F, 0.0F, 0.0F);
		// Left (+X): (u + ud + uw, v + ud) size (ud, uh)
		quad(pose, consumer, light,
			x1, y1, z0, (u + ud + uw) * TEX, (v + ud) * TEX,
			x1, y0, z0, (u + ud + uw) * TEX, (v + ud + uh) * TEX,
			x1, y0, z1, (u + ud + uw + ud) * TEX, (v + ud + uh) * TEX,
			x1, y1, z1, (u + ud + uw + ud) * TEX, (v + ud) * TEX,
			1.0F, 0.0F, 0.0F);
		// Top (+Y): (u + ud, v) size (uw, ud)
		quad(pose, consumer, light,
			x0, y1, z1, (u + ud) * TEX, v * TEX,
			x0, y1, z0, (u + ud) * TEX, (v + ud) * TEX,
			x1, y1, z0, (u + ud + uw) * TEX, (v + ud) * TEX,
			x1, y1, z1, (u + ud + uw) * TEX, v * TEX,
			0.0F, 1.0F, 0.0F);
		// Bottom (-Y): (u + ud + uw, v) size (uw, ud)
		quad(pose, consumer, light,
			x0, y0, z0, (u + ud + uw) * TEX, v * TEX,
			x0, y0, z1, (u + ud + uw) * TEX, (v + ud) * TEX,
			x1, y0, z1, (u + ud + uw + uw) * TEX, (v + ud) * TEX,
			x1, y0, z0, (u + ud + uw + uw) * TEX, v * TEX,
			0.0F, -1.0F, 0.0F);
	}

	private static void quad(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int light,
		final float x0, final float y0, final float z0, final float u0, final float v0,
		final float x1, final float y1, final float z1, final float u1, final float v1,
		final float x2, final float y2, final float z2, final float u2, final float v2,
		final float x3, final float y3, final float z3, final float u3, final float v3,
		final float nx, final float ny, final float nz
	) {
		vertex(pose, consumer, light, x0, y0, z0, u0, v0, nx, ny, nz);
		vertex(pose, consumer, light, x1, y1, z1, u1, v1, nx, ny, nz);
		vertex(pose, consumer, light, x2, y2, z2, u2, v2, nx, ny, nz);
		vertex(pose, consumer, light, x3, y3, z3, u3, v3, nx, ny, nz);
	}

	private static void vertex(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int light,
		final float x, final float y, final float z,
		final float u, final float v,
		final float nx, final float ny, final float nz
	) {
		consumer.addVertex(pose, x, y, z)
			.setColor(0xFFFFFFFF)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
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
