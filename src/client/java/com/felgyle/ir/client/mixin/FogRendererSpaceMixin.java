package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.space.SpaceSkyClientHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Why: Synchronizes atmospheric horizon/fog color in ir:space with SkyRendererSpaceMixin so outer space is
 * completely uniform black (no gray/blue lower horizon) and biome spheres color the entire sky seamlessly.
 * Fallback: If FogRenderer.setupFog changes signature, adapt parameters and delegate to SpaceSkyClientHelper.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererSpaceMixin {
	@Shadow
	protected abstract FogType getFogType(Camera camera);

	@ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
	private FogData ir$unifySpaceFogColor(
		final FogData original,
		final Camera camera,
		final int renderDistanceChunks,
		final DeltaTracker deltaTracker,
		final float darkenWorldAmount,
		final ClientLevel level
	) {
		SpaceSkyClientHelper.applySpaceFogColor(
			level,
			camera,
			deltaTracker.getGameTimeDeltaPartialTick(false),
			this.getFogType(camera),
			original
		);
		return original;
	}
}
