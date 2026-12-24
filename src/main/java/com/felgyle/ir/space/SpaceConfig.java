package com.felgyle.ir.space;

import com.felgyle.ir.IndustrialReNew;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Tunable configuration for ir:space (bSpace + Glass Biome Spheres).
 * Automatically persisted to config/ir_space.json on first load.
 */
public final class SpaceConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("ir_space.json");

	public int planetRadiusMin = 10;
	public int planetRadiusMax = 24;
	public int planetGridChunks = 5;
	public double planetSpawnChance = 0.72D;
	public double asteroidChance = 0.24D;
	public double satelliteChance = 0.04D;
	public double blackHoleChance = 0.06D;
	public int blackHolePullRadius = 14;
	public boolean blackHolesEnabled = true;
	public boolean generateFloor = false;
	public int floorHeight = 0;

	public boolean enableBiomeDomes = true;
	public int domeGridChunks = 10;
	public int domeRadiusMin = 20;
	public int domeRadiusMax = 28;
	public double showcaseDomeChance = 0.40D;
	public int showcaseDomeRadiusMin = 34;
	public int showcaseDomeRadiusMax = 46;

	public boolean domeLightingEnabled = true;
	public int domeLightMaxLevel = 15;
	public int domeLightMinLevel = 15;
	public int domeLightSpacing = 4;
	public int domeLightVerticalSpacing = 4;
	public int domeLightMinHeightOffset = 2;
	public int domeLightMaxHeightOffset = 28;
	public int domeLightUnderwaterMaxLevel = 15;
	public int domeLightUnderwaterMinLevel = 15;

	public boolean enableBiomeCarvers = true;
	public boolean enableUndergroundCavesInLargeDomes = true;
	public boolean enableDomeStructures = true;
	public double domeStructureChance = 0.62D;

	public boolean requireGlassHelmetInSpace = true;
	public int maxRoomHeight = 5;
	public double spaceGravityMultiplier = 0.28D;
	public double spaceSafeFallMultiplier = 3.0D;
	public boolean stopDrowningWithGlass = false;

	private static SpaceConfig instance = new SpaceConfig();

	public static SpaceConfig get() {
		return instance;
	}

	public static void load() {
		try {
			if (Files.exists(CONFIG_PATH)) {
				String raw = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
				SpaceConfig loaded = GSON.fromJson(raw, SpaceConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} else {
				instance = new SpaceConfig();
				save();
			}
		} catch (IOException | RuntimeException ex) {
			IndustrialReNew.LOGGER.warn("Failed to load ir_space.json, using defaults: {}", ex.getMessage());
			instance = new SpaceConfig();
		}
		// Keep sane bounds
		instance.planetRadiusMin = Math.max(6, Math.min(20, instance.planetRadiusMin));
		instance.planetRadiusMax = Math.max(instance.planetRadiusMin + 2, Math.min(34, instance.planetRadiusMax));
		instance.planetGridChunks = Math.max(3, Math.min(12, instance.planetGridChunks));

		instance.domeGridChunks = Math.max(6, Math.min(20, instance.domeGridChunks));
		instance.domeRadiusMin = Math.max(12, Math.min(34, instance.domeRadiusMin));
		instance.domeRadiusMax = Math.max(instance.domeRadiusMin + 2, Math.min(44, instance.domeRadiusMax));
		instance.showcaseDomeChance = Math.max(0.0D, Math.min(1.0D, instance.showcaseDomeChance));
		instance.showcaseDomeRadiusMin = Math.max(instance.domeRadiusMax, Math.min(48, instance.showcaseDomeRadiusMin));
		int maxSafeByGrid = Math.max(instance.showcaseDomeRadiusMin, instance.domeGridChunks * 8 - 10);
		instance.showcaseDomeRadiusMax = Math.max(
			instance.showcaseDomeRadiusMin + 2,
			Math.min(Math.min(54, maxSafeByGrid), instance.showcaseDomeRadiusMax)
		);

		instance.domeLightMaxLevel = Math.max(0, Math.min(15, instance.domeLightMaxLevel));
		instance.domeLightMinLevel = Math.max(0, Math.min(instance.domeLightMaxLevel, instance.domeLightMinLevel));
		instance.domeLightSpacing = Math.max(3, Math.min(16, instance.domeLightSpacing));
		instance.domeLightVerticalSpacing = Math.max(3, Math.min(16, instance.domeLightVerticalSpacing));
		instance.domeLightMinHeightOffset = Math.max(1, Math.min(12, instance.domeLightMinHeightOffset));
		instance.domeLightMaxHeightOffset = Math.max(instance.domeLightMinHeightOffset + 2, Math.min(36, instance.domeLightMaxHeightOffset));
		instance.domeLightUnderwaterMaxLevel = Math.max(0, Math.min(15, instance.domeLightUnderwaterMaxLevel));
		instance.domeLightUnderwaterMinLevel = Math.max(0, Math.min(instance.domeLightUnderwaterMaxLevel, instance.domeLightUnderwaterMinLevel));

		instance.maxRoomHeight = Math.max(3, Math.min(12, instance.maxRoomHeight));
		instance.domeStructureChance = Math.max(0.0D, Math.min(1.0D, instance.domeStructureChance));
		instance.blackHolePullRadius = Math.max(4, Math.min(28, instance.blackHolePullRadius));
		instance.spaceGravityMultiplier = Math.max(0.10D, Math.min(1.0D, instance.spaceGravityMultiplier));
	}

	public static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			Files.writeString(CONFIG_PATH, GSON.toJson(instance), StandardCharsets.UTF_8);
		} catch (IOException ex) {
			IndustrialReNew.LOGGER.warn("Failed to save ir_space.json: {}", ex.getMessage());
		}
	}
}
