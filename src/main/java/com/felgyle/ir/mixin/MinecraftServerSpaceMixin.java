package com.felgyle.ir.mixin;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.space.BiomeDomeBuilder;
import com.felgyle.ir.space.SpaceChunkGenerator;
import com.felgyle.ir.space.SpaceDimensions;
import com.felgyle.ir.space.SpaceManager;
import com.felgyle.ir.space.SpaceServerAccess;
import com.google.common.collect.ImmutableList;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ensures ir:space (bSpace + ALL-biome Glass Biodomes) is always initialized in new worlds,
 * pre-existing saves, and GameTestServer — and supports safe runtime wipes (/spaces space wipe).
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerSpaceMixin implements SpaceServerAccess {
	@Shadow
	@Final
	protected LevelStorageSource.LevelStorageAccess storageSource;

	@Shadow
	@Final
	private LayeredRegistryAccess<RegistryLayer> registries;

	@Shadow
	@Final
	private Map<ResourceKey<Level>, ServerLevel> levels;

	@Shadow
	@Final
	private WorldGenSettings worldGenSettings;

	@Shadow
	@Final
	private Executor executor;

	@Shadow
	@Final
	protected WorldData worldData;

	@Shadow
	public abstract int getAbsoluteMaxWorldSize();

	@Shadow
	public abstract PlayerList getPlayerList();

	@Inject(method = "createLevels", at = @At("TAIL"))
	private void ir$ensureSpaceDimensionLoaded(final CallbackInfo ci) {
		MinecraftServer self = (MinecraftServer) (Object) this;
		SpaceManager.loadMetaFromWorldRoot(self.getWorldPath(LevelResource.ROOT));
		long worldSeed = this.worldGenSettings.options().seed();
		long worldSalt = SpaceManager.getGenerationNonce();
		RegistryAccess.Frozen access = this.registries.compositeAccess();
		List<Holder<Biome>> allBiomes = BiomeDomeBuilder.collectAllBiomes(access);

		ServerLevel existing = this.levels.get(SpaceDimensions.SPACE_LEVEL);
		if (existing != null) {
			if (existing.getChunkSource().getGenerator() instanceof SpaceChunkGenerator gen) {
				gen.configureDomes(access, allBiomes, worldSeed, worldSalt);
			}
			return;
		}
		this.ir$createFreshSpaceLevel(allBiomes, worldSeed, worldSalt);
	}

	private ServerLevel ir$createFreshSpaceLevel(final List<Holder<Biome>> allBiomes, final long worldSeed, final long worldSalt) {
		RegistryAccess.Frozen access = this.registries.compositeAccess();
		Optional<Holder.Reference<DimensionType>> dimTypeOpt = access.lookupOrThrow(Registries.DIMENSION_TYPE).get(SpaceDimensions.SPACE_DIM_TYPE);
		Optional<Holder.Reference<Biome>> biomeOpt = access.lookupOrThrow(Registries.BIOME).get(SpaceDimensions.SPACE_BIOME);
		if (dimTypeOpt.isEmpty() || biomeOpt.isEmpty()) {
			IndustrialReNew.LOGGER.warn("Skipping dynamic ir:space creation: missing dimension_type or biome registry entry");
			return null;
		}
		SpaceChunkGenerator generator = new SpaceChunkGenerator(biomeOpt.get());
		generator.configureDomes(access, allBiomes, worldSeed, worldSalt);
		LevelStem spaceStem = new LevelStem(dimTypeOpt.get(), generator);
		ServerLevelData overworldData = this.worldData.overworldData();
		DerivedLevelData derivedData = new DerivedLevelData(this.worldData, overworldData);
		long obfuscatedSeed = BiomeManager.obfuscateSeed(worldSeed);
		ServerLevel spaceLevel = new ServerLevel(
			(MinecraftServer) (Object) this,
			this.executor,
			this.storageSource,
			derivedData,
			SpaceDimensions.SPACE_LEVEL,
			spaceStem,
			this.worldData.isDebugWorld(),
			obfuscatedSeed,
			ImmutableList.of(),
			false
		);
		this.levels.put(SpaceDimensions.SPACE_LEVEL, spaceLevel);
		spaceLevel.getWorldBorder().setAbsoluteMaxSize(this.getAbsoluteMaxWorldSize());
		this.getPlayerList().addWorldborderListener(spaceLevel);
		IndustrialReNew.LOGGER.info("Loaded ir:space (bSpace + {} biome domes, salt={})", allBiomes.size(), worldSalt);
		return spaceLevel;
	}

	@Override
	public boolean ir$rebuildSpaceLevel(final long newWorldSalt) {
		ServerLevel oldLevel = this.levels.remove(SpaceDimensions.SPACE_LEVEL);
		if (oldLevel != null) {
			try {
				oldLevel.close();
			} catch (IOException ex) {
				IndustrialReNew.LOGGER.warn("Error closing old ir:space level during wipe: {}", ex.getMessage());
			}
		}

		// Delete saved region/entities/poi directories for ir:space cleanly so chunks regenerate fresh
		Path dimPath = this.storageSource.getDimensionPath(SpaceDimensions.SPACE_LEVEL);
		for (String sub : new String[]{"region", "entities", "poi"}) {
			deleteRecursively(dimPath.resolve(sub));
		}

		RegistryAccess.Frozen access = this.registries.compositeAccess();
		List<Holder<Biome>> allBiomes = BiomeDomeBuilder.collectAllBiomes(access);
		long worldSeed = this.worldGenSettings.options().seed();
		ServerLevel fresh = this.ir$createFreshSpaceLevel(allBiomes, worldSeed, newWorldSalt);
		if (fresh == null) {
			return false;
		}
		SpaceChunkGenerator.ensureStarterPlatform(fresh);
		return true;
	}

	private static void deleteRecursively(final Path dir) {
		if (!Files.exists(dir)) {
			return;
		}
		try (Stream<Path> walk = Files.walk(dir)) {
			walk.sorted(Comparator.reverseOrder()).forEach(path -> {
				try {
					Files.deleteIfExists(path);
				} catch (IOException ex) {
					IndustrialReNew.LOGGER.warn("Failed to delete {} during ir:space wipe: {}", path, ex.getMessage());
				}
			});
		} catch (IOException ex) {
			IndustrialReNew.LOGGER.warn("Failed to traverse {} during ir:space wipe: {}", dir, ex.getMessage());
		}
	}
}
