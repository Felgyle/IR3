package com.okoro4ok.ir.client.mixin;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.client.renderer.state.SlimeVariantRenderData;
import com.okoro4ok.ir.registry.ModAttachments;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SlimeRenderer.class)
public abstract class SlimeRendererMixin {
	@Unique
	private static final Identifier[] IR_SLIME_TEXTURES = createSlimeTextures();

	@Unique
	private static Identifier[] createSlimeTextures() {
		Identifier[] textures = new Identifier[ModAttachments.SLIME_VARIANT_COUNT];
		for (int i = 0; i < textures.length; i++) {
			textures[i] = IndustrialReNew.id("textures/entity/slime/slime_" + i + ".png");
		}
		return textures;
	}

	@Inject(
		method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/SlimeRenderState;)Lnet/minecraft/resources/Identifier;",
		at = @At("HEAD"),
		cancellable = true
	)
	private void ir$useColoredSlimeTexture(final SlimeRenderState state, final CallbackInfoReturnable<Identifier> cir) {
		Integer variant = state.getData(SlimeVariantRenderData.KEY);
		if (variant != null && variant >= 0 && variant < IR_SLIME_TEXTURES.length) {
			cir.setReturnValue(IR_SLIME_TEXTURES[variant]);
		}
	}
}
