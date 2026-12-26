package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.holddrop.Hands;
import com.felgyle.ir.client.holddrop.JavelinHold;
import com.felgyle.ir.client.holddrop.LitGlow;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hold Drop to Throw KKP: renders third-person javelin/heavy weapon holds and flashing white lit TNT overlay.
 */
@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void ir$holdDropThirdPersonItem(
		final ArmedEntityRenderState state,
		final ItemStackRenderState item,
		final ItemStack stack,
		final HumanoidArm arm,
		final PoseStack pose,
		final SubmitNodeCollector queue,
		final int light,
		final CallbackInfo ci
	) {
		LitGlow.third(state, stack, arm);
		if (state instanceof AvatarRenderState seen && Hands.hidesHeld(seen.id)) {
			ci.cancel();
			return;
		}
		if (state instanceof AvatarRenderState avatar
			&& ((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model
			&& JavelinHold.third(model, avatar, arm, pose, queue, light)) {
			ci.cancel();
		}
	}

	@ModifyArg(
		method = "submitArmWithItem",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
		),
		index = 3,
		require = 0
	)
	private int ir$holdDropLitTntWhiteOverlay(final int overlay) {
		return LitGlow.overlay(overlay);
	}
}
