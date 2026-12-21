package com.felgyle.ir.world.entity;

import com.felgyle.ir.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Envelope Night/Cave Courier Bat: wears a tiny mail backpack and delivers mail at night or underground!
 */
public class CourierBatEntity extends Mob {
	private int flightTicks = 70;

	public CourierBatEntity(final EntityType<? extends Mob> entityType, final Level level) {
		super(entityType, level);
		this.setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 6.0D)
			.add(Attributes.FLYING_SPEED, 0.60D)
			.add(Attributes.MOVEMENT_SPEED, 0.30D);
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageMultiplier, final DamageSource source) {
		return false;
	}

	@Override
	protected void checkFallDamage(final double y, final boolean onGround, final BlockState state, final BlockPos pos) {
		this.resetFallDistance();
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide()) {
			if ((this.tickCount & 3) == 0) {
				this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 0.0D, -0.02D, 0.0D);
			}
			return;
		}
		this.flightTicks--;
		double angle = this.tickCount * 0.22D;
		this.setDeltaMovement(Math.cos(angle) * 0.28D, 0.22D, Math.sin(angle) * 0.28D);
		if (this.flightTicks <= 0) {
			this.discard();
		}
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("FlightTicks", this.flightTicks);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.flightTicks = input.getIntOr("FlightTicks", 70);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.BAT_AMBIENT;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.BAT_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return SoundEvents.BAT_DEATH;
	}
}
