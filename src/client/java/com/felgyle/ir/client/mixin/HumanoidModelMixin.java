package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.holddrop.ThrowPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hold Drop to Throw KKP: applies third-person throw poses (overhand, lob, javelin, heavy two-hand heave, lit TNT IK).
 */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void ir$holdDropThrowPose(final HumanoidRenderState state, final CallbackInfo ci) {
		if (state instanceof AvatarRenderState avatar && ThrowPose.active(avatar.id)) {
			ThrowPose.apply((HumanoidModel<?>) (Object) this, avatar.id);
		}
	}
}
