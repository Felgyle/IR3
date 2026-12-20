package com.okoro4ok.ir.client.mixin;

import com.okoro4ok.ir.client.renderer.state.SlimeVariantRenderData;
import com.okoro4ok.ir.registry.ModAttachments;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.Slime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractCubeMobRenderer.class)
public abstract class AbstractCubeMobRendererMixin {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/monster/cubemob/AbstractCubeMob;Lnet/minecraft/client/renderer/entity/state/SlimeRenderState;F)V",
		at = @At("TAIL")
	)
	private void ir$extractSlimeColorVariant(
		final AbstractCubeMob entity,
		final SlimeRenderState state,
		final float partialTicks,
		final CallbackInfo ci
	) {
		if (entity.getClass() == Slime.class) {
			Slime slime = (Slime) entity;
			state.setData(SlimeVariantRenderData.KEY, ModAttachments.getSlimeVariant(slime));
			state.setData(SlimeVariantRenderData.HAS_TNT_KEY, ModAttachments.getSlimeHasTnt(slime));
			state.setData(SlimeVariantRenderData.TNT_FUSE_KEY, ModAttachments.getSlimeTntFuse(slime));
		}
	}
}
