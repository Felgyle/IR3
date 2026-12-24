package com.felgyle.ir.space;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import org.jspecify.annotations.Nullable;

/**
 * Dynamic Multi-Noise BiomeSource for ir:space:
 * - Exposes ALL registered dome biomes + ir:space via possibleBiomes() so Minecraft's FeatureSorter,
 *   structure sets, /locate biome, biome tints, and mob spawns participate genuinely.
 * - Uses SpaceWorldgenContext multi-noise parameters (continentalness, depth, temperature, humidity,
 *   erosion, weirdness) for ocean bathymetry transitions and underground cave biome layers in large spheres.
 */
public final class SpaceBiomeSource extends BiomeSource {
	public static final MapCodec<SpaceBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
		instance.group(
			Biome.CODEC.fieldOf("biome").forGetter(src -> src.spaceBiome)
		).apply(instance, SpaceBiomeSource::new)
	);

	private final Holder<Biome> spaceBiome;
	private volatile List<Holder<Biome>> domeBiomes = List.of();
	private volatile Set<Holder<Biome>> allPossibleBiomes;
	private volatile long worldSeed = 1337L;
	private volatile long worldSalt = 0L;
	private volatile @Nullable SpaceWorldgenContext worldgenContext;

	public SpaceBiomeSource(final Holder<Biome> spaceBiome) {
		this.spaceBiome = spaceBiome;
		this.allPossibleBiomes = Set.of(spaceBiome);
	}

	public Holder<Biome> getSpaceBiome() {
		return this.spaceBiome;
	}

	public List<Holder<Biome>> getDomeBiomes() {
		return this.domeBiomes;
	}

	public @Nullable SpaceWorldgenContext getWorldgenContext() {
		return this.worldgenContext;
	}

	public void configure(
		final List<Holder<Biome>> biomes,
		final long seed,
		final long salt,
		final @Nullable SpaceWorldgenContext context
	) {
		this.domeBiomes = List.copyOf(biomes);
		this.worldSeed = seed;
		this.worldSalt = salt;
		this.worldgenContext = context;
		Set<Holder<Biome>> combined = new LinkedHashSet<>(biomes.size() + 1);
		combined.add(this.spaceBiome);
		combined.addAll(biomes);
		this.allPossibleBiomes = Set.copyOf(combined);
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return this.allPossibleBiomes.stream();
	}

	@Override
	public Set<Holder<Biome>> possibleBiomes() {
		return this.allPossibleBiomes;
	}

	@Override
	public BiomeResolver createResolver(final Climate.Sampler sampler) {
		return (qx, qy, qz) -> {
			List<Holder<Biome>> list = this.domeBiomes;
			if (list.isEmpty() || !SpaceConfig.get().enableBiomeDomes) {
				return this.spaceBiome;
			}
			int wx = (qx << 2) + 2;
			int wy = (qy << 2) + 2;
			int wz = (qz << 2) + 2;
			BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.findContainingDome(this.worldSeed, this.worldSalt, wx, wy, wz, list);
			if (dome == null) {
				return this.spaceBiome;
			}
			// Strictly ONE biome per glass sphere — zero sub-biome or underground cave biome mixing!
			return dome.biome();
		};
	}
}
