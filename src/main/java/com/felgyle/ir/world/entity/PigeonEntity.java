package com.felgyle.ir.world.entity;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.mail.block.PigeonholeBlockEntity;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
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
 * Envelope Courier Pigeon: 7 plumage variants, flies and walks, nests in Pigeonholes,
 * breeds with seeds, and puts on a mailman hat & backpack to deliver addressed letters and packages!
 */
public class PigeonEntity extends Animal {
	public static final int VARIANT_COUNT = 7;
	private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(
		PigeonEntity.class,
		EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Boolean> DATA_DELIVERING = SynchedEntityData.defineId(
		PigeonEntity.class,
		EntityDataSerializers.BOOLEAN
	);

	private @Nullable BlockPos homePigeonhole;
	private int courierFlightTicks = 0;
	private int restSearchCooldown = 200;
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
			.add(Attributes.FLYING_SPEED, 0.56D)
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
		builder.define(DATA_DELIVERING, false);
	}

	public int getVariant() {
		return Mth.clamp(this.entityData.get(DATA_VARIANT), 0, VARIANT_COUNT - 1);
	}

	public void setVariant(final int variant) {
		this.entityData.set(DATA_VARIANT, Mth.clamp(variant, 0, VARIANT_COUNT - 1));
	}

	public boolean isDelivering() {
		return this.entityData.get(DATA_DELIVERING);
	}

	public void setDelivering(final boolean delivering) {
		this.entityData.set(DATA_DELIVERING, delivering);
	}

	public void setHomePigeonhole(final @Nullable BlockPos pos) {
		this.homePigeonhole = pos != null ? pos.immutable() : null;
	}

	public void startCourierFlight() {
		this.setDelivering(true);
		this.courierFlightTicks = 75;
		this.setDeltaMovement(0.0D, 0.35D, 0.0D);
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
		return stack.is(Items.WHEAT_SEEDS)
			|| stack.is(Items.PUMPKIN_SEEDS)
			|| stack.is(Items.MELON_SEEDS)
			|| stack.is(Items.BEETROOT_SEEDS);
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (MailData.isMailable(stack) && !this.isBaby() && !this.isDelivering()) {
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
				if (MailDeliveryManager.dispatchMail(serverLevel, this.blockPosition(), toSend)) {
					if (!player.isCreative()) {
						stack.shrink(1);
					}
					this.startCourierFlight();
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
	public void aiStep() {
		super.aiStep();
		this.calculateFlapping();

		if (!this.level().isClientSide() && this.isOnFire() && !(this instanceof CharredPigeonEntity) && this.level() instanceof ServerLevel sl) {
			// Envelope signature mechanic: burning a pigeon chars it into a fire-immune Charred Pigeon!
			CharredPigeonEntity charred = ModEntities.CHARRED_PIGEON.create(sl, EntitySpawnReason.CONVERSION);
			if (charred != null) {
				charred.setPos(this.getX(), this.getY(), this.getZ());
				charred.setYRot(this.getYRot());
				charred.setXRot(this.getXRot());
				charred.setBaby(this.isBaby());
				sl.addFreshEntity(charred);
				sl.playSound(null, this.blockPosition(), ModSounds.CHARRED_PIGEON_AMBIENT, SoundSource.NEUTRAL, 0.9F, 1.0F);
				this.discard();
				return;
			}
		}

		// Slow gentle descent instead of taking fall damage
		Vec3 vel = this.getDeltaMovement();
		if (!this.onGround() && vel.y < 0.0D && !this.isDelivering()) {
			this.setDeltaMovement(vel.multiply(1.0D, 0.65D, 1.0D));
		}

		if (this.isDelivering()) {
			// Soar skyward while carrying mail!
			if (this.level().isClientSide()) {
				if ((this.tickCount & 3) == 0) {
					this.level().addParticle(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 0.0D, -0.02D, 0.0D);
				}
			} else {
				this.courierFlightTicks--;
				double angle = this.tickCount * 0.14D;
				this.setDeltaMovement(Math.cos(angle) * 0.24D, 0.24D, Math.sin(angle) * 0.24D);
				if ((this.tickCount % 12) == 0) {
					this.level().playSound(null, this.blockPosition(), this.getFlySound(), SoundSource.NEUTRAL, 0.65F, 1.05F);
				}
				if (this.courierFlightTicks <= 0) {
					// Return to home pigeonhole if it still exists, otherwise land back down without mail
					if (this.homePigeonhole != null && this.level() instanceof ServerLevel sl) {
						BlockEntity be = sl.getBlockEntity(this.homePigeonhole);
						if (be instanceof PigeonholeBlockEntity hole && hole.tryAcceptPigeon(sl, this)) {
							return;
						}
					}
					this.setDelivering(false);
				}
			}
		} else if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
			this.restSearchCooldown--;
			if (this.restSearchCooldown <= 0) {
				this.restSearchCooldown = 260 + this.random.nextInt(200);
				// Try to roost inside a nearby pigeonhole when raining or occasionally during the day
				if (sl.isRaining() || this.random.nextFloat() < 0.25F) {
					this.tryEnterNearbyPigeonhole(sl);
				}
			}
		}
	}

	private void tryEnterNearbyPigeonhole(final ServerLevel level) {
		BlockPos origin = this.homePigeonhole != null ? this.homePigeonhole : this.blockPosition();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -6; dx <= 6; dx++) {
			for (int dy = -3; dy <= 4; dy++) {
				for (int dz = -6; dz <= 6; dz++) {
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (level.getBlockEntity(cursor) instanceof PigeonholeBlockEntity hole && !hole.isFull()) {
						this.homePigeonhole = cursor.immutable();
						if (cursor.distSqr(this.blockPosition()) <= 6.25D) {
							hole.tryAcceptPigeon(level, this);
						} else {
							this.getNavigation().moveTo(cursor.getX() + 0.5D, cursor.getY() + 0.5D, cursor.getZ() + 0.5D, 1.1D);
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
		output.putBoolean("Delivering", this.isDelivering());
		output.putInt("CourierFlightTicks", this.courierFlightTicks);
		if (this.homePigeonhole != null) {
			output.putLong("HomePigeonhole", this.homePigeonhole.asLong());
		}
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setVariant(input.getIntOr("Variant", 0));
		this.setDelivering(input.getBooleanOr("Delivering", false));
		this.courierFlightTicks = input.getIntOr("CourierFlightTicks", 0);
		this.homePigeonhole = input.getLong("HomePigeonhole").map(BlockPos::of).orElse(null);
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
