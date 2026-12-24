package com.felgyle.ir.world.entity;

import com.felgyle.ir.mail.CourierRoutePlanner;
import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.block.PigeonholeBlockEntity;
import com.felgyle.ir.mail.inventory.MailboxMenu;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Envelope Courier Pigeon:
 * - 7 plumage variants, completely immune to fall damage, nests in Pigeonholes, breeds with seeds
 * - Distinct courier visuals: PACKAGE -> mailman cap + leather backpack; LETTER -> mailman cap + 3D envelope in beak!
 * - Full cinematic swoop-down pickup, brief mailbox perch, skyward takeoff, and target mailbox delivery!
 */
public class PigeonEntity extends Animal {
	public static final int VARIANT_COUNT = 7;
	public static final int CARGO_NONE = 0;
	public static final int CARGO_PACKAGE = 1;
	public static final int CARGO_LETTER = 2;

	private static final int MISSION_NONE = 0;
	private static final int MISSION_PICKUP_APPROACH = 1;
	private static final int MISSION_PICKUP_PERCH = 2;
	private static final int MISSION_FLY_AWAY = 3;
	private static final int MISSION_DELIVER_APPROACH = 4;
	private static final int MISSION_DELIVER_PERCH = 5;
	private static final int MISSION_ROUTE_TO_TARGET = 6;
	private static final int MISSION_RETURN_HOME = 7;

	private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(
		PigeonEntity.class,
		EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Integer> DATA_CARGO = SynchedEntityData.defineId(
		PigeonEntity.class,
		EntityDataSerializers.INT
	);

	private @Nullable BlockPos homePigeonhole;
	private @Nullable BlockPos homeReturnPos;
	private @Nullable BlockPos missionTargetPos;
	private @Nullable BlockPos routeFinalTargetPos;
	private List<Vec3> routeWaypoints = List.of();
	private int routeIndex = 0;
	private int missionState = MISSION_NONE;
	private int missionTimer = 0;
	private int pendingCargoType = CARGO_NONE;
	private boolean despawnAfterMission = false;
	private boolean foodBoosted = false;
	private ItemStack carryingDeliveryMail = ItemStack.EMPTY;
	private int restSearchCooldown = 100;
	private Vec3 lastProgressPos = Vec3.ZERO;
	private int stuckTicks = 0;

	public float flap;
	public float flapSpeed;
	public float oFlapSpeed;
	public float oFlap;
	private float flapping = 1.0F;

	public PigeonEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
		this.moveControl = new FlyingMoveControl(this, 14, false);
		this.setPathfindingMalus(PathType.WATER, -1.0F);
		this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1.0F);
		this.setPathfindingMalus(PathType.FIRE, -1.0F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 8.0D)
			.add(Attributes.FLYING_SPEED, 0.58D)
			.add(Attributes.MOVEMENT_SPEED, 0.25D);
	}

	public static boolean checkPigeonSpawnRules(
		final EntityType<PigeonEntity> type,
		final LevelAccessor level,
		final EntitySpawnReason reason,
		final BlockPos pos,
		final RandomSource random
	) {
		return (level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
			|| level.getBlockState(pos.below()).is(BlockTags.PARROTS_SPAWNABLE_ON))
			&& Animal.isBrightEnoughToSpawn(level, pos);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_VARIANT, 0);
		builder.define(DATA_CARGO, CARGO_NONE);
	}

	public int getVariant() {
		return Mth.clamp(this.entityData.get(DATA_VARIANT), 0, VARIANT_COUNT - 1);
	}

	public void setVariant(final int variant) {
		this.entityData.set(DATA_VARIANT, Mth.clamp(variant, 0, VARIANT_COUNT - 1));
	}

	public int getCargoType() {
		return Mth.clamp(this.entityData.get(DATA_CARGO), CARGO_NONE, CARGO_LETTER);
	}

	public void setCargoType(final int cargoType) {
		this.entityData.set(DATA_CARGO, Mth.clamp(cargoType, CARGO_NONE, CARGO_LETTER));
	}

	public boolean isInCourierMission() {
		return this.missionState != MISSION_NONE || this.getCargoType() != CARGO_NONE;
	}

	public void setHomePigeonhole(final @Nullable BlockPos pos) {
		this.homePigeonhole = pos != null ? pos.immutable() : null;
	}

	public void startPickupMission(
		final BlockPos mailboxPos,
		final int cargoType,
		final boolean foodBoosted,
		final boolean despawnAfter
	) {
		this.startPickupMission(mailboxPos, cargoType, foodBoosted, despawnAfter, null, ItemStack.EMPTY);
	}

	/**
	 * Starts a visible swoop-down pickup mission to a Mailbox, equips the cargo (letter or package),
	 * and either flies a real 3D obstacle-avoiding route directly to {@code directTargetMailbox} (if loaded
	 * in the simulation area) or takes off skyward for long-distance delivery!
	 */
	public void startPickupMission(
		final BlockPos mailboxPos,
		final int cargoType,
		final boolean foodBoosted,
		final boolean despawnAfter,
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
		this.missionState = MISSION_PICKUP_APPROACH;
		this.lastProgressPos = this.position();
		this.stuckTicks = 0;
		double dist = this.position().distanceTo(Vec3.atCenterOf(mailboxPos));
		this.missionTimer = Mth.clamp((int) Math.ceil(dist / 0.30D) + 10, 26, 120);
		this.setNoGravity(true);
		this.setCargoType(CARGO_NONE);
	}

	/**
	 * Immediate fast takeoff when handed mail directly by right-clicking a live pigeon;
	 * remembers its starting point so it returns and becomes a normal pigeon afterward.
	 */
	public void startDirectCourierFlight(final int cargoType) {
		this.homeReturnPos = this.blockPosition().immutable();
		this.pendingCargoType = cargoType;
		this.setCargoType(cargoType);
		this.despawnAfterMission = false;
		this.missionState = MISSION_FLY_AWAY;
		this.missionTimer = 28;
		this.lastProgressPos = this.position();
		this.stuckTicks = 0;
		this.setNoGravity(true);
		this.setDeltaMovement(0.0D, 0.25D, 0.0D);
	}

	/**
	 * Starts a visible fast swoop-down delivery mission to a target Mailbox carrying the actual mail item!
	 */
	public void startDeliveryMission(final BlockPos targetMailboxPos, final ItemStack mailStack, final int cargoType) {
		this.missionTargetPos = targetMailboxPos.immutable();
		this.homeReturnPos = null;
		this.carryingDeliveryMail = mailStack.copy();
		this.pendingCargoType = cargoType;
		this.setCargoType(cargoType);
		this.despawnAfterMission = true;
		this.missionState = MISSION_DELIVER_APPROACH;
		this.missionTimer = 26;
		this.lastProgressPos = this.position();
		this.stuckTicks = 0;
		this.setNoGravity(true);
	}

	@Override
	protected PathNavigation createNavigation(final Level level) {
		FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
		nav.setCanOpenDoors(false);
		nav.setCanFloat(true);
		return nav;
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.35D));
		this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
		this.goalSelector.addGoal(3, new TemptGoal(this, 1.1D, this::isFood, false));
		this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1D));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	public boolean isFood(final ItemStack stack) {
		return MailboxMenu.isDayFood(stack);
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (MailData.isMailable(stack) && !this.isBaby() && !this.isInCourierMission()) {
			if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
				String addr = MailData.getAddress(stack);
				if (addr.isEmpty()) {
					player.sendOverlayMessage(Component.literal("Сначала приклейте адресную метку к письму/посылке!").withStyle(ChatFormatting.RED));
					return InteractionResult.FAIL;
				}
				ItemStack toSend = stack.copyWithCount(1);
				if (MailData.getSender(toSend).isEmpty()) {
					MailData.setSender(toSend, player.getName().getString());
				}
				int cargo = MailData.isPackage(toSend) ? CARGO_PACKAGE : CARGO_LETTER;
				if (MailDeliveryManager.dispatchMailDirectFromCourier(serverLevel, this.blockPosition(), toSend, this.getVariant())) {
					if (!player.isCreative()) {
						stack.shrink(1);
					}
					this.startDirectCourierFlight(cargo);
					serverLevel.playSound(null, this.blockPosition(), ModSounds.COURIER_MAIL_PICKUP, SoundSource.NEUTRAL, 0.9F, 1.05F);
					player.sendOverlayMessage(Component.literal("Голубь понёс почту по адресу: " + addr).withStyle(ChatFormatting.AQUA));
					return InteractionResult.SUCCESS;
				}
				player.sendOverlayMessage(Component.literal("Почтовый ящик «" + addr + "» не найден в мире!").withStyle(ChatFormatting.RED));
				return InteractionResult.FAIL;
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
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
		// Couriers must never die or take chip damage accidentally from walls, ceilings, or tight mailboxes.
		if (source.is(DamageTypes.IN_WALL)
			|| source.is(DamageTypes.FLY_INTO_WALL)
			|| source.is(DamageTypes.CRAMMING)
			|| source.is(DamageTypes.FALL)) {
			return false;
		}
		if (this.isInCourierMission()
			&& (source.is(DamageTypes.CACTUS)
				|| source.is(DamageTypes.SWEET_BERRY_BUSH)
				|| source.is(DamageTypes.STALAGMITE)
				|| source.is(DamageTypes.FREEZE)
				|| source.is(DamageTypes.DROWN))) {
			return false;
		}
		return super.hurtServer(level, source, amount);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		this.calculateFlapping();

		if (!this.level().isClientSide() && this.isOnFire() && !(this instanceof CharredPigeonEntity) && this.level() instanceof ServerLevel sl) {
			CharredPigeonEntity charred = ModEntities.CHARRED_PIGEON.create(sl, EntitySpawnReason.CONVERSION);
			if (charred != null) {
				charred.setPos(this.getX(), this.getY(), this.getZ());
				charred.setYRot(this.getYRot());
				charred.setXRot(this.getXRot());
				charred.setBaby(this.isBaby());
				sl.addFreshEntity(charred);
				sl.playSound(null, this.blockPosition(), ModSounds.CHARRED_PIGEON_AMBIENT, SoundSource.NEUTRAL, 0.9F, 1.0F);
				this.flushCarriedMailOnInterrupt(sl);
				this.discard();
				return;
			}
		}

		// Client visual trail while flying on courier duty
		if (this.level().isClientSide()) {
			if (this.getCargoType() != CARGO_NONE && (this.tickCount % 4) == 0) {
				this.level().addParticle(
					this instanceof CharredPigeonEntity ? ParticleTypes.FLAME : ParticleTypes.CLOUD,
					this.getX(),
					this.getY() + 0.1D,
					this.getZ(),
					0.0D, -0.01D, 0.0D
				);
			}
			return;
		}

		if (this.missionState != MISSION_NONE && this.level() instanceof ServerLevel sl) {
			this.tickCourierMission(sl);
			return;
		}

		// Normal gentle descent when gliding
		Vec3 vel = this.getDeltaMovement();
		if (!this.onGround() && vel.y < 0.0D) {
			this.setDeltaMovement(vel.multiply(1.0D, 0.65D, 1.0D));
		}

		if (this.level() instanceof ServerLevel sl) {
			this.restSearchCooldown--;
			if (this.restSearchCooldown <= 0) {
				this.restSearchCooldown = 100 + this.random.nextInt(120);
				if (sl.isRaining() || this.random.nextFloat() < 0.45F) {
					this.tryEnterNearbyPigeonhole(sl);
				}
			}
		}
	}

	private void tickCourierMission(final ServerLevel level) {
		this.getNavigation().stop();
		this.missionTimer--;

		if ((this.tickCount % 12) == 0 && (this.missionState == MISSION_PICKUP_APPROACH
			|| this.missionState == MISSION_DELIVER_APPROACH
			|| this.missionState == MISSION_ROUTE_TO_TARGET
			|| this.missionState == MISSION_RETURN_HOME
			|| this.missionState == MISSION_FLY_AWAY)) {
			level.playSound(null, this.blockPosition(), this.getFlySound(), SoundSource.NEUTRAL, 0.6F, 1.05F);
		}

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
				this.setPos(perch.x, perch.y + Math.sin(this.tickCount * 0.4D) * 0.04D, perch.z);
				this.setDeltaMovement(Vec3.ZERO);
				if (this.missionTimer == 10) {
					this.setCargoType(this.pendingCargoType);
					level.playSound(null, this.blockPosition(), ModSounds.COURIER_MAIL_PICKUP, SoundSource.NEUTRAL, 0.9F, 1.05F);
					if (this.foodBoosted) {
						level.playSound(null, this.blockPosition(), ModSounds.PIGEON_EAT, SoundSource.NEUTRAL, 0.85F, 1.1F);
						level.sendParticles(ParticleTypes.HEART, perch.x, perch.y + 0.5D, perch.z, 4, 0.25D, 0.2D, 0.25D, 0.02D);
					}
				}
				if (this.missionTimer <= 0) {
					if (this.routeFinalTargetPos != null && !this.carryingDeliveryMail.isEmpty()
						&& MailDeliveryManager.isWithinLiveRouteRange(this.blockPosition(), this.routeFinalTargetPos)
						&& level.isPositionEntityTicking(this.routeFinalTargetPos)) {
						BlockPos originBp = this.missionTargetPos != null ? this.missionTargetPos : this.blockPosition();
						this.routeWaypoints = CourierRoutePlanner.computeRoute(level, originBp, this.routeFinalTargetPos, this.fireImmune());
						this.routeIndex = 0;
						this.missionTargetPos = this.routeFinalTargetPos;
						double dist = this.position().distanceTo(Vec3.atCenterOf(this.routeFinalTargetPos));
						this.missionState = MISSION_ROUTE_TO_TARGET;
						this.missionTimer = Mth.clamp((int) Math.ceil(dist / 0.20D) + 80, 80, 600);
						this.lastProgressPos = this.position();
						this.stuckTicks = 0;
					} else {
						// Target is > 4 chunks away or remote queue handles arrival: snappy fast takeoff!
						this.missionState = MISSION_FLY_AWAY;
						this.missionTimer = 26;
					}
				}
			}
			case MISSION_ROUTE_TO_TARGET -> {
				if (this.routeFinalTargetPos == null || this.carryingDeliveryMail.isEmpty()) {
					this.beginReturnOrFlyAway();
					break;
				}
				if ((this.tickCount % 16) == 0 && (!MailDeliveryManager.isWithinLiveRouteRange(this.blockPosition(), this.routeFinalTargetPos)
					|| !level.isPositionEntityTicking(this.routeFinalTargetPos))) {
					this.handoffToRemoteQueue();
					this.missionState = MISSION_FLY_AWAY;
					this.missionTimer = 22;
					break;
				}
				Vec3 goalPerch = CourierRoutePlanner.findSafePerchPoint(level, this.routeFinalTargetPos, 1.02D);
				Vec3 nextTarget = goalPerch;
				if (this.routeIndex < this.routeWaypoints.size()) {
					nextTarget = this.routeWaypoints.get(this.routeIndex);
					if (this.position().distanceTo(nextTarget) < 0.9D) {
						this.routeIndex++;
						nextTarget = this.routeIndex < this.routeWaypoints.size() ? this.routeWaypoints.get(this.routeIndex) : goalPerch;
					}
				}
				double speed = this.foodBoosted ? 0.34D : 0.27D;
				Vec3 safeVel = CourierRoutePlanner.steerSafely(level, this.position(), nextTarget, speed, this.fireImmune());
				this.setDeltaMovement(safeVel);
				if (safeVel.lengthSqr() > 0.0001D) {
					float yaw = (float) (Mth.atan2(safeVel.z, safeVel.x) * Mth.RAD_TO_DEG) - 90.0F;
					this.setYRot(yaw);
					this.yBodyRot = yaw;
					this.yHeadRot = yaw;
				}
				if (this.checkStuck()) {
					this.setPos(goalPerch.x, goalPerch.y, goalPerch.z);
					this.setDeltaMovement(Vec3.ZERO);
					this.missionState = MISSION_DELIVER_PERCH;
					this.missionTimer = 18;
					break;
				}
				if (this.position().distanceTo(goalPerch) < 0.9D || this.missionTimer <= 0) {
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
				this.setPos(perch.x, perch.y + Math.sin(this.tickCount * 0.4D) * 0.04D, perch.z);
				this.setDeltaMovement(Vec3.ZERO);
				if (this.missionTimer == 10) {
					this.completeDeliveryIntoMailbox(level);
					this.setCargoType(CARGO_NONE);
					level.sendParticles(ParticleTypes.HAPPY_VILLAGER, perch.x, perch.y + 0.4D, perch.z, 6, 0.3D, 0.2D, 0.3D, 0.02D);
				}
				if (this.missionTimer <= 0) {
					this.beginReturnOrFlyAway();
				}
			}
			case MISSION_FLY_AWAY -> {
				double angle = this.tickCount * 0.16D;
				Vec3 move = new Vec3(Math.cos(angle) * 0.22D, 0.26D, Math.sin(angle) * 0.22D);
				this.setDeltaMovement(move);
				float yaw = (float) (Mth.atan2(move.z, move.x) * Mth.RAD_TO_DEG) - 90.0F;
				this.setYRot(yaw);
				this.yBodyRot = yaw;
				this.yHeadRot = yaw;
				if (this.missionTimer <= 0) {
					if (!this.despawnAfterMission && this.getReturnDestination() != null) {
						this.startReturnHome(level);
					} else {
						this.finishCourierMission(level);
					}
				}
			}
			case MISSION_RETURN_HOME -> {
				BlockPos home = this.getReturnDestination();
				if (home == null || !level.isLoaded(home)) {
					this.finishCourierMission(level);
					break;
				}
				Vec3 homeVec = Vec3.atCenterOf(home).add(0.0D, 0.35D, 0.0D);
				if (!MailDeliveryManager.isWithinLiveRouteRange(this.blockPosition(), home)) {
					this.setPos(homeVec.x, homeVec.y, homeVec.z);
					this.setDeltaMovement(Vec3.ZERO);
					this.finishCourierMission(level);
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
				Vec3 safeVel = CourierRoutePlanner.steerSafely(level, this.position(), nextTarget, 0.32D, this.fireImmune());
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
					this.finishCourierMission(level);
				}
			}
			default -> {
				this.finishCourierMission(level);
			}
		}
	}

	private @Nullable BlockPos getReturnDestination() {
		return this.homePigeonhole != null ? this.homePigeonhole : this.homeReturnPos;
	}

	private void beginReturnOrFlyAway() {
		if (!this.despawnAfterMission && this.getReturnDestination() != null && this.level() instanceof ServerLevel sl) {
			this.startReturnHome(sl);
		} else {
			this.missionState = MISSION_FLY_AWAY;
			this.missionTimer = 26;
		}
	}

	private void startReturnHome(final ServerLevel level) {
		BlockPos home = this.getReturnDestination();
		if (home == null) {
			this.finishCourierMission(level);
			return;
		}
		this.setCargoType(CARGO_NONE);
		this.missionTargetPos = home;
		this.routeFinalTargetPos = null;
		this.lastProgressPos = this.position();
		this.stuckTicks = 0;
		if (level.isLoaded(home) && MailDeliveryManager.isWithinLiveRouteRange(this.blockPosition(), home)) {
			this.routeWaypoints = CourierRoutePlanner.computeRoute(level, this.blockPosition(), home, this.fireImmune());
			this.routeIndex = 0;
			double dist = this.position().distanceTo(Vec3.atCenterOf(home));
			this.missionState = MISSION_RETURN_HOME;
			this.missionTimer = Mth.clamp((int) Math.ceil(dist / 0.22D) + 80, 60, 500);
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

	private Vec3 getPerchPoint() {
		if (this.missionTargetPos == null) {
			return this.position();
		}
		if (this.level() instanceof ServerLevel sl) {
			return CourierRoutePlanner.findSafePerchPoint(sl, this.missionTargetPos, 1.02D);
		}
		return new Vec3(
			this.missionTargetPos.getX() + 0.5D,
			this.missionTargetPos.getY() + 1.02D,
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
			int kind = this instanceof CharredPigeonEntity ? MailDeliveryManager.COURIER_CHARRED : MailDeliveryManager.COURIER_PIGEON;
			MailDeliveryManager.queueDirectDelivery(
				addr,
				this.carryingDeliveryMail,
				35L,
				new MailDeliveryManager.CourierInfo(kind, this.getVariant())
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
		// Fallback: re-queue preserving the exact same courier color if target mailbox was temporarily full/unloaded
		this.handoffToRemoteQueue();
	}

	private void flushCarriedMailOnInterrupt(final ServerLevel level) {
		if (!this.carryingDeliveryMail.isEmpty()) {
			this.completeDeliveryIntoMailbox(level);
		}
	}

	private void finishCourierMission(final ServerLevel level) {
		this.flushCarriedMailOnInterrupt(level);
		this.setCargoType(CARGO_NONE);
		this.setNoGravity(false);
		this.missionState = MISSION_NONE;
		this.missionTargetPos = null;
		this.routeFinalTargetPos = null;
		this.homeReturnPos = null;
		this.routeWaypoints = List.of();
		this.routeIndex = 0;
		this.foodBoosted = false;
		this.stuckTicks = 0;

		if (this.homePigeonhole != null && level.getBlockEntity(this.homePigeonhole) instanceof PigeonholeBlockEntity hole) {
			if (hole.tryAcceptPigeon(level, this)) {
				return;
			}
		}
		if (this.despawnAfterMission) {
			level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 5, 0.2D, 0.2D, 0.2D, 0.02D);
			this.discard();
		}
	}

	@Override
	public void die(final DamageSource source) {
		if (this.level() instanceof ServerLevel sl) {
			this.flushCarriedMailOnInterrupt(sl);
		}
		super.die(source);
	}

	private void tryEnterNearbyPigeonhole(final ServerLevel level) {
		BlockPos origin = this.homePigeonhole != null ? this.homePigeonhole : this.blockPosition();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -8; dx <= 8; dx++) {
			for (int dy = -3; dy <= 5; dy++) {
				for (int dz = -8; dz <= 8; dz++) {
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (level.getBlockEntity(cursor) instanceof PigeonholeBlockEntity hole && !hole.isFull()) {
						this.homePigeonhole = cursor.immutable();
						if (cursor.distSqr(this.blockPosition()) <= 9.0D) {
							hole.tryAcceptPigeon(level, this);
						} else {
							this.getNavigation().moveTo(cursor.getX() + 0.5D, cursor.getY() + 0.5D, cursor.getZ() + 0.5D, 1.15D);
						}
						return;
					}
				}
			}
		}
	}

	private void calculateFlapping() {
		this.oFlap = this.flap;
		this.oFlapSpeed = this.flapSpeed;
		this.flapSpeed = Mth.clamp(this.flapSpeed + (!this.onGround() ? 0.45F : -0.3F), 0.0F, 1.0F);
		if (!this.onGround() && this.flapping < 1.0F) {
			this.flapping = 1.0F;
		}
		this.flapping *= 0.9F;
		this.flap += this.flapping * 2.0F;
	}

	@Override
	public SpawnGroupData finalizeSpawn(
		final ServerLevelAccessor level,
		final DifficultyInstance difficulty,
		final EntitySpawnReason reason,
		final @Nullable SpawnGroupData spawnGroupData
	) {
		int roll = this.random.nextInt(100);
		int v = roll < 42 ? 0 : (roll < 62 ? 1 : (roll < 78 ? 2 : (roll < 90 ? 3 : (roll < 96 ? 4 : 5))));
		this.setVariant(v);
		return super.finalizeSpawn(level, difficulty, reason, spawnGroupData);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner) {
		PigeonEntity baby = ModEntities.PIGEON.create(level, EntitySpawnReason.BREEDING);
		if (baby != null) {
			int v = (partner instanceof PigeonEntity p && this.random.nextBoolean()) ? p.getVariant() : this.getVariant();
			baby.setVariant(v);
		}
		return baby;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Variant", this.getVariant());
		output.putInt("CargoType", this.getCargoType());
		if (this.homePigeonhole != null) {
			output.putLong("HomePigeonhole", this.homePigeonhole.asLong());
		}
		if (this.homeReturnPos != null) {
			output.putLong("HomeReturnPos", this.homeReturnPos.asLong());
		}
		output.putBoolean("DespawnAfterMission", this.despawnAfterMission);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setVariant(input.getIntOr("Variant", 0));
		this.setCargoType(input.getIntOr("CargoType", CARGO_NONE));
		this.homePigeonhole = input.getLong("HomePigeonhole").map(BlockPos::of).orElse(null);
		this.homeReturnPos = input.getLong("HomeReturnPos").map(BlockPos::of).orElse(null);
		this.despawnAfterMission = input.getBooleanOr("DespawnAfterMission", false);
	}

	protected SoundEvent getFlySound() {
		return ModSounds.PIGEON_FLY;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return ModSounds.PIGEON_AMBIENT;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(final DamageSource source) {
		return ModSounds.PIGEON_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return ModSounds.PIGEON_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(ModSounds.PIGEON_STEP, 0.15F, 1.0F);
	}
}
