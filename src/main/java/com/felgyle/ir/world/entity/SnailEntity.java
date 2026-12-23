package com.felgyle.ir.world.entity;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.inventory.MailboxMenu;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Medium-sized Snail (~0.88b wild / ~1.27b mail carrier with flagpole at render scale 0.45):
 * - Wild variant: spotless cream body and spiral shell, no harness/bags/flagpole/straps
 * - Mail variant: leather harness, saddlebags, seat, and animated winged-envelope flagpole
 * - Diet: grass, fern, bush, moss block, moss carpet, carrot, and beetroot
 * - Can be dispatched from the Mailbox 3rd food slot (snail courier) or handed mail directly
 */
public class SnailEntity extends Animal {
	private static final int MISSION_NONE = 0;
	private static final int MISSION_PICKUP_APPROACH = 1;
	private static final int MISSION_PICKUP_WAIT = 2;
	private static final int MISSION_ROUTE_TO_TARGET = 3;
	private static final int MISSION_DELIVER_APPROACH = 4;
	private static final int MISSION_DELIVER_WAIT = 5;
	private static final int MISSION_CRAWL_AWAY = 6;

	private static final EntityDataAccessor<Boolean> DATA_MAIL_COURIER = SynchedEntityData.defineId(
		SnailEntity.class,
		EntityDataSerializers.BOOLEAN
	);

	private @Nullable BlockPos missionTargetPos;
	private @Nullable BlockPos routeFinalTargetPos;
	private int missionState = MISSION_NONE;
	private int missionTimer = 0;
	private boolean foodBoosted = false;
	private boolean despawnAfterMission = false;
	private ItemStack carryingDeliveryMail = ItemStack.EMPTY;

	public SnailEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 12.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.14D)
			.add(Attributes.STEP_HEIGHT, 1.0D);
	}

	public static boolean checkSnailSpawnRules(
		final EntityType<SnailEntity> type,
		final LevelAccessor level,
		final EntitySpawnReason reason,
		final BlockPos pos,
		final RandomSource random
	) {
		return level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
			&& Animal.isBrightEnoughToSpawn(level, pos);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_MAIL_COURIER, false);
	}

	public boolean isMailCourier() {
		return this.entityData.get(DATA_MAIL_COURIER);
	}

	public void setMailCourier(final boolean mailCourier) {
		this.entityData.set(DATA_MAIL_COURIER, mailCourier);
	}

	public boolean isInCourierMission() {
		return this.missionState != MISSION_NONE;
	}

	public void startPickupMission(
		final BlockPos mailboxPos,
		final boolean foodBoosted,
		final boolean despawnAfter,
		final @Nullable BlockPos directTargetMailbox,
		final ItemStack directMailStack
	) {
		this.missionTargetPos = mailboxPos.immutable();
		this.routeFinalTargetPos = directTargetMailbox != null ? directTargetMailbox.immutable() : null;
		this.carryingDeliveryMail = directMailStack.isEmpty() ? ItemStack.EMPTY : directMailStack.copy();
		this.foodBoosted = foodBoosted;
		this.despawnAfterMission = despawnAfter;
		this.missionState = MISSION_PICKUP_APPROACH;
		this.missionTimer = 80;
		this.setMailCourier(false);
	}

	public void startDeliveryMission(final BlockPos targetMailboxPos, final ItemStack mailStack) {
		this.missionTargetPos = targetMailboxPos.immutable();
		this.carryingDeliveryMail = mailStack.copy();
		this.despawnAfterMission = true;
		this.setMailCourier(true);
		this.missionState = MISSION_DELIVER_APPROACH;
		this.missionTimer = 90;
	}

	public void startDirectCourierMission() {
		this.setMailCourier(true);
		this.despawnAfterMission = false;
		this.missionState = MISSION_CRAWL_AWAY;
		this.missionTimer = 90;
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.35D));
		this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
		this.goalSelector.addGoal(3, new TemptGoal(this, 1.15D, this::isFood, false));
		this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1D));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9D));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	public boolean isFood(final ItemStack stack) {
		return MailboxMenu.isSnailFood(stack);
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
				if (MailDeliveryManager.dispatchMailDirectFromSnail(serverLevel, this.blockPosition(), toSend)) {
					if (!player.isCreative()) {
						stack.shrink(1);
					}
					this.startDirectCourierMission();
					serverLevel.playSound(null, this.blockPosition(), ModSounds.COURIER_MAIL_PICKUP, SoundSource.NEUTRAL, 0.85F, 0.85F);
					player.sendOverlayMessage(Component.literal("Улитка повезла почту по адресу: " + addr).withStyle(ChatFormatting.GREEN));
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
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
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
		if (this.level().isClientSide()) {
			return;
		}
		if (this.missionState != MISSION_NONE && this.level() instanceof ServerLevel sl) {
			this.tickCourierMission(sl);
		}
	}

	private void tickCourierMission(final ServerLevel level) {
		this.missionTimer--;
		double speedMod = this.foodBoosted ? 1.55D : 1.15D;

		switch (this.missionState) {
			case MISSION_PICKUP_APPROACH -> {
				if (this.missionTargetPos == null) {
					this.finishMission(level);
					return;
				}
				Vec3 target = Vec3.atBottomCenterOf(this.missionTargetPos);
				this.getNavigation().moveTo(target.x, target.y, target.z, speedMod);
				if (this.position().distanceTo(target) < 1.85D || this.missionTimer <= 0) {
					this.getNavigation().stop();
					this.missionState = MISSION_PICKUP_WAIT;
					this.missionTimer = 28;
				}
			}
			case MISSION_PICKUP_WAIT -> {
				this.getNavigation().stop();
				if (this.missionTimer == 16) {
					this.setMailCourier(true);
					level.playSound(null, this.blockPosition(), ModSounds.COURIER_MAIL_PICKUP, SoundSource.NEUTRAL, 0.85F, 0.85F);
					if (this.foodBoosted) {
						level.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.9D, this.getZ(), 4, 0.25D, 0.2D, 0.25D, 0.02D);
					}
				}
				if (this.missionTimer <= 0) {
					if (this.routeFinalTargetPos != null && !this.carryingDeliveryMail.isEmpty()
						&& level.isPositionEntityTicking(this.routeFinalTargetPos)) {
						this.missionTargetPos = this.routeFinalTargetPos;
						double dist = this.position().distanceTo(Vec3.atBottomCenterOf(this.routeFinalTargetPos));
						this.missionState = MISSION_ROUTE_TO_TARGET;
						this.missionTimer = Mth.clamp((int) Math.ceil(dist / 0.075D) + 180, 160, 2400);
					} else {
						this.missionState = MISSION_CRAWL_AWAY;
						this.missionTimer = 70;
					}
				}
			}
			case MISSION_ROUTE_TO_TARGET -> {
				if (this.routeFinalTargetPos == null || this.carryingDeliveryMail.isEmpty()) {
					this.missionState = MISSION_CRAWL_AWAY;
					this.missionTimer = 50;
					break;
				}
				if ((this.tickCount % 20) == 0 && !level.isPositionEntityTicking(this.routeFinalTargetPos)) {
					this.handoffToRemoteQueue();
					this.missionState = MISSION_CRAWL_AWAY;
					this.missionTimer = 40;
					break;
				}
				Vec3 goal = Vec3.atBottomCenterOf(this.routeFinalTargetPos);
				if ((this.tickCount % 16) == 0 || this.getNavigation().isDone()) {
					this.getNavigation().moveTo(goal.x, goal.y, goal.z, speedMod);
				}
				if (this.position().distanceTo(goal) < 2.1D || this.missionTimer <= 0) {
					this.getNavigation().stop();
					this.missionState = MISSION_DELIVER_WAIT;
					this.missionTimer = 26;
				}
			}
			case MISSION_DELIVER_APPROACH -> {
				if (this.missionTargetPos == null) {
					this.finishMission(level);
					return;
				}
				Vec3 target = Vec3.atBottomCenterOf(this.missionTargetPos);
				this.getNavigation().moveTo(target.x, target.y, target.z, 1.35D);
				if (this.position().distanceTo(target) < 1.95D || this.missionTimer <= 0) {
					this.getNavigation().stop();
					this.missionState = MISSION_DELIVER_WAIT;
					this.missionTimer = 26;
				}
			}
			case MISSION_DELIVER_WAIT -> {
				this.getNavigation().stop();
				if (this.missionTimer == 14) {
					this.completeDeliveryIntoMailbox(level);
					this.setMailCourier(false);
					level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.8D, this.getZ(), 6, 0.3D, 0.2D, 0.3D, 0.02D);
				}
				if (this.missionTimer <= 0) {
					this.missionState = MISSION_CRAWL_AWAY;
					this.missionTimer = 60;
				}
			}
			default -> {
				if ((this.tickCount % 20) == 0 && this.getNavigation().isDone()) {
					double angle = this.getRandom().nextDouble() * Mth.TWO_PI;
					this.getNavigation().moveTo(
						this.getX() + Math.cos(angle) * 8.0D,
						this.getY(),
						this.getZ() + Math.sin(angle) * 8.0D,
						1.05D
					);
				}
				if (this.missionTimer <= 0) {
					this.finishMission(level);
				}
			}
		}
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
				60L,
				new MailDeliveryManager.CourierInfo(MailDeliveryManager.COURIER_SNAIL, 0)
			);
		}
		this.carryingDeliveryMail = ItemStack.EMPTY;
		this.routeFinalTargetPos = null;
	}

	private void completeDeliveryIntoMailbox(final ServerLevel level) {
		if (this.carryingDeliveryMail.isEmpty()) {
			return;
		}
		if (this.missionTargetPos != null && level.getBlockEntity(this.missionTargetPos) instanceof MailboxBlockEntity mailbox) {
			if (mailbox.receiveMail(this.carryingDeliveryMail)) {
				this.carryingDeliveryMail = ItemStack.EMPTY;
				this.routeFinalTargetPos = null;
				return;
			}
		}
		this.handoffToRemoteQueue();
	}

	private void finishMission(final ServerLevel level) {
		if (!this.carryingDeliveryMail.isEmpty()) {
			this.completeDeliveryIntoMailbox(level);
		}
		this.setMailCourier(false);
		this.missionState = MISSION_NONE;
		this.missionTargetPos = null;
		this.routeFinalTargetPos = null;
		this.foodBoosted = false;
		if (this.despawnAfterMission) {
			level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.3D, this.getZ(), 5, 0.25D, 0.2D, 0.25D, 0.02D);
			this.discard();
		}
	}

	@Override
	public void die(final DamageSource source) {
		if (this.level() instanceof ServerLevel sl && !this.carryingDeliveryMail.isEmpty()) {
			this.completeDeliveryIntoMailbox(sl);
		}
		super.die(source);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner) {
		return ModEntities.SNAIL.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("MailCourier", this.isMailCourier());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setMailCourier(input.getBooleanOr("MailCourier", false));
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.SLIME_HURT_SMALL;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return SoundEvents.SLIME_DEATH_SMALL;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.12F, 1.35F);
	}
}
