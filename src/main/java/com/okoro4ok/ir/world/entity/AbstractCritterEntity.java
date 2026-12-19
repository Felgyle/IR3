package com.okoro4ok.ir.world.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Shared base for peaceful ambient critters with client idle animation tracking,
 * standard animal AI, and strict baby parent-following (staying within 4 blocks of a parent).
 */
public abstract class AbstractCritterEntity extends Animal {
	public static final double BABY_MAX_PARENT_DISTANCE = 4.0D;

	public final AnimationState idleAnimationState = new AnimationState();

	protected AbstractCritterEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.45D));
		this.goalSelector.addGoal(2, new StrictFollowParentGoal(this, 1.32D));
		this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
		this.goalSelector.addGoal(3, new TemptGoal(this, 1.15D, this::isFood, false));
		this.goalSelector.addGoal(5, new BabyParentLeashedGoal(this, this.createMoveGoal()));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	protected abstract Goal createMoveGoal();

	protected boolean shouldPlayIdleAnimation() {
		return !this.walkAnimation.isMoving();
	}

	/**
	 * Finds the nearest adult parent of the same species within {@code radius} blocks.
	 */
	public @Nullable Animal findNearestAdultParent(final double radius) {
		List<? extends Animal> adults = this.level().getEntitiesOfClass(
			this.getClass(),
			this.getBoundingBox().inflate(radius, 6.0D, radius),
			other -> other != this && other.isAlive() && !other.isBaby()
		);
		return adults.stream()
			.min(Comparator.comparingDouble(this::distanceToSqr))
			.orElse(null);
	}

	/**
	 * True when this entity is a baby currently near or beyond the 4-block leash radius of its parent.
	 */
	public boolean isBabyTooFarFromParent(final double threshold) {
		if (!this.isBaby()) {
			return false;
		}
		Animal parent = this.findNearestAdultParent(18.0D);
		return parent != null && this.distanceToSqr(parent) > threshold * threshold;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			this.updateAnimationStates();
		}
	}

	protected void updateAnimationStates() {
		this.idleAnimationState.animateWhen(this.shouldPlayIdleAnimation(), this.tickCount);
	}

	/**
	 * Keeps baby critters closely attached to their adult parent so they never wander
	 * farther than 4 blocks away while growing up.
	 */
	protected static final class StrictFollowParentGoal extends Goal {
		private final AbstractCritterEntity baby;
		private final double speedModifier;
		private @Nullable Animal parent;
		private int recalcTicks;

		protected StrictFollowParentGoal(final AbstractCritterEntity baby, final double speedModifier) {
			this.baby = baby;
			this.speedModifier = speedModifier;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!this.baby.isBaby()) {
				return false;
			}
			if (this.baby instanceof AbstractClimbingCritterEntity climber && climber.isSmoothRimExitActive()) {
				return false;
			}
			Animal nearest = this.baby.findNearestAdultParent(18.0D);
			if (nearest == null) {
				return false;
			}
			// Activate proactively at 2.8 blocks so the baby stays strictly within 4 blocks of its parent!
			if (this.baby.distanceToSqr(nearest) < 2.8D * 2.8D) {
				return false;
			}
			this.parent = nearest;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			if (!this.baby.isBaby() || this.parent == null || !this.parent.isAlive()) {
				return false;
			}
			if (this.baby instanceof AbstractClimbingCritterEntity climber && climber.isSmoothRimExitActive()) {
				return false;
			}
			double distSq = this.baby.distanceToSqr(this.parent);
			double stopDist = (this.parent instanceof AbstractClimbingCritterEntity climbParent && climbParent.isInsideHollowLog())
				? 2.25D
				: 1.75D;
			return distSq > stopDist * stopDist && distSq <= 22.0D * 22.0D;
		}

		@Override
		public void start() {
			this.recalcTicks = 0;
		}

		@Override
		public void stop() {
			this.parent = null;
			this.baby.getNavigation().stop();
		}

		@Override
		public void tick() {
			if (this.parent == null) {
				return;
			}
			this.baby.getLookControl().setLookAt(this.parent, 30.0F, 30.0F);
			if (--this.recalcTicks <= 0) {
				this.recalcTicks = 4;
				double distSq = this.baby.distanceToSqr(this.parent);
				double speed = distSq > BABY_MAX_PARENT_DISTANCE * BABY_MAX_PARENT_DISTANCE
					? this.speedModifier * 1.18D
					: this.speedModifier;
				this.baby.getNavigation().moveTo(this.parent, speed);
			}
		}
	}

	/**
	 * Wraps the species' normal wandering goal so babies stay close to their adult parent
	 * and immediately yield to {@link StrictFollowParentGoal} before exceeding 4 blocks.
	 */
	protected static final class BabyParentLeashedGoal extends Goal {
		private final AbstractCritterEntity mob;
		private final Goal delegate;

		protected BabyParentLeashedGoal(final AbstractCritterEntity mob, final Goal delegate) {
			this.mob = mob;
			this.delegate = delegate;
			this.setFlags(delegate.getFlags());
		}

		@Override
		public boolean canUse() {
			if (this.mob instanceof AbstractClimbingCritterEntity climber && climber.isSmoothRimExitActive()) {
				return false;
			}
			if (this.mob.isBabyTooFarFromParent(2.8D)) {
				return false;
			}
			return this.delegate.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			if (this.mob instanceof AbstractClimbingCritterEntity climber && climber.isSmoothRimExitActive()) {
				return false;
			}
			if (this.mob.isBabyTooFarFromParent(3.4D)) {
				return false;
			}
			return this.delegate.canContinueToUse();
		}

		@Override
		public void start() {
			this.delegate.start();
		}

		@Override
		public void stop() {
			this.delegate.stop();
		}

		@Override
		public void tick() {
			this.delegate.tick();
		}
	}
}
