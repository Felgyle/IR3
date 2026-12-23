package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.space.SpaceSkyClientHelper;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Why: Renders pure uniform pitch-black starry outer space outside spheres, and full unified biome-colored
 * skies inside biome spheres (including Nether biomes) without any half-black sky split.
 * Fallback: If SkyRenderer.extractRenderState changes signature, adapt parameters in SpaceSkyClientHelper.
 */
@Mixin(SkyRenderer.class)
public abstract class SkyRendererSpaceMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void ir$applySpaceSky(
		final ClientLevel level,
		final float partialTick,
		final Camera camera,
		final SkyRenderState state,
		final CallbackInfo ci
	) {
		SpaceSkyClientHelper.applySpaceSkyState(level, partialTick, camera, state);
	}
}
