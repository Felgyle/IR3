package com.okoro4ok.ir.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.okoro4ok.ir.client.renderer.state.CritterRenderState;
import com.okoro4ok.ir.world.entity.AbstractClimbingCritterEntity;
import com.okoro4ok.ir.world.entity.AbstractCritterEntity;
import com.okoro4ok.ir.world.entity.GeckoEntity;
import com.okoro4ok.ir.world.entity.JumpingSpiderEntity;
import com.okoro4ok.ir.world.entity.OtterEntity;
import com.okoro4ok.ir.world.entity.RolyPolyEntity;
import com.okoro4ok.ir.world.entity.ToucanEntity;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Shared mob renderer for peaceful ambient critters (leopard gecko, toucan, otter, jumping spider, roly-poly),
 * including surface-aligned vertical wall/bark/foliage & ceiling climbing rotation, variants, and custom animations.
 */
public class CritterRenderer<T extends AbstractCritterEntity, M extends EntityModel<CritterRenderState>>
	extends MobRenderer<T, CritterRenderState, M> {
	private final Function<CritterRenderState, Identifier> textureProvider;
	private final float renderScale;

	public CritterRenderer(
		final EntityRendererProvider.Context context,
		final ModelLayerLocation layerLocation,
		final Function<ModelPart, M> modelFactory,
		final float shadowRadius,
		final float renderScale,
		final Identifier texture
	) {
		this(context, layerLocation, modelFactory, shadowRadius, renderScale, state -> texture);
	}

	public CritterRenderer(
		final EntityRendererProvider.Context context,
		final ModelLayerLocation layerLocation,
		final Function<ModelPart, M> modelFactory,
		final float shadowRadius,
		final float renderScale,
		final Function<CritterRenderState, Identifier> textureProvider
	) {
		super(context, modelFactory.apply(context.bakeLayer(layerLocation)), shadowRadius);
		this.renderScale = renderScale;
		this.textureProvider = textureProvider;
	}

	@Override
	public CritterRenderState createRenderState() {
		return new CritterRenderState();
	}

	@Override
	public void extractRenderState(final T entity, final CritterRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.scale *= this.renderScale;
		if (entity.isBaby()) {
			state.scale *= 0.54F;
		}
		state.entityId = entity.getId();
		state.variant = 0;
		state.animFrame = 0;
		state.idleAnimationState.copyFrom(entity.idleAnimationState);

		if (entity instanceof ToucanEntity toucan) {
			state.flyAnimationState.copyFrom(toucan.flyAnimationState);
			state.flyAmount = toucan.getFlyAmount(partialTicks);
		} else {
			state.flyAnimationState.stop();
			state.flyAmount = 0.0F;
		}

		if (entity instanceof AbstractClimbingCritterEntity climber) {
			state.climbAmount = climber.getClimbAmount(partialTicks);
			state.ceilingAmount = climber.getCeilingAmount(partialTicks);
			state.descendAmount = climber.getDescendAmount(partialTicks);
			state.climbWallYaw = climber.getClimbWallYaw();
			state.climbRollDeg = climber.getClimbRollDeg(partialTicks);
			state.climbAnimPos = climber.getClimbAnimPos(partialTicks);
			state.climbAnimSpeed = climber.getClimbAnimSpeed(partialTicks);
		} else {
			state.climbAmount = 0.0F;
			state.ceilingAmount = 0.0F;
			state.descendAmount = 0.0F;
			state.climbWallYaw = 0.0F;
			state.climbRollDeg = 0.0F;
			state.climbAnimPos = 0.0F;
			state.climbAnimSpeed = 0.0F;
		}

		if (entity instanceof GeckoEntity gecko) {
			state.mouthOpen = gecko.getMouthOpen(partialTicks);
			state.pounceCrouch = gecko.getPounceCrouch(partialTicks);
			state.pounceWiggle = gecko.getPounceWiggle(partialTicks);
			state.pouncing = gecko.isPouncing();
			state.chewPhase = gecko.getChewPhase(partialTicks);
			state.leftEyeBlink = gecko.getLeftEyeBlink(partialTicks);
			state.rightEyeBlink = gecko.getRightEyeBlink(partialTicks);
		} else {
			state.mouthOpen = 0.0F;
			state.pounceCrouch = 0.0F;
			state.pounceWiggle = 0.0F;
			state.pouncing = false;
			state.chewPhase = 0.0F;
			state.leftEyeBlink = 0.0F;
			state.rightEyeBlink = 0.0F;
		}

		if (entity instanceof OtterEntity otter) {
			state.swimAmount = otter.getSwimAmount(partialTicks);
			state.floating = otter.isFloating();
			state.eatAmount = otter.getEatAmount(partialTicks);
			state.begAmount = otter.getBegAmount(partialTicks);
			state.hasPebble = otter.hasPebble();
			state.hasStoredStone = otter.hasStoredStone();
			state.pebbleVariant = otter.getPebbleVariant();
			state.leftHanded = otter.isLeftHandedPaw();
		} else {
			state.swimAmount = 0.0F;
			state.floating = false;
			state.eatAmount = 0.0F;
			state.begAmount = 0.0F;
			state.hasPebble = false;
			state.hasStoredStone = false;
			state.pebbleVariant = 0;
			state.leftHanded = false;
		}

		if (entity instanceof JumpingSpiderEntity spider) {
			state.variant = spider.getVariant();
			state.leapAmount = spider.getLeapAmount(partialTicks);
		} else {
			state.leapAmount = 0.0F;
		}

		if (entity instanceof RolyPolyEntity rolyPoly) {
			state.variant = rolyPoly.getVariant();
			state.curlAmount = rolyPoly.getCurlAmount(partialTicks);
			state.animFrame = (rolyPoly.tickCount / 2) & 3;
		} else {
			state.curlAmount = 0.0F;
		}
	}

	@Override
	protected void setupRotations(
		final CritterRenderState state,
		final PoseStack poseStack,
		final float bodyRot,
		final float entityScale
	) {
		float climb = state.climbAmount;
		float ceiling = state.ceilingAmount;
		float totalSurface = climb + ceiling;
		if (totalSurface > 0.001F && state.deathTime <= 0.0F) {
			float wallYawWeight = Mth.clamp(climb * (1.0F - ceiling * 0.85F), 0.0F, 1.0F);
			float effectiveBodyRot = Mth.rotLerp(wallYawWeight, bodyRot, state.climbWallYaw);
			super.setupRotations(state, poseStack, effectiveBodyRot, entityScale);

			float safeScale = Math.max(0.1F, entityScale);
			// Keep belly/paws flush ON the wall surface (0.455x width) and keep snout inside vertical clearance (0.48x height)
			float wallOffset = (state.boundingBoxWidth * 0.455F) / safeScale;
			float centerLift = (state.boundingBoxHeight * 0.48F) / safeScale;
			float ceilingLift = (state.boundingBoxHeight * 0.90F) / safeScale;

			float norm = Math.max(1.0F, totalSurface);
			float liftY = (centerLift * climb + ceilingLift * ceiling) / norm;
			float pushZ = -wallOffset * climb * (1.0F - ceiling);
			poseStack.translate(0.0F, liftY, pushZ);

			if (climb > 0.001F) {
				poseStack.rotateDegrees(Axis.XP, (90.0F * climb) / norm);
				float wallSpin = state.descendAmount * 180.0F + state.climbRollDeg;
				if (Math.abs(wallSpin) > 0.1F) {
					poseStack.rotateDegrees(Axis.YP, (wallSpin * climb) / norm);
				}
			}
			if (ceiling > 0.001F) {
				// Smoothly roll/flip upside-down (180 degrees) with zero branch discontinuity between trunk and ceiling!
				poseStack.rotateDegrees(Axis.ZP, (180.0F * ceiling) / norm);
			}
		} else {
			super.setupRotations(state, poseStack, bodyRot, entityScale);
		}
	}

	@Override
	public Identifier getTextureLocation(final CritterRenderState state) {
		return this.textureProvider.apply(state);
	}
}
