package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.cosmetic.CosmeticHeadRenderData;
import com.felgyle.ir.client.trident.TridentMeleeJabHandler;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin<T extends Avatar & ClientAvatarEntity> extends LivingEntityRenderer<T, AvatarRenderState, PlayerModel> {
	protected AvatarRendererMixin(final EntityRendererProvider.Context context, final PlayerModel model, final float shadowRadius) {
		super(context, model, shadowRadius);
	}

	// Why: Extract equipped glasses/mask/hat render states onto AvatarRenderState and hide the vanilla helmet
	// whenever a hat is equipped in the cosmetic hat slot. Fallback: move to a Fabric render-state extraction event if added.
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void ir$extractCosmeticHeadEquipment(
		final T entity,
		final AvatarRenderState state,
		final float partialTicks,
		final CallbackInfo ci
	) {
		CosmeticHeadRenderData.extract(entity, state, this.itemModelResolver);
		TridentMeleeJabHandler.onExtractRenderState(entity, state, partialTicks);
	}
}
