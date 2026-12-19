package com.okoro4ok.ir.world.entity;

import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.registry.ModEntities;
import com.okoro4ok.ir.world.level.block.HollowLogBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Cute Roly-Poly (pillbug) ported from Critters and Companions with all 7 color variants,
 * defensive ball-curling when startled or hurt, and full gecko-style vertical wall/bark/moss & ceiling climbing.
 */
public class RolyPolyEntity extends AbstractClimbingCritterEntity {
	public static final int VARIANT_COUNT = 7;

	private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(
		RolyPolyEntity.class,
		EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Boolean> DATA_CURLED = SynchedEntityData.defineId(
		RolyPolyEntity.class,
		EntityDataSerializers.BOOLEAN
	);

	private int curlTicks;
	private int predatorImmunityTicks;
	private float prevCurlAmount;
	private float curlAmount;

	public RolyPolyEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
		if (!level.isClientSide()) {
			this.setVariant(this.random.nextInt(VARIANT_COUNT));
		}
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_VARIANT, 0);
		builder.define(DATA_CURLED, false);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Variant", this.getVariant());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setVariant(Mth.clamp(input.getIntOr("Variant", 0), 0, VARIANT_COUNT - 1));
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

	public boolean isCurled() {
		return this.entityData.get(DATA_CURLED);
	}

	public void setCurled(final boolean curled) {
		this.entityData.set(DATA_CURLED, curled);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 10.0D)
			.add(Attributes.ARMOR, 6.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.21D);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(1, new RolyPolyAvoidPredatorGoal<>(this, GeckoEntity.class, 6.5F, 1.15D, 1.40D));
		this.goalSelector.addGoal(1, new RolyPolyAvoidPredatorGoal<>(this, JumpingSpiderEntity.class, 6.5F, 1.15D, 1.40D));
	}

	@Override
	protected boolean usesHomeTreeSchedule() {
		// Freely climbs walls, bark, mossy stones, leaves, and upside-down ceilings without being bound to one tree!
		return false;
	}

	@Override
	protected boolean canStartClimbing() {
		return !this.isCurled() && super.canStartClimbing();
	}

	@Override
	protected boolean isHollowLogSafeFromPredators(final BlockPos pos) {
		List<GeckoEntity> geckos = this.level().getEntitiesOfClass(
			GeckoEntity.class,
			new net.minecraft.world.phys.AABB(pos).inflate(7.5D, 4.0D, 7.5D),
			GeckoEntity::isAlive
		);
		if (!geckos.isEmpty()) {
			return false;
		}
		List<JumpingSpiderEntity> spiders = this.level().getEntitiesOfClass(
			JumpingSpiderEntity.class,
			new net.minecraft.world.phys.AABB(pos).inflate(7.5D, 4.0D, 7.5D),
			JumpingSpiderEntity::isAlive
		);
		return spiders.isEmpty();
	}

	/**
	 * Triggered when a gecko or jumping spider finds a hollow log inhabited by this roly-poly (or near its family):
	 * abandons the compromised hollow log so it seeks a new home, and sprints away in panic!
	 */
	public void fleeFromPredatorAndAbandonHome(final Vec3 predatorPos) {
		if (this.getHomeHollowLogPos() != null || this.isInsideHollowLog()) {
			this.abandonHollowLogHome(predatorPos);
		}
		if (this.isCurled()) {
			return;
		}
		Vec3 away = this.position().subtract(predatorPos);
		double horiz = Math.hypot(away.x, away.z);
		if (horiz > 1.0E-4D) {
			double nx = away.x / horiz;
			double nz = away.z / horiz;
			double tx = this.getX() + nx * 8.0D;
			double tz = this.getZ() + nz * 8.0D;
			this.getNavigation().moveTo(tx, this.getY(), tz, 1.45D);
		}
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
		if (state.is(BlockTags.LOGS)
			|| state.is(Blocks.MOSSY_COBBLESTONE)
			|| state.is(Blocks.MOSS_BLOCK)
			|| state.is(ModBlocks.MOSSY_COBBLESTONE_BRICKS)) {
			return 3;
		}
		return 2;
	}

	/**
	 * True when this roly-poly can currently be targeted by geckos or jumping spiders.
	 */
	public boolean isAvailablePrey() {
		return this.isAlive() && !this.isCurled() && this.predatorImmunityTicks <= 0;
	}

	/**
	 * Resolves a predator attack (gecko or jumping spider):
	 * - 30% chance: the predator catches and eats the roly-poly (returns true).
	 * - 70% chance: the roly-poly survives, bounces away from the predator, and curls into a protective ball (returns false).
	 */
	public boolean tryPredatorAttack(final LivingEntity predator) {
		if (!this.isAlive()) {
			return false;
		}
		if (this.random.nextFloat() < 0.30F) {
			if (this.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
					ParticleTypes.POOF,
					this.getX(),
					this.getY() + 0.18D,
					this.getZ(),
					5,
					0.12D,
					0.08D,
					0.12D,
					0.02D
				);
			}
			this.discard();
			return true;
		}

		// 70% defensive escape: bounce away from predator and curl into a protective ball!
		Vec3 away = this.position().subtract(predator.position());
		double horizLen = Math.hypot(away.x, away.z);
		double dx;
		double dz;
		if (horizLen > 1.0E-4D) {
			dx = away.x / horizLen;
			dz = away.z / horizLen;
		} else {
			double angle = this.random.nextDouble() * Math.PI * 2.0D;
			dx = Math.cos(angle);
			dz = Math.sin(angle);
		}
		this.setClimbFace(null);
		this.setNoGravity(false);
		this.setDeltaMovement(dx * 0.44D, 0.28D, dz * 0.44D);
		this.setOnGround(false);
		this.curlTicks = 100;
		this.predatorImmunityTicks = 140;
		this.setCurled(true);
		this.getNavigation().stop();
		this.playSound(SoundEvents.ARMADILLO_ROLL, 0.85F, 1.25F + this.random.nextFloat() * 0.15F);
		if (this.level() instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(
				ParticleTypes.CRIT,
				this.getX(),
				this.getY() + 0.20D,
				this.getZ(),
				6,
				0.15D,
				0.10D,
				0.15D,
				0.04D
			);
		}
		return false;
	}

	@Override
	protected double getTrunkClimbSpeed() {
		return 0.095D;
	}

	@Override
	protected Goal createMoveGoal() {
		return new WaterAvoidingRandomStrollGoal(this, 1.0D);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		float effective = this.isCurled() ? amount * 0.35F : amount;
		boolean hurt = super.hurtServer(level, source, effective);
		if (hurt && this.isAlive()) {
			this.curlTicks = 90;
			this.setCurled(true);
			this.getNavigation().stop();
		}
		return hurt;
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			if (this.predatorImmunityTicks > 0) {
				this.predatorImmunityTicks--;
			}
			if (this.curlTicks > 0) {
				this.curlTicks--;
				this.getNavigation().stop();
				// Keep horizontal bounce velocity while mid-air, damp cleanly once landed
				if (this.onGround()) {
					Vec3 cur = this.getDeltaMovement();
					this.setDeltaMovement(cur.x * 0.5D, cur.y, cur.z * 0.5D);
				}
				if (this.curlTicks == 0) {
					this.setCurled(false);
				}
			} else if (this.tickCount % 10 == 0 && !this.isClimbing()) {
				Player nearest = this.level().getNearestPlayer(this, 2.6D);
				if (nearest != null
					&& !nearest.isSpectator()
					&& !nearest.isCreative()
					&& nearest.isSprinting()
					&& !this.isFood(nearest.getMainHandItem())) {
					this.curlTicks = 65;
					this.setCurled(true);
					this.getNavigation().stop();
				}
			}
		} else {
			this.prevCurlAmount = this.curlAmount;
			float targetCurl = this.isCurled() ? 1.0F : 0.0F;
			this.curlAmount = Mth.clamp(this.curlAmount + Mth.clamp(targetCurl - this.curlAmount, -0.18F, 0.24F), 0.0F, 1.0F);
		}
	}

	@Override
	public void travel(final Vec3 travelVector) {
		if (this.isCurled()) {
			super.travel(Vec3.ZERO);
			return;
		}
		super.travel(travelVector);
	}

	public float getCurlAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevCurlAmount, this.curlAmount);
	}

	@Override
	public boolean isFood(final ItemStack stack) {
		return stack.is(Items.HANGING_ROOTS);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob otherParent) {
		RolyPolyEntity baby = ModEntities.ROLY_POLY.create(level, EntitySpawnReason.BREEDING);
		if (baby != null) {
			if (otherParent instanceof RolyPolyEntity partner && this.random.nextBoolean()) {
				baby.setVariant(partner.getVariant());
			} else {
				baby.setVariant(this.getVariant());
			}
		}
		return baby;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.ARMADILLO_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ARMADILLO_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.SILVERFISH_STEP, 0.10F, 1.35F + this.random.nextFloat() * 0.2F);
	}

	private static final class RolyPolyAvoidPredatorGoal<T extends LivingEntity> extends AvoidEntityGoal<T> {
		private final RolyPolyEntity rolyPoly;

		private RolyPolyAvoidPredatorGoal(
			final RolyPolyEntity rolyPoly,
			final Class<T> predatorClass,
			final float maxDistance,
			final double walkSpeed,
			final double sprintSpeed
		) {
			super(rolyPoly, predatorClass, maxDistance, walkSpeed, sprintSpeed);
			this.rolyPoly = rolyPoly;
		}

		@Override
		public boolean canUse() {
			return !this.rolyPoly.isCurled()
				&& !this.rolyPoly.isSmoothRimExitActive()
				&& !this.rolyPoly.isAntiSpinCoolingDown()
				&& super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !this.rolyPoly.isCurled()
				&& !this.rolyPoly.isSmoothRimExitActive()
				&& !this.rolyPoly.isAntiSpinCoolingDown()
				&& super.canContinueToUse();
		}
	}
}
