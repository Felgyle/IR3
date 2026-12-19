package com.okoro4ok.ir.world.entity;

import com.okoro4ok.ir.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.Nullable;

/**
 * Tropical flying toucan that perches cleanly on trees and flaps between jungle canopies.
 */
public class ToucanEntity extends AbstractCritterEntity {
	public final AnimationState flyAnimationState = new AnimationState();
	private float prevFlyAmount;
	private float flyAmount;

	public ToucanEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
		this.moveControl = new FlyingMoveControl(this, 12, false);
		this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1.0F);
		this.setPathfindingMalus(PathType.FIRE, -1.0F);
		this.setPathfindingMalus(PathType.WATER, -1.0F);
	}

	public static boolean checkToucanSpawnRules(
		final EntityType<ToucanEntity> type,
		final LevelAccessor level,
		final EntitySpawnReason reason,
		final BlockPos pos,
		final RandomSource random
	) {
		return level.getBlockState(pos.below()).is(BlockTags.PARROTS_SPAWNABLE_ON)
			&& Animal.isBrightEnoughToSpawn(level, pos);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 8.0D)
			.add(Attributes.FLYING_SPEED, 0.50D)
			.add(Attributes.MOVEMENT_SPEED, 0.24D);
	}

	@Override
	protected PathNavigation createNavigation(final Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		return navigation;
	}

	@Override
	protected Goal createMoveGoal() {
		return new WaterAvoidingRandomFlyingGoal(this, 1.0D);
	}

	public boolean isFlying() {
		return !this.onGround();
	}

	@Override
	protected boolean shouldPlayIdleAnimation() {
		return !this.isFlying() && !this.walkAnimation.isMoving();
	}

	@Override
	protected void updateAnimationStates() {
		super.updateAnimationStates();
		boolean flying = this.isFlying();
		this.flyAnimationState.animateWhen(flying, this.tickCount);
		this.prevFlyAmount = this.flyAmount;
		float target = flying ? 1.0F : 0.0F;
		this.flyAmount = Mth.clamp(this.flyAmount + Mth.clamp(target - this.flyAmount, -0.22F, 0.22F), 0.0F, 1.0F);
	}

	public float getFlyAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevFlyAmount, this.flyAmount);
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageMultiplier, final DamageSource source) {
		return false;
	}

	@Override
	protected void checkFallDamage(final double y, final boolean onGround, final BlockState state, final BlockPos pos) {
	}

	@Override
	public boolean isFood(final ItemStack stack) {
		return stack.is(Items.APPLE);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob otherParent) {
		return ModEntities.TOUCAN.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.PARROT_AMBIENT;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.PARROT_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return SoundEvents.PARROT_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.PARROT_STEP, 0.15F, 1.0F);
	}

	@Override
	public float getVoicePitch() {
		return 0.80F + (this.random.nextFloat() - 0.5F) * 0.16F;
	}
}
