package com.felgyle.ir.client.space;

import com.felgyle.ir.space.SpaceDimensions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/**
 * Unifies sky disc color and atmospheric horizon/fog color in ir:space:
 * - In open space (ir:space biome): uniform pitch-black (0, 0, 0) top & bottom with bright stars.
 * - Inside ANY biome sphere (including Nether biomes like Crimson/Warped Forest that define fog_color
 *   instead of sky_color): paints BOTH the upper sky and lower horizon/fog with the SAME smooth biome color,
 *   eliminating the half-black / half-colored sky split completely!
 * - Preserves normal underwater, lava, and powder snow fog when submerged.
 */
public final class SpaceSkyClientHelper {
	private static final Vector3f SPACE_BLACK = new Vector3f(0.0F, 0.0F, 0.0F);
	private static final Vector4f NO_SUNRISE = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);

	private SpaceSkyClientHelper() {
	}

	public static Vector3f computeUnifiedSkyColor(final Camera camera, final float partialTick) {
		EnvironmentAttributeProbe probe = camera.attributeProbe();
		Vector3fc sky = probe.getValue(EnvironmentAttributes.SKY_COLOR, partialTick);
		Vector3fc fog = probe.getValue(EnvironmentAttributes.FOG_COLOR, partialTick);

		float skyLenSq = sky.x() * sky.x() + sky.y() * sky.y() + sky.z() * sky.z();
		float fogLenSq = fog.x() * fog.x() + fog.y() * fog.y() + fog.z() * fog.z();

		// Open space (ir:space): both sky_color and fog_color are #000000 -> pure black!
		if (skyLenSq < 0.0005F && fogLenSq < 0.0005F) {
			return new Vector3f(SPACE_BLACK);
		}
		// Nether / dark biomes that define vibrant fog_color (e.g. Crimson red, Warped purple, Soul cyan)
		// while leaving sky_color black -> use fog_color for the entire sky so top & bottom match!
		if (skyLenSq < 0.0005F) {
			return new Vector3f(fog.x(), fog.y(), fog.z());
		}
		return new Vector3f(sky.x(), sky.y(), sky.z());
	}

	public static void applySpaceSkyState(
		final ClientLevel level,
		final float partialTick,
		final Camera camera,
		final SkyRenderState state
	) {
		if (!SpaceDimensions.isSpace(level)) {
			return;
		}
		Vector3f unified = computeUnifiedSkyColor(camera, partialTick);
		float lum = unified.x() * 0.299F + unified.y() * 0.587F + unified.z() * 0.114F;

		state.skybox = DimensionType.Skybox.OVERWORLD;
		state.skyColor = unified;
		state.shouldRenderDarkDisc = false;
		// Full bright stars in open pitch-black space, gently fading out inside bright daytime biome skies
		state.starBrightness = Mth.clamp(1.0F - lum * 3.5F, 0.0F, 1.0F);
		state.rainBrightness = 0.0F;
		state.sunriseAndSunsetColor = NO_SUNRISE;
		state.sunAngle = (float) Math.PI;
		state.moonAngle = (float) Math.PI;
	}

	public static void applySpaceFogColor(
		final ClientLevel level,
		final Camera camera,
		final float partialTick,
		final FogType fogType,
		final FogData fogData
	) {
		if (!SpaceDimensions.isSpace(level)) {
			return;
		}
		// Keep authentic water/lava/powder-snow fog when camera is submerged!
		if (fogType == FogType.WATER || fogType == FogType.LAVA || fogType == FogType.POWDER_SNOW) {
			return;
		}
		Vector3f unified = computeUnifiedSkyColor(camera, partialTick);
		fogData.color.set(unified.x(), unified.y(), unified.z(), 1.0F);
	}
}
