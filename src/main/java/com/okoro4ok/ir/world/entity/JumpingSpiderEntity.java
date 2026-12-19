package com.okoro4ok.ir.world.entity;

import com.okoro4ok.ir.registry.ModEntities;
import com.okoro4ok.ir.world.level.block.HollowLogBlock;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Cute peaceful Jumping Spider ported from Critters and Companions with all 8 color variants,
 * springy hops, and full gecko-style vertical wall/tree/foliage & upside-down ceiling climbing.
 */
public class JumpingSpiderEntity extends AbstractClimbingCritterEntity {
	public static final int VARIANT_COUNT = 8;
	private static final long FAILED_ROLY_POLY_COOLDOWN_TICKS = 24_000L;

	private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(
		JumpingSpiderEntity.class,
		EntityDataSerializers.INT
	);

	private final Map<UUID, Long> failedRolyPolyCooldowns = new HashMap<>();
	private int hopCooldown = 60;
	private boolean huntingPrey;
	private float prevLeapAmount;
	private float leapAmount;

	public JumpingSpiderEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
		if (!level.isClientSide()) {
			this.setVariant(this.random.nextInt(VARIANT_COUNT));
		}
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_VARIANT, 0);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Variant", this.getVariant());
		long now = this.level().getGameTime();
		StringBuilder sb = new StringBuilder();
		this.failedRolyPolyCooldowns.entrySet().removeIf(e -> e.getValue() <= now);
		for (Map.Entry<UUID, Long> entry : this.failedRolyPolyCooldowns.entrySet()) {
			if (!sb.isEmpty()) {
				sb.append(';');
			}
			sb.append(entry.getKey()).append('=').append(entry.getValue());
		}
		if (!sb.isEmpty()) {
			output.putString("FailedRolyCooldowns", sb.toString());
		}
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setVariant(Mth.clamp(input.getIntOr("Variant", 0), 0, VARIANT_COUNT - 1));
		this.failedRolyPolyCooldowns.clear();
		String raw = input.getStringOr("FailedRolyCooldowns", "");
		if (!raw.isEmpty()) {
			for (String part : raw.split(";")) {
				int eq = part.indexOf('=');
				if (eq > 0 && eq < part.length() - 1) {
					try {
						UUID id = UUID.fromString(part.substring(0, eq));
						long until = Long.parseLong(part.substring(eq + 1));
						this.failedRolyPolyCooldowns.put(id, until);
					} catch (IllegalArgumentException ignored) {
					}
				}
			}
		}
	}

	public boolean canHuntRolyPoly(final RolyPolyEntity rolyPoly) {
		Long until = this.failedRolyPolyCooldowns.get(rolyPoly.getUUID());
		if (until == null) {
			return true;
		}
		if (this.level().getGameTime() >= until) {
			this.failedRolyPolyCooldowns.remove(rolyPoly.getUUID());
			return true;
		}
		return false;
	}

	public void recordFailedRolyPolyHunt(final RolyPolyEntity rolyPoly) {
		this.failedRolyPolyCooldowns.put(rolyPoly.getUUID(), this.level().getGameTime() + FAILED_ROLY_POLY_COOLDOWN_TICKS);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(
		final ServerLevelAccessor level,
		final DifficultyInstance difficulty,
		final EntitySpawnReason spawnReason,
		final @Nullable SpawnGroupData groupData
	) {
		this.setVariant(level.getRandom().nextInt(VARIANT_COUNT));
		return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
	}

	public int getVariant() {
		return Mth.clamp(this.entityData.get(DATA_VARIANT), 0, VARIANT_COUNT - 1);
	}

	public void setVariant(final int variant) {
		this.entityData.set(DATA_VARIANT, Mth.clamp(variant, 0, VARIANT_COUNT - 1));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 8.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.27D);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(2, new SpiderHuntRolyPolyGoal(this));
	}

	@Override
	protected boolean isActivelyHunting() {
		return this.huntingPrey;
	}

	@Override
	protected boolean usesHomeTreeSchedule() {
		// Freely climbs any walls, tree bark, leaves, rocks, and upside-down ceilings without being locked to a single tree!
		return false;
	}

	@Override
	protected int getSurfacePriority(final BlockState state, final BlockPos pos, final @Nullable Direction approachDir) {
		if (state.isAir()) {
			return 0;
		}
		if (state.getBlock() instanceof HollowLogBlock) {
			return (approachDir == null || HollowLogBlock.hasOuterWallFace(state, approachDir)) ? 3 : 0;
		}
		if (this.isAnyLeavesBlock(state)) {
			return 3;
		}
		if (!state.isCollisionShapeFullBlock(this.level(), pos)) {
			return 0;
		}
		if (state.is(BlockTags.LOGS)) {
			return 3;
		}
		return 2;
	}

	@Override
	protected double getTrunkClimbSpeed() {
		return 0.135D;
	}

	@Override
	protected Goal createMoveGoal() {
		return new WaterAvoidingRandomStrollGoal(this, 1.05D);
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			// Cute occasional springy spider hop while scampering across the ground (never inside/entering a hollow log)
			if (this.onGround() && !this.isClimbing() && !this.isInsideHollowLog() && !this.isHollowLogGoalActive() && !this.isSmoothRimExitActive() && !this.isInWater()) {
				if (this.hopCooldown > 0) {
					this.hopCooldown--;
				} else if (this.getNavigation().isInProgress() && this.random.nextInt(14) == 0) {
					Vec3 look = this.getLookAngle();
					double horizLen = Math.max(0.001D, Math.hypot(look.x, look.z));
					this.setDeltaMovement(
						(look.x / horizLen) * 0.28D,
						0.34D,
						(look.z / horizLen) * 0.28D
					);
					this.hopCooldown = 55 + this.random.nextInt(70);
				}
			}
		} else {
			this.prevLeapAmount = this.leapAmount;
			float targetLeap = (!this.onGround() && !this.isClimbing() && !this.isInWater()) ? 1.0F : 0.0F;
			this.leapAmount = Mth.clamp(this.leapAmount + Mth.clamp(targetLeap - this.leapAmount, -0.25F, 0.35F), 0.0F, 1.0F);
		}
	}

	public float getLeapAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevLeapAmount, this.leapAmount);
	}

	@Override
	public boolean isFood(final ItemStack stack) {
		return stack.is(Items.ROTTEN_FLESH);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob otherParent) {
		JumpingSpiderEntity baby = ModEntities.JUMPING_SPIDER.create(level, EntitySpawnReason.BREEDING);
		if (baby != null) {
			if (otherParent instanceof JumpingSpiderEntity partner && this.random.nextBoolean()) {
				baby.setVariant(partner.getVariant());
			} else {
				baby.setVariant(this.getVariant());
			}
		}
		return baby;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.SPIDER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.SPIDER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SPIDER_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.SPIDER_STEP, 0.12F, 1.55F + this.random.nextFloat() * 0.2F);
	}

	@Override
	public float getVoicePitch() {
		return 1.55F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F;
	}

	/**
	 * Jumping spider hunting goal: stalks nearby roly-polys, leaps onto them,
	 * and eats them with a 30% chance (70% chance the roly-poly bounces away and curls into a ball).
	 */
	private static final class SpiderHuntRolyPolyGoal extends Goal {
		private static final double DETECT_RANGE = 7.0D;
		private static final double LEAP_RANGE = 3.0D;

		private final JumpingSpiderEntity spider;
		private @Nullable RolyPolyEntity target;
		private int ticks;
		private int cooldown;
		private boolean leaped;

		private SpiderHuntRolyPolyGoal(final JumpingSpiderEntity spider) {
			this.spider = spider;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (this.cooldown > 0) {
				this.cooldown--;
				return false;
			}
			if (this.spider.isBaby() || this.spider.isClimbing() || this.spider.isInWater()) {
				return false;
			}
			List<RolyPolyEntity> prey = this.spider.level().getEntitiesOfClass(
				RolyPolyEntity.class,
				this.spider.getBoundingBox().inflate(DETECT_RANGE, 3.0D, DETECT_RANGE),
				rolyPoly -> rolyPoly.isAvailablePrey()
					&& this.spider.canHuntRolyPoly(rolyPoly)
					&& this.spider.hasLineOfSight(rolyPoly)
			);
			this.target = prey.stream()
				.min(Comparator.comparingDouble(this.spider::distanceToSqr))
				.orElse(null);
			return this.target != null;
		}

		@Override
		public boolean canContinueToUse() {
			return this.target != null
				&& this.target.isAvailablePrey()
				&& this.spider.canHuntRolyPoly(this.target)
				&& this.ticks < 90
				&& this.spider.distanceToSqr(this.target) <= (DETECT_RANGE + 2.0D) * (DETECT_RANGE + 2.0D);
		}

		@Override
		public void start() {
			this.ticks = 0;
			this.leaped = false;
			this.spider.huntingPrey = true;
		}

		@Override
		public void tick() {
			if (this.target == null || !this.target.isAvailablePrey()) {
				return;
			}
			this.ticks++;
			this.spider.getLookControl().setLookAt(this.target, 45.0F, 45.0F);
			double dist = this.spider.distanceTo(this.target);

			if (dist <= 1.20D) {
				boolean eaten = this.target.tryPredatorAttack(this.spider);
				if (eaten) {
					this.spider.playSound(SoundEvents.GENERIC_EAT.value(), 0.55F, 1.55F);
				} else {
					// 70% escape: remember this specific roly-poly and don't hunt it again for 1 full Minecraft day (24,000 ticks)!
					this.spider.recordFailedRolyPolyHunt(this.target);
				}
				this.target = null;
				return;
			}

			if (!this.leaped && dist <= LEAP_RANGE && this.spider.onGround()) {
				Vec3 toTarget = this.target.position().subtract(this.spider.position());
				double hLen = Math.max(0.001D, Math.hypot(toTarget.x, toTarget.z));
				this.spider.setDeltaMovement(
					(toTarget.x / hLen) * 0.44D,
					0.34D,
					(toTarget.z / hLen) * 0.44D
				);
				this.spider.setOnGround(false);
				this.spider.playSound(SoundEvents.SPIDER_STEP, 0.35F, 1.75F);
				this.leaped = true;
			} else if (this.spider.onGround()) {
				this.spider.getNavigation().moveTo(this.target, 1.15D);
			}
		}

		@Override
		public void stop() {
			this.spider.huntingPrey = false;
			this.spider.getNavigation().stop();
			this.target = null;
			this.leaped = false;
			this.cooldown = 110;
		}
	}
}
