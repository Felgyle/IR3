package com.felgyle.ir.space;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.LevelTickAccess;
import org.jspecify.annotations.Nullable;

/**
 * WorldGenLevel wrapper scoped strictly to the interior of a Glass Biome Sphere.
 * - Clips all feature/structure block placements to inside the glass shell (dist <= radius - 1.45)
 *   and outside the starter station protection zone so glass shells stay intact and nothing leaks into space.
 * - Computes interior heightmaps skipping the outer glass roof and space_light_* blocks so real vanilla
 *   and modded PlacedFeatures (trees, flora, coral, kelp, seagrass, structures) land cleanly on interior terrain.
 * - Exposes the dome's actual waterLevel via getSeaLevel().
 */
public final class DomeBoundedWorldGenLevel implements WorldGenLevel {
	private final WorldGenLevel delegate;
	private final BiomeDomeBuilder.DomeSpec dome;
	private final double maxInteriorRadiusSq;

	public DomeBoundedWorldGenLevel(final WorldGenLevel delegate, final BiomeDomeBuilder.DomeSpec dome) {
		this.delegate = delegate;
		this.dome = dome;
		double innerLimit = Math.max(2.0D, dome.radius() - 1.45D);
		this.maxInteriorRadiusSq = innerLimit * innerLimit;
	}

	public boolean isInsideWritableInterior(final BlockPos pos) {
		int x = pos.getX();
		int y = pos.getY();
		int z = pos.getZ();
		if (y <= this.delegate.getMinY() + 1 || y >= this.delegate.getMaxY() - 1) {
			return false;
		}
		// Never overwrite the starter station at (0, 128, 0)
		if (Math.abs(x) <= 5 && Math.abs(z) <= 5 && y >= SpaceDimensions.SPAWN_Y - 2 && y <= SpaceDimensions.SPAWN_Y + 6) {
			return false;
		}
		double dx = x - this.dome.cx();
		double dy = y - this.dome.cy();
		double dz = z - this.dome.cz();
		return dx * dx + dy * dy + dz * dz <= this.maxInteriorRadiusSq;
	}

	@Override
	public long getSeed() {
		return this.delegate.getSeed();
	}

	@Override
	public boolean ensureCanWrite(final BlockPos pos) {
		return this.isInsideWritableInterior(pos) && this.delegate.ensureCanWrite(pos);
	}

	@Override
	public void setCurrentlyGenerating(final @Nullable Supplier<String> currentlyGenerating) {
		this.delegate.setCurrentlyGenerating(currentlyGenerating);
	}

	@Override
	public boolean setBlock(final BlockPos pos, final BlockState state, final int flags, final int recursionLeft) {
		if (!this.isInsideWritableInterior(pos)) {
			return false;
		}
		// Never allow vanilla light blocks or bedrock to overwrite sphere interiors
		if (state.is(Blocks.LIGHT) || state.is(Blocks.BEDROCK)) {
			return false;
		}
		return this.delegate.setBlock(pos, state, flags, recursionLeft);
	}

	@Override
	public boolean removeBlock(final BlockPos pos, final boolean isMoving) {
		if (!this.isInsideWritableInterior(pos)) {
			return false;
		}
		return this.delegate.removeBlock(pos, isMoving);
	}

	@Override
	public boolean destroyBlock(final BlockPos pos, final boolean dropBlock, final @Nullable Entity entity, final int recursionLeft) {
		if (!this.isInsideWritableInterior(pos)) {
			return false;
		}
		return this.delegate.destroyBlock(pos, dropBlock, entity, recursionLeft);
	}

	@Override
	public boolean addFreshEntity(final Entity entity) {
		BlockPos pos = entity.blockPosition();
		if (!this.isInsideWritableInterior(pos)) {
			return false;
		}
		return this.delegate.addFreshEntity(entity);
	}

	@Override
	public int getHeight(final Heightmap.Types type, final int x, final int z) {
		double dx = x - this.dome.cx();
		double dz = z - this.dome.cz();
		double maxR = this.dome.radius() - 1.5D;
		double remSq = maxR * maxR - (dx * dx + dz * dz);
		if (remSq <= 0.0D) {
			return this.delegate.getMinY();
		}
		int halfH = (int) Math.floor(Math.sqrt(remSq));
		int topY = Math.min(this.delegate.getMaxY() - 2, this.dome.cy() + halfH);
		int botY = Math.max(this.delegate.getMinY() + 2, this.dome.cy() - halfH);
		Predicate<BlockState> predicate = type.isOpaque();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int y = topY; y >= botY; y--) {
			cursor.set(x, y, z);
			BlockState state = this.delegate.getBlockState(cursor);
			if (state.isAir() || SpaceLightBlock.isSpaceLightState(state) || state.is(Blocks.GLASS)) {
				continue;
			}
			if (predicate.test(state)) {
				return y + 1;
			}
		}
		return botY;
	}

	@Override
	public int getSeaLevel() {
		return this.dome.waterLevel();
	}

	@Override
	public ServerLevel getLevel() {
		return this.delegate.getLevel();
	}

	@Override
	public DifficultyInstance getCurrentDifficultyAt(final BlockPos pos) {
		return this.delegate.getCurrentDifficultyAt(pos);
	}

	@Override
	public long nextSubTickCount() {
		return this.delegate.nextSubTickCount();
	}

	@Override
	public LevelData getLevelData() {
		return this.delegate.getLevelData();
	}

	@Override
	public @Nullable MinecraftServer getServer() {
		return this.delegate.getServer();
	}

	@Override
	public ChunkSource getChunkSource() {
		return this.delegate.getChunkSource();
	}

	@Override
	public RandomSource getRandom() {
		return this.delegate.getRandom();
	}

	@Override
	public void playSound(
		final @Nullable Entity entity,
		final BlockPos pos,
		final SoundEvent sound,
		final SoundSource source,
		final float volume,
		final float pitch
	) {
		this.delegate.playSound(entity, pos, sound, source, volume, pitch);
	}

	@Override
	public void addParticle(
		final ParticleOptions options,
		final double x,
		final double y,
		final double z,
		final double xd,
		final double yd,
		final double zd
	) {
		this.delegate.addParticle(options, x, y, z, xd, yd, zd);
	}

	@Override
	public void levelEvent(final @Nullable Entity entity, final int type, final BlockPos pos, final int data) {
		this.delegate.levelEvent(entity, type, pos, data);
	}

	@Override
	public void gameEvent(final Holder<GameEvent> event, final Vec3 pos, final GameEvent.Context context) {
		this.delegate.gameEvent(event, pos, context);
	}

	@Override
	public @Nullable ChunkAccess getChunk(final int x, final int z, final ChunkStatus status, final boolean load) {
		return this.delegate.getChunk(x, z, status, load);
	}

	@Override
	public boolean hasChunk(final int x, final int z) {
		return this.delegate.hasChunk(x, z);
	}

	@Override
	public int getSkyDarken() {
		return this.delegate.getSkyDarken();
	}

	@Override
	public BiomeManager getBiomeManager() {
		return this.delegate.getBiomeManager();
	}

	@Override
	public Holder<Biome> getUncachedNoiseBiome(final int qx, final int qy, final int qz) {
		return this.delegate.getUncachedNoiseBiome(qx, qy, qz);
	}

	@Override
	public boolean isClientSide() {
		return this.delegate.isClientSide();
	}

	@Override
	public DimensionType dimensionType() {
		return this.delegate.dimensionType();
	}

	@Override
	public RegistryAccess registryAccess() {
		return this.delegate.registryAccess();
	}

	@Override
	public FeatureFlagSet enabledFeatures() {
		return this.delegate.enabledFeatures();
	}

	@Override
	public EnvironmentAttributeReader environmentAttributes() {
		return this.delegate.environmentAttributes();
	}

	@Override
	public LevelLightEngine getLightEngine() {
		return this.delegate.getLightEngine();
	}

	@Override
	public WorldBorder getWorldBorder() {
		return this.delegate.getWorldBorder();
	}

	@Override
	public @Nullable BlockGetter getChunkForCollisions(final int chunkX, final int chunkZ) {
		return this.delegate.getChunkForCollisions(chunkX, chunkZ);
	}

	@Override
	public List<VoxelShape> getEntityCollisions(final @Nullable Entity entity, final AABB box) {
		return this.delegate.getEntityCollisions(entity, box);
	}

	@Override
	public List<Entity> getEntities(final @Nullable Entity except, final AABB box, final Predicate<? super Entity> predicate) {
		return this.delegate.getEntities(except, box, predicate);
	}

	@Override
	public <T extends Entity> List<T> getEntities(final EntityTypeTest<Entity, T> test, final AABB box, final Predicate<? super T> predicate) {
		return this.delegate.getEntities(test, box, predicate);
	}

	@Override
	public List<? extends Player> players() {
		return this.delegate.players();
	}

	@Override
	public @Nullable BlockEntity getBlockEntity(final BlockPos pos) {
		return this.delegate.getBlockEntity(pos);
	}

	@Override
	public BlockState getBlockState(final BlockPos pos) {
		return this.delegate.getBlockState(pos);
	}

	@Override
	public FluidState getFluidState(final BlockPos pos) {
		return this.delegate.getFluidState(pos);
	}

	@Override
	public LevelTickAccess<Block> getBlockTicks() {
		return this.delegate.getBlockTicks();
	}

	@Override
	public LevelTickAccess<Fluid> getFluidTicks() {
		return this.delegate.getFluidTicks();
	}

	@Override
	public int getMinY() {
		return this.delegate.getMinY();
	}

	@Override
	public int getHeight() {
		return this.delegate.getHeight();
	}

	@Override
	public boolean isStateAtPosition(final BlockPos pos, final Predicate<BlockState> predicate) {
		return this.delegate.isStateAtPosition(pos, predicate);
	}

	@Override
	public boolean isFluidAtPosition(final BlockPos pos, final Predicate<FluidState> predicate) {
		return this.delegate.isFluidAtPosition(pos, predicate);
	}

	@Override
	public BlockPos getHeightmapPos(final Heightmap.Types type, final BlockPos pos) {
		return new BlockPos(pos.getX(), this.getHeight(type, pos.getX(), pos.getZ()), pos.getZ());
	}

	@Override
	public <T extends BlockEntity> java.util.Optional<T> getBlockEntity(
		final BlockPos pos,
		final net.minecraft.world.level.block.entity.BlockEntityType<T> type
	) {
		return this.delegate.getBlockEntity(pos, type);
	}
}
