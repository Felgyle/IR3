package com.okoro4ok.ir.world.entity;

import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.registry.ModEntities;
import com.okoro4ok.ir.registry.ModItems;
import com.okoro4ok.ir.registry.ModSounds;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Amphibious river otter ported from Critters and Companions:
 * - Swims smoothly underwater and occasionally floats playfully on its back.
 * - Spawns with a favorite pebble (1 of 4 shapes) with a 60% chance, visibly held in its paw.
 * - 11% chance to spawn left-handed (vanilla Minecraft left-handed chance), holding its pebble in the left paw.
 * - Only the single nearest eligible otter approaches and stands on its hind legs begging when a player holds stone.
 * - Trades its pebble for 1 stone block via right-click OR by picking up a dropped stone block!
 * - Breeds with any fish except pufferfish.
 */
public class OtterEntity extends AbstractCritterEntity {
	public static final int PEBBLE_VARIANT_COUNT = 4;

	private static final EntityDataAccessor<Boolean> DATA_FLOATING = SynchedEntityData.defineId(
		OtterEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<Boolean> DATA_EATING = SynchedEntityData.defineId(
		OtterEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<Boolean> DATA_BEGGING = SynchedEntityData.defineId(
		OtterEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<Boolean> DATA_HAS_PEBBLE = SynchedEntityData.defineId(
		OtterEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<Integer> DATA_PEBBLE_VARIANT = SynchedEntityData.defineId(
		OtterEntity.class,
		EntityDataSerializers.INT
	);
	private static final EntityDataAccessor<Boolean> DATA_LEFT_HANDED = SynchedEntityData.defineId(
		OtterEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<String> DATA_STORED_STONE = SynchedEntityData.defineId(
		OtterEntity.class,
		EntityDataSerializers.STRING
	);

	private int floatTicks;
	private int floatCooldown = 120;
	private int eatTicks;

	// Client-side smoothed swim, eat, and cat-like begging blend
	private float prevSwimAmount;
	private float swimAmount;
	private float prevEatAmount;
	private float eatAmount;
	private float prevBegAmount;
	private float begAmount;

	public OtterEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
		// Responsive land (1.0F) and water (0.65F) speed modifiers so otters move briskly on both land and river!
		this.moveControl = new SmoothSwimmingMoveControl<>(this, 85, 10, 0.65F, 1.0F, true);
		this.lookControl = new SmoothSwimmingLookControl(this, 10);
		this.setPathfindingMalus(PathType.WATER, 0.0F);
		if (!level.isClientSide()) {
			this.setLeftHandedPaw(this.random.nextFloat() < 0.11F);
			if (this.random.nextFloat() < 0.60F) {
				this.setHasPebble(true);
				this.setPebbleVariant(this.random.nextInt(PEBBLE_VARIANT_COUNT));
			}
		}
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_FLOATING, false);
		builder.define(DATA_EATING, false);
		builder.define(DATA_BEGGING, false);
		builder.define(DATA_HAS_PEBBLE, false);
		builder.define(DATA_PEBBLE_VARIANT, 0);
		builder.define(DATA_LEFT_HANDED, false);
		builder.define(DATA_STORED_STONE, "");
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("HasPebble", this.hasPebble());
		output.putInt("PebbleVariant", this.getPebbleVariant());
		output.putBoolean("LeftHandedPaw", this.isLeftHandedPaw());
		output.putString("StoredStone", this.getStoredStoneId());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setHasPebble(input.getBooleanOr("HasPebble", false));
		this.setPebbleVariant(Mth.clamp(input.getIntOr("PebbleVariant", 0), 0, PEBBLE_VARIANT_COUNT - 1));
		this.setLeftHandedPaw(input.getBooleanOr("LeftHandedPaw", false));
		this.setStoredStoneId(input.getStringOr("StoredStone", ""));
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(
		final ServerLevelAccessor level,
		final DifficultyInstance difficulty,
		final EntitySpawnReason spawnReason,
		final @Nullable SpawnGroupData groupData
	) {
		this.setLeftHandedPaw(level.getRandom().nextFloat() < 0.11F);
		if (level.getRandom().nextFloat() < 0.60F) {
			this.setHasPebble(true);
			this.setPebbleVariant(level.getRandom().nextInt(PEBBLE_VARIANT_COUNT));
		} else {
			this.setHasPebble(false);
		}
		return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 10.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.34D)
			.add(Attributes.ATTACK_DAMAGE, 2.0D);
	}

	@Override
	protected PathNavigation createNavigation(final Level level) {
		return new AmphibiousPathNavigation(this, level);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.45D));
		this.goalSelector.addGoal(2, new StrictFollowParentGoal(this, 1.32D));
		this.goalSelector.addGoal(2, new OtterTradeStoneGoal(this));
		this.goalSelector.addGoal(3, new OtterBegForStoneGoal(this));
		this.goalSelector.addGoal(4, new BreedGoal(this, 1.05D));
		this.goalSelector.addGoal(5, new TemptGoal(this, 1.15D, this::isFood, false));
		this.goalSelector.addGoal(6, new BabyParentLeashedGoal(this, new RandomSwimmingGoal(this, 1.0D, 30)));
		this.goalSelector.addGoal(7, new BabyParentLeashedGoal(this, new RandomStrollGoal(this, 1.0D, 45)));
		this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
	}

	@Override
	protected Goal createMoveGoal() {
		return new RandomStrollGoal(this, 1.0D, 40);
	}

	public boolean isFloating() {
		return this.entityData.get(DATA_FLOATING);
	}

	public void setFloating(final boolean floating) {
		this.entityData.set(DATA_FLOATING, floating);
	}

	public boolean isEating() {
		return this.entityData.get(DATA_EATING);
	}

	public void setEating(final boolean eating) {
		this.entityData.set(DATA_EATING, eating);
	}

	public boolean isBegging() {
		return this.entityData.get(DATA_BEGGING);
	}

	public void setBegging(final boolean begging) {
		this.entityData.set(DATA_BEGGING, begging);
	}

	public boolean hasPebble() {
		return this.entityData.get(DATA_HAS_PEBBLE);
	}

	public void setHasPebble(final boolean hasPebble) {
		this.entityData.set(DATA_HAS_PEBBLE, hasPebble);
	}

	public int getPebbleVariant() {
		return Mth.clamp(this.entityData.get(DATA_PEBBLE_VARIANT), 0, PEBBLE_VARIANT_COUNT - 1);
	}

	public void setPebbleVariant(final int variant) {
		this.entityData.set(DATA_PEBBLE_VARIANT, Mth.clamp(variant, 0, PEBBLE_VARIANT_COUNT - 1));
	}

	public boolean isLeftHandedPaw() {
		return this.entityData.get(DATA_LEFT_HANDED);
	}

	public void setLeftHandedPaw(final boolean leftHanded) {
		this.entityData.set(DATA_LEFT_HANDED, leftHanded);
	}

	public String getStoredStoneId() {
		return this.entityData.get(DATA_STORED_STONE);
	}

	public void setStoredStoneId(final String stoneId) {
		this.entityData.set(DATA_STORED_STONE, stoneId == null ? "" : stoneId);
	}

	public boolean hasStoredStone() {
		return !this.getStoredStoneId().isEmpty();
	}

	public boolean canOfferTrade() {
		return this.hasPebble() || this.hasStoredStone();
	}

	public ItemStack createPebbleStack() {
		Item item = switch (this.getPebbleVariant()) {
			case 1 -> ModItems.THICK_PEBBLE;
			case 2 -> ModItems.FLAT_PEBBLE;
			case 3 -> ModItems.ELONGATED_PEBBLE;
			default -> ModItems.PEBBLE;
		};
		return new ItemStack(item);
	}

	/**
	 * Performs the 2-stage trade with the given stone block item:
	 * - 1st trade (hasPebble == true): returns the otter's pebble (1 of 4 shapes) and remembers the given stone block.
	 * - 2nd+ trade (hasStoredStone == true): returns the previously given stone block and remembers the newly given stone block.
	 */
	public ItemStack performStoneTrade(final Item givenStoneItem) {
		Identifier givenId = BuiltInRegistries.ITEM.getKey(givenStoneItem);
		String givenKey = givenId != null ? givenId.toString() : "minecraft:cobblestone";

		if (this.hasPebble()) {
			ItemStack reward = this.createPebbleStack();
			this.setHasPebble(false);
			this.setStoredStoneId(givenKey);
			return reward;
		}

		// 2nd trade: return the stone block that the player gave earlier!
		String prevKey = this.getStoredStoneId();
		Item rewardItem = Items.COBBLESTONE;
		if (!prevKey.isEmpty()) {
			Identifier parsed = Identifier.tryParse(prevKey);
			if (parsed != null) {
				Item lookedUp = BuiltInRegistries.ITEM.getValue(parsed);
				if (lookedUp != Items.AIR) {
					rewardItem = lookedUp;
				}
			}
		}
		this.setStoredStoneId(givenKey);
		return new ItemStack(rewardItem);
	}

	/**
	 * Returns true ONLY if this otter is the single closest eligible trading otter (holding a pebble or stored stone)
	 * to {@code targetPos} within 12 blocks, preventing an entire pack of otters from crowding the player.
	 */
	public boolean isClosestTradingOtterTo(final Vec3 targetPos) {
		if (!this.canOfferTrade() || this.hurtTime > 0) {
			return false;
		}
		double myDistSq = this.position().distanceToSqr(targetPos);
		List<OtterEntity> nearby = this.level().getEntitiesOfClass(
			OtterEntity.class,
			this.getBoundingBox().inflate(12.0D, 6.0D, 12.0D),
			other -> other != this
				&& other.isAlive()
				&& other.canOfferTrade()
				&& other.hurtTime <= 0
				&& !other.isInWater()
		);
		for (OtterEntity other : nearby) {
			double otherDistSq = other.position().distanceToSqr(targetPos);
			if (otherDistSq < myDistSq - 0.01D || (Math.abs(otherDistSq - myDistSq) <= 0.01D && other.getId() < this.getId())) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Matches ANY stone block in Minecraft or mods (by stone tags, BASEDRUM stone instrument, or stone sound types),
	 * excluding only our own tiny decorative pebbles.
	 */
	public static boolean isTradeableStone(final ItemStack stack) {
		if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
			return false;
		}
		Block block = blockItem.getBlock();
		if (block == ModBlocks.PEBBLE
			|| block == ModBlocks.THICK_PEBBLE
			|| block == ModBlocks.FLAT_PEBBLE
			|| block == ModBlocks.ELONGATED_PEBBLE) {
			return false;
		}
		BlockState state = block.defaultBlockState();
		SoundType sound = state.getSoundType();
		return state.instrument() == NoteBlockInstrument.BASEDRUM
			|| state.is(BlockTags.BASE_STONE_OVERWORLD)
			|| state.is(BlockTags.BASE_STONE_NETHER)
			|| state.is(BlockTags.STONE_BRICKS)
			|| state.is(BlockTags.STONE_ORE_REPLACEABLES)
			|| state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
			|| state.is(BlockTags.WALLS)
			|| state.is(BlockTags.TERRACOTTA)
			|| sound == SoundType.STONE
			|| sound == SoundType.DEEPSLATE
			|| sound == SoundType.POLISHED_DEEPSLATE
			|| sound == SoundType.DEEPSLATE_BRICKS
			|| sound == SoundType.DEEPSLATE_TILES
			|| sound == SoundType.TUFF
			|| sound == SoundType.TUFF_BRICKS
			|| sound == SoundType.POLISHED_TUFF
			|| sound == SoundType.CALCITE
			|| sound == SoundType.BASALT
			|| sound == SoundType.NETHERRACK
			|| sound == SoundType.NETHER_BRICKS
			|| sound == SoundType.DRIPSTONE_BLOCK
			|| sound == SoundType.MUD_BRICKS
			|| sound == SoundType.LODESTONE;
	}

	@Override
	public int getMaxAirSupply() {
		return 4800;
	}

	@Override
	public void travel(final Vec3 travelVector) {
		if (this.isEffectiveAi() && this.isInWater()) {
			this.moveRelative(this.getSpeed(), travelVector);
			this.move(MoverType.SELF, this.getDeltaMovement());
			Vec3 motion = this.getDeltaMovement().scale(0.9D);
			if (this.isFloating()) {
				motion = new Vec3(motion.x * 0.7D, 0.02D, motion.z * 0.7D);
			}
			this.setDeltaMovement(motion);
		} else {
			super.travel(travelVector);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			if (this.eatTicks > 0) {
				this.eatTicks--;
				if (this.eatTicks == 0) {
					this.setEating(false);
				} else if (this.eatTicks % 8 == 0) {
					this.playSound(ModSounds.OTTER_EAT, 0.75F, 0.9F + this.random.nextFloat() * 0.2F);
				}
			}

			// While swimming in rivers, an otter without a pebble occasionally finds a fresh one
			if (!this.hasPebble() && this.isInWater() && this.random.nextInt(2400) == 0) {
				this.setHasPebble(true);
				this.setPebbleVariant(this.random.nextInt(PEBBLE_VARIANT_COUNT));
			}

			boolean atWaterSurface = this.isInWater()
				&& !this.isEyeInFluid(FluidTags.WATER)
				&& !this.onGround();
			if (this.isFloating()) {
				this.floatTicks--;
				if (!this.isInWater() || this.hurtTime > 0 || this.floatTicks <= 0) {
					this.setFloating(false);
					this.floatCooldown = 140 + this.random.nextInt(220);
				}
			} else if (atWaterSurface) {
				if (this.floatCooldown > 0) {
					this.floatCooldown--;
				} else if (this.random.nextInt(40) == 0) {
					this.setFloating(true);
					this.floatTicks = 80 + this.random.nextInt(100);
					this.getNavigation().stop();
				}
			}
		} else {
			this.prevSwimAmount = this.swimAmount;
			float targetSwim = this.isInWater() ? 1.0F : 0.0F;
			this.swimAmount = Mth.clamp(this.swimAmount + Mth.clamp(targetSwim - this.swimAmount, -0.16F, 0.16F), 0.0F, 1.0F);

			this.prevEatAmount = this.eatAmount;
			float targetEat = this.isEating() ? 1.0F : 0.0F;
			this.eatAmount = Mth.clamp(this.eatAmount + Mth.clamp(targetEat - this.eatAmount, -0.22F, 0.22F), 0.0F, 1.0F);

			this.prevBegAmount = this.begAmount;
			float targetBeg = (this.isBegging() && !this.isInWater()) ? 1.0F : 0.0F;
			this.begAmount = Mth.clamp(this.begAmount + Mth.clamp(targetBeg - this.begAmount, -0.18F, 0.18F), 0.0F, 1.0F);
		}
	}

	public float getSwimAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevSwimAmount, this.swimAmount);
	}

	public float getEatAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevEatAmount, this.eatAmount);
	}

	public float getBegAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevBegAmount, this.begAmount);
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		// Right-click 2-stage trade: take ONLY 1 stone block and hand over the otter's pebble (1st trade) or previously given stone (2nd trade)!
		if (this.canOfferTrade() && isTradeableStone(stack)) {
			if (!this.level().isClientSide()) {
				Item givenItem = stack.getItem();
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				ItemStack rewardStack = this.performStoneTrade(givenItem);
				this.setBegging(false);
				if (!player.getInventory().add(rewardStack)) {
					ItemEntity overflow = new ItemEntity(
						this.level(),
						player.getX(),
						player.getY() + 0.3D,
						player.getZ(),
						rewardStack
					);
					overflow.setPickUpDelay(0);
					this.level().addFreshEntity(overflow);
				}
				this.celebrateTrade();
			}
			return InteractionResult.SUCCESS;
		}

		boolean wasFood = this.isFood(stack);
		InteractionResult result = super.mobInteract(player, hand);
		if (wasFood && result.consumesAction() && !this.level().isClientSide()) {
			this.eatTicks = 28;
			this.setEating(true);
			this.playSound(ModSounds.OTTER_EAT, 0.9F, 1.0F);
		}
		return result;
	}

	private void celebrateTrade() {
		this.eatTicks = 20;
		this.setEating(true);
		this.playSound(ModSounds.OTTER_AMBIENT, 1.0F, 1.15F);
		if (this.level() instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(
				ParticleTypes.HEART,
				this.getX(),
				this.getY() + 0.65D,
				this.getZ(),
				5,
				0.25D,
				0.20D,
				0.25D,
				0.02D
			);
		}
	}

	@Override
	public boolean isFood(final ItemStack stack) {
		// Any fish EXCEPT pufferfish!
		return stack.is(ItemTags.FISHES) && !stack.is(Items.PUFFERFISH);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob otherParent) {
		return ModEntities.OTTER.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.OTTER_AMBIENT;
	}

	@Override
	protected SoundEvent getSwimSound() {
		return ModSounds.OTTER_SWIM;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return ModSounds.OTTER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.OTTER_DEATH;
	}

	public static boolean checkOtterSpawnRules(
		final EntityType<OtterEntity> type,
		final LevelAccessor level,
		final EntitySpawnReason reason,
		final BlockPos pos,
		final RandomSource random
	) {
		BlockState below = level.getBlockState(pos.below());
		return below.is(BlockTags.ANIMALS_SPAWNABLE_ON)
			|| below.is(Blocks.SAND)
			|| below.is(Blocks.GRAVEL)
			|| below.is(Blocks.CLAY)
			|| below.is(Blocks.MUD)
			|| level.getFluidState(pos).is(FluidTags.WATER);
	}

	/**
	 * ONLY the single nearest otter carrying a pebble approaches the stone-holding player,
	 * stands upright on its hind legs, and waves its paws like a begging cat while showing its pebble!
	 */
	private static final class OtterBegForStoneGoal extends Goal {
		private static final double BEG_RANGE = 8.0D;
		private static final double STOP_APPROACH_DIST = 2.6D;
		private final OtterEntity otter;
		private @Nullable Player player;

		private OtterBegForStoneGoal(final OtterEntity otter) {
			this.otter = otter;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (this.otter.isInWater() || this.otter.hurtTime > 0 || this.otter.isEating() || !this.otter.canOfferTrade()) {
				return false;
			}
			if (this.otter.isBabyTooFarFromParent(3.2D)) {
				return false;
			}
			Player found = this.findStoneHoldingPlayer();
			if (found == null || !this.otter.isClosestTradingOtterTo(found.position())) {
				return false;
			}
			this.player = found;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			return this.player != null
				&& this.player.isAlive()
				&& !this.otter.isInWater()
				&& this.otter.hurtTime <= 0
				&& this.otter.canOfferTrade()
				&& !this.otter.isBabyTooFarFromParent(3.6D)
				&& this.otter.distanceToSqr(this.player) <= (BEG_RANGE + 1.5D) * (BEG_RANGE + 1.5D)
				&& isPlayerHoldingStone(this.player)
				&& this.otter.isClosestTradingOtterTo(this.player.position());
		}

		@Override
		public void start() {
			this.otter.getNavigation().stop();
		}

		@Override
		public void tick() {
			if (this.player == null) {
				return;
			}
			this.otter.getLookControl().setLookAt(this.player, 35.0F, 35.0F);
			double distSq = this.otter.distanceToSqr(this.player);
			if (distSq > STOP_APPROACH_DIST * STOP_APPROACH_DIST) {
				this.otter.setBegging(false);
				this.otter.getNavigation().moveTo(this.player, 1.08D);
			} else {
				this.otter.getNavigation().stop();
				this.otter.setBegging(true);
				double dx = this.player.getX() - this.otter.getX();
				double dz = this.player.getZ() - this.otter.getZ();
				float desiredYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
				float nextYaw = Mth.approachDegrees(this.otter.getYRot(), desiredYaw, 18.0F);
				this.otter.setYRot(nextYaw);
				this.otter.yBodyRot = nextYaw;
				this.otter.yHeadRot = nextYaw;
			}
		}

		@Override
		public void stop() {
			this.otter.setBegging(false);
			this.otter.getNavigation().stop();
			this.player = null;
		}

		private @Nullable Player findStoneHoldingPlayer() {
			List<Player> players = this.otter.level().getEntitiesOfClass(
				Player.class,
				this.otter.getBoundingBox().inflate(BEG_RANGE, 4.0D, BEG_RANGE),
				p -> p.isAlive() && !p.isSpectator() && isPlayerHoldingStone(p) && this.otter.hasLineOfSight(p)
			);
			return players.stream()
				.min(Comparator.comparingDouble(this.otter::distanceToSqr))
				.orElse(null);
		}

		private static boolean isPlayerHoldingStone(final Player player) {
			return isTradeableStone(player.getMainHandItem()) || isTradeableStone(player.getOffhandItem());
		}
	}

	/**
	 * ONLY the single nearest otter carrying a pebble trots over to pick up 1 dropped stone block
	 * and tosses its pebble back to the player!
	 */
	private static final class OtterTradeStoneGoal extends Goal {
		private static final double SEARCH_RANGE = 6.5D;
		private final OtterEntity otter;
		private @Nullable ItemEntity targetStone;
		private int ticks;

		private OtterTradeStoneGoal(final OtterEntity otter) {
			this.otter = otter;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (this.otter.hurtTime > 0 || this.otter.isEating() || !this.otter.canOfferTrade()) {
				return false;
			}
			ItemEntity found = this.findNearbyDroppedStone();
			if (found == null || !this.otter.isClosestTradingOtterTo(found.position())) {
				return false;
			}
			this.targetStone = found;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			return this.targetStone != null
				&& this.targetStone.isAlive()
				&& !this.targetStone.getItem().isEmpty()
				&& this.otter.canOfferTrade()
				&& this.ticks < 120
				&& this.otter.distanceToSqr(this.targetStone) <= (SEARCH_RANGE + 2.0D) * (SEARCH_RANGE + 2.0D)
				&& this.otter.isClosestTradingOtterTo(this.targetStone.position());
		}

		@Override
		public void start() {
			this.ticks = 0;
			this.otter.setBegging(false);
		}

		@Override
		public void tick() {
			if (this.targetStone == null || !this.targetStone.isAlive()) {
				return;
			}
			this.ticks++;
			this.otter.getLookControl().setLookAt(this.targetStone, 35.0F, 35.0F);
			double distSq = this.otter.distanceToSqr(this.targetStone);
			if (distSq <= 1.55D * 1.55D) {
				this.completeTrade(this.targetStone);
				this.targetStone = null;
				return;
			}
			this.otter.getNavigation().moveTo(this.targetStone, 1.15D);
		}

		@Override
		public void stop() {
			this.otter.getNavigation().stop();
			this.targetStone = null;
			this.ticks = 0;
		}

		private void completeTrade(final ItemEntity stoneEntity) {
			// Consume ONLY 1 stone from the dropped stack!
			ItemStack stack = stoneEntity.getItem();
			Item givenItem = stack.getItem();
			if (stack.getCount() <= 1) {
				stoneEntity.discard();
			} else {
				stack.shrink(1);
				stoneEntity.setItem(stack);
			}

			// 1st trade -> tosses its pebble; 2nd+ trade -> returns the stone block previously given by player!
			ItemStack rewardStack = this.otter.performStoneTrade(givenItem);

			Level level = this.otter.level();
			ItemEntity droppedReward = new ItemEntity(
				level,
				this.otter.getX(),
				this.otter.getY() + 0.35D,
				this.otter.getZ(),
				rewardStack
			);
			Player nearestPlayer = level.getNearestPlayer(this.otter, 10.0D);
			if (nearestPlayer != null) {
				Vec3 toPlayer = nearestPlayer.position().add(0.0D, 0.5D, 0.0D).subtract(this.otter.position());
				double hLen = Math.max(0.001D, Math.hypot(toPlayer.x, toPlayer.z));
				double speed = Mth.clamp(hLen * 0.075D, 0.16D, 0.36D);
				droppedReward.setDeltaMovement((toPlayer.x / hLen) * speed, 0.24D, (toPlayer.z / hLen) * speed);
			} else {
				Vec3 look = this.otter.getLookAngle();
				droppedReward.setDeltaMovement(look.x * 0.22D, 0.24D, look.z * 0.22D);
			}
			droppedReward.setPickUpDelay(10);
			level.addFreshEntity(droppedReward);
			this.otter.celebrateTrade();
		}

		private @Nullable ItemEntity findNearbyDroppedStone() {
			List<ItemEntity> items = this.otter.level().getEntitiesOfClass(
				ItemEntity.class,
				this.otter.getBoundingBox().inflate(SEARCH_RANGE, 3.0D, SEARCH_RANGE),
				item -> item.isAlive() && !item.getItem().isEmpty() && isTradeableStone(item.getItem())
			);
			return items.stream()
				.min(Comparator.comparingDouble(this.otter::distanceToSqr))
				.orElse(null);
		}
	}
}
