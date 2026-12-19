package com.okoro4ok.ir.world.entity;

import com.okoro4ok.ir.registry.ModEntities;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Spotted leopard gecko that scuttles across biomes, climbs any trees/foliage,
 * and hunts small slimes with a fox-like crouch, rear wiggle, parabolic pounce, and chew.
 */
public class GeckoEntity extends AbstractClimbingCritterEntity {
	private static final byte PHASE_NONE = 0;
	private static final byte PHASE_STALK = 1;
	private static final byte PHASE_CROUCH_WIGGLE = 2;
	private static final byte PHASE_POUNCE = 3;
	private static final byte PHASE_CHEW = 4;

	private static final EntityDataAccessor<Byte> DATA_HUNT_PHASE = SynchedEntityData.defineId(
		GeckoEntity.class,
		EntityDataSerializers.BYTE
	);

	private static final int BLINK_NONE = 0;
	private static final int BLINK_BOTH = 1;
	private static final int BLINK_LEFT_THEN_RIGHT = 2;
	private static final int BLINK_RIGHT_THEN_LEFT = 3;
	private static final long FAILED_ROLY_POLY_COOLDOWN_TICKS = 24_000L;

	// Per-target 1-full-Minecraft-day cooldown when a roly-poly escapes by curling up
	private final Map<UUID, Long> failedRolyPolyCooldowns = new HashMap<>();

	// Client-side smoothed pounce, wiggle, mouth, chew & comical mudskipper blink animation state
	private float prevPounceCrouch;
	private float pounceCrouch;
	private float prevPounceWiggle;
	private float pounceWiggle;
	private float prevMouthOpen;
	private float mouthOpen;
	private float prevChewPhase;
	private float chewPhase;
	private float prevLeftEyeBlink;
	private float leftEyeBlink;
	private float prevRightEyeBlink;
	private float rightEyeBlink;
	private int blinkCooldown = 45;
	private int blinkMode = BLINK_NONE;
	private int blinkTick;

	public GeckoEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_HUNT_PHASE, PHASE_NONE);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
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

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 8.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.25D);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(2, new GeckoPounceHuntGoal(this));
	}

	@Override
	protected Goal createMoveGoal() {
		return new HomeTreeStrollGoal(this, 1.05D);
	}

	@Override
	protected double getTrunkClimbSpeed() {
		return 0.135D;
	}

	public byte getHuntPhase() {
		return this.entityData.get(DATA_HUNT_PHASE);
	}

	public boolean isPouncing() {
		return this.getHuntPhase() == PHASE_POUNCE;
	}

	@Override
	protected boolean isActivelyHunting() {
		return this.getHuntPhase() != PHASE_NONE;
	}

	@Override
	protected boolean shouldPlayIdleAnimation() {
		return !this.isActivelyHunting() && super.shouldPlayIdleAnimation();
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			this.updateClientHuntAnimation();
			this.updateClientMudskipperBlink();
		}
	}

	private void updateClientMudskipperBlink() {
		this.prevLeftEyeBlink = this.leftEyeBlink;
		this.prevRightEyeBlink = this.rightEyeBlink;

		if (this.blinkMode == BLINK_NONE) {
			this.leftEyeBlink = 0.0F;
			this.rightEyeBlink = 0.0F;
			if (this.blinkCooldown > 0) {
				this.blinkCooldown--;
			} else if (!this.isPouncing()) {
				// Randomly pick simultaneous blink (~45%) or alternating one-eye-then-the-other (~55%)!
				int roll = this.random.nextInt(100);
				if (roll < 45) {
					this.blinkMode = BLINK_BOTH;
				} else if (roll < 73) {
					this.blinkMode = BLINK_LEFT_THEN_RIGHT;
				} else {
					this.blinkMode = BLINK_RIGHT_THEN_LEFT;
				}
				this.blinkTick = 0;
			}
			return;
		}

		this.blinkTick++;
		switch (this.blinkMode) {
			case BLINK_BOTH -> {
				float v = evalMudskipperBlink(this.blinkTick);
				this.leftEyeBlink = v;
				this.rightEyeBlink = v;
				if (this.blinkTick >= 11) {
					this.finishBlinkSequence();
				}
			}
			case BLINK_LEFT_THEN_RIGHT -> {
				this.leftEyeBlink = evalMudskipperBlink(this.blinkTick);
				this.rightEyeBlink = evalMudskipperBlink(this.blinkTick - 12);
				if (this.blinkTick >= 23) {
					this.finishBlinkSequence();
				}
			}
			case BLINK_RIGHT_THEN_LEFT -> {
				this.rightEyeBlink = evalMudskipperBlink(this.blinkTick);
				this.leftEyeBlink = evalMudskipperBlink(this.blinkTick - 12);
				if (this.blinkTick >= 23) {
					this.finishBlinkSequence();
				}
			}
			default -> this.finishBlinkSequence();
		}
	}

	private void finishBlinkSequence() {
		this.blinkMode = BLINK_NONE;
		this.blinkTick = 0;
		this.leftEyeBlink = 0.0F;
		this.rightEyeBlink = 0.0F;
		this.blinkCooldown = 45 + this.random.nextInt(70);
	}

	private static float evalMudskipperBlink(final int t) {
		return switch (t) {
			case 1 -> 0.45F;
			case 2 -> 0.90F;
			case 3, 4, 5 -> 1.00F;
			case 6 -> 0.78F;
			case 7 -> 0.28F;
			case 8 -> -0.16F;
			case 9 -> -0.05F;
			default -> 0.0F;
		};
	}

	public float getLeftEyeBlink(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevLeftEyeBlink, this.leftEyeBlink);
	}

	public float getRightEyeBlink(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevRightEyeBlink, this.rightEyeBlink);
	}

	private void updateClientHuntAnimation() {
		byte phase = this.getHuntPhase();

		this.prevPounceCrouch = this.pounceCrouch;
		float targetCrouch = (phase == PHASE_STALK) ? 0.55F : (phase == PHASE_CROUCH_WIGGLE ? 1.0F : 0.0F);
		this.pounceCrouch += (targetCrouch - this.pounceCrouch) * 0.35F;

		this.prevPounceWiggle = this.pounceWiggle;
		if (phase == PHASE_CROUCH_WIGGLE) {
			this.pounceWiggle += 0.95F;
		} else {
			this.pounceWiggle = 0.0F;
		}

		this.prevChewPhase = this.chewPhase;
		if (phase == PHASE_CHEW) {
			this.chewPhase += 0.72F;
		} else {
			this.chewPhase = 0.0F;
		}

		this.prevMouthOpen = this.mouthOpen;
		float targetMouth;
		if (phase == PHASE_POUNCE) {
			targetMouth = 1.0F;
		} else if (phase == PHASE_CROUCH_WIGGLE) {
			targetMouth = 0.28F;
		} else if (phase == PHASE_CHEW) {
			targetMouth = 0.15F + 0.75F * Math.abs(Mth.sin(this.chewPhase));
		} else {
			targetMouth = 0.0F;
		}
		this.mouthOpen += (targetMouth - this.mouthOpen) * 0.45F;
	}

	public float getPounceCrouch(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevPounceCrouch, this.pounceCrouch);
	}

	public float getPounceWiggle(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevPounceWiggle, this.pounceWiggle);
	}

	public float getMouthOpen(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevMouthOpen, this.mouthOpen);
	}

	public float getChewPhase(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevChewPhase, this.chewPhase);
	}

	@Override
	public boolean isFood(final ItemStack stack) {
		return stack.is(Items.SLIME_BALL);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob otherParent) {
		return ModEntities.GECKO.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.TURTLE_HURT_BABY;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return SoundEvents.TURTLE_DEATH_BABY;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.FROG_STEP, 0.10F, 1.65F);
	}

	@Override
	public float getVoicePitch() {
		return 1.65F + (this.random.nextFloat() - 0.5F) * 0.2F;
	}

	/**
	 * Fox-like pounce hunting goal: hunts small slimes (ALWAYS highest priority) and roly-polys
	 * (30% eaten, 70% roly-poly bounces away and curls into a ball).
	 */
	private static final class GeckoPounceHuntGoal extends Goal {
		private static final double DETECT_RANGE = 7.5D;
		private static final double POUNCE_TRIGGER_DIST = 3.6D;
		private static final int MAX_STALK_TICKS = 60;
		private static final int CROUCH_WIGGLE_TICKS = 22;
		private static final int MAX_POUNCE_TICKS = 22;
		private static final int CHEW_TICKS = 18;
		private static final int HUNT_COOLDOWN_TICKS = 100;

		private final GeckoEntity gecko;
		private @Nullable LivingEntity targetPrey;
		private boolean caughtSlime;
		private int phaseTick;
		private int cooldown;
		private boolean caughtPrey;

		private GeckoPounceHuntGoal(final GeckoEntity gecko) {
			this.gecko = gecko;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (this.cooldown > 0) {
				this.cooldown--;
				return false;
			}
			// Never leave the tree to hunt on the ground during rain or thunderstorms!
			if (this.gecko.isBaby() || this.gecko.isClimbing() || this.gecko.isInWater() || this.gecko.isBadWeather()) {
				return false;
			}
			this.targetPrey = this.findBestPrey();
			return this.targetPrey != null;
		}

		@Override
		public boolean canContinueToUse() {
			byte phase = this.gecko.getHuntPhase();
			if (phase == PHASE_NONE) {
				return false;
			}
			if (phase == PHASE_CHEW) {
				return this.phaseTick < CHEW_TICKS;
			}
			if (phase == PHASE_POUNCE) {
				return this.phaseTick < MAX_POUNCE_TICKS;
			}
			return this.isValidPrey(this.targetPrey)
				&& this.gecko.distanceToSqr(this.targetPrey) <= (DETECT_RANGE + 2.5D) * (DETECT_RANGE + 2.5D);
		}

		@Override
		public void start() {
			this.phaseTick = 0;
			this.caughtPrey = false;
			this.caughtSlime = false;
			if (this.targetPrey != null && this.gecko.distanceTo(this.targetPrey) <= POUNCE_TRIGGER_DIST) {
				this.gecko.getNavigation().stop();
				this.gecko.entityData.set(DATA_HUNT_PHASE, PHASE_CROUCH_WIGGLE);
				this.gecko.playSound(SoundEvents.FOX_SNIFF, 0.45F, 1.55F);
			} else {
				this.gecko.entityData.set(DATA_HUNT_PHASE, PHASE_STALK);
			}
		}

		@Override
		public void tick() {
			byte phase = this.gecko.getHuntPhase();
			this.phaseTick++;

			// Always prioritize small slimes over roly-polys if a slime appears nearby while stalking!
			if ((phase == PHASE_STALK || phase == PHASE_CROUCH_WIGGLE)
				&& !(this.targetPrey instanceof Slime)
				&& this.phaseTick % 8 == 0) {
				Slime closerSlime = this.findNearbySmallSlime();
				if (closerSlime != null) {
					this.targetPrey = closerSlime;
				}
			}

			if (this.targetPrey != null && this.targetPrey.isAlive() && phase != PHASE_CHEW) {
				this.faceTarget(this.targetPrey);
			}

			switch (phase) {
				case PHASE_STALK -> {
					if (!this.isValidPrey(this.targetPrey) || this.phaseTick > MAX_STALK_TICKS) {
						this.finishHunt();
						return;
					}
					double dist = this.gecko.distanceTo(this.targetPrey);
					if (dist <= POUNCE_TRIGGER_DIST) {
						this.gecko.getNavigation().stop();
						this.phaseTick = 0;
						this.gecko.entityData.set(DATA_HUNT_PHASE, PHASE_CROUCH_WIGGLE);
						this.gecko.playSound(SoundEvents.FOX_SNIFF, 0.45F, 1.55F);
					} else {
						this.gecko.getNavigation().moveTo(this.targetPrey, 0.78D);
					}
				}
				case PHASE_CROUCH_WIGGLE -> {
					this.gecko.getNavigation().stop();
					if (!this.isValidPrey(this.targetPrey)) {
						this.finishHunt();
						return;
					}
					if (this.phaseTick >= CROUCH_WIGGLE_TICKS) {
						this.launchPounce(this.targetPrey);
						this.phaseTick = 0;
						this.gecko.entityData.set(DATA_HUNT_PHASE, PHASE_POUNCE);
					}
				}
				case PHASE_POUNCE -> {
					// Attempt to catch prey mid-pounce if within biting reach
					if (!this.caughtPrey && this.targetPrey != null && this.targetPrey.isAlive() && this.gecko.distanceTo(this.targetPrey) <= 1.35D) {
						this.resolvePounceBite();
					}

					// Transition to chew upon landing (or end hunt if prey escaped)
					if (this.phaseTick >= 4 && this.gecko.onGround()) {
						if (!this.caughtPrey && this.targetPrey != null && this.targetPrey.isAlive() && this.gecko.distanceTo(this.targetPrey) <= 1.55D) {
							this.resolvePounceBite();
						}
						if (this.caughtPrey) {
							this.gecko.getNavigation().stop();
							this.phaseTick = 0;
							this.gecko.entityData.set(DATA_HUNT_PHASE, PHASE_CHEW);
						} else {
							this.finishHunt();
						}
					} else if (this.phaseTick >= MAX_POUNCE_TICKS) {
						if (this.caughtPrey) {
							this.phaseTick = 0;
							this.gecko.entityData.set(DATA_HUNT_PHASE, PHASE_CHEW);
						} else {
							this.finishHunt();
						}
					}
				}
				case PHASE_CHEW -> {
					this.gecko.getNavigation().stop();
					if (this.phaseTick == 5 || this.phaseTick == 11) {
						if (this.caughtSlime) {
							this.spawnSlimeParticles();
						}
						this.gecko.playSound(SoundEvents.FOX_BITE, 0.35F, 1.65F);
					}
					if (this.phaseTick >= CHEW_TICKS) {
						this.finishHunt();
					}
				}
				default -> this.finishHunt();
			}
		}

		private void resolvePounceBite() {
			if (this.targetPrey instanceof Slime slime) {
				this.caughtPrey = true;
				this.caughtSlime = true;
				slime.discard();
				this.targetPrey = null;
				this.spawnSlimeParticles();
				this.gecko.playSound(SoundEvents.FROG_EAT, 0.75F, 1.45F);
			} else if (this.targetPrey instanceof RolyPolyEntity rolyPoly) {
				boolean eaten = rolyPoly.tryPredatorAttack(this.gecko);
				this.targetPrey = null;
				if (eaten) {
					this.caughtPrey = true;
					this.caughtSlime = false;
					this.gecko.playSound(SoundEvents.FROG_EAT, 0.75F, 1.45F);
				} else {
					// 70% escape: remember this specific roly-poly and don't hunt it again for 1 full Minecraft day (24,000 ticks)!
					this.gecko.recordFailedRolyPolyHunt(rolyPoly);
					this.caughtPrey = false;
					this.finishHunt();
				}
			}
		}

		private void launchPounce(final LivingEntity target) {
			Vec3 toTarget = target.position().subtract(this.gecko.position());
			Vec3 horiz = new Vec3(toTarget.x, 0.0D, toTarget.z);
			double dist = horiz.length();
			Vec3 dir = dist > 1.0E-4D ? horiz.scale(1.0D / dist) : Vec3.directionFromRotation(0.0F, this.gecko.getYRot());
			double horizSpeed = Mth.clamp(dist * 0.24D, 0.38D, 0.68D);
			double vertSpeed = 0.36D + Mth.clamp(toTarget.y * 0.12D, 0.0D, 0.16D);
			this.gecko.setDeltaMovement(dir.x * horizSpeed, vertSpeed, dir.z * horizSpeed);
			this.gecko.setOnGround(false);
			this.gecko.playSound(SoundEvents.FOX_BITE, 0.65F, 1.50F);
		}

		private void spawnSlimeParticles() {
			if (this.gecko.level() instanceof ServerLevel serverLevel) {
				float yawRad = this.gecko.yBodyRot * Mth.DEG_TO_RAD;
				double mx = this.gecko.getX() - Mth.sin(yawRad) * 0.32D;
				double my = this.gecko.getY() + 0.18D;
				double mz = this.gecko.getZ() + Mth.cos(yawRad) * 0.32D;
				serverLevel.sendParticles(ParticleTypes.ITEM_SLIME, mx, my, mz, 5, 0.10D, 0.08D, 0.10D, 0.04D);
			}
		}

		private void faceTarget(final Entity target) {
			this.gecko.getLookControl().setLookAt(target, 45.0F, 45.0F);
			double dx = target.getX() - this.gecko.getX();
			double dz = target.getZ() - this.gecko.getZ();
			float desiredYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
			float nextYaw = Mth.approachDegrees(this.gecko.getYRot(), desiredYaw, 26.0F);
			this.gecko.setYRot(nextYaw);
			this.gecko.yBodyRot = nextYaw;
			this.gecko.yHeadRot = nextYaw;
		}

		private void finishHunt() {
			this.gecko.entityData.set(DATA_HUNT_PHASE, PHASE_NONE);
			this.targetPrey = null;
			this.caughtPrey = false;
			this.caughtSlime = false;
			this.cooldown = HUNT_COOLDOWN_TICKS;
		}

		@Override
		public void stop() {
			this.finishHunt();
		}

		private boolean isValidPrey(final @Nullable LivingEntity entity) {
			if (entity == null || !entity.isAlive()) {
				return false;
			}
			if (entity instanceof Slime slime) {
				return slime.isTiny();
			}
			if (entity instanceof RolyPolyEntity rolyPoly) {
				return rolyPoly.isAvailablePrey() && this.gecko.canHuntRolyPoly(rolyPoly);
			}
			return false;
		}

		private @Nullable LivingEntity findBestPrey() {
			// STRICT PRIORITY: always hunt a small slime first if one is nearby!
			Slime slime = this.findNearbySmallSlime();
			if (slime != null) {
				return slime;
			}
			return this.findNearbyRolyPoly();
		}

		private @Nullable Slime findNearbySmallSlime() {
			List<Slime> slimes = this.gecko.level().getEntitiesOfClass(
				Slime.class,
				this.gecko.getBoundingBox().inflate(DETECT_RANGE, 3.0D, DETECT_RANGE),
				slime -> slime.isAlive() && slime.isTiny() && this.gecko.hasLineOfSight(slime)
			);
			return slimes.stream()
				.min(Comparator.comparingDouble(this.gecko::distanceToSqr))
				.orElse(null);
		}

		private @Nullable RolyPolyEntity findNearbyRolyPoly() {
			List<RolyPolyEntity> rolyPolys = this.gecko.level().getEntitiesOfClass(
				RolyPolyEntity.class,
				this.gecko.getBoundingBox().inflate(DETECT_RANGE, 3.0D, DETECT_RANGE),
				rolyPoly -> rolyPoly.isAvailablePrey()
					&& this.gecko.canHuntRolyPoly(rolyPoly)
					&& this.gecko.hasLineOfSight(rolyPoly)
			);
			return rolyPolys.stream()
				.min(Comparator.comparingDouble(this.gecko::distanceToSqr))
				.orElse(null);
		}
	}

	/**
	 * Keeps the gecko's scheduled clear-weather ground outings localized around its home tree
	 * (bee-like home tether), and immediately stops strolling if rain/thunder begins.
	 */
	private static final class HomeTreeStrollGoal extends WaterAvoidingRandomStrollGoal {
		private final GeckoEntity gecko;

		private HomeTreeStrollGoal(final GeckoEntity gecko, final double speed) {
			super(gecko, speed);
			this.gecko = gecko;
			this.setInterval(50);
		}

		@Override
		public boolean canUse() {
			if (this.gecko.isBadWeather()
				|| this.gecko.isClimbing()
				|| this.gecko.isInsideHollowLog()
				|| this.gecko.isHollowLogGoalActive()
				|| this.gecko.isSmoothRimExitActive()
				|| this.gecko.isAntiSpinCoolingDown()) {
				return false;
			}
			return super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !this.gecko.isBadWeather()
				&& !this.gecko.isClimbing()
				&& !this.gecko.isInsideHollowLog()
				&& !this.gecko.isHollowLogGoalActive()
				&& !this.gecko.isSmoothRimExitActive()
				&& !this.gecko.isAntiSpinCoolingDown()
				&& super.canContinueToUse();
		}

		@Override
		protected @Nullable Vec3 getPosition() {
			BlockPos home = this.gecko.getHomeTreePos();
			if (home != null) {
				Vec3 homeCenter = Vec3.atBottomCenterOf(home);
				double distSq = this.gecko.position().distanceToSqr(homeCenter);
				if (distSq > 9.0D * 9.0D) {
					Vec3 towardsHome = DefaultRandomPos.getPosTowards(this.gecko, 8, 4, homeCenter, Mth.HALF_PI);
					if (towardsHome != null && towardsHome.distanceToSqr(this.gecko.position()) >= 4.0D) {
						return towardsHome;
					}
				}
				// Pick a clean scurry spot at least 2 blocks away so the gecko never tries to walk 0.3 blocks in place!
				Vec3 aroundHome = DefaultRandomPos.getPosTowards(this.gecko, 7, 3, homeCenter, Mth.PI);
				if (aroundHome != null
					&& aroundHome.distanceToSqr(homeCenter) <= 9.5D * 9.5D
					&& aroundHome.distanceToSqr(this.gecko.position()) >= 4.0D) {
					return aroundHome;
				}
			}
			Vec3 pos = super.getPosition();
			return (pos != null && pos.distanceToSqr(this.gecko.position()) >= 4.0D) ? pos : null;
		}
	}
}
