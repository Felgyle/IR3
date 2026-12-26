package com.felgyle.ir.ic2.block;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuTier;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/**
 * Specifications for all IC2 Classic EU Generators (Stage 1 Core + Stage 6 Expanded Tiered Generators).
 */
public enum GeneratorType {
	GENERATOR("generator", EuTier.LV, 10, 4000, "textures/gui/ic2/gui_generator.png", Ic2Sounds.GENERATOR),
	GEOTHERMAL("geothermal_generator", EuTier.LV, 20, 24000, "textures/gui/ic2/gui_geo_generator.png", Ic2Sounds.GEOTHERMAL),
	SOLAR("solar_panel", EuTier.LV, 1, 1000, "textures/gui/ic2/gui_solar.png", null),
	LV_SOLAR("lv_solar_panel", EuTier.LV, 8, 8000, "textures/gui/ic2/gui_solar.png", null),
	MV_SOLAR("mv_solar_panel", EuTier.MV, 64, 64000, "textures/gui/ic2/gui_solar.png", null),
	HV_SOLAR("hv_solar_panel", EuTier.HV, 512, 512000, "textures/gui/ic2/gui_solar.png", null),
	WATER_MILL("water_mill", EuTier.LV, 2, 4000, "textures/gui/ic2/gui_water_generator.png", Ic2Sounds.WATERMILL),
	WIND_MILL("wind_mill", EuTier.LV, 8, 4000, "textures/gui/ic2/gui_windmill.png", Ic2Sounds.WINDMILL),

	// Stage 6 Expanded Generators
	LV_WATER_MILL("lv_water_mill", EuTier.LV, 8, 8000, "textures/gui/ic2/gui_water_generator.png", Ic2Sounds.WATERMILL),
	MV_WATER_MILL("mv_water_mill", EuTier.MV, 64, 64000, "textures/gui/ic2/gui_water_generator.png", Ic2Sounds.WATERMILL),
	HV_WATER_MILL("hv_water_mill", EuTier.HV, 512, 512000, "textures/gui/ic2/gui_water_generator.png", Ic2Sounds.WATERMILL),
	OCEAN_GENERATOR("ocean_generator", EuTier.MV, 48, 32000, "textures/gui/ic2/gui_water_generator.png", Ic2Sounds.WATERMILL),
	WAVE_GENERATOR("wave_generator", EuTier.LV, 16, 16000, "textures/gui/ic2/gui_water_generator.png", Ic2Sounds.WATERMILL),
	THERMAL_GENERATOR("thermal_generator", EuTier.MV, 40, 48000, "textures/gui/ic2/gui_geo_generator.png", Ic2Sounds.GEOTHERMAL),
	SLAG_GENERATOR("slag_generator", EuTier.LV, 15, 8000, "textures/gui/ic2/gui_generator.png", Ic2Sounds.GENERATOR),
	LIQUID_FUEL_GENERATOR("liquid_fuel_generator", EuTier.MV, 64, 48000, "textures/gui/ic2/gui_geo_generator.png", Ic2Sounds.GENERATOR),
	WIND_TURBINE("wind_turbine", EuTier.MV, 64, 48000, "textures/gui/ic2/gui_windmill.png", Ic2Sounds.WINDMILL),

	// Stage 11: Compressed Solar Panels, Solar Turbine & Multiblock Power Generators
	SOLAR_COMPRESSED("solar_panel_compressed", EuTier.LV, 8, 8000, "textures/gui/ic2/gui_solar.png", null),
	LV_SOLAR_COMPRESSED("lv_solar_panel_compressed", EuTier.MV, 64, 64000, "textures/gui/ic2/gui_solar.png", null),
	MV_SOLAR_COMPRESSED("mv_solar_panel_compressed", EuTier.HV, 512, 512000, "textures/gui/ic2/gui_solar.png", null),
	HV_SOLAR_COMPRESSED("hv_solar_panel_compressed", EuTier.EV, 4096, 4000000, "textures/gui/ic2/gui_solar.png", null),
	SOLAR_TURBINE("solar_turbine", EuTier.MV, 128, 128000, "textures/gui/ic2/gui_solar.png", Ic2Sounds.WATERMILL),
	FUEL_BOILER("fuel_boiler", EuTier.MV, 80, 64000, "textures/gui/ic2/gui_generator.png", Ic2Sounds.GENERATOR),
	STEAM_TUNNEL("steam_tunnel", EuTier.HV, 1024, 512000, "textures/gui/ic2/gui_geo_generator.png", Ic2Sounds.WATERMILL);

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
		return this == SOLAR || this == LV_SOLAR || this == MV_SOLAR || this == HV_SOLAR
			|| this == SOLAR_COMPRESSED || this == LV_SOLAR_COMPRESSED || this == MV_SOLAR_COMPRESSED
			|| this == HV_SOLAR_COMPRESSED || this == SOLAR_TURBINE;
	}

	public boolean isGeothermalLike() {
		return this == GEOTHERMAL || this == THERMAL_GENERATOR || this == LIQUID_FUEL_GENERATOR || this == STEAM_TUNNEL;
	}

	public boolean isWaterLike() {
		return this == WATER_MILL || this == LV_WATER_MILL || this == MV_WATER_MILL || this == HV_WATER_MILL
			|| this == OCEAN_GENERATOR || this == WAVE_GENERATOR;
	}

	public static GeneratorType byOrdinal(final int ordinal) {
		GeneratorType[] all = values();
		return all[Math.max(0, Math.min(all.length - 1, ordinal))];
	}
}
