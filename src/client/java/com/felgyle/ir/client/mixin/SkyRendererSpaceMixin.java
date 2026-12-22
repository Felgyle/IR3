package com.felgyle.ir.client.mixin;

import com.felgyle.ir.space.SpaceDimensions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders pure pitch-black starry outer space (full stars, no clouds, no sun/dark void disc) in ir:space.
 */
@Mixin(SkyRenderer.class)
public abstract class SkyRendererSpaceMixin {
	private static final Vector3f SPACE_BLACK = new Vector3f(0.0F, 0.0F, 0.0F);
	private static final Vector4f NO_SUNRISE = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void ir$applySpaceSky(
		final ClientLevel level,
		final float partialTick,
		final Camera camera,
		final SkyRenderState state,
		final CallbackInfo ci
	) {
		if (!SpaceDimensions.isSpace(level)) {
			return;
		}
		state.skybox = DimensionType.Skybox.OVERWORLD;
		state.skyColor = SPACE_BLACK;
		state.shouldRenderDarkDisc = false;
		state.starBrightness = 1.0F;
		state.rainBrightness = 0.0F;
		state.sunriseAndSunsetColor = NO_SUNRISE;
		state.sunAngle = (float) Math.PI;
		state.moonAngle = (float) Math.PI;
	}
}
