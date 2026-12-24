package com.felgyle.ir.client.renderer;

import com.felgyle.ir.world.level.block.PlushieBlock;
import com.felgyle.ir.world.level.block.PlushiePose;
import com.felgyle.ir.world.level.block.entity.PlushieBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders a placed mini-player Plushie using {@link PlushieMeshHelper} (owner's live 64x64 skin,
 * slim-aware arms, optional 64x32 cape, soft ground shadow, 8 directions, 4 poses, and squash-and-stretch tap animation).
 */
public class PlushieBlockEntityRenderer implements BlockEntityRenderer<PlushieBlockEntity, PlushieRenderState> {
	private static final float ANIM_DURATION_MS = 520.0F;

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
		state.rotation = blockEntity.getBlockState().hasProperty(PlushieBlock.ROTATION)
			? blockEntity.getBlockState().getValue(PlushieBlock.ROTATION)
			: 0;
		state.pose = blockEntity.getBlockState().hasProperty(PlushieBlock.POSE)
			? blockEntity.getBlockState().getValue(PlushieBlock.POSE)
			: PlushiePose.SIT_DOWN;
		state.showCape = !blockEntity.getBlockState().hasProperty(PlushieBlock.SHOW_CAPE)
			|| blockEntity.getBlockState().getValue(PlushieBlock.SHOW_CAPE);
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
		float baseShadowRadius = switch (poseType) {
			case SIT_DOWN, SIT_UP -> 0.35F;
			case STAND -> 0.25F;
			case STAR -> 0.32F;
		};
		float shadowRadius = baseShadowRadius * (1.0F + (scaleXZ - 1.0F) * 0.65F);

		poseStack.pushPose();
		poseStack.translate(0.5F, 0.0F, 0.5F);
		poseStack.rotateDegrees(Axis.YP, -state.rotation * 45.0F);
		float shadowCenterZ = (poseType == PlushiePose.SIT_DOWN || poseType == PlushiePose.SIT_UP) ? -0.075F : 0.0F;
		PlushieMeshHelper.submitShadow(poseStack, submitNodeCollector, shadowCenterZ, shadowRadius);

		poseStack.scale(scaleXZ, scaleY, scaleXZ);
		PlushieMeshHelper.submitDoll(
			poseStack,
			submitNodeCollector,
			resolved.texture(),
			resolved.capeTexture(),
			resolved.slim(),
			state.showCape,
			poseType,
			state.lightCoords,
			OverlayTexture.NO_OVERLAY
		);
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
}
