package com.felgyle.ir.mixin;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.space.SpaceChunkGenerator;
import com.felgyle.ir.space.SpaceDimensions;
import com.google.common.collect.ImmutableList;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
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
 * Ensures the bSpace dimension (ir:space) is always initialized in new worlds,
 * pre-existing saves created before installing this update, and GameTestServer.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerSpaceMixin {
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
		if (this.levels.containsKey(SpaceDimensions.SPACE_LEVEL)) {
			return;
		}
		RegistryAccess.Frozen access = this.registries.compositeAccess();
		Optional<Holder.Reference<DimensionType>> dimTypeOpt = access.lookupOrThrow(Registries.DIMENSION_TYPE).get(SpaceDimensions.SPACE_DIM_TYPE);
		Optional<Holder.Reference<Biome>> biomeOpt = access.lookupOrThrow(Registries.BIOME).get(SpaceDimensions.SPACE_BIOME);
		if (dimTypeOpt.isEmpty() || biomeOpt.isEmpty()) {
			IndustrialReNew.LOGGER.warn("Skipping dynamic ir:space creation: missing dimension_type or biome registry entry");
			return;
		}
		LevelStem spaceStem = new LevelStem(dimTypeOpt.get(), new SpaceChunkGenerator(biomeOpt.get()));
		ServerLevelData overworldData = this.worldData.overworldData();
		DerivedLevelData derivedData = new DerivedLevelData(this.worldData, overworldData);
		long obfuscatedSeed = BiomeManager.obfuscateSeed(this.worldGenSettings.options().seed());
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
		IndustrialReNew.LOGGER.info("Loaded ir:space (bSpace dimension) dynamically");
	}
}
