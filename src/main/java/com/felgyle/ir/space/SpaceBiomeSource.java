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
			SpaceWorldgenContext ctx = this.worldgenContext;
			if (ctx == null) {
				return dome.biome();
			}

			// Ocean spheres: genuine multi-noise ocean sub-biome resolution (continentalness, temperature, depth, erosion)
			if (BiomeDomeBuilder.isOceanFamily(dome.family()) && dome.showcase()) {
				return ctx.resolveOceanBiome(dome, wx, wy, wz);
			}

			// Large showcase terrestrial spheres: deep underground transitions naturally to real cave biomes via depth multi-noise
			// Never inject underground cave biomes into Pale Garden or Mushroom Fields (prevents Lush Caves / Azalea contamination!).
			if (
				SpaceConfig.get().enableUndergroundCavesInLargeDomes
				&& dome.showcase()
				&& dome.family() != BiomeDomeBuilder.Family.PALE_GARDEN
				&& dome.family() != BiomeDomeBuilder.Family.MUSHROOM
				&& !BiomeDomeBuilder.isCaveFamily(dome.family())
				&& !BiomeDomeBuilder.isOceanFamily(dome.family())
				&& !BiomeDomeBuilder.isNetherOrEndFamily(dome.family())
			) {
				int approxSurface = BiomeDomeBuilder.estimateTerrainSurfaceY(dome, ctx, wx, wz);
				int blocksBelowSurface = approxSurface - wy;
				if (blocksBelowSurface >= 10) {
					float depthNorm = Math.min(1.0F, 0.25F + (blocksBelowSurface - 10) / Math.max(10.0F, dome.radius() * 0.65F));
					Holder<Biome> caveBiome = ctx.resolveUndergroundCaveBiome(dome, wx, wy, wz, depthNorm);
					if (caveBiome != null) {
						return caveBiome;
					}
				}
			}

			return dome.biome();
		};
	}
}
