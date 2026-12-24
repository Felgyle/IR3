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
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders a placed mini-player Plushie using the owner's live 64x64 player skin (base + all 6 second-layer overlays),
 * soft ground contact shadow, 4 selectable poses (SIT_DOWN, SIT_UP, STAND, STAR),
 * and a springy squash-and-stretch deformation animation on tap.
 */
public class PlushieBlockEntityRenderer implements BlockEntityRenderer<PlushieBlockEntity, PlushieRenderState> {
	private static final float ANIM_DURATION_MS = 520.0F;
	private static final float PX = 1.0F / 16.0F;
	private static final float TEX = 1.0F / 64.0F;
	private static final Identifier SHADOW_TEXTURE = Identifier.withDefaultNamespace("textures/misc/shadow.png");
	private static final float SHADOW_Y = 0.0035F;
	private static final float SHADOW_ALPHA = 0.45F;
	private static final int FULL_BRIGHT = 15728880;

	private record ResolvedSkin(Identifier texture, @Nullable Identifier capeTexture, boolean slim) {
	}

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
		if (blockEntity.getBlockState().hasProperty(PlushieBlock.SHOW_CAPE)) {
			state.showCape = blockEntity.getBlockState().getValue(PlushieBlock.SHOW_CAPE);
		} else {
			state.showCape = true;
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
		ResolvedSkin resolved = resolveSkin(state);
		Identifier skin = resolved.texture();
		boolean isSlim = resolved.slim();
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

		final PlushiePose poseType = state.pose;
		final int light = state.lightCoords;

		// Soft vanilla-style ground contact shadow beneath the plushie
		float baseShadowRadius = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 0.35F;
			case STAND -> 0.25F;
			case STAR -> 0.32F;
		};
		float shadowRadius = baseShadowRadius * (1.0F + (scaleXZ - 1.0F) * 0.65F);
		poseStack.pushPose();
		poseStack.translate(0.5F, 0.0F, 0.5F);
		poseStack.rotateDegrees(Axis.YP, -facingToYDegrees(state.facing));
		float shadowCenterZ = (poseType == PlushiePose.SIT_DOWN || poseType == PlushiePose.SIT_UP) ? -0.075F : 0.0F;
		submitShadow(poseStack, submitNodeCollector, shadowCenterZ, shadowRadius);

		// Anchor strictly at floor center (0.5, 0.0, 0.5) so squash-and-stretch presses down into the floor!
		poseStack.scale(scaleXZ, scaleY, scaleXZ);

		final float torsoBottomPx = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 1.25F;
			case STAND -> 6.0F;
			case STAR -> 5.1F;
		};
		final float torsoTopPx = torsoBottomPx + 6.0F;

		// 1. Torso (rendered 4x6x2 px, sampled from full vanilla 8x12x4 UV region!) + jacket overlay
		submitPart(poseStack, submitNodeCollector, skin, light, 0.0F, torsoBottomPx, 0.0F, 0.0F, 0.0F, 0.0F,
			-2.0F, 0.0F, -1.0F, 4.0F, 6.0F, 2.0F, 16, 16, 16, 32, 0.125F, 8, 12, 4);

		// 2. Head (6x6x6 px, sampled from full vanilla 8x8x8 UV region) + hat overlay pivoted at neck
		float headPitchDeg = switch (poseType) {
			case SIT_DOWN -> -22.0F; // Tilted down
			case SIT_UP -> 22.0F;    // Tilted up
			case STAND -> 0.0F;
			case STAR -> 14.0F;      // Happily tilted up
		};
		submitPart(poseStack, submitNodeCollector, skin, light, 0.0F, torsoTopPx - 0.1F, 0.0F, headPitchDeg, 0.0F, 0.0F,
			-3.0F, 0.0F, -3.0F, 6.0F, 6.0F, 6.0F, 0, 0, 32, 0, 0.375F, 8, 8, 8);

		// 3. Right Arm (+X) & Left Arm (-X) facing North (-Z): Right = +X, Left = -X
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
		float armW = isSlim ? 1.5F : 2.0F;
		int armUvW = isSlim ? 3 : 4;
		// Right Arm (+X): base (40, 16), overlay (40, 32)
		submitPart(poseStack, submitNodeCollector, skin, light, 2.0F, torsoTopPx - 0.5F, 0.0F, armX, 0.0F, armZ,
			0.0F, -5.5F, -1.0F, armW, 6.0F, 2.0F, 40, 16, 40, 32, 0.125F, armUvW, 12, 4);
		// Left Arm (-X): base (32, 48), overlay (48, 48)
		submitPart(poseStack, submitNodeCollector, skin, light, -2.0F, torsoTopPx - 0.5F, 0.0F, armX, 0.0F, -armZ,
			-armW, -5.5F, -1.0F, armW, 6.0F, 2.0F, 32, 48, 48, 48, 0.125F, armUvW, 12, 4);

		// 4. Right Leg (+X) & Left Leg (-X) pivoted at hips
		float legPivotY = torsoBottomPx;
		float legPivotZ = 0.0F;
		float legX = 0.0F;
		float legY = 0.0F;
		float legZ = 0.0F;
		switch (poseType) {
			case SIT_DOWN, SIT_UP -> {
				// Legs rest strictly flat on floor (y = 0..2 px) splayed forward (-Z) without clipping back!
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
		// Right Leg (+X): base (0, 16), overlay (0, 32); -Y yaw splays forward (-Z) toward +X
		submitPart(poseStack, submitNodeCollector, skin, light, 1.0F, legPivotY, legPivotZ, legX, -legY, legZ,
			-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, 0, 16, 0, 32, 0.125F, 4, 12, 4);
		// Left Leg (-X): base (16, 48), overlay (0, 48); +Y yaw splays forward (-Z) toward -X
		submitPart(poseStack, submitNodeCollector, skin, light, -1.0F, legPivotY, legPivotZ, legX, legY, -legZ,
			-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, 16, 48, 0, 48, 0.125F, 4, 12, 4);

		// 5. Optional mini cape (64x32 texture) toggled via middle-click on placed plushie
		if (state.showCape && resolved.capeTexture() != null) {
			float capeHeightPx = (poseType == PlushiePose.SIT_DOWN || poseType == PlushiePose.SIT_UP) ? 5.2F : 5.8F;
			float capeSwingDeg = switch (poseType) {
				case SIT_DOWN, SIT_UP -> 24.0F;
				case STAND -> 12.0F;
				case STAR -> 18.0F;
			};
			submitCape(poseStack, submitNodeCollector, resolved.capeTexture(), light, torsoTopPx - 0.35F, capeHeightPx, capeSwingDeg);
		}

		poseStack.popPose();
	}

	private ResolvedSkin resolveSkin(final PlushieRenderState state) {
		PlayerSkin skin;
		if (state.ownerProfile != null) {
			skin = this.skinCache.getOrDefault(state.ownerProfile).playerSkin();
		} else {
			AbstractClientPlayer local = Minecraft.getInstance().player;
			skin = local != null ? local.getSkin() : DefaultPlayerSkin.getDefaultSkin();
		}
		Identifier capeTexture = skin.cape() != null ? skin.cape().texturePath() : null;
		return new ResolvedSkin(skin.body().texturePath(), capeTexture, skin.model() == PlayerModelType.SLIM);
	}

	private static void submitCape(
		final PoseStack poseStack,
		final SubmitNodeCollector collector,
		final Identifier capeTexture,
		final int light,
		final float pivotYPx,
		final float heightPx,
		final float swingOutDeg
	) {
		poseStack.pushPose();
		poseStack.translate(0.0F, pivotYPx * PX, 1.05F * PX);
		// Rotate 180 deg around Y so the cape's outer design faces backward (+Z), matching PlayerCapeModel.
		poseStack.rotateDegrees(Axis.YP, 180.0F);
		poseStack.rotateDegrees(Axis.XP, swingOutDeg);
		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(capeTexture), (pose, consumer) ->
			emitBox(pose, consumer, light, -2.25F, -heightPx, -0.5F, 4.5F, heightPx, 0.5F, 0, 0, 10, 16, 1, 0.0F, 1.0F / 64.0F, 1.0F / 32.0F)
		);
		poseStack.popPose();
	}

	private static void submitShadow(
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
	 * Emits a standard Minecraft 64x64 player-skin UV-mapped cuboid facing North (-Z), matching vanilla FaceInfo & ModelPart.Cube.
	 * Right side of the plushie is +X (East), left side is -X (West).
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
		emitBox(pose, consumer, light, xPx, yPx, zPx, wPx, hPx, dPx, u, v, uw, uh, ud, inf, TEX, TEX);
	}

	private static void emitBox(
		final PoseStack.Pose pose,
		final VertexConsumer consumer,
		final int light,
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

		// Standard MC box unwrap (front faces North -Z; viewer looking at front has +X on left, -X on right)
		// Front / North (-Z): (u + ud, v + ud) size (uw, uh)
		quad(pose, consumer, light,
			x1, y1, z0, (u + ud) * texU, (v + ud) * texV,
			x1, y0, z0, (u + ud) * texU, (v + ud + uh) * texV,
			x0, y0, z0, (u + ud + uw) * texU, (v + ud + uh) * texV,
			x0, y1, z0, (u + ud + uw) * texU, (v + ud) * texV,
			0.0F, 0.0F, -1.0F);
		// Back / South (+Z): (u + ud + uw + ud, v + ud) size (uw, uh)
		quad(pose, consumer, light,
			x0, y1, z1, (u + ud + uw + ud) * texU, (v + ud) * texV,
			x0, y0, z1, (u + ud + uw + ud) * texU, (v + ud + uh) * texV,
			x1, y0, z1, (u + ud + uw + ud + uw) * texU, (v + ud + uh) * texV,
			x1, y1, z1, (u + ud + uw + ud + uw) * texU, (v + ud) * texV,
			0.0F, 0.0F, 1.0F);
		// Right / East (+X): (u, v + ud) size (ud, uh)
		quad(pose, consumer, light,
			x1, y1, z1, u * texU, (v + ud) * texV,
			x1, y0, z1, u * texU, (v + ud + uh) * texV,
			x1, y0, z0, (u + ud) * texU, (v + ud + uh) * texV,
			x1, y1, z0, (u + ud) * texU, (v + ud) * texV,
			1.0F, 0.0F, 0.0F);
		// Left / West (-X): (u + ud + uw, v + ud) size (ud, uh)
		quad(pose, consumer, light,
			x0, y1, z0, (u + ud + uw) * texU, (v + ud) * texV,
			x0, y0, z0, (u + ud + uw) * texU, (v + ud + uh) * texV,
			x0, y0, z1, (u + ud + uw + ud) * texU, (v + ud + uh) * texV,
			x0, y1, z1, (u + ud + uw + ud) * texU, (v + ud) * texV,
			-1.0F, 0.0F, 0.0F);
		// Top / Up (+Y): (u + ud, v) size (uw, ud) — front edge (z0) matches top of North face (v + ud)
		quad(pose, consumer, light,
			x1, y1, z1, (u + ud) * texU, v * texV,
			x1, y1, z0, (u + ud) * texU, (v + ud) * texV,
			x0, y1, z0, (u + ud + uw) * texU, (v + ud) * texV,
			x0, y1, z1, (u + ud + uw) * texU, v * texV,
			0.0F, 1.0F, 0.0F);
		// Bottom / Down (-Y): (u + ud + uw, v) size (uw, ud)
		quad(pose, consumer, light,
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
