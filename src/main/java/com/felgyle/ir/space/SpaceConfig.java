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
 * Tunable configuration ported from bSpace-v2.4 (config.yml, ids.yml, planets.yml).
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
	public int domeGridChunks = 8;
	public int domeRadiusMin = 18;
	public int domeRadiusMax = 24;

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
		instance.domeGridChunks = Math.max(4, Math.min(16, instance.domeGridChunks));
		instance.domeRadiusMin = Math.max(10, Math.min(24, instance.domeRadiusMin));
		instance.domeRadiusMax = Math.max(instance.domeRadiusMin + 2, Math.min(28, instance.domeRadiusMax));
		instance.maxRoomHeight = Math.max(3, Math.min(12, instance.maxRoomHeight));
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
