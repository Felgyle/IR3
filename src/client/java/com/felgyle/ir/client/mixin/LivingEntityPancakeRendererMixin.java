package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.pancake.PancakeRenderStateAccess;
import com.felgyle.ir.client.pancake.PancakeSquishTracker;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Integrated Pancake Mace renderer:
 * - Surviving mobs smashed by a mace squash flat into a pancake and spring back up.
 * - Mobs killed by a mace smash stay flat as a pancake instead of tipping over sideways.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityPancakeRendererMixin {
	@Unique
	private static final ThreadLocal<boolean[]> IR$FATAL_BUF = ThreadLocal.withInitial(() -> new boolean[1]);

	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
		at = @At("TAIL")
	)
	private void ir$extractPancakeSquish(
		final LivingEntity entity,
		final LivingEntityRenderState state,
		final float partialTick,
		final CallbackInfo ci
	) {
		boolean[] fatalOut = IR$FATAL_BUF.get();
		float deathTime = entity.deathTime > 0 ? entity.deathTime + partialTick : 0.0F;
		float squish = PancakeSquishTracker.sample(entity.getId(), entity.deathTime > 0, deathTime, fatalOut);
		boolean fatal = fatalOut[0];

		// Fallback for fatal hits in case client already holds lastDamageSource == MACE_SMASH
		if (!fatal && entity.deathTime > 0) {
			DamageSource lastDamage = entity.getLastDamageSource();
			if (lastDamage != null && lastDamage.is(DamageTypes.MACE_SMASH)) {
				fatal = true;
				squish = Mth.clamp(deathTime / 2.5F, 0.0F, 1.0F);
			}
		}

		((PancakeRenderStateAccess) state).ir$setPancakeSquish(squish, fatal);
	}

	@WrapOperation(
		method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V"
		)
	)
	private void ir$applyPancakeSquish(
		final LivingEntityRenderer<?, ?, ?> instance,
		final LivingEntityRenderState state,
		final PoseStack poseStack,
		final float bodyRot,
		final float scale,
		final Operation<Void> original
	) {
		PancakeRenderStateAccess access = (PancakeRenderStateAccess) state;
		float squish = access.ir$getPancakeSquish();
		boolean fatal = access.ir$isPancakeFatal();

		if (fatal && state.deathTime > 0.0F) {
			float savedDeathTime = state.deathTime;
			state.deathTime = 0.0F;
			try {
				original.call(instance, state, poseStack, bodyRot, scale);
			} finally {
				state.deathTime = savedDeathTime;
			}
			float s = Mth.clamp(squish, 0.0F, 1.0F);
			float scaleY = 1.0F - 0.86F * s;
			float scaleXZ = 1.0F + 0.55F * s;
			poseStack.scale(scaleXZ, scaleY, scaleXZ);
			return;
		}

		original.call(instance, state, poseStack, bodyRot, scale);
		if (Math.abs(squish) > 0.001F) {
			float scaleY = Mth.clamp(1.0F - 0.82F * squish, 0.18F, 1.28F);
			float scaleXZ = Mth.clamp(1.0F + 0.58F * squish, 0.88F, 1.58F);
			poseStack.scale(scaleXZ, scaleY, scaleXZ);
		}
	}
}
