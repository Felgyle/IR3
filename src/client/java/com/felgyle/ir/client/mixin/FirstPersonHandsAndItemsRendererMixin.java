package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.holddrop.ClientThrow;
import com.felgyle.ir.client.holddrop.Hands;
import com.felgyle.ir.client.trident.TridentMeleeJabHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Unified first-person hands & items mixin:
 * 1) Hold Drop to Throw KKP: custom first-person throw wind-up, javelin thrust, heavy two-hand heave, and offhand TNT lighter.
 * 2) Better Tridents: spear-like melee jab forward thrust animation on Tridents.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonHandsAndItemsRendererMixin {
	@Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
	private void ir$holdDropOwnPass(
		final float partialTicks,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final PlayerRenderState playerState,
		final FirstPersonHandsAndItemsRenderState state,
		final CallbackInfo ci
	) {
		if (Hands.ownPass((FirstPersonHandsAndItemsRenderer) (Object) this, partialTicks, poseStack, submitNodeCollector, playerState, state)) {
			ci.cancel();
		}
	}

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void ir$holdDropRenderArmWithItem(
		final PlayerRenderState playerState,
		final FirstPersonHandsAndItemsRenderState state,
		final float partialTicks,
		final float xRot,
		final InteractionHand hand,
		final float attack,
		final ItemStack itemStack,
		final float inverseArmHeight,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int lightCoords,
		final CallbackInfo ci
	) {
		Object[] args = new Object[]{
			playerState, state, partialTicks, xRot, hand, attack, itemStack, inverseArmHeight, poseStack, submitNodeCollector, lightCoords
		};
		if (Hands.renderMoved((FirstPersonHandsAndItemsRenderer) (Object) this, args, hand, poseStack, partialTicks)
			|| ClientThrow.renderHand(hand, itemStack, poseStack, submitNodeCollector, lightCoords, inverseArmHeight, partialTicks)) {
			ci.cancel();
		}
	}

	@Inject(
		method = "submitArmWithItem",
		at = @At(
			value = "FIELD",
			target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;currentSwing:Lnet/minecraft/world/entity/LivingEntity$SwingDescription;",
			opcode = 180
		)
	)
	private void ir$betterTridentsMeleeJab(
		final PlayerRenderState playerState,
		final FirstPersonHandsAndItemsRenderState state,
		final float partialTicks,
		final float xRot,
		final InteractionHand hand,
		final float attack,
		final ItemStack itemStack,
		final float inverseArmHeight,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int lightCoords,
		final CallbackInfo ci
	) {
		if (TridentMeleeJabHandler.isMeleeJabItem(itemStack)) {
			AvatarRenderState avatarRenderState = playerState.avatarRenderState;
			if (avatarRenderState != null && !avatarRenderState.isAutoSpinAttack && (!avatarRenderState.isUsingItem || avatarRenderState.useItemHand != hand)) {
				float progress = Mth.clamp(Mth.sin(attack * (float) Math.PI), 0.0F, 1.0F);
				poseStack.translate(0.0F, TridentMeleeJabHandler.HOLD_UP_OFFSET * (1.0F - progress), -TridentMeleeJabHandler.JAB_FORWARD_OFFSET * progress);
			}
		}
	}
}
