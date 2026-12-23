package com.felgyle.ir.space;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * Dynamic BiomeSource for ir:space:
 * Returns each Glass Biodome's authentic Holder<Biome> inside the sphere (real grass/foliage/water tint,
 * F3 biome name, and biome-matched spawns) and ir:space everywhere outside in vacuum.
 */
public final class SpaceBiomeSource extends BiomeSource {
	public static final MapCodec<SpaceBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
		instance.group(
			Biome.CODEC.fieldOf("biome").forGetter(src -> src.spaceBiome)
		).apply(instance, SpaceBiomeSource::new)
	);

	private final Holder<Biome> spaceBiome;
	private volatile List<Holder<Biome>> domeBiomes = List.of();
	private volatile long worldSeed = 1337L;
	private volatile long worldSalt = 0L;

	public SpaceBiomeSource(final Holder<Biome> spaceBiome) {
		this.spaceBiome = spaceBiome;
	}

	public Holder<Biome> getSpaceBiome() {
		return this.spaceBiome;
	}

	public List<Holder<Biome>> getDomeBiomes() {
		return this.domeBiomes;
	}

	public void configure(final List<Holder<Biome>> biomes, final long seed, final long salt) {
		this.domeBiomes = List.copyOf(biomes);
		this.worldSeed = seed;
		this.worldSalt = salt;
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return Stream.of(this.spaceBiome);
	}

	@Override
	public BiomeResolver createResolver(final Climate.Sampler sampler) {
		return (qx, qy, qz) -> {
			List<Holder<Biome>> list = this.domeBiomes;
			if (list.isEmpty() || !SpaceConfig.get().enableBiomeDomes) {
				return this.spaceBiome;
			}
			int wx = qx << 2;
			int wy = qy << 2;
			int wz = qz << 2;
			BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.findContainingDome(this.worldSeed, this.worldSalt, wx, wy, wz, list);
			return dome != null ? dome.biome() : this.spaceBiome;
		};
	}
}
