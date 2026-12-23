package com.felgyle.ir.space;

import com.felgyle.ir.IndustrialReNew;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;

/**
 * Resource keys and chunk-generator codec registration for the bSpace dimension (ir:space).
 */
public final class SpaceDimensions {
	public static final ResourceKey<Level> SPACE_LEVEL = ResourceKey.create(Registries.DIMENSION, IndustrialReNew.id("space"));
	public static final ResourceKey<DimensionType> SPACE_DIM_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, IndustrialReNew.id("space"));
	public static final ResourceKey<Biome> SPACE_BIOME = ResourceKey.create(Registries.BIOME, IndustrialReNew.id("space"));
	public static final int SPAWN_Y = 129;

	private SpaceDimensions() {
	}

	public static boolean isSpace(final Level level) {
		return level != null && level.dimension().equals(SPACE_LEVEL);
	}

	public static void register() {
		Registry.register(BuiltInRegistries.BIOME_SOURCE, IndustrialReNew.id("space"), SpaceBiomeSource.CODEC);
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, IndustrialReNew.id("space"), SpaceChunkGenerator.CODEC);
	}
}
