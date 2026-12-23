package com.felgyle.ir.space;

import com.felgyle.ir.IndustrialReNew;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jspecify.annotations.Nullable;

/**
 * Holds authentic Minecraft NoiseGeneratorSettings / RandomState / NormalNoise samplers,
 * real WorldCarver holders, and real Multi-Noise Climate.ParameterList tables for oceans and caves
 * inside ir:space biome spheres.
 */
public final class SpaceWorldgenContext {
	public static final ResourceKey<WorldCarver> SPACE_DOME_CAVE_CARVER = ResourceKey.create(
		Registries.CARVER,
		IndustrialReNew.id("space_dome_cave")
	);
	public static final ResourceKey<WorldCarver> SPACE_DOME_CANYON_CARVER = ResourceKey.create(
		Registries.CARVER,
		IndustrialReNew.id("space_dome_canyon")
	);

	public static final TagKey<Biome> SPACE_OCEAN_BIOMES = TagKey.create(
		Registries.BIOME,
		IndustrialReNew.id("space_ocean_biomes")
	);
	public static final TagKey<Biome> SPACE_CAVE_BIOMES = TagKey.create(
		Registries.BIOME,
		IndustrialReNew.id("space_cave_biomes")
	);
	public static final TagKey<Biome> SPACE_SHOWCASE_BIOMES = TagKey.create(
		Registries.BIOME,
		IndustrialReNew.id("space_showcase_biomes")
	);
	public static final TagKey<Structure> SPACE_DOME_ALLOWED_STRUCTURES = TagKey.create(
		Registries.STRUCTURE,
		IndustrialReNew.id("space_dome_allowed")
	);

	private final long effectiveSeed;
	private final RandomState randomState;
	private final @Nullable Holder<NoiseGeneratorSettings> noiseSettings;

	// Real Minecraft NormalNoise instances from RandomState
	private final Noise continentalnessNoise;
	private final Noise erosionNoise;
	private final Noise ridgeNoise;
	private final Noise temperatureNoise;
	private final Noise vegetationNoise;
	private final Noise surfaceNoise;
	private final Noise surfaceSecondaryNoise;
	private final Noise clayBandsOffsetNoise;
	private final Noise caveCheeseNoise;
	private final Noise caveEntranceNoise;
	private final Noise spaghetti1Noise;
	private final Noise spaghetti2Noise;
	private final Noise aquiferFloodednessNoise;
	private final Noise aquiferLavaNoise;
	private final Noise aquiferBarrierNoise;
	private final Noise icebergSurfaceNoise;

	// Real registered WorldCarvers from datapack / vanilla
	private final List<Holder<WorldCarver>> spaceCaveCarvers;

	// Real Multi-Noise Climate ParameterLists for Oceans & Caves
	private final Climate.@Nullable ParameterList<Holder<Biome>> oceanMultiNoise;
	private final Climate.@Nullable ParameterList<Holder<Biome>> caveMultiNoise;

	private SpaceWorldgenContext(
		final long effectiveSeed,
		final RandomState randomState,
		final @Nullable Holder<NoiseGeneratorSettings> noiseSettings,
		final List<Holder<WorldCarver>> spaceCaveCarvers,
		final Climate.@Nullable ParameterList<Holder<Biome>> oceanMultiNoise,
		final Climate.@Nullable ParameterList<Holder<Biome>> caveMultiNoise
	) {
		this.effectiveSeed = effectiveSeed;
		this.randomState = randomState;
		this.noiseSettings = noiseSettings;
		this.continentalnessNoise = randomState.getOrCreateNoise(Noises.CONTINENTALNESS);
		this.erosionNoise = randomState.getOrCreateNoise(Noises.EROSION);
		this.ridgeNoise = randomState.getOrCreateNoise(Noises.RIDGE);
		this.temperatureNoise = randomState.getOrCreateNoise(Noises.TEMPERATURE);
		this.vegetationNoise = randomState.getOrCreateNoise(Noises.VEGETATION);
		this.surfaceNoise = randomState.getOrCreateNoise(Noises.SURFACE);
		this.surfaceSecondaryNoise = randomState.getOrCreateNoise(Noises.SURFACE_SECONDARY);
		this.clayBandsOffsetNoise = randomState.getOrCreateNoise(Noises.CLAY_BANDS_OFFSET);
		this.caveCheeseNoise = randomState.getOrCreateNoise(Noises.CAVE_CHEESE);
		this.caveEntranceNoise = randomState.getOrCreateNoise(Noises.CAVE_ENTRANCE);
		this.spaghetti1Noise = randomState.getOrCreateNoise(Noises.SPAGHETTI_3D_1);
		this.spaghetti2Noise = randomState.getOrCreateNoise(Noises.SPAGHETTI_3D_2);
		this.aquiferFloodednessNoise = randomState.getOrCreateNoise(Noises.AQUIFER_FLUID_LEVEL_FLOODEDNESS);
		this.aquiferLavaNoise = randomState.getOrCreateNoise(Noises.AQUIFER_LAVA);
		this.aquiferBarrierNoise = randomState.getOrCreateNoise(Noises.AQUIFER_BARRIER);
		this.icebergSurfaceNoise = randomState.getOrCreateNoise(Noises.ICEBERG_SURFACE);
		this.spaceCaveCarvers = List.copyOf(spaceCaveCarvers);
		this.oceanMultiNoise = oceanMultiNoise;
		this.caveMultiNoise = caveMultiNoise;
	}

	public static @Nullable SpaceWorldgenContext create(
		final RegistryAccess access,
		final long worldSeed,
		final long worldSalt
	) {
		try {
			long effectiveSeed = worldSeed ^ worldSalt;
			HolderGetter<NormalNoise> noiseLookup = access.lookupOrThrow(Registries.NOISE);
			HolderLookup.RegistryLookup<NoiseGeneratorSettings> settingsLookup = access.lookupOrThrow(Registries.NOISE_SETTINGS);
			Optional<Holder.Reference<NoiseGeneratorSettings>> overworldSettingsOpt = settingsLookup.get(NoiseGeneratorSettings.OVERWORLD);
			if (overworldSettingsOpt.isEmpty()) {
				return null;
			}
			Holder<NoiseGeneratorSettings> settingsHolder = overworldSettingsOpt.get();
			RandomState randomState = RandomState.create(noiseLookup, effectiveSeed, settingsHolder.value());

			List<Holder<WorldCarver>> carvers = new ArrayList<>();
			HolderLookup.RegistryLookup<WorldCarver> carverLookup = access.lookupOrThrow(Registries.CARVER);
			carverLookup.get(SPACE_DOME_CAVE_CARVER).ifPresent(carvers::add);
			carverLookup.get(SPACE_DOME_CANYON_CARVER).ifPresent(carvers::add);

			HolderLookup.RegistryLookup<Biome> biomeLookup = access.lookupOrThrow(Registries.BIOME);
			Climate.ParameterList<Holder<Biome>> oceans = buildOceanMultiNoise(biomeLookup);
			Climate.ParameterList<Holder<Biome>> caves = buildCaveMultiNoise(biomeLookup);

			return new SpaceWorldgenContext(effectiveSeed, randomState, settingsHolder, carvers, oceans, caves);
		} catch (RuntimeException ex) {
			IndustrialReNew.LOGGER.warn("Failed to initialize SpaceWorldgenContext from NoiseGeneratorSettings: {}", ex.getMessage());
			return null;
		}
	}

	/**
	 * Builds a genuine Minecraft multi-noise parameter space for ocean biomes
	 * using continentalness (deep ocean vs shallow ocean), temperature (frozen..warm),
	 * humidity, erosion, depth, and weirdness parameters.
	 */
	private static Climate.@Nullable ParameterList<Holder<Biome>> buildOceanMultiNoise(final HolderLookup.RegistryLookup<Biome> biomes) {
		List<Pair<Climate.ParameterPoint, Holder<Biome>>> entries = new ArrayList<>();
		Climate.Parameter fullHumidity = Climate.Parameter.span(-1.0F, 1.0F);
		Climate.Parameter fullErosion = Climate.Parameter.span(-1.0F, 1.0F);
		Climate.Parameter fullWeirdness = Climate.Parameter.span(-1.0F, 1.0F);
		Climate.Parameter surfaceDepth = Climate.Parameter.span(-0.2F, 0.45F);

		Climate.Parameter deepOceanC = Climate.Parameter.span(-1.05F, -0.455F);
		Climate.Parameter shallowOceanC = Climate.Parameter.span(-0.455F, -0.19F);

		Climate.Parameter frozenT = Climate.Parameter.span(-1.0F, -0.45F);
		Climate.Parameter coldT = Climate.Parameter.span(-0.45F, -0.15F);
		Climate.Parameter temperateT = Climate.Parameter.span(-0.15F, 0.20F);
		Climate.Parameter lukewarmT = Climate.Parameter.span(0.20F, 0.55F);
		Climate.Parameter warmT = Climate.Parameter.span(0.55F, 1.0F);

		addParam(entries, biomes, Biomes.DEEP_FROZEN_OCEAN, frozenT, fullHumidity, deepOceanC, fullErosion, surfaceDepth, fullWeirdness, 0.0F);
		addParam(entries, biomes, Biomes.FROZEN_OCEAN, frozenT, fullHumidity, shallowOceanC, fullErosion, surfaceDepth, fullWeirdness, 0.0F);
		addParam(entries, biomes, Biomes.DEEP_COLD_OCEAN, coldT, fullHumidity, deepOceanC, fullErosion, surfaceDepth, fullWeirdness, 0.0F);
		addParam(entries, biomes, Biomes.COLD_OCEAN, coldT, fullHumidity, shallowOceanC, fullErosion, surfaceDepth, fullWeirdness, 0.0F);
		addParam(entries, biomes, Biomes.DEEP_OCEAN, temperateT, fullHumidity, deepOceanC, fullErosion, surfaceDepth, fullWeirdness, 0.0F);
		addParam(entries, biomes, Biomes.OCEAN, temperateT, fullHumidity, shallowOceanC, fullErosion, surfaceDepth, fullWeirdness, 0.0F);
		addParam(entries, biomes, Biomes.DEEP_LUKEWARM_OCEAN, lukewarmT, fullHumidity, deepOceanC, fullErosion, surfaceDepth, fullWeirdness, 0.0F);
		addParam(entries, biomes, Biomes.LUKEWARM_OCEAN, lukewarmT, fullHumidity, shallowOceanC, fullErosion, surfaceDepth, fullWeirdness, 0.0F);
		addParam(entries, biomes, Biomes.WARM_OCEAN, warmT, fullHumidity, Climate.Parameter.span(-1.05F, -0.19F), fullErosion, surfaceDepth, fullWeirdness, 0.0F);

		return entries.isEmpty() ? null : new Climate.ParameterList<>(entries);
	}

	/**
	 * Builds a genuine Minecraft multi-noise parameter space for underground cave biomes
	 * using depth, temperature, humidity (Lush Caves), continentalness (Dripstone Caves), and erosion (Deep Dark).
	 */
	private static Climate.@Nullable ParameterList<Holder<Biome>> buildCaveMultiNoise(final HolderLookup.RegistryLookup<Biome> biomes) {
		List<Pair<Climate.ParameterPoint, Holder<Biome>>> entries = new ArrayList<>();
		Climate.Parameter full = Climate.Parameter.span(-1.0F, 1.0F);

		// Dripstone Caves: mid-to-deep depth, high continentalness
		addParam(
			entries, biomes, Biomes.DRIPSTONE_CAVES,
			full,
			Climate.Parameter.span(-1.0F, 0.45F),
			Climate.Parameter.span(0.15F, 1.0F),
			Climate.Parameter.span(-0.45F, 1.0F),
			Climate.Parameter.span(0.20F, 0.90F),
			full,
			0.0F
		);
		// Lush Caves: mid-to-deep depth, humid climate
		addParam(
			entries, biomes, Biomes.LUSH_CAVES,
			full,
			Climate.Parameter.span(0.20F, 1.0F),
			Climate.Parameter.span(-1.0F, 0.55F),
			Climate.Parameter.span(-0.45F, 1.0F),
			Climate.Parameter.span(0.20F, 0.90F),
			full,
			0.0F
		);
		// NOTE: Deep Dark is intentionally excluded from general underground caves so Sculk ONLY spawns inside deep_dark spheres!

		return entries.isEmpty() ? null : new Climate.ParameterList<>(entries);
	}

	private static void addParam(
		final List<Pair<Climate.ParameterPoint, Holder<Biome>>> out,
		final HolderLookup.RegistryLookup<Biome> biomes,
		final ResourceKey<Biome> key,
		final Climate.Parameter temp,
		final Climate.Parameter humidity,
		final Climate.Parameter continentalness,
		final Climate.Parameter erosion,
		final Climate.Parameter depth,
		final Climate.Parameter weirdness,
		final float offset
	) {
		biomes.get(key).ifPresent(holder ->
			out.add(Pair.of(Climate.parameters(temp, humidity, continentalness, erosion, depth, weirdness, offset), holder))
		);
	}

	public long effectiveSeed() {
		return this.effectiveSeed;
	}

	public RandomState randomState() {
		return this.randomState;
	}

	public @Nullable Holder<NoiseGeneratorSettings> noiseSettings() {
		return this.noiseSettings;
	}

	public List<Holder<WorldCarver>> spaceCaveCarvers() {
		return this.spaceCaveCarvers;
	}

	// Noise samplers scaled to sphere-appropriate wavelengths (compensating for MC's base_octave -6..-9!)
	public float sampleContinentalness(final double x, final double z) {
		return this.continentalnessNoise.get(x * 8.0D, 0.0D, z * 8.0D);
	}

	public float sampleErosion(final double x, final double z) {
		return this.erosionNoise.get(x * 10.0D, 0.0D, z * 10.0D);
	}

	public float sampleRidge(final double x, final double z) {
		return this.ridgeNoise.get(x * 3.5D, 0.0D, z * 3.5D);
	}

	public float sampleTemperature(final double x, final double z) {
		return this.temperatureNoise.get(x * 6.0D, 0.0D, z * 6.0D);
	}

	public float sampleVegetation(final double x, final double z) {
		return this.vegetationNoise.get(x * 6.0D, 0.0D, z * 6.0D);
	}

	public float sampleSurface(final double x, final double z) {
		return this.surfaceNoise.get(x * 2.2D, 0.0D, z * 2.2D);
	}

	/**
	 * Alias-free smooth low-frequency Minecraft NormalNoise (wavelengths ~16..64 blocks)
	 * for organic river meanders and gently sloping riverbanks without single-block spikes.
	 */
	public float sampleSmoothTerrain(final double x, final double z) {
		return this.surfaceNoise.get(x * 1.0D, 0.0D, z * 1.0D);
	}

	public float sampleSurfaceSecondary(final double x, final double z) {
		return this.surfaceSecondaryNoise.get(x * 4.5D, 0.0D, z * 4.5D);
	}

	public float sampleClayBandsOffset(final double x, final double z) {
		return this.clayBandsOffsetNoise.get(x * 1.8D, 0.0D, z * 1.8D);
	}

	public float sampleIcebergSurface(final double x, final double z) {
		return this.icebergSurfaceNoise.get(x * 2.5D, 0.0D, z * 2.5D);
	}

	public float sampleCaveCheese(final double x, final double y, final double z) {
		return this.caveCheeseNoise.get(x * 8.0D, y * 10.0D, z * 8.0D);
	}

	public float sampleCaveEntrance(final double x, final double y, final double z) {
		return this.caveEntranceNoise.get(x * 5.0D, y * 4.0D, z * 5.0D);
	}

	public float sampleSpaghetti3D(final double x, final double y, final double z) {
		float s1 = Math.abs(this.spaghetti1Noise.get(x * 4.5D, y * 3.5D, z * 4.5D));
		float s2 = Math.abs(this.spaghetti2Noise.get(x * 4.5D, y * 3.5D, z * 4.5D));
		return Math.max(s1, s2);
	}

	public float sampleAquiferFloodedness(final double x, final double y, final double z) {
		return this.aquiferFloodednessNoise.get(x * 4.0D, y * 3.0D, z * 4.0D);
	}

	public float sampleAquiferLava(final double x, final double y, final double z) {
		return this.aquiferLavaNoise.get(x * 4.0D, y * 4.0D, z * 4.0D);
	}

	public float sampleAquiferBarrier(final double x, final double y, final double z) {
		return this.aquiferBarrierNoise.get(x * 4.0D, y * 3.0D, z * 4.0D);
	}

	/**
	 * Resolves the authentic ocean sub-biome inside an ocean sphere via real multi-noise parameters
	 * (continentalness, depth, temperature, humidity, erosion, weirdness).
	 */
	public Holder<Biome> resolveOceanBiome(
		final BiomeDomeBuilder.DomeSpec dome,
		final int wx,
		final int wy,
		final int wz
	) {
		if (this.oceanMultiNoise == null) {
			return dome.biome();
		}
		// Keep non-vanilla modded ocean biomes intact so modded ocean ecosystems display faithfully.
		if (!dome.biomeId().getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
			return dome.biome();
		}
		float baseTemp = switch (dome.family()) {
			case FROZEN_OCEAN -> -0.72F;
			case WARM_OCEAN -> 0.78F;
			default -> {
				String path = dome.biomeId().getPath();
				if (path.contains("cold")) yield -0.30F;
				if (path.contains("lukewarm")) yield 0.36F;
				yield 0.02F;
			}
		};
		double dx = wx - dome.cx();
		double dz = wz - dome.cz();
		double radial = Math.hypot(dx, dz) / Math.max(1.0D, dome.radius());

		// Real multi-noise perturbation anchored to this ocean dome's climate & bathymetry:
		// center basin has deeper continentalness; outer shelf rises toward shallow ocean.
		float contNoise = this.sampleContinentalness(wx, wz) * 0.22F;
		boolean primaryDeep = dome.biomeId().getPath().startsWith("deep_");
		float baseCont = primaryDeep ? -0.64F : -0.36F;
		float radialLift = (float) ((radial - 0.45D) * 0.32D);
		float continentalness = Mth.clamp(baseCont + radialLift + contNoise, -1.0F, -0.20F);

		float temp = Mth.clamp(baseTemp + this.sampleTemperature(wx, wz) * 0.14F, -1.0F, 1.0F);
		float humidity = Mth.clamp(this.sampleVegetation(wx, wz), -1.0F, 1.0F);
		float erosion = Mth.clamp(this.sampleErosion(wx, wz), -1.0F, 1.0F);
		float depth = Mth.clamp((float) (dome.cy() - wy) / Math.max(1.0F, dome.radius()), -0.2F, 0.45F);
		float weirdness = Mth.clamp(this.sampleRidge(wx, wz), -1.0F, 1.0F);

		return this.oceanMultiNoise.findValue(Climate.target(temp, humidity, continentalness, erosion, depth, weirdness));
	}

	/**
	 * Resolves underground cave biomes inside large terrestrial spheres using real multi-noise cave parameters
	 * (depth, humidity, continentalness, erosion).
	 * Lush Caves only appear beneath genuinely humid/temperate Overworld biomes (never Pale Garden, deserts, badlands, or snowy biomes).
	 */
	public @Nullable Holder<Biome> resolveUndergroundCaveBiome(
		final BiomeDomeBuilder.DomeSpec dome,
		final int wx,
		final int wy,
		final int wz,
		final float depthNormalized
	) {
		if (this.caveMultiNoise == null || depthNormalized < 0.25F) {
			return null;
		}
		if (dome.family() == BiomeDomeBuilder.Family.PALE_GARDEN) {
			return null;
		}
		float temp = Mth.clamp(this.sampleTemperature(wx, wz), -1.0F, 1.0F);
		float humidity = Mth.clamp(this.sampleVegetation(wx, wz), -1.0F, 1.0F);
		float continentalness = Mth.clamp(this.sampleContinentalness(wx, wz), -1.0F, 1.0F);
		float erosion = Mth.clamp(this.sampleErosion(wx, wz), -1.0F, 1.0F);
		float weirdness = Mth.clamp(this.sampleRidge(wx, wz), -1.0F, 1.0F);
		Holder<Biome> resolved = this.caveMultiNoise.findValue(Climate.target(temp, humidity, continentalness, erosion, depthNormalized, weirdness));
		if (resolved.is(Biomes.LUSH_CAVES) && !allowsUndergroundLushCaves(dome.family())) {
			// Fall back to dripstone caves for arid/cold/pale/rocky biomes so lush caves & azalea never intrude
			return this.caveMultiNoise.findValue(Climate.target(temp, -0.6F, 0.55F, erosion, depthNormalized, weirdness));
		}
		return resolved;
	}

	private static boolean allowsUndergroundLushCaves(final BiomeDomeBuilder.Family f) {
		return switch (f) {
			case LUSH_CAVES, JUNGLE, BAMBOO_JUNGLE, SWAMP, MANGROVE, FOREST, FLOWER_FOREST, BIRCH, DARK_FOREST, MEADOW -> true;
			default -> false;
		};
	}
}
