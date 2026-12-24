package com.felgyle.ir.world.entity;

import com.felgyle.ir.mail.CourierRoutePlanner;
import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.registry.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Envelope Night/Cave Courier Bat:
 * - Within 4 chunks: flies a live obstacle-avoiding route directly to the target mailbox
 * - Beyond 4 chunks: uses a fast takeoff & swoop-in animation so it never stalls
 * - When borrowed from a nearby bat (existing CourierBat or vanilla Bat), returns home and reverts
 *   back into a normal mob instead of disappearing; only temporary food-summoned bats disappear!
 */
public class CourierBatEntity extends Mob {
	private static final int MISSION_NONE = 0;
	private static final int MISSION_PICKUP_APPROACH = 1;
	private static final int MISSION_PICKUP_PERCH = 2;
	private static final int MISSION_FLY_AWAY = 3;
	private static final int MISSION_DELIVER_APPROACH = 4;
	private static final int MISSION_DELIVER_PERCH = 5;
	private static final int MISSION_ROUTE_TO_TARGET = 6;
	private static final int MISSION_RETURN_HOME = 7;

	private static final EntityDataAccessor<Integer> DATA_CARGO = SynchedEntityData.defineId(
		CourierBatEntity.class,
		EntityDataSerializers.INT
	);

	private @Nullable BlockPos missionTargetPos;
	private @Nullable BlockPos routeFinalTargetPos;
	private @Nullable BlockPos homeReturnPos;
	private List<Vec3> routeWaypoints = List.of();
	private int routeIndex = 0;
	private int missionState = MISSION_NONE;
	private int missionTimer = 0;
	private int pendingCargoType = PigeonEntity.CARGO_PACKAGE;
	private boolean foodBoosted = false;
	private boolean despawnAfterMission = true;
	private boolean restoreVanillaBat = false;
	private ItemStack carryingDeliveryMail = ItemStack.EMPTY;
	private Vec3 lastProgressPos = Vec3.ZERO;
	private int stuckTicks = 0;

	public CourierBatEntity(final EntityType<? extends Mob> entityType, final Level level) {
		super(entityType, level);
		this.setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 6.0D)
			.add(Attributes.FLYING_SPEED, 0.62D)
			.add(Attributes.MOVEMENT_SPEED, 0.30D);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_CARGO, PigeonEntity.CARGO_NONE);
	}

	public int getCargoType() {
		return Mth.clamp(this.entityData.get(DATA_CARGO), PigeonEntity.CARGO_NONE, PigeonEntity.CARGO_LETTER);
	}

	public void setCargoType(final int cargoType) {
		this.entityData.set(DATA_CARGO, Mth.clamp(cargoType, PigeonEntity.CARGO_NONE, PigeonEntity.CARGO_LETTER));
	}

	public boolean isInCourierMission() {
		return this.missionState != MISSION_NONE || this.getCargoType() != PigeonEntity.CARGO_NONE;
	}

	public void startPickupMission(final BlockPos mailboxPos, final int cargoType, final boolean foodBoosted) {
		this.startPickupMission(mailboxPos, cargoType, foodBoosted, true, false, null, ItemStack.EMPTY);
	}

	public void startPickupMission(
		final BlockPos mailboxPos,
		final int cargoType,
		final boolean foodBoosted,
		final @Nullable BlockPos directTargetMailbox,
		final ItemStack directMailStack
	) {
		this.startPickupMission(mailboxPos, cargoType, foodBoosted, true, false, directTargetMailbox, directMailStack);
	}

	public void startPickupMission(
		final BlockPos mailboxPos,
		final int cargoType,
		final boolean foodBoosted,
		final boolean despawnAfter,
		final boolean restoreVanillaBat,
		final @Nullable BlockPos directTargetMailbox,
		final ItemStack directMailStack
	) {
		this.missionTargetPos = mailboxPos.immutable();
		this.homeReturnPos = despawnAfter ? null : this.blockPosition().immutable();
		this.routeFinalTargetPos = directTargetMailbox != null ? directTargetMailbox.immutable() : null;
		this.carryingDeliveryMail = directMailStack.isEmpty() ? ItemStack.EMPTY : directMailStack.copy();
		this.routeWaypoints = List.of();
		this.routeIndex = 0;
		this.pendingCargoType = cargoType;
		this.foodBoosted = foodBoosted;
		this.despawnAfterMission = despawnAfter;
		this.restoreVanillaBat = restoreVanillaBat;
		this.missionState = MISSION_PICKUP_APPROACH;
		this.missionTimer = 26;
		this.lastProgressPos = this.position();
		this.stuckTicks = 0;
		this.setCargoType(PigeonEntity.CARGO_NONE);
	}

	public void startDeliveryMission(final BlockPos targetMailboxPos, final ItemStack mailStack, final int cargoType) {
		this.missionTargetPos = targetMailboxPos.immutable();
		this.homeReturnPos = null;
		this.carryingDeliveryMail = mailStack.copy();
		this.pendingCargoType = cargoType;
		this.setCargoType(cargoType);
		this.despawnAfterMission = true;
		this.restoreVanillaBat = false;
		this.missionState = MISSION_DELIVER_APPROACH;
		this.missionTimer = 24;
		this.lastProgressPos = this.position();
		this.stuckTicks = 0;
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
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (source.is(DamageTypes.IN_WALL)
			|| source.is(DamageTypes.FLY_INTO_WALL)
			|| source.is(DamageTypes.CRAMMING)
			|| source.is(DamageTypes.FALL)
			|| source.is(DamageTypes.CACTUS)
			|| source.is(DamageTypes.SWEET_BERRY_BUSH)
			|| source.is(DamageTypes.STALAGMITE)
			|| source.is(DamageTypes.FREEZE)
			|| source.is(DamageTypes.DROWN)) {
			return false;
		}
		return super.hurtServer(level, source, amount);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide()) {
			if (this.getCargoType() != PigeonEntity.CARGO_NONE && (this.tickCount & 3) == 0) {
				this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.1D, this.getZ(), 0.0D, -0.02D, 0.0D);
			}
			return;
		}
		if (!(this.level() instanceof ServerLevel sl)) {
			return;
		}

		if (this.missionState == MISSION_NONE) {
			// Gentle idle flutter for retained courier bats
			double angle = (this.tickCount + this.getId() * 17) * 0.06D;
			double vy = Math.sin(this.tickCount * 0.12D) * 0.04D;
			this.setDeltaMovement(Math.cos(angle) * 0.06D, vy, Math.sin(angle) * 0.06D);
			float yaw = (float) (Mth.atan2(Math.sin(angle), Math.cos(angle)) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(yaw);
			this.yBodyRot = yaw;
			this.yHeadRot = yaw;
			return;
		}

		this.missionTimer--;
		switch (this.missionState) {
			case MISSION_PICKUP_APPROACH -> {
				Vec3 perch = this.getPerchPoint();
				this.steerToward(perch, 0.34D);
				if (this.position().distanceTo(perch) < 0.6D || this.missionTimer <= 0) {
					this.setPos(perch.x, perch.y, perch.z);
					this.setDeltaMovement(Vec3.ZERO);
					this.missionState = MISSION_PICKUP_PERCH;
					this.missionTimer = 18;
				}
			}
			case MISSION_PICKUP_PERCH -> {
				Vec3 perch = this.getPerchPoint();
				this.setPos(perch.x, perch.y + Math.sin(this.tickCount * 0.55D) * 0.08D, perch.z);
				this.setDeltaMovement(Vec3.ZERO);
				if (this.missionTimer == 10) {
					this.setCargoType(this.pendingCargoType);
					sl.playSound(null, this.blockPosition(), ModSounds.COURIER_MAIL_PICKUP, SoundSource.NEUTRAL, 0.85F, 1.25F);
					if (this.foodBoosted) {
						sl.playSound(null, this.blockPosition(), SoundEvents.BAT_AMBIENT, SoundSource.NEUTRAL, 0.7F, 1.2F);
						sl.sendParticles(ParticleTypes.HEART, perch.x, perch.y + 0.4D, perch.z, 4, 0.25D, 0.2D, 0.25D, 0.02D);
					}
				}
				if (this.missionTimer <= 0) {
					if (this.routeFinalTargetPos != null && !this.carryingDeliveryMail.isEmpty()
						&& MailDeliveryManager.isWithinLiveRouteRange(this.blockPosition(), this.routeFinalTargetPos)
						&& sl.isPositionEntityTicking(this.routeFinalTargetPos)) {
						BlockPos originBp = this.missionTargetPos != null ? this.missionTargetPos : this.blockPosition();
						this.routeWaypoints = CourierRoutePlanner.computeRoute(sl, originBp, this.routeFinalTargetPos, false);
						this.routeIndex = 0;
						this.missionTargetPos = this.routeFinalTargetPos;
						double dist = this.position().distanceTo(Vec3.atCenterOf(this.routeFinalTargetPos));
						this.missionState = MISSION_ROUTE_TO_TARGET;
						this.missionTimer = Mth.clamp((int) Math.ceil(dist / 0.22D) + 80, 80, 600);
						this.lastProgressPos = this.position();
						this.stuckTicks = 0;
					} else {
						this.missionState = MISSION_FLY_AWAY;
						this.missionTimer = 24;
					}
				}
			}
			case MISSION_ROUTE_TO_TARGET -> {
				if (this.routeFinalTargetPos == null || this.carryingDeliveryMail.isEmpty()) {
					this.beginReturnOrFlyAway(sl);
					break;
				}
				if ((this.tickCount % 16) == 0 && (!MailDeliveryManager.isWithinLiveRouteRange(this.blockPosition(), this.routeFinalTargetPos)
					|| !sl.isPositionEntityTicking(this.routeFinalTargetPos))) {
					this.handoffToRemoteQueue();
					this.missionState = MISSION_FLY_AWAY;
					this.missionTimer = 22;
					break;
				}
				Vec3 goalPerch = CourierRoutePlanner.findSafePerchPoint(sl, this.routeFinalTargetPos, 1.15D);
				Vec3 nextTarget = goalPerch;
				if (this.routeIndex < this.routeWaypoints.size()) {
					nextTarget = this.routeWaypoints.get(this.routeIndex);
					if (this.position().distanceTo(nextTarget) < 0.9D) {
						this.routeIndex++;
						nextTarget = this.routeIndex < this.routeWaypoints.size() ? this.routeWaypoints.get(this.routeIndex) : goalPerch;
					}
				}
				double speed = this.foodBoosted ? 0.35D : 0.28D;
				Vec3 safeVel = CourierRoutePlanner.steerSafely(sl, this.position(), nextTarget, speed, false);
				this.setDeltaMovement(safeVel);
				if (safeVel.lengthSqr() > 0.0001D) {
					float yaw = (float) (Mth.atan2(safeVel.z, safeVel.x) * Mth.RAD_TO_DEG) - 90.0F;
					this.setYRot(yaw);
					this.yBodyRot = yaw;
					this.yHeadRot = yaw;
				}
				if (this.checkStuck() || this.position().distanceTo(goalPerch) < 0.9D || this.missionTimer <= 0) {
					this.setPos(goalPerch.x, goalPerch.y, goalPerch.z);
					this.setDeltaMovement(Vec3.ZERO);
					this.missionState = MISSION_DELIVER_PERCH;
					this.missionTimer = 18;
				}
			}
			case MISSION_DELIVER_APPROACH -> {
				Vec3 perch = this.getPerchPoint();
				this.steerToward(perch, 0.34D);
				if (this.position().distanceTo(perch) < 0.6D || this.missionTimer <= 0) {
					this.setPos(perch.x, perch.y, perch.z);
					this.setDeltaMovement(Vec3.ZERO);
					this.missionState = MISSION_DELIVER_PERCH;
					this.missionTimer = 18;
				}
			}
			case MISSION_DELIVER_PERCH -> {
				Vec3 perch = this.getPerchPoint();
				this.setPos(perch.x, perch.y + Math.sin(this.tickCount * 0.55D) * 0.08D, perch.z);
				this.setDeltaMovement(Vec3.ZERO);
				if (this.missionTimer == 9) {
					this.completeDeliveryIntoMailbox(sl);
					this.setCargoType(PigeonEntity.CARGO_NONE);
					sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, perch.x, perch.y + 0.4D, perch.z, 5, 0.25D, 0.2D, 0.25D, 0.02D);
				}
				if (this.missionTimer <= 0) {
					this.beginReturnOrFlyAway(sl);
				}
			}
			case MISSION_FLY_AWAY -> {
				double angle = this.tickCount * 0.24D;
				Vec3 move = new Vec3(Math.cos(angle) * 0.26D, 0.22D, Math.sin(angle) * 0.26D);
				this.setDeltaMovement(move);
				float yaw = (float) (Mth.atan2(move.z, move.x) * Mth.RAD_TO_DEG) - 90.0F;
				this.setYRot(yaw);
				this.yBodyRot = yaw;
				this.yHeadRot = yaw;
				if (this.missionTimer <= 0) {
					if (!this.despawnAfterMission && this.homeReturnPos != null) {
						this.startReturnHome(sl);
					} else {
						this.finishMission(sl);
					}
				}
			}
			case MISSION_RETURN_HOME -> {
				if (this.homeReturnPos == null || !sl.isLoaded(this.homeReturnPos)) {
					this.finishMission(sl);
					break;
				}
				Vec3 homeVec = Vec3.atCenterOf(this.homeReturnPos).add(0.0D, 0.5D, 0.0D);
				if (!MailDeliveryManager.isWithinLiveRouteRange(this.blockPosition(), this.homeReturnPos)) {
					this.setPos(homeVec.x, homeVec.y, homeVec.z);
					this.setDeltaMovement(Vec3.ZERO);
					this.finishMission(sl);
					break;
				}
				Vec3 nextTarget = homeVec;
				if (this.routeIndex < this.routeWaypoints.size()) {
					nextTarget = this.routeWaypoints.get(this.routeIndex);
					if (this.position().distanceTo(nextTarget) < 0.95D) {
						this.routeIndex++;
						nextTarget = this.routeIndex < this.routeWaypoints.size() ? this.routeWaypoints.get(this.routeIndex) : homeVec;
					}
				}
				Vec3 safeVel = CourierRoutePlanner.steerSafely(sl, this.position(), nextTarget, 0.34D, false);
				this.setDeltaMovement(safeVel);
				if (safeVel.lengthSqr() > 0.0001D) {
					float yaw = (float) (Mth.atan2(safeVel.z, safeVel.x) * Mth.RAD_TO_DEG) - 90.0F;
					this.setYRot(yaw);
					this.yBodyRot = yaw;
					this.yHeadRot = yaw;
				}
				if (this.position().distanceTo(homeVec) < 1.35D || this.missionTimer <= 0 || this.checkStuck()) {
					this.setPos(homeVec.x, homeVec.y, homeVec.z);
					this.setDeltaMovement(Vec3.ZERO);
					this.finishMission(sl);
				}
			}
			default -> {
				this.finishMission(sl);
			}
		}
	}

	private void beginReturnOrFlyAway(final ServerLevel level) {
		if (!this.despawnAfterMission && this.homeReturnPos != null) {
			this.startReturnHome(level);
		} else {
			this.missionState = MISSION_FLY_AWAY;
			this.missionTimer = 24;
		}
	}

	private void startReturnHome(final ServerLevel level) {
		if (this.homeReturnPos == null) {
			this.finishMission(level);
			return;
		}
		this.setCargoType(PigeonEntity.CARGO_NONE);
		this.missionTargetPos = this.homeReturnPos;
		this.routeFinalTargetPos = null;
		this.lastProgressPos = this.position();
		this.stuckTicks = 0;
		if (level.isLoaded(this.homeReturnPos) && MailDeliveryManager.isWithinLiveRouteRange(this.blockPosition(), this.homeReturnPos)) {
			this.routeWaypoints = CourierRoutePlanner.computeRoute(level, this.blockPosition(), this.homeReturnPos, false);
			this.routeIndex = 0;
			double dist = this.position().distanceTo(Vec3.atCenterOf(this.homeReturnPos));
			this.missionState = MISSION_RETURN_HOME;
			this.missionTimer = Mth.clamp((int) Math.ceil(dist / 0.24D) + 80, 60, 500);
		} else {
			this.routeWaypoints = List.of();
			this.missionState = MISSION_RETURN_HOME;
			this.missionTimer = 1;
		}
	}

	private boolean checkStuck() {
		if ((this.tickCount % 10) != 0) {
			return false;
		}
		if (this.position().distanceToSqr(this.lastProgressPos) < 0.20D) {
			this.stuckTicks += 10;
			return this.stuckTicks >= 40;
		}
		this.lastProgressPos = this.position();
		this.stuckTicks = 0;
		return false;
	}

	private void finishMission(final ServerLevel level) {
		this.completeDeliveryIntoMailbox(level);
		this.setCargoType(PigeonEntity.CARGO_NONE);
		this.missionState = MISSION_NONE;
		this.missionTargetPos = null;
		this.routeFinalTargetPos = null;
		this.routeWaypoints = List.of();
		this.routeIndex = 0;
		this.foodBoosted = false;
		this.stuckTicks = 0;

		if (this.despawnAfterMission) {
			this.homeReturnPos = null;
			level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 5, 0.2D, 0.2D, 0.2D, 0.02D);
			this.discard();
			return;
		}
		if (this.restoreVanillaBat) {
			Bat vanilla = EntityTypes.BAT.create(level, EntitySpawnReason.CONVERSION);
			if (vanilla != null) {
				vanilla.setPos(this.getX(), this.getY(), this.getZ());
				vanilla.setYRot(this.getYRot());
				if (this.hasCustomName()) {
					vanilla.setCustomName(this.getCustomName());
				}
				level.addFreshEntity(vanilla);
				this.discard();
			}
		}
		this.homeReturnPos = null;
		this.restoreVanillaBat = false;
	}

	private Vec3 getPerchPoint() {
		if (this.missionTargetPos == null) {
			return this.position();
		}
		if (this.level() instanceof ServerLevel sl) {
			return CourierRoutePlanner.findSafePerchPoint(sl, this.missionTargetPos, 1.15D);
		}
		return new Vec3(
			this.missionTargetPos.getX() + 0.5D,
			this.missionTargetPos.getY() + 1.15D,
			this.missionTargetPos.getZ() + 0.5D
		);
	}

	private void steerToward(final Vec3 target, final double speed) {
		Vec3 delta = target.subtract(this.position());
		double dist = delta.length();
		if (dist < 0.001D) {
			return;
		}
		Vec3 vel = delta.scale(Math.min(speed, dist) / dist);
		this.setDeltaMovement(vel);
		float yaw = (float) (Mth.atan2(vel.z, vel.x) * Mth.RAD_TO_DEG) - 90.0F;
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
	}

	private void handoffToRemoteQueue() {
		if (this.carryingDeliveryMail.isEmpty()) {
			return;
		}
		String addr = MailData.getAddress(this.carryingDeliveryMail);
		if (!addr.isEmpty()) {
			MailDeliveryManager.queueDirectDelivery(
				addr,
				this.carryingDeliveryMail,
				25L,
				new MailDeliveryManager.CourierInfo(MailDeliveryManager.COURIER_BAT, 0)
			);
		}
		this.carryingDeliveryMail = ItemStack.EMPTY;
		this.routeFinalTargetPos = null;
		this.routeWaypoints = List.of();
	}

	private void completeDeliveryIntoMailbox(final ServerLevel level) {
		if (this.carryingDeliveryMail.isEmpty()) {
			return;
		}
		if (this.missionTargetPos != null && level.getBlockEntity(this.missionTargetPos) instanceof MailboxBlockEntity mailbox) {
			if (mailbox.receiveMail(this.carryingDeliveryMail)) {
				this.carryingDeliveryMail = ItemStack.EMPTY;
				this.routeFinalTargetPos = null;
				this.routeWaypoints = List.of();
				return;
			}
		}
		this.handoffToRemoteQueue();
	}

	@Override
	public void die(final DamageSource source) {
		if (this.level() instanceof ServerLevel sl) {
			this.completeDeliveryIntoMailbox(sl);
		}
		super.die(source);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("CargoType", this.getCargoType());
		output.putInt("MissionState", this.missionState);
		output.putInt("FlightTicks", this.missionTimer);
		output.putBoolean("DespawnAfterMission", this.despawnAfterMission);
		output.putBoolean("RestoreVanillaBat", this.restoreVanillaBat);
		if (this.homeReturnPos != null) {
			output.putLong("HomeReturnPos", this.homeReturnPos.asLong());
		}
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setCargoType(input.getIntOr("CargoType", PigeonEntity.CARGO_NONE));
		this.missionState = input.getIntOr("MissionState", MISSION_NONE);
		this.missionTimer = input.getIntOr("FlightTicks", 0);
		this.despawnAfterMission = input.getBooleanOr("DespawnAfterMission", false);
		this.restoreVanillaBat = input.getBooleanOr("RestoreVanillaBat", false);
		this.homeReturnPos = input.getLong("HomeReturnPos").map(BlockPos::of).orElse(null);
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
