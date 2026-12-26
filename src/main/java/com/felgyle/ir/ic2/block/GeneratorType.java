package com.felgyle.ir.ic2.block;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuTier;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/**
 * Specifications for Stage 1 IC2 Classic EU Generators.
 */
public enum GeneratorType {
	GENERATOR("generator", EuTier.LV, 10, 4000, "textures/gui/ic2/gui_generator.png", Ic2Sounds.GENERATOR),
	GEOTHERMAL("geothermal_generator", EuTier.LV, 20, 24000, "textures/gui/ic2/gui_geo_generator.png", Ic2Sounds.GEOTHERMAL),
	SOLAR("solar_panel", EuTier.LV, 1, 1000, "textures/gui/ic2/gui_solar.png", null),
	LV_SOLAR("lv_solar_panel", EuTier.LV, 8, 8000, "textures/gui/ic2/gui_solar.png", null),
	MV_SOLAR("mv_solar_panel", EuTier.MV, 64, 64000, "textures/gui/ic2/gui_solar.png", null),
	HV_SOLAR("hv_solar_panel", EuTier.HV, 512, 512000, "textures/gui/ic2/gui_solar.png", null),
	WATER_MILL("water_mill", EuTier.LV, 2, 4000, "textures/gui/ic2/gui_water_generator.png", Ic2Sounds.WATERMILL),
	WIND_MILL("wind_mill", EuTier.LV, 8, 4000, "textures/gui/ic2/gui_windmill.png", Ic2Sounds.WINDMILL);

	private final String id;
	private final EuTier tier;
	private final int nominalProduction;
	private final int maxStorage;
	private final Identifier guiTexture;
	private final @Nullable SoundEvent sound;

	GeneratorType(
		final String id,
		final EuTier tier,
		final int nominalProduction,
		final int maxStorage,
		final String guiTexturePath,
		final @Nullable SoundEvent sound
	) {
		this.id = id;
		this.tier = tier;
		this.nominalProduction = nominalProduction;
		this.maxStorage = maxStorage;
		this.guiTexture = IndustrialReNew.id(guiTexturePath);
		this.sound = sound;
	}

	public String id() {
		return this.id;
	}

	public EuTier tier() {
		return this.tier;
	}

	public int nominalProduction() {
		return this.nominalProduction;
	}

	public int maxStorage() {
		return this.maxStorage;
	}

	public Identifier guiTexture() {
		return this.guiTexture;
	}

	public @Nullable SoundEvent sound() {
		return this.sound;
	}

	public boolean isSolar() {
		return this == SOLAR || this == LV_SOLAR || this == MV_SOLAR || this == HV_SOLAR;
	}

	public static GeneratorType byOrdinal(final int ordinal) {
		GeneratorType[] all = values();
		return all[Math.max(0, Math.min(all.length - 1, ordinal))];
	}
}
