package com.felgyle.ir.world.entity;

import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.Nullable;

/**
 * Envelope Charred Pigeon: fire-immune Nether courier pigeon with smoldering ember particles and custom sounds.
 */
public class CharredPigeonEntity extends PigeonEntity {
	public CharredPigeonEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
		this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
		this.setPathfindingMalus(PathType.FIRE, 0.0F);
		this.setPathfindingMalus(PathType.LAVA, 0.0F);
	}

	public static boolean checkCharredSpawnRules(
		final EntityType<CharredPigeonEntity> type,
		final LevelAccessor level,
		final EntitySpawnReason reason,
		final BlockPos pos,
		final RandomSource random
	) {
		return !level.getBlockState(pos.below()).isAir();
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide() && (this.tickCount % 7) == 0) {
			this.level().addParticle(
				ParticleTypes.SMOKE,
				this.getX() + (this.random.nextDouble() - 0.5D) * 0.3D,
				this.getY() + 0.25D,
				this.getZ() + (this.random.nextDouble() - 0.5D) * 0.3D,
				0.0D, 0.02D, 0.0D
			);
		}
	}

	@Override
	public SpawnGroupData finalizeSpawn(
		final ServerLevelAccessor level,
		final DifficultyInstance difficulty,
		final EntitySpawnReason reason,
		final @Nullable SpawnGroupData spawnGroupData
	) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnGroupData);
		this.setVariant(6);
		return data;
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner) {
		return ModEntities.CHARRED_PIGEON.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	protected SoundEvent getFlySound() {
		return ModSounds.CHARRED_PIGEON_FLY;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return ModSounds.CHARRED_PIGEON_AMBIENT;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(final DamageSource source) {
		return ModSounds.CHARRED_PIGEON_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return ModSounds.CHARRED_PIGEON_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(ModSounds.CHARRED_PIGEON_STEP, 0.15F, 1.0F);
	}
}
