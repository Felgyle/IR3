package com.okoro4ok.ir.world.entity;

import com.okoro4ok.ir.world.level.block.HollowLogBlock;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Shared base for tree-dwelling climbing lizards (Leopard Gecko).
 *
 * <p>Prefers tree bark/wood (#minecraft:logs, #minecraft:planks), any foliage (#minecraft:leaves),
 * vertical solid block faces, and crawling upside-down on undersides of branches/leaves/blocks.
 * Binds to a persistent "home tree" with a bee-like daily schedule: stays up on its home tree,
 * comes down several times per clear day to scurry around the base of its tree, and never leaves
 * its tree (immediately returning to shelter on bark/under foliage) during rain or thunderstorms.
 */
public abstract class AbstractClimbingCritterEntity extends AbstractCritterEntity {
	private static final EntityDataAccessor<Byte> DATA_CLIMB_FACE = SynchedEntityData.defineId(
		AbstractClimbingCritterEntity.class,
		EntityDataSerializers.BYTE
	);
	private static final EntityDataAccessor<Boolean> DATA_CLIMB_DESCENDING = SynchedEntityData.defineId(
		AbstractClimbingCritterEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	private static final EntityDataAccessor<Boolean> DATA_IN_HOLLOW_LOG = SynchedEntityData.defineId(
		AbstractClimbingCritterEntity.class,
		EntityDataSerializers.BOOLEAN
	);

	private static final Direction[] HORIZONTAL_DIRS = {
		Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
	};

	// Persistent home-tree, hollow-log housing (1 block = 1 resident), & daily routine state (server-side)
	private @Nullable BlockPos homeTreePos;
	private @Nullable BlockPos homeHollowLogPos;
	private @Nullable BlockPos avoidedHollowLogPos;
	private long avoidedHollowLogUntil;
	private int hollowLogScanCooldown;
	private int groundOutingTicksRemaining;
	private int ticksUntilNextOuting = 360;
	private int homeScanCooldown;

	// Server-side flag when gravity is suspended (perched on vertical surface or crawling upside-down on ceiling)
	private boolean perchedOnTrunk;
	private boolean goalClimbingActive;
	private int passiveClimbTicks;

	// Client-side smoothed trunk & ceiling climbing animation state
	private float prevClimbAmount;
	private float climbAmount;
	private float prevCeilingAmount;
	private float ceilingAmount;
	private float prevDescendAmount;
	private float descendAmount;
	private float climbWallYaw;
	private float prevClimbRollDeg;
	private float climbRollDeg;
	private float prevClimbAnimPos;
	private float climbAnimPos;
	private float prevClimbAnimSpeed;
	private float climbAnimSpeed;

	protected AbstractClimbingCritterEntity(final EntityType<? extends Animal> entityType, final Level level) {
		super(entityType, level);
		// Allow ground pathfinding seamlessly across tree foliage (#minecraft:leaves) so critters NEVER freeze on canopies!
		this.setPathfindingMalus(PathType.LEAVES, 0.0F);
		this.ticksUntilNextOuting = 240 + this.random.nextInt(320);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_CLIMB_FACE, (byte) 0);
		builder.define(DATA_CLIMB_DESCENDING, false);
		builder.define(DATA_IN_HOLLOW_LOG, false);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (this.homeTreePos != null) {
			output.putBoolean("HasHomeTree", true);
			output.putInt("HomeTreeX", this.homeTreePos.getX());
			output.putInt("HomeTreeY", this.homeTreePos.getY());
			output.putInt("HomeTreeZ", this.homeTreePos.getZ());
		} else {
			output.putBoolean("HasHomeTree", false);
		}
		if (this.homeHollowLogPos != null) {
			output.putBoolean("HasHomeHollowLog", true);
			output.putInt("HomeHollowLogX", this.homeHollowLogPos.getX());
			output.putInt("HomeHollowLogY", this.homeHollowLogPos.getY());
			output.putInt("HomeHollowLogZ", this.homeHollowLogPos.getZ());
		} else {
			output.putBoolean("HasHomeHollowLog", false);
		}
		output.putInt("GroundOutingTicks", this.groundOutingTicksRemaining);
		output.putInt("NextOutingTicks", this.ticksUntilNextOuting);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		if (input.getBooleanOr("HasHomeTree", false)) {
			this.homeTreePos = new BlockPos(
				input.getIntOr("HomeTreeX", this.blockPosition().getX()),
				input.getIntOr("HomeTreeY", this.blockPosition().getY()),
				input.getIntOr("HomeTreeZ", this.blockPosition().getZ())
			);
		} else {
			this.homeTreePos = null;
		}
		if (input.getBooleanOr("HasHomeHollowLog", false)) {
			this.homeHollowLogPos = new BlockPos(
				input.getIntOr("HomeHollowLogX", this.blockPosition().getX()),
				input.getIntOr("HomeHollowLogY", this.blockPosition().getY()),
				input.getIntOr("HomeHollowLogZ", this.blockPosition().getZ())
			);
		} else {
			this.homeHollowLogPos = null;
		}
		this.groundOutingTicksRemaining = Math.max(0, input.getIntOr("GroundOutingTicks", 0));
		this.ticksUntilNextOuting = Math.max(0, input.getIntOr("NextOutingTicks", 360));
	}

	@Override
	protected PathNavigation createNavigation(final Level level) {
		// GroundPathNavigation avoids vanilla WallClimberNavigation's stale-target spin-in-place bug
		GroundPathNavigation nav = new GroundPathNavigation(this, level);
		nav.setCanFloat(true);
		return nav;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// Priority 3: prefer settling in an owned hollow log if available, otherwise climb home tree / surfaces
		this.goalSelector.addGoal(3, new HollowLogHomeGoal(this));
		this.goalSelector.addGoal(3, new HomeTreeClimbAndShelterGoal(this));
	}

	public @Nullable BlockPos getHomeTreePos() {
		return this.homeTreePos;
	}

	public void setHomeTreePos(final @Nullable BlockPos pos) {
		this.homeTreePos = pos != null ? pos.immutable() : null;
	}

	public @Nullable BlockPos getHomeHollowLogPos() {
		return this.homeHollowLogPos;
	}

	public void setHomeHollowLogPos(final @Nullable BlockPos pos) {
		this.homeHollowLogPos = pos != null ? pos.immutable() : null;
	}

	public boolean isInsideHollowLog() {
		return this.entityData.get(DATA_IN_HOLLOW_LOG);
	}

	protected void setInsideHollowLog(final boolean inside) {
		if (this.entityData.get(DATA_IN_HOLLOW_LOG) != inside) {
			this.entityData.set(DATA_IN_HOLLOW_LOG, inside);
		}
	}

	/**
	 * True if this block is a valid horizontal or vertical HollowLogBlock that can house 1 critter.
	 */
	public boolean isValidHollowLog(final @Nullable BlockPos pos) {
		if (pos == null) {
			return false;
		}
		Level level = this.level();
		if (!level.isLoaded(pos)) {
			return true;
		}
		return level.getBlockState(pos).getBlock() instanceof HollowLogBlock;
	}

	/**
	 * Strict capacity check: 1 block of hollow log = at most 1 inhabitant!
	 */
	public boolean isHollowLogOccupiedByOther(final BlockPos pos) {
		List<AbstractClimbingCritterEntity> nearby = this.level().getEntitiesOfClass(
			AbstractClimbingCritterEntity.class,
			new AABB(pos).inflate(30.0D),
			other -> other != this && other.isAlive() && pos.equals(other.getHomeHollowLogPos())
		);
		return !nearby.isEmpty();
	}

	/**
	 * Hook overridden by RolyPolyEntity to reject hollow logs near geckos or jumping spiders.
	 */
	protected boolean isHollowLogSafeFromPredators(final BlockPos pos) {
		return true;
	}

	/**
	 * Called when a predator (gecko or jumping spider) scares a roly-poly out of its hollow log home.
	 */
	public void abandonHollowLogHome(final @Nullable Vec3 threatPos) {
		BlockPos oldHome = this.homeHollowLogPos;
		if (oldHome != null) {
			this.avoidedHollowLogPos = oldHome;
			this.avoidedHollowLogUntil = this.level().getGameTime() + 6000L;
			this.homeHollowLogPos = null;
		}
		boolean wasInside = this.isInsideHollowLog();
		this.setInsideHollowLog(false);
		this.setClimbFace(null);
		this.setPerchedOnTrunk(false);
		this.setNoGravity(false);
		if (wasInside && oldHome != null) {
			// Pop cleanly out through an open end of the hollow log away from the predator!
			BlockState state = this.level().getBlockState(oldHome);
			if (state.getBlock() instanceof HollowLogBlock) {
				Direction.Axis axis = state.getValue(HollowLogBlock.AXIS);
				Direction[] ends = switch (axis) {
					case X -> new Direction[]{ Direction.EAST, Direction.WEST };
					case Z -> new Direction[]{ Direction.SOUTH, Direction.NORTH };
					case Y -> new Direction[]{ Direction.UP, Direction.NORTH };
				};
				Direction bestEnd = ends[0];
				double bestDist = -1.0D;
				for (Direction d : ends) {
					BlockPos exit = oldHome.relative(d);
					if (this.level().getBlockState(exit).getCollisionShape(this.level(), exit).isEmpty()) {
						double dist = threatPos != null
							? Vec3.atCenterOf(exit).distanceToSqr(threatPos)
							: 1.0D;
						if (dist > bestDist) {
							bestDist = dist;
							bestEnd = d;
						}
					}
				}
				BlockPos exitPos = oldHome.relative(bestEnd);
				this.setPos(exitPos.getX() + 0.5D, exitPos.getY() + 0.05D, exitPos.getZ() + 0.5D);
				if (threatPos != null) {
					Vec3 away = this.position().subtract(threatPos);
					double len = Math.max(0.001D, Math.hypot(away.x, away.z));
					this.setDeltaMovement((away.x / len) * 0.36D, 0.20D, (away.z / len) * 0.36D);
				}
			}
		}
	}

	protected @Nullable BlockPos findNearestFreeHollowLog(final int radius) {
		Level level = this.level();
		BlockPos origin = this.blockPosition();
		long now = level.getGameTime();
		BlockPos best = null;
		double bestDistSq = Double.MAX_VALUE;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -4; dy <= 4; dy++) {
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					BlockState state = level.getBlockState(cursor);
					if (!(state.getBlock() instanceof HollowLogBlock)) {
						continue;
					}
					BlockPos candidate = cursor.immutable();
					if (this.avoidedHollowLogPos != null && now < this.avoidedHollowLogUntil && candidate.distSqr(this.avoidedHollowLogPos) <= 25.0D) {
						continue;
					}
					if (this.isHollowLogOccupiedByOther(candidate)) {
						continue;
					}
					if (!this.isHollowLogSafeFromPredators(candidate)) {
						continue;
					}
					if (this.findHollowLogEntrance(candidate) == null) {
						continue;
					}
					double distSq = origin.distSqr(candidate);
					if (distSq < bestDistSq) {
						bestDistSq = distSq;
						best = candidate;
					}
				}
			}
		}
		return best;
	}

	protected @Nullable BlockPos findHollowLogEntrance(final BlockPos logPos) {
		Level level = this.level();
		BlockState state = level.getBlockState(logPos);
		if (!(state.getBlock() instanceof HollowLogBlock)) {
			return null;
		}
		Direction.Axis axis = state.getValue(HollowLogBlock.AXIS);
		Direction[] ends = switch (axis) {
			case X -> new Direction[]{ Direction.EAST, Direction.WEST };
			case Z -> new Direction[]{ Direction.SOUTH, Direction.NORTH };
			case Y -> new Direction[]{ Direction.UP };
		};
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		for (Direction d : ends) {
			// Walk along connected hollow logs in direction d up to 4 blocks to find the open entrance
			BlockPos probe = logPos.relative(d);
			for (int step = 0; step < 4; step++) {
				BlockState pState = level.getBlockState(probe);
				if (pState.getBlock() instanceof HollowLogBlock && pState.getValue(HollowLogBlock.AXIS) == axis) {
					probe = probe.relative(d);
				} else {
					break;
				}
			}
			if (level.getBlockState(probe).getCollisionShape(level, probe).isEmpty()
				&& !level.getBlockState(probe.below()).getCollisionShape(level, probe.below()).isEmpty()) {
				double dist = this.blockPosition().distSqr(probe);
				if (dist < bestDist) {
					bestDist = dist;
					best = probe.immutable();
				}
			}
		}
		return best;
	}

	public boolean isBadWeather() {
		Level level = this.level();
		return level.isRaining() || level.isThundering();
	}

	/**
	 * When true (Leopard Gecko), binds to a persistent home tree with a bee-like daily outing schedule
	 * and rain shelter. When false (Jumping Spider, Roly-Poly), freely climbs any nearby walls, bark,
	 * leaves, and upside-down ceilings, perches, then smoothly climbs back down to explore.
	 */
	protected boolean usesHomeTreeSchedule() {
		return true;
	}

	/**
	 * Subclasses override this to pause climbing when hunting, curled up, etc.
	 */
	protected boolean canStartClimbing() {
		if (this.isBabyTooFarFromParent(3.0D)) {
			return false;
		}
		return !this.isActivelyHunting();
	}

	/**
	 * True during the gecko's scheduled clear-weather ground foray around its home tree.
	 * Always false during rain or thunderstorms (bee-like weather shelter!), and always false
	 * for free-climbing critters that don't use the home-tree schedule.
	 */
	public boolean isOnGroundOuting() {
		if (!this.usesHomeTreeSchedule()) {
			return false;
		}
		return !this.isBadWeather() && this.groundOutingTicksRemaining > 0;
	}

	/**
	 * True whenever the critter prefers to stay up on its home tree (bark, leaves, or upside-down).
	 */
	public boolean shouldStayOnTree() {
		if (!this.usesHomeTreeSchedule()) {
			return false;
		}
		return this.isBadWeather() || this.groundOutingTicksRemaining <= 0;
	}

	public boolean isClimbing() {
		return this.entityData.get(DATA_CLIMB_FACE) != 0;
	}

	public boolean isClimbingCeiling() {
		return this.entityData.get(DATA_CLIMB_FACE) == (byte) Direction.UP.get3DDataValue();
	}

	public boolean isClimbDescending() {
		return this.entityData.get(DATA_CLIMB_DESCENDING);
	}

	protected void setClimbDescending(final boolean descending) {
		if (this.entityData.get(DATA_CLIMB_DESCENDING) != descending) {
			this.entityData.set(DATA_CLIMB_DESCENDING, descending);
		}
	}

	public @Nullable Direction getClimbFace() {
		byte raw = this.entityData.get(DATA_CLIMB_FACE);
		if (raw < 1 || raw > 5) {
			return null;
		}
		return Direction.from3DDataValue(raw);
	}

	protected void setClimbFace(final @Nullable Direction face) {
		byte value = (face != null && (face == Direction.UP || face.getAxis().isHorizontal()))
			? (byte) face.get3DDataValue()
			: (byte) 0;
		if (this.entityData.get(DATA_CLIMB_FACE) != value) {
			this.entityData.set(DATA_CLIMB_FACE, value);
		}
		if (value == 0 || value == (byte) Direction.UP.get3DDataValue()) {
			this.setClimbDescending(false);
		}
	}

	private void setPerchedOnTrunk(final boolean perched) {
		if (this.perchedOnTrunk != perched) {
			this.perchedOnTrunk = perched;
			this.setNoGravity(perched);
		}
	}

	public boolean isPerchedOnTrunk() {
		return this.perchedOnTrunk;
	}

	private void setGoalClimbingActive(final boolean active) {
		this.goalClimbingActive = active;
		if (active) {
			this.passiveClimbTicks = 0;
		}
	}

	@Override
	public void travel(final Vec3 travelVector) {
		Vec3 intended = this.getDeltaMovement();
		boolean suppressVanillaLadderBoost = this.goalClimbingActive
			&& (this.isClimbingCeiling() || this.isClimbDescending() || this.perchedOnTrunk);
		super.travel(travelVector);
		if (!this.level().isClientSide() && suppressVanillaLadderBoost) {
			// Prevent vanilla LivingEntity.onClimbable() + horizontalCollision from injecting +0.2D upward velocity
			// during head-first descent or upside-down ceiling-to-wall corner transitions.
			Vec3 after = this.getDeltaMovement();
			if (after.y > intended.y + 0.01D) {
				this.setDeltaMovement(after.x, intended.y, after.z);
			}
		}
	}

	@Override
	public boolean onClimbable() {
		return this.isClimbing();
	}

	@Override
	public boolean isPushable() {
		// Vanilla LivingEntity.isPushable() returns false whenever onClimbable() is true,
		// which caused climbing mobs to pass straight through each other!
		return this.isAlive() && !this.isSpectator();
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageMultiplier, final DamageSource source) {
		return false;
	}

	@Override
	protected boolean shouldPlayIdleAnimation() {
		return !this.isClimbing() && super.shouldPlayIdleAnimation();
	}

	/**
	 * Subclasses override this to pause tree-climbing wander while actively hunting a slime.
	 */
	protected boolean isActivelyHunting() {
		return false;
	}

	protected double getTrunkClimbSpeed() {
		return 0.12D;
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			this.tickHollowLogMaintenance();
			this.tickDailyTreeSchedule();
			this.updateServerTreeClimbing();
			if (this.isClimbing()) {
				this.pushApartClimbingNeighbors();
			}
		} else {
			this.updateClientClimbInterpolation();
		}
	}

	/**
	 * Maintains hollow log home ownership (1 block = 1 resident) and triggers predator eviction
	 * whenever a gecko or jumping spider approaches a hollow log inhabited by roly-polys.
	 */
	private void tickHollowLogMaintenance() {
		if (this.homeHollowLogPos != null) {
			if (!this.isValidHollowLog(this.homeHollowLogPos) || this.isHollowLogOccupiedByOther(this.homeHollowLogPos)) {
				this.homeHollowLogPos = null;
				this.setInsideHollowLog(false);
			}
		}
		if (this.hollowLogScanCooldown > 0) {
			this.hollowLogScanCooldown--;
		} else if (this.homeHollowLogPos == null && !this.isBaby()) {
			this.hollowLogScanCooldown = 60 + this.random.nextInt(40);
			BlockPos freeLog = this.findNearestFreeHollowLog(14);
			if (freeLog != null) {
				this.homeHollowLogPos = freeLog;
			}
		}

		// If this critter is a predator (Gecko or JumpingSpider), scare any nearby roly-polys out of their hollow log!
		if ((this instanceof GeckoEntity || this instanceof JumpingSpiderEntity) && this.tickCount % 10 == 0) {
			List<RolyPolyEntity> nearbyRolyPolys = this.level().getEntitiesOfClass(
				RolyPolyEntity.class,
				this.getBoundingBox().inflate(7.5D, 4.0D, 7.5D),
				RolyPolyEntity::isAlive
			);
			for (RolyPolyEntity rolyPoly : nearbyRolyPolys) {
				BlockPos rpHome = rolyPoly.getHomeHollowLogPos();
				boolean nearLog = rpHome != null && rpHome.distSqr(this.blockPosition()) <= 6.5D * 6.5D;
				if (nearLog || rolyPoly.isInsideHollowLog() || this.distanceToSqr(rolyPoly) <= 6.5D * 6.5D) {
					rolyPoly.fleeFromPredatorAndAbandonHome(this.position());
				}
			}
		}
	}

	/**
	 * Enforces solid physical separation between climbing mobs so they collide and push each other
	 * apart along the wall or ceiling instead of overlapping or phasing through one another.
	 */
	private void pushApartClimbingNeighbors() {
		Direction face = this.getClimbFace();
		if (face == null) {
			return;
		}
		AABB probe = this.getBoundingBox().inflate(0.06D);
		List<LivingEntity> nearby = this.level().getEntitiesOfClass(
			LivingEntity.class,
			probe,
			other -> other != this && other.isAlive() && !other.isSpectator() && !this.isPassengerOfSameVehicle(other)
		);
		if (nearby.isEmpty()) {
			return;
		}
		double pushX = 0.0D;
		double pushY = 0.0D;
		double pushZ = 0.0D;
		for (LivingEntity other : nearby) {
			double dx = this.getX() - other.getX();
			double dy = (this.getY() + this.getBbHeight() * 0.5D) - (other.getY() + other.getBbHeight() * 0.5D);
			double dz = this.getZ() - other.getZ();
			if (face == Direction.UP) {
				dy = 0.0D;
			} else if (face.getAxis() == Direction.Axis.X) {
				dx = 0.0D;
			} else if (face.getAxis() == Direction.Axis.Z) {
				dz = 0.0D;
			}
			double distSq = dx * dx + dy * dy + dz * dz;
			if (distSq < 0.0001D) {
				double angle = (this.getId() * 1.7D) % (Math.PI * 2.0D);
				if (face == Direction.UP) {
					dx = Math.cos(angle);
					dz = Math.sin(angle);
				} else if (face.getAxis() == Direction.Axis.X) {
					dz = Math.cos(angle);
					dy = Math.sin(angle) * 0.5D;
				} else {
					dx = Math.cos(angle);
					dy = Math.sin(angle) * 0.5D;
				}
				distSq = dx * dx + dy * dy + dz * dz;
			}
			double inv = 1.0D / Math.sqrt(distSq);
			double strength = 0.085D;
			pushX += dx * inv * strength;
			pushY += dy * inv * strength;
			pushZ += dz * inv * strength;
		}
		Vec3 cur = this.getDeltaMovement();
		this.setDeltaMovement(
			Mth.clamp(cur.x + pushX, -0.22D, 0.22D),
			Mth.clamp(cur.y + pushY, -0.22D, 0.22D),
			Mth.clamp(cur.z + pushZ, -0.22D, 0.22D)
		);
	}

	/**
	 * Bee-like daily activity routine & home-tree anchor maintenance:
	 * - Binds to the nearest tree (preferring #minecraft:logs bark, then leaves/wood, then solid pillars).
	 * - Several times per clear day (every ~1500-2600 ticks) enters a brief ground outing (~13-23s)
	 *   to scurry around its home tree, then climbs back up onto the bark/branches/leaves.
	 * - During rain or thunderstorms, immediately cancels any ground outing so the gecko stays on or
	 *   hurries straight back up into its home tree until the storm passes.
	 */
	private void tickDailyTreeSchedule() {
		if (!this.usesHomeTreeSchedule()) {
			return;
		}
		if (this.homeScanCooldown > 0) {
			this.homeScanCooldown--;
		}
		if (this.homeTreePos == null || this.homeScanCooldown == 0) {
			int scanRadius = this.isBadWeather() ? 24 : 16;
			this.homeScanCooldown = this.isBadWeather() ? 40 : 80;
			boolean valid = this.isValidHomeAnchor(this.homeTreePos);
			boolean isRealTree = valid && this.level().getBlockState(this.homeTreePos).is(BlockTags.LOGS);
			if (!valid || this.homeTreePos.distSqr(this.blockPosition()) > 32 * 32) {
				this.homeTreePos = this.findNearestHomeAnchor(scanRadius);
			} else if (!isRealTree) {
				// Upgrade fallback wall/leaf anchor to a real wooden tree trunk if one grows nearby
				BlockPos betterTree = this.findNearestHomeAnchor(scanRadius);
				if (betterTree != null && this.level().getBlockState(betterTree).is(BlockTags.LOGS)) {
					this.homeTreePos = betterTree;
				}
			}
		}

		// Bee-like weather shelter: never descend or stay on the ground during rain or thunderstorms!
		if (this.isBadWeather()) {
			this.groundOutingTicksRemaining = 0;
			if (this.ticksUntilNextOuting < 120) {
				this.ticksUntilNextOuting = 120 + this.random.nextInt(160);
			}
			return;
		}

		// Clear weather: manage scheduled daytime ground outings around the home tree
		if (this.groundOutingTicksRemaining > 0) {
			this.groundOutingTicksRemaining--;
			if (this.groundOutingTicksRemaining == 0) {
				// ~4-6 outings per 24,000-tick Minecraft day (every ~1500..2600 ticks)
				this.ticksUntilNextOuting = 1500 + this.random.nextInt(1100);
			}
			return;
		}

		// Count down toward next ground outing while comfortably perched/climbing on the home tree
		if (this.isClimbing() || !this.onGround()) {
			boolean daytime = this.level().isBrightOutside();
			// Prefer venturing down during daytime; at night mostly stay safely up on the tree
			if (daytime) {
				this.ticksUntilNextOuting--;
			} else if (this.tickCount % 4 == 0) {
				this.ticksUntilNextOuting--;
			}
			if (this.ticksUntilNextOuting <= 0) {
				this.groundOutingTicksRemaining = 260 + this.random.nextInt(200);
			}
		}
	}

	private boolean isValidHomeAnchor(final @Nullable BlockPos pos) {
		if (pos == null) {
			return false;
		}
		Level level = this.level();
		if (!level.isLoaded(pos)) {
			return true;
		}
		return this.getSurfacePriority(level.getBlockState(pos), pos) > 0
			&& this.getSurfacePriority(level.getBlockState(pos.above()), pos.above()) > 0;
	}

	/**
	 * Surface climbing priority (ONLY full solid blocks — never trapdoors, slabs, stairs, fences, or thin partial blocks!):
	 * 3 = Tree bark / wooden logs (#minecraft:logs) — strongest preference
	 * 2 = Any foliage (#minecraft:leaves) or wood planks (#minecraft:planks)
	 * 1 = Any other full solid collidable block face
	 * 0 = Non-full / partial block (trapdoors, slabs, stairs, fences, doors) or air / liquid
	 */
	protected int getSurfacePriority(final BlockState state, final BlockPos pos) {
		if (!state.isCollisionShapeFullBlock(this.level(), pos)) {
			return 0;
		}
		if (state.is(BlockTags.LOGS)) {
			return 3;
		}
		if (state.is(BlockTags.LEAVES) || state.is(BlockTags.PLANKS)) {
			return 2;
		}
		return 1;
	}

	protected boolean isClimbableSurface(final BlockPos pos) {
		return this.getSurfacePriority(this.level().getBlockState(pos), pos) > 0;
	}

	private @Nullable BlockPos findNearestHomeAnchor(final int radius) {
		Level level = this.level();
		BlockPos origin = this.blockPosition();
		BlockPos bestPos = null;
		double bestScore = Double.MAX_VALUE;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int yRange = this.isBadWeather() ? 6 : 3;

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -yRange; dy <= yRange; dy++) {
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					int prio = this.getSurfacePriority(level.getBlockState(cursor), cursor);
					if (prio <= 0) {
						continue;
					}
					BlockPos candidate = cursor.immutable();
					if (!this.isClimbableSurface(candidate.above())) {
						continue;
					}
					// Require at least one open ground-level approach side
					boolean hasOpenSide = false;
					for (Direction side : HORIZONTAL_DIRS) {
						BlockPos stand = candidate.relative(side);
						BlockPos floor = stand.below();
						if (!level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()
							&& level.getBlockState(stand).getCollisionShape(level, stand).isEmpty()
							&& level.getBlockState(stand.above()).getCollisionShape(level, stand.above()).isEmpty()) {
							hasOpenSide = true;
							break;
						}
					}
					if (!hasOpenSide) {
						continue;
					}
					// Strongly favor real wooden tree trunks (prio 3) > leaves/wood (prio 2) > solid walls (prio 1)
					double priorityPenalty = (3 - prio) * 140.0D;
					double score = origin.distSqr(candidate) + priorityPenalty;
					if (score < bestScore) {
						bestScore = score;
						bestPos = candidate;
					}
				}
			}
		}
		return bestPos;
	}

	private void updateServerTreeClimbing() {
		Direction current = this.getClimbFace();
		if (this.isInWater() || this.isPassenger() || !this.canStartClimbing() || this.hurtTime > 0) {
			this.passiveClimbTicks = 0;
			this.setPerchedOnTrunk(false);
			this.setNoGravity(false);
			this.setClimbFace(null);
			return;
		}

		if (this.goalClimbingActive) {
			if (current == Direction.UP) {
				if (this.hasCeilingAbove()) {
					this.setPerchedOnTrunk(true);
					this.resetFallDistance();
					return;
				}
				this.setPerchedOnTrunk(false);
				this.setClimbFace(null);
				return;
			}
			if (this.perchedOnTrunk) {
				if (current != null && !this.onGround() && this.hasAdjacentClimbableSurface(current)) {
					this.resetFallDistance();
					return;
				}
				this.setPerchedOnTrunk(false);
			}
			if (current != null && this.hasAdjacentClimbableSurface(current)) {
				this.resetFallDistance();
			}
			return;
		}

		// No active climb goal: never remain gravity-disabled, upside-down, perched, or descending mid-air
		this.setPerchedOnTrunk(false);
		this.setNoGravity(false);
		this.setClimbDescending(false);

		boolean activelyPushing = this.getNavigation().isInProgress()
			|| this.moveControl.hasWanted()
			|| this.getDeltaMovement().horizontalDistanceSqr() > 0.0015D;
		if (this.horizontalCollision
			&& activelyPushing
			&& !this.isInsideHollowLog()
			&& (this.onGround() || this.passiveClimbTicks > 0)
			&& this.passiveClimbTicks < 40) {
			Direction detected = this.detectBestClimbableFace();
			if (detected != null) {
				BlockPos adj = this.findAdjacentClimbablePos(detected);
				// Only passively climb real 2+ block tall vertical walls, NEVER 1-block leaf canopy ledges!
				if (adj != null && this.isClimbableSurface(adj.above())) {
					this.passiveClimbTicks++;
					this.setClimbFace(detected);
					this.resetFallDistance();
					return;
				}
			}
		}
		this.passiveClimbTicks = 0;
		this.setClimbFace(null);

		// Anti-edge-hang fix: if resting onGround() with torso center hanging over empty air
		// (only a tiny corner of the 0.65 hitbox catching a block edge), nudge cleanly onto solid support or off the edge!
		if (this.onGround()) {
			this.resolveBlockEdgeHanging();
		}
	}

	/**
	 * Prevents the gecko from standing frozen horizontally while 80% of its body hangs off a block edge
	 * into empty air (held up only by a thin corner of its 0.65-wide bounding box).
	 */
	private void resolveBlockEdgeHanging() {
		Level level = this.level();
		double cx = this.getX();
		double cy = this.getY();
		double cz = this.getZ();

		// Check whether the gecko's central torso footprint (+/-0.14) actually has solid ground beneath it
		double coreR = 0.14D;
		int x0 = Mth.floor(cx - coreR);
		int x1 = Mth.floor(cx + coreR);
		int z0 = Mth.floor(cz - coreR);
		int z1 = Mth.floor(cz + coreR);
		int yCheck = Mth.floor(cy - 0.08D);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				cursor.set(x, yCheck, z);
				if (!level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty()) {
					return; // Solid support directly under center of body — standing naturally!
				}
			}
		}

		// Center is hanging over air! Find the supporting edge block touching our outer AABB rim
		AABB box = this.getBoundingBox();
		int bx0 = Mth.floor(box.minX);
		int bx1 = Mth.floor(box.maxX);
		int bz0 = Mth.floor(box.minZ);
		int bz1 = Mth.floor(box.maxZ);
		BlockPos support = null;
		double bestDist = Double.MAX_VALUE;
		for (int x = bx0; x <= bx1; x++) {
			for (int z = bz0; z <= bz1; z++) {
				cursor.set(x, yCheck, z);
				if (!level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty()) {
					double d = (x + 0.5D - cx) * (x + 0.5D - cx) + (z + 0.5D - cz) * (z + 0.5D - cz);
					if (d < bestDist) {
						bestDist = d;
						support = cursor.immutable();
					}
				}
			}
		}
		if (support == null) {
			return;
		}

		double toSupX = (support.getX() + 0.5D) - cx;
		double toSupZ = (support.getZ() + 0.5D) - cz;
		double len = Math.max(0.001D, Math.hypot(toSupX, toSupZ));
		boolean canStandOnSupport = level.getBlockState(support.above()).getCollisionShape(level, support.above()).isEmpty();

		if (canStandOnSupport) {
			// Pull gently back onto the solid top of the supporting block so it doesn't float off the edge!
			double nx = (toSupX / len) * 0.11D;
			double nz = (toSupZ / len) * 0.11D;
			this.setDeltaMovement(nx, this.getDeltaMovement().y, nz);
		} else {
			// A wall/log sits on top of the supporting edge — push cleanly outward off the 1cm snag so gravity takes over!
			double ox = -(toSupX / len) * 0.12D;
			double oz = -(toSupZ / len) * 0.12D;
			this.setDeltaMovement(ox, -0.08D, oz);
		}
	}

	/**
	 * Checks whether any solid collidable block (tree branch, leaves canopy, planks, stone, glass, etc.)
	 * sits directly above the gecko so it can cling and walk upside-down on ceilings.
	 */
	protected boolean hasCeilingAbove() {
		AABB box = this.getBoundingBox();
		double shrink = 0.08D;
		double minY = box.maxY + 0.005D;
		double maxY = box.maxY + 0.28D;
		Level level = this.level();
		int x0 = Mth.floor(box.minX + shrink);
		int x1 = Mth.floor(box.maxX - shrink);
		int y0 = Mth.floor(minY);
		int y1 = Mth.floor(maxY);
		int z0 = Mth.floor(box.minZ + shrink);
		int z1 = Mth.floor(box.maxZ - shrink);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					cursor.set(x, y, z);
					BlockState state = level.getBlockState(cursor);
					if (state.isCollisionShapeFullBlock(level, cursor)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/**
	 * Finds the exact world Y of the lowest full-block underside directly above the critter's bounding box,
	 * or {@link Double#NaN} if no full ceiling block is overhead.
	 */
	protected double findCeilingBottomY() {
		AABB box = this.getBoundingBox();
		double shrink = 0.08D;
		double minY = box.maxY - 0.03D;
		double maxY = box.maxY + 0.30D;
		Level level = this.level();
		int x0 = Mth.floor(box.minX + shrink);
		int x1 = Mth.floor(box.maxX - shrink);
		int y0 = Mth.floor(minY);
		int y1 = Mth.floor(maxY);
		int z0 = Mth.floor(box.minZ + shrink);
		int z1 = Mth.floor(box.maxZ - shrink);
		double bestBottom = Double.POSITIVE_INFINITY;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					cursor.set(x, y, z);
					BlockState state = level.getBlockState(cursor);
					if (state.isCollisionShapeFullBlock(level, cursor)) {
						double bottom = cursor.getY();
						if (bottom >= box.maxY - 0.06D && bottom <= box.maxY + 0.32D && bottom < bestBottom) {
							bestBottom = bottom;
						}
					}
				}
			}
		}
		return bestBottom == Double.POSITIVE_INFINITY ? Double.NaN : bestBottom;
	}

	/**
	 * Verifies that a full solid ceiling block covers a centered probe footprint at {@code (centerX, probeY, centerZ)}
	 * before stepping outward, so the critter never walks off a block edge or onto a partial block.
	 */
	protected boolean hasCeilingAt(final double centerX, final double probeY, final double centerZ) {
		double r = 0.14D;
		Level level = this.level();
		int x0 = Mth.floor(centerX - r);
		int x1 = Mth.floor(centerX + r);
		int y0 = Mth.floor(probeY);
		int y1 = Mth.floor(probeY + 0.22D);
		int z0 = Mth.floor(centerZ - r);
		int z1 = Mth.floor(centerZ + r);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					cursor.set(x, y, z);
					BlockState state = level.getBlockState(cursor);
					if (state.isCollisionShapeFullBlock(level, cursor)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private @Nullable Direction detectBestClimbableFace() {
		Vec3 motion = this.getDeltaMovement();
		Vec3 look = this.getLookAngle();
		double prefX = Math.abs(motion.x) > 0.01D ? motion.x : look.x;
		double prefZ = Math.abs(motion.z) > 0.01D ? motion.z : look.z;

		Direction best = null;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (Direction dir : HORIZONTAL_DIRS) {
			BlockPos adj = this.findAdjacentClimbablePos(dir);
			if (adj != null) {
				int prio = this.getSurfacePriority(this.level().getBlockState(adj), adj);
				double dot = dir.getStepX() * prefX + dir.getStepZ() * prefZ;
				double score = prio * 1.5D + dot;
				if (score > bestScore) {
					bestScore = score;
					best = dir;
				}
			}
		}
		return best;
	}

	protected boolean hasAdjacentLog(final Direction dir) {
		BlockPos pos = this.findAdjacentClimbablePos(dir);
		return pos != null && this.level().getBlockState(pos).is(BlockTags.LOGS);
	}

	protected boolean hasAdjacentClimbableSurface(final Direction dir) {
		return this.findAdjacentClimbablePos(dir) != null;
	}

	/**
	 * Probes directly flush against the gecko's side for any climbable vertical surface
	 * (preferring tree bark/wood > leaves > other solid block faces).
	 */
	protected @Nullable BlockPos findAdjacentClimbablePos(final Direction dir) {
		AABB box = this.getBoundingBox();
		double probe = 0.15D;
		// Require the central torso core to touch the vertical face — never cling/perch off a tiny corner!
		double shrink = Math.min(0.20D, this.getBbWidth() * 0.28D);
		double minY = box.minY + 0.10D;
		double maxY = Math.max(minY + 0.06D, box.maxY - 0.04D);

		AABB surfaceProbe = switch (dir) {
			case NORTH -> new AABB(box.minX + shrink, minY, box.minZ - probe, box.maxX - shrink, maxY, box.minZ - 0.005D);
			case SOUTH -> new AABB(box.minX + shrink, minY, box.maxZ + 0.005D, box.maxX - shrink, maxY, box.maxZ + probe);
			case WEST -> new AABB(box.minX - probe, minY, box.minZ + shrink, box.minX - 0.005D, maxY, box.maxZ - shrink);
			case EAST -> new AABB(box.maxX + 0.005D, minY, box.minZ + shrink, box.maxX + probe, maxY, box.maxZ - shrink);
			default -> null;
		};
		if (surfaceProbe == null) {
			return null;
		}

		Level level = this.level();
		int x0 = Mth.floor(surfaceProbe.minX);
		int y0 = Mth.floor(surfaceProbe.minY);
		int z0 = Mth.floor(surfaceProbe.minZ);
		int x1 = Mth.floor(surfaceProbe.maxX);
		int y1 = Mth.floor(surfaceProbe.maxY);
		int z1 = Mth.floor(surfaceProbe.maxZ);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		BlockPos best = null;
		int bestPrio = 0;
		for (int y = y1; y >= y0; y--) {
			for (int x = x0; x <= x1; x++) {
				for (int z = z0; z <= z1; z++) {
					cursor.set(x, y, z);
					int prio = this.getSurfacePriority(level.getBlockState(cursor), cursor);
					if (prio > bestPrio) {
						bestPrio = prio;
						best = cursor.immutable();
						if (bestPrio == 3) {
							return best;
						}
					}
				}
			}
		}
		return best;
	}

	private void updateClientClimbInterpolation() {
		this.prevClimbAmount = this.climbAmount;
		this.prevCeilingAmount = this.ceilingAmount;
		this.prevDescendAmount = this.descendAmount;
		Direction face = this.getClimbFace();
		boolean onWall = face != null && face.getAxis().isHorizontal();
		boolean onCeiling = face == Direction.UP;

		float targetWall = onWall ? 1.0F : 0.0F;
		float targetCeil = onCeiling ? 1.0F : 0.0F;
		float targetDesc = (onWall && this.isClimbDescending()) ? 1.0F : 0.0F;
		this.climbAmount = Mth.clamp(this.climbAmount + Mth.clamp(targetWall - this.climbAmount, -0.22F, 0.22F), 0.0F, 1.0F);
		this.ceilingAmount = Mth.clamp(this.ceilingAmount + Mth.clamp(targetCeil - this.ceilingAmount, -0.20F, 0.20F), 0.0F, 1.0F);
		this.descendAmount = Mth.clamp(this.descendAmount + Mth.clamp(targetDesc - this.descendAmount, -0.18F, 0.18F), 0.0F, 1.0F);

		double dx = this.getX() - this.xo;
		double dy = this.getY() - this.yo;
		double dz = this.getZ() - this.zo;

		this.prevClimbRollDeg = this.climbRollDeg;
		float targetRoll = 0.0F;
		if (onWall) {
			float targetYaw = face.toYRot();
			if (this.prevClimbAmount <= 0.01F) {
				this.climbWallYaw = targetYaw;
			} else {
				this.climbWallYaw = Mth.rotLerp(0.35F, this.climbWallYaw, targetYaw);
			}

			double tangent = switch (face) {
				case NORTH -> dx;
				case SOUTH -> -dx;
				case EAST -> dz;
				case WEST -> -dz;
				default -> 0.0D;
			};
			if (Math.abs(tangent) > 0.004D) {
				double upComponent = Math.max(0.06D, Math.abs(dy));
				targetRoll = Mth.clamp((float) (Math.atan2(tangent, upComponent) * Mth.RAD_TO_DEG * 0.55F), -28.0F, 28.0F);
			}
		}
		this.climbRollDeg += (targetRoll - this.climbRollDeg) * 0.25F;

		float climbDist = (float) Math.sqrt(dx * dx + dz * dz + dy * dy * 3.5D);
		this.prevClimbAnimPos = this.climbAnimPos;
		this.climbAnimPos += climbDist * 4.2F;

		this.prevClimbAnimSpeed = this.climbAnimSpeed;
		float targetSpeed = (onWall || onCeiling) ? Mth.clamp(climbDist * 8.0F, 0.0F, 1.0F) : 0.0F;
		this.climbAnimSpeed += (targetSpeed - this.climbAnimSpeed) * 0.42F;
	}

	public float getClimbAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevClimbAmount, this.climbAmount);
	}

	public float getCeilingAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevCeilingAmount, this.ceilingAmount);
	}

	public float getDescendAmount(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevDescendAmount, this.descendAmount);
	}

	public float getClimbWallYaw() {
		return this.climbWallYaw;
	}

	public float getClimbRollDeg(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevClimbRollDeg, this.climbRollDeg);
	}

	public float getClimbAnimPos(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevClimbAnimPos, this.climbAnimPos);
	}

	public float getClimbAnimSpeed(final float partialTicks) {
		return Mth.lerp(partialTicks, this.prevClimbAnimSpeed, this.climbAnimSpeed);
	}

	/**
	 * Bee-like home-tree climbing & rain-shelter goal:
	 * - Navigates to the gecko's bound home tree (preferring bark/wood, leaves, and solid vertical surfaces).
	 * - Climbs up, perches on bark/leaves, and crawls upside-down under canopy/branches/blocks.
	 * - Stays up on its tree during normal tree-basking time AND for the entire duration of rain/thunderstorms.
	 * - Smoothly climbs head-first back down to the ground ONLY when a scheduled clear-weather ground outing begins!
	 */
	private static final class HomeTreeClimbAndShelterGoal extends Goal {
		private enum Phase {
			APPROACH,
			CLIMB_UP,
			CEILING_CRAWL,
			PERCH,
			CLIMB_DOWN
		}

		private final AbstractClimbingCritterEntity mob;
		private @Nullable BlockPos trunkBase;
		private @Nullable BlockPos activeSurfacePos;
		private @Nullable BlockPos standBase;
		private @Nullable Direction climbDir;
		private double targetClimbY;
		private double ceilingDirX;
		private double ceilingDirZ;
		private double ceilingLaneCoord;
		private double ceilingBottomY = Double.NaN;
		private Vec3 ceilingEntryPos = Vec3.ZERO;
		private boolean ceilingReturning;
		private int ceilingDuration;
		private Phase phase = Phase.APPROACH;
		private int phaseTicks;
		private int perchDuration;
		private int cooldown;
		private Vec3 lastProgressPos = Vec3.ZERO;
		private int stuckTicks;

		private HomeTreeClimbAndShelterGoal(final AbstractClimbingCritterEntity mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!this.mob.canStartClimbing() || this.mob.isInsideHollowLog() || this.mob.isInWater() || this.mob.hurtTime > 0 || !this.mob.onGround()) {
				return false;
			}
			// If this critter owns a nearby reachable hollow log and wants to shelter, let HollowLogHomeGoal handle it!
			if (this.mob.getHomeHollowLogPos() != null
				&& this.mob.isValidHollowLog(this.mob.getHomeHollowLogPos())
				&& this.mob.usesHomeTreeSchedule()
				&& this.mob.isBadWeather()
				&& this.mob.getHomeHollowLogPos().distSqr(this.mob.blockPosition()) <= 20 * 20) {
				return false;
			}
			// During a scheduled clear-weather ground outing, stay down on the ground scurrying around the home tree!
			if (this.mob.isOnGroundOuting()) {
				return false;
			}
			boolean urgentShelter = this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather();
			if (!urgentShelter) {
				if (this.cooldown > 0) {
					this.cooldown--;
					return false;
				}
				int chance = this.mob.usesHomeTreeSchedule() ? 3 : 10;
				if (this.mob.getRandom().nextInt(chance) != 0) {
					return false;
				}
			}
			return this.selectClimbTarget();
		}

		@Override
		public boolean canContinueToUse() {
			if (this.trunkBase == null || this.standBase == null || this.climbDir == null) {
				return false;
			}
			if (!this.mob.canStartClimbing() || this.mob.isInsideHollowLog() || this.mob.isInWater() || this.mob.hurtTime > 0) {
				return false;
			}
			int approachBudget = this.mob.isBadWeather() ? 360 : 220;
			int stuckBudget = this.mob.isBadWeather() ? 40 : 28;
			return switch (this.phase) {
				case APPROACH -> !this.mob.isOnGroundOuting() && this.phaseTicks < approachBudget && this.stuckTicks < stuckBudget;
				case CLIMB_UP -> this.phaseTicks < 360 && this.stuckTicks < 24;
				case CEILING_CRAWL -> this.phaseTicks < this.ceilingDuration + 50 && this.stuckTicks < 20 && this.mob.hasCeilingAbove();
				case PERCH -> !this.mob.onGround() && this.mob.hasAdjacentClimbableSurface(this.climbDir);
				case CLIMB_DOWN -> this.phaseTicks < 360 && this.stuckTicks < 20 && !this.mob.onGround() && this.mob.hasAdjacentClimbableSurface(this.climbDir);
			};
		}

		@Override
		public void start() {
			this.phase = Phase.APPROACH;
			this.phaseTicks = 0;
			this.stuckTicks = 0;
			this.activeSurfacePos = this.trunkBase;
			this.ceilingReturning = false;
			this.ceilingBottomY = Double.NaN;
			this.lastProgressPos = this.mob.position();
			this.mob.setGoalClimbingActive(false);
			this.mob.setClimbDescending(false);
			this.navigateToSurfaceEdge();
		}

		private void navigateToSurfaceEdge() {
			if (this.trunkBase != null && this.standBase != null && this.climbDir != null) {
				double tx = this.trunkBase.getX() + 0.5D - this.climbDir.getStepX() * 0.72D;
				double tz = this.trunkBase.getZ() + 0.5D - this.climbDir.getStepZ() * 0.72D;
				double speed = this.mob.isBadWeather() ? 1.32D : 1.15D;
				this.mob.getNavigation().moveTo(tx, this.standBase.getY(), tz, speed);
			}
		}

		@Override
		public void tick() {
			if (this.trunkBase == null || this.standBase == null || this.climbDir == null) {
				return;
			}
			this.phaseTicks++;

			switch (this.phase) {
				case APPROACH -> this.tickApproach();
				case CLIMB_UP -> this.tickClimbUp();
				case CEILING_CRAWL -> this.tickCeilingCrawl();
				case PERCH -> this.tickPerch();
				case CLIMB_DOWN -> this.tickClimbDown();
			}
		}

		private void tickApproach() {
			double edgeX = this.trunkBase.getX() + 0.5D - this.climbDir.getStepX() * 0.72D;
			double edgeZ = this.trunkBase.getZ() + 0.5D - this.climbDir.getStepZ() * 0.72D;
			double dx = edgeX - this.mob.getX();
			double dz = edgeZ - this.mob.getZ();
			double horizDistSq = dx * dx + dz * dz;

			if (this.phaseTicks % 12 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.06D) {
					this.stuckTicks += 12;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}

			if (horizDistSq <= 0.85D
				|| this.mob.hasAdjacentClimbableSurface(this.climbDir)
				|| (this.mob.getNavigation().isDone() && horizDistSq <= 1.85D)) {
				this.mob.getNavigation().stop();
				this.mob.setGoalClimbingActive(true);
				this.phase = Phase.CLIMB_UP;
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.lastProgressPos = this.mob.position();
				return;
			}

			if (this.mob.getNavigation().isDone() || this.phaseTicks % 20 == 0) {
				this.navigateToSurfaceEdge();
				if (this.mob.getNavigation().isDone()) {
					this.stuckTicks += 10;
				}
			}
		}

		private void tickClimbUp() {
			this.mob.getNavigation().stop();
			this.mob.setGoalClimbingActive(true);
			this.mob.setClimbDescending(false);
			this.faceIntoSurface(this.climbDir);

			BlockPos detectedSurface = this.mob.findAdjacentClimbablePos(this.climbDir);
			boolean onSurface = detectedSurface != null;
			if (detectedSurface != null) {
				this.activeSurfacePos = detectedSurface;
			}

			boolean ceilingOverhead = this.mob.hasCeilingAbove();
			boolean reachedHeight = this.mob.getY() >= this.targetClimbY;

			if (ceilingOverhead && !this.mob.onGround()) {
				if (onSurface && this.tryEnterCeilingCrawl()) {
					return;
				}
				if (onSurface) {
					this.enterPerch();
					return;
				}
			}

			if (reachedHeight && onSurface && !this.mob.onGround()) {
				this.enterPerch();
				return;
			}

			// If we climbed past the top of a free-standing column with no overhang above, step back onto it cleanly!
			if (!onSurface && !this.mob.onGround() && this.phaseTicks > 8 && this.mob.getY() > this.standBase.getY() + 0.8D) {
				double stepBackY = this.mob.getY() - 0.14D;
				AABB shifted = this.mob.getBoundingBox().move(0.0D, stepBackY - this.mob.getY(), 0.0D);
				if (this.mob.level().noCollision(this.mob, shifted)) {
					this.mob.setPos(this.mob.getX(), stepBackY, this.mob.getZ());
					if (this.mob.hasAdjacentClimbableSurface(this.climbDir)) {
						if (this.mob.shouldStayOnTree()) {
							this.enterPerch();
						} else {
							this.enterClimbDown();
						}
						return;
					}
				}
			}

			if (!onSurface && this.phaseTicks > 24) {
				this.stuckTicks = 99;
				return;
			}

			if (onSurface) {
				this.mob.setClimbFace(this.climbDir);
				this.mob.resetFallDistance();
			}

			double pushX;
			double pushZ;
			if (onSurface) {
				Vec3 wallPush = this.computeCenteredSurfacePush(0.08D);
				pushX = wallPush.x;
				pushZ = wallPush.z;
			} else {
				BlockPos refPos = this.activeSurfacePos != null ? this.activeSurfacePos : this.trunkBase;
				double toWallX = (refPos.getX() + 0.5D) - this.mob.getX();
				double toWallZ = (refPos.getZ() + 0.5D) - this.mob.getZ();
				double len = Math.max(0.001D, Math.hypot(toWallX, toWallZ));
				pushX = (toWallX / len) * 0.16D;
				pushZ = (toWallZ / len) * 0.16D;
			}
			double climbY = onSurface ? this.mob.getTrunkClimbSpeed() : this.mob.getDeltaMovement().y;
			this.mob.setDeltaMovement(pushX, climbY, pushZ);

			if (this.phaseTicks % 12 == 0) {
				if (onSurface && Math.abs(this.mob.getY() - this.lastProgressPos.y) < 0.10D) {
					this.stuckTicks += 12;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}
		}

		private Vec3 computeCenteredSurfacePush(final double inwardSpeed) {
			BlockPos refPos = this.activeSurfacePos != null ? this.activeSurfacePos : this.trunkBase;
			double px = this.climbDir.getStepX() * inwardSpeed;
			double pz = this.climbDir.getStepZ() * inwardSpeed;
			if (refPos != null) {
				if (this.climbDir.getAxis() == Direction.Axis.Z) {
					double targetX = refPos.getX() + 0.5D;
					px += Mth.clamp((targetX - this.mob.getX()) * 0.24D, -0.07D, 0.07D);
				} else {
					double targetZ = refPos.getZ() + 0.5D;
					pz += Mth.clamp((targetZ - this.mob.getZ()) * 0.24D, -0.07D, 0.07D);
				}
			}
			return new Vec3(px, 0.0D, pz);
		}

		private boolean tryEnterCeilingCrawl() {
			if (this.climbDir == null) {
				return false;
			}
			double ceilY = this.mob.findCeilingBottomY();
			if (Double.isNaN(ceilY)) {
				return false;
			}
			Level level = this.mob.level();
			AABB curBox = this.mob.getBoundingBox().deflate(0.02D);
			Direction outward = this.climbDir.getOpposite();
			Direction[] candidates = { outward, outward.getClockWise(), outward.getCounterClockWise() };
			for (Direction d : candidates) {
				double stepX = d.getStepX() * 0.45D;
				double stepZ = d.getStepZ() * 0.45D;
				if (level.noCollision(this.mob, curBox.move(stepX, -0.02D, stepZ))
					&& this.mob.hasCeilingAt(this.mob.getX() + d.getStepX() * 0.52D, ceilY + 0.05D, this.mob.getZ() + d.getStepZ() * 0.52D)) {
					this.phase = Phase.CEILING_CRAWL;
					this.phaseTicks = 0;
					this.stuckTicks = 0;
					this.ceilingReturning = false;
					// Shelter longer upside-down under canopy leaves/branches during rain!
					this.ceilingDuration = this.mob.isBadWeather()
						? (120 + this.mob.getRandom().nextInt(100))
						: (65 + this.mob.getRandom().nextInt(75));
					this.ceilingDirX = d.getStepX();
					this.ceilingDirZ = d.getStepZ();
					this.ceilingLaneCoord = (d.getAxis() == Direction.Axis.X) ? this.mob.getZ() : this.mob.getX();
					this.ceilingBottomY = ceilY;
					this.ceilingEntryPos = this.mob.position();
					this.lastProgressPos = this.mob.position();
					this.mob.setGoalClimbingActive(true);
					this.mob.setClimbDescending(false);
					this.mob.setClimbFace(Direction.UP);
					this.mob.setPerchedOnTrunk(true);
					return true;
				}
			}
			return false;
		}

		private void tickCeilingCrawl() {
			this.mob.getNavigation().stop();
			this.mob.setGoalClimbingActive(true);
			this.mob.setClimbFace(Direction.UP);
			this.mob.setPerchedOnTrunk(true);
			this.mob.resetFallDistance();

			double detectedCeilY = this.mob.findCeilingBottomY();
			if (!Double.isNaN(detectedCeilY)) {
				this.ceilingBottomY = detectedCeilY;
			}
			double targetY = Double.isNaN(this.ceilingBottomY)
				? this.mob.getY()
				: (this.ceilingBottomY - this.mob.getBbHeight() - 0.005D);
			double vy = Mth.clamp((targetY - this.mob.getY()) * 0.45D, -0.06D, 0.02D);

			// If a scheduled clear-weather ground outing begins while upside-down, head back to the trunk to descend!
			if (this.mob.isOnGroundOuting() || this.phaseTicks > (this.ceilingDuration * 2) / 3) {
				this.ceilingReturning = true;
			}

			boolean pausingUpsideDown = !this.ceilingReturning && this.phaseTicks > this.ceilingDuration / 3;
			if (pausingUpsideDown) {
				this.mob.setDeltaMovement(0.0D, vy, 0.0D);
				this.lastProgressPos = this.mob.position();
				return;
			}

			Level level = this.mob.level();
			double probeCeilY = (Double.isNaN(this.ceilingBottomY) ? this.mob.getBoundingBox().maxY : this.ceilingBottomY) + 0.05D;

			if (!this.ceilingReturning) {
				double nextX = this.mob.getX() + this.ceilingDirX * 0.42D;
				double nextZ = this.mob.getZ() + this.ceilingDirZ * 0.42D;
				boolean hasCeilAhead = this.mob.hasCeilingAt(nextX, probeCeilY, nextZ);
				boolean openAhead = level.noCollision(
					this.mob,
					this.mob.getBoundingBox().deflate(0.02D).move(this.ceilingDirX * 0.14D, -0.01D, this.ceilingDirZ * 0.14D)
				);

				if (!hasCeilAhead || !openAhead) {
					// Reached outer edge of branch/canopy — pause snugly upside-down if sheltering, then turn back cleanly!
					if (this.mob.isBadWeather() && this.phaseTicks < (this.ceilingDuration * 2) / 3) {
						this.phaseTicks = Math.max(this.phaseTicks, this.ceilingDuration / 3 + 1);
					} else {
						this.ceilingReturning = true;
						this.phaseTicks = Math.max(this.phaseTicks, (this.ceilingDuration * 2) / 3 + 1);
					}
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
					this.mob.setDeltaMovement(0.0D, vy, 0.0D);
					return;
				}

				double vx = this.ceilingDirX * 0.095D;
				double vz = this.ceilingDirZ * 0.095D;
				if (Math.abs(this.ceilingDirX) > 0.5D) {
					vz += Mth.clamp((this.ceilingLaneCoord - this.mob.getZ()) * 0.20D, -0.04D, 0.04D);
				} else {
					vx += Mth.clamp((this.ceilingLaneCoord - this.mob.getX()) * 0.20D, -0.04D, 0.04D);
				}
				float yaw = (float) (Mth.atan2(vz, vx) * Mth.RAD_TO_DEG) - 90.0F;
				this.mob.setYRot(yaw);
				this.mob.yBodyRot = yaw;
				this.mob.yHeadRot = yaw;
				this.mob.setDeltaMovement(vx, vy, vz);

				if (this.phaseTicks % 8 == 0) {
					if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
						this.ceilingReturning = true;
						this.phaseTicks = Math.max(this.phaseTicks, (this.ceilingDuration * 2) / 3 + 1);
						this.stuckTicks = 0;
					}
					this.lastProgressPos = this.mob.position();
				}
				return;
			}

			// Returning straight toward the saved trunk anchor
			double goalX = this.ceilingEntryPos.x + (this.climbDir != null ? this.climbDir.getStepX() * 0.08D : 0.0D);
			double goalZ = this.ceilingEntryPos.z + (this.climbDir != null ? this.climbDir.getStepZ() * 0.08D : 0.0D);
			double toX = goalX - this.mob.getX();
			double toZ = goalZ - this.mob.getZ();
			double horizDist = Math.hypot(toX, toZ);

			if (this.climbDir != null && (this.mob.hasAdjacentClimbableSurface(this.climbDir) || horizDist <= 0.18D)) {
				this.transitionCeilingToVerticalFace();
				return;
			}

			double inv = 1.0D / Math.max(0.001D, horizDist);
			double dirX = toX * inv;
			double dirZ = toZ * inv;

			if (!this.mob.hasCeilingAt(this.mob.getX() + dirX * 0.25D, probeCeilY, this.mob.getZ() + dirZ * 0.25D)) {
				this.stuckTicks = 99;
				return;
			}

			float yaw = (float) (Mth.atan2(dirZ, dirX) * Mth.RAD_TO_DEG) - 90.0F;
			this.mob.setYRot(yaw);
			this.mob.yBodyRot = yaw;
			this.mob.yHeadRot = yaw;
			this.mob.setDeltaMovement(dirX * 0.095D, vy, dirZ * 0.095D);

			if (this.phaseTicks % 8 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
					if (this.climbDir != null && horizDist <= 0.45D) {
						this.transitionCeilingToVerticalFace();
						return;
					}
					this.stuckTicks += 8;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}
		}

		private void transitionCeilingToVerticalFace() {
			if (this.climbDir == null) {
				this.stuckTicks = 99;
				return;
			}
			double baseTop = Double.isNaN(this.ceilingBottomY)
				? (this.ceilingEntryPos.y + this.mob.getBbHeight())
				: this.ceilingBottomY;
			double stepDownY = Math.min(this.mob.getY(), baseTop - this.mob.getBbHeight() - 0.09D);
			double dy = stepDownY - this.mob.getY();
			if (dy < 0.0D && this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(0.0D, dy, 0.0D))) {
				this.mob.setPos(this.mob.getX(), stepDownY, this.mob.getZ());
			}

			if (!this.mob.hasAdjacentClimbableSurface(this.climbDir)) {
				double dx = this.ceilingEntryPos.x - this.mob.getX();
				double dz = this.ceilingEntryPos.z - this.mob.getZ();
				if (dx * dx + dz * dz < 0.36D && this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(dx, 0.0D, dz))) {
					this.mob.setPos(this.ceilingEntryPos.x, this.mob.getY(), this.ceilingEntryPos.z);
				}
			}

			if (this.mob.hasAdjacentClimbableSurface(this.climbDir)) {
				// Stay up on the tree if it's still tree time or bad weather; climb down ONLY for a ground outing!
				if (this.mob.shouldStayOnTree()) {
					this.enterPerch();
				} else {
					this.enterClimbDown();
				}
			} else {
				this.stuckTicks = 99;
			}
		}

		private void enterPerch() {
			this.phase = Phase.PERCH;
			this.phaseTicks = 0;
			this.stuckTicks = 0;
			this.perchDuration = this.mob.isBadWeather()
				? (80 + this.mob.getRandom().nextInt(80))
				: (50 + this.mob.getRandom().nextInt(70));
			this.mob.setGoalClimbingActive(true);
			this.mob.setClimbDescending(false);
			this.mob.setClimbFace(this.climbDir);
			this.mob.setPerchedOnTrunk(true);
			this.mob.setDeltaMovement(Vec3.ZERO);
		}

		private void tickPerch() {
			this.mob.getNavigation().stop();
			this.mob.setGoalClimbingActive(true);
			this.faceIntoSurface(this.climbDir);
			this.mob.setClimbFace(this.climbDir);
			// Damp motion smoothly instead of hard-zeroing so entity-to-entity climbing collisions still separate!
			this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.35D));
			this.mob.resetFallDistance();

			// If a scheduled clear-weather ground outing begins, head down right away!
			if (this.mob.isOnGroundOuting()) {
				this.enterClimbDown();
				return;
			}

			if (this.phaseTicks >= this.perchDuration) {
				// Free-climbing critters (spiders, roly-polys) explore ceilings or smoothly climb back down after perching
				if (!this.mob.usesHomeTreeSchedule()) {
					if (this.mob.hasCeilingAbove() && this.mob.getRandom().nextInt(2) == 0 && this.tryEnterCeilingCrawl()) {
						return;
					}
					this.enterClimbDown();
					return;
				}
				// Still tree time or raining/thundering -> NEVER leave the tree!
				// Either crawl upside-down under overhead branches/leaves, or climb higher up the bark/canopy, or keep basking!
				if (this.mob.hasCeilingAbove() && this.tryEnterCeilingCrawl()) {
					return;
				}
				if (!this.mob.isBadWeather() && this.mob.getRandom().nextInt(3) == 0 && !this.mob.hasCeilingAbove()) {
					// Explore a little higher up the bark/leaves
					this.targetClimbY = this.mob.getY() + 1.5D + this.mob.getRandom().nextDouble() * 2.5D;
					this.phase = Phase.CLIMB_UP;
					this.phaseTicks = 0;
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
					this.mob.setPerchedOnTrunk(false);
					return;
				}
				// Continue peacefully basking/sheltering on the bark
				this.phaseTicks = 0;
				this.perchDuration = this.mob.isBadWeather()
					? (90 + this.mob.getRandom().nextInt(90))
					: (55 + this.mob.getRandom().nextInt(75));
			}
		}

		private void enterClimbDown() {
			this.phase = Phase.CLIMB_DOWN;
			this.phaseTicks = 0;
			this.stuckTicks = 0;
			this.lastProgressPos = this.mob.position();
			this.mob.setGoalClimbingActive(true);
			this.mob.setPerchedOnTrunk(false);
			this.mob.setClimbFace(this.climbDir);
			this.mob.setClimbDescending(true);
			this.faceIntoSurface(this.climbDir);
			Vec3 wallPush = this.computeCenteredSurfacePush(0.075D);
			this.mob.setDeltaMovement(wallPush.x, -0.115D, wallPush.z);
		}

		private void tickClimbDown() {
			this.mob.getNavigation().stop();
			this.mob.setGoalClimbingActive(true);
			// If rain/thunder suddenly begins mid-descent, immediately turn back up into the tree!
			if (this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather()) {
				this.targetClimbY = Math.max(this.targetClimbY, this.mob.getY() + 2.5D);
				this.phase = Phase.CLIMB_UP;
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.mob.setClimbDescending(false);
				return;
			}
			this.faceIntoSurface(this.climbDir);
			BlockPos detectedSurface = this.mob.findAdjacentClimbablePos(this.climbDir);
			if (detectedSurface != null) {
				this.activeSurfacePos = detectedSurface;
			}
			this.mob.setClimbFace(this.climbDir);
			this.mob.setClimbDescending(true);
			this.mob.resetFallDistance();
			Vec3 wallPush = this.computeCenteredSurfacePush(0.075D);
			this.mob.setDeltaMovement(wallPush.x, -0.115D, wallPush.z);

			if (this.phaseTicks % 10 == 0) {
				if (Math.abs(this.mob.getY() - this.lastProgressPos.y) < 0.08D) {
					this.stuckTicks += 10;
					if (this.stuckTicks >= 20 && this.climbDir != null) {
						this.mob.setDeltaMovement(-this.climbDir.getStepX() * 0.08D, -0.09D, -this.climbDir.getStepZ() * 0.08D);
					}
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}
		}

		private void faceIntoSurface(final Direction dir) {
			float wallYaw = dir.toYRot();
			this.mob.setYRot(wallYaw);
			this.mob.yBodyRot = wallYaw;
			this.mob.yHeadRot = wallYaw;
		}

		@Override
		public void stop() {
			this.mob.setGoalClimbingActive(false);
			this.mob.setPerchedOnTrunk(false);
			this.mob.setClimbDescending(false);
			this.mob.setClimbFace(null);
			this.mob.getNavigation().stop();
			this.trunkBase = null;
			this.activeSurfacePos = null;
			this.standBase = null;
			this.climbDir = null;
			this.ceilingReturning = false;
			this.ceilingBottomY = Double.NaN;
			this.stuckTicks = 0;
			this.cooldown = (this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather())
				? 5
				: (this.mob.usesHomeTreeSchedule() ? (16 + this.mob.getRandom().nextInt(24)) : (45 + this.mob.getRandom().nextInt(65)));
		}

		private boolean selectClimbTarget() {
			BlockPos origin = this.mob.blockPosition();
			if (!this.mob.usesHomeTreeSchedule()) {
				BlockPos local = this.findLocalReachableAnchor(7);
				if (local != null && this.tryBuildApproachForAnchor(local)) {
					return true;
				}
				BlockPos nearby = this.mob.findNearestHomeAnchor(10);
				return nearby != null && Math.abs(nearby.getY() - origin.getY()) <= 3 && this.tryBuildApproachForAnchor(nearby);
			}
			// 1. If already elevated (e.g. standing on canopy leaves/branches above the home base),
			//    look for a reachable vertical trunk/branch/leaf wall RIGHT AT THIS Y LEVEL first so we never
			//    stall on a canopy edge trying to pathfind down a 6-block cliff to ground!
			BlockPos home = this.mob.getHomeTreePos();
			if (home != null && origin.getY() > home.getY() + 2) {
				BlockPos localAnchor = this.findLocalReachableAnchor(5);
				if (localAnchor != null && this.tryBuildApproachForAnchor(localAnchor)) {
					return true;
				}
			}
			// 2. Prefer our bound home tree when reachable from current height!
			int maxYDiff = this.mob.isBadWeather() ? 7 : 3;
			int maxDistSq = this.mob.isBadWeather() ? 30 * 30 : 24 * 24;
			if (home != null && this.mob.isValidHomeAnchor(home)
				&& home.distSqr(origin) <= maxDistSq
				&& Math.abs(home.getY() - origin.getY()) <= maxYDiff) {
				if (this.tryBuildApproachForAnchor(home)) {
					return true;
				}
			}
			// 3. Otherwise search nearby for a reachable tree bark / leaves / vertical surface and bind it as home!
			int searchRadius = this.mob.isBadWeather() ? 24 : 14;
			BlockPos found = this.mob.findNearestHomeAnchor(searchRadius);
			if (found != null && Math.abs(found.getY() - origin.getY()) <= maxYDiff && this.tryBuildApproachForAnchor(found)) {
				if (home == null || !this.mob.isValidHomeAnchor(home)) {
					this.mob.setHomeTreePos(found);
				}
				return true;
			}
			return false;
		}

		private @Nullable BlockPos findLocalReachableAnchor(final int radius) {
			Level level = this.mob.level();
			BlockPos origin = this.mob.blockPosition();
			BlockPos best = null;
			double bestScore = Double.MAX_VALUE;
			BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					for (int dy = -1; dy <= 1; dy++) {
						cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
						int prio = this.mob.getSurfacePriority(level.getBlockState(cursor), cursor);
						if (prio <= 0 || !this.mob.isClimbableSurface(cursor.above())) {
							continue;
						}
						double score = origin.distSqr(cursor) + (3 - prio) * 40.0D;
						if (score < bestScore) {
							bestScore = score;
							best = cursor.immutable();
						}
					}
				}
			}
			return best;
		}

		private boolean tryBuildApproachForAnchor(final BlockPos anchor) {
			Level level = this.mob.level();
			BlockPos origin = this.mob.blockPosition();
			BlockPos bestStand = null;
			Direction bestDir = null;
			int bestClimbHeight = 0;
			double bestScore = Double.MAX_VALUE;

			for (Direction side : HORIZONTAL_DIRS) {
				BlockPos stand = anchor.relative(side);
				BlockPos floor = stand.below();
				if (level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()) {
					continue;
				}
				if (!level.getBlockState(stand).getCollisionShape(level, stand).isEmpty()
					|| !level.getBlockState(stand.above()).getCollisionShape(level, stand.above()).isEmpty()) {
					continue;
				}
				int climbableHeight = 0;
				for (int h = 0; h < 24; h++) {
					BlockPos wallAtH = anchor.above(h);
					BlockPos airAtH = stand.above(h);
					if (this.mob.isClimbableSurface(wallAtH)
						&& level.getBlockState(airAtH).getCollisionShape(level, airAtH).isEmpty()) {
						climbableHeight = h + 1;
					} else {
						break;
					}
				}
				if (climbableHeight < 2) {
					continue;
				}
				// Verify path reachability so critters on canopies or behind obstacles never stall trying to reach an impossible side!
				boolean reachable = stand.distSqr(origin) <= 2.25D;
				if (!reachable) {
					Path path = this.mob.getNavigation().createPath(stand, 0);
					reachable = path != null && path.canReach();
				}
				if (!reachable) {
					continue;
				}
				double score = origin.distSqr(stand) + this.mob.getRandom().nextDouble() * 3.0D;
				if (score < bestScore) {
					bestScore = score;
					bestStand = stand;
					bestDir = side.getOpposite();
					bestClimbHeight = climbableHeight;
				}
			}

			if (bestStand == null || bestDir == null) {
				return false;
			}
			this.trunkBase = anchor.immutable();
			this.standBase = bestStand.immutable();
			this.climbDir = bestDir;
			int maxClimb = Math.min(bestClimbHeight - 1, 20);
			int minClimb = Math.min(2, maxClimb);
			int chosenH = this.mob.isBadWeather()
				? maxClimb
				: (minClimb + this.mob.getRandom().nextInt(Math.max(1, maxClimb - minClimb + 1)));
			this.targetClimbY = bestStand.getY() + chosenH + 0.35D;
			return true;
		}
	}

	/**
	 * Allows geckos, jumping spiders, and roly-polys to claim and live inside HollowLogBlocks
	 * (strictly 1 resident per hollow log block) as their home & bad-weather shelter!
	 */
	private static final class HollowLogHomeGoal extends Goal {
		private enum Phase {
			APPROACH_ENTRANCE,
			ENTER_LOG,
			REST_INSIDE,
			EXIT_LOG
		}

		private final AbstractClimbingCritterEntity mob;
		private @Nullable BlockPos logPos;
		private @Nullable BlockPos entrancePos;
		private Phase phase = Phase.APPROACH_ENTRANCE;
		private int phaseTicks;
		private int restDuration;
		private int cooldown;

		private HollowLogHomeGoal(final AbstractClimbingCritterEntity mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!this.mob.canStartClimbing() || this.mob.isClimbing() || this.mob.isInWater() || this.mob.hurtTime > 0 || this.mob.isBaby()) {
				return false;
			}
			BlockPos home = this.mob.getHomeHollowLogPos();
			if (home == null || !this.mob.isValidHollowLog(home) || this.mob.isHollowLogOccupiedByOther(home)) {
				home = this.mob.findNearestFreeHollowLog(14);
				if (home != null) {
					this.mob.setHomeHollowLogPos(home);
				}
			}
			if (home == null || !this.mob.isHollowLogSafeFromPredators(home)) {
				return false;
			}
			if (home.distSqr(this.mob.blockPosition()) > 22 * 22) {
				return false;
			}

			boolean urgentShelter = this.mob.isBadWeather() || !this.mob.level().isBrightOutside();
			if (!urgentShelter) {
				if (this.mob.isOnGroundOuting()) {
					return false;
				}
				if (this.cooldown > 0) {
					this.cooldown--;
					return false;
				}
				if (this.mob.getRandom().nextInt(25) != 0) {
					return false;
				}
			}

			BlockPos entrance = this.mob.findHollowLogEntrance(home);
			if (entrance == null) {
				return false;
			}
			Path path = this.mob.getNavigation().createPath(entrance, 0);
			if (entrance.distSqr(this.mob.blockPosition()) > 2.5D && (path == null || !path.canReach())) {
				return false;
			}
			this.logPos = home.immutable();
			this.entrancePos = entrance.immutable();
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			if (this.logPos == null || this.entrancePos == null) {
				return false;
			}
			if (!this.mob.canStartClimbing() || this.mob.isInWater() || this.mob.hurtTime > 0) {
				return false;
			}
			if (!this.mob.isValidHollowLog(this.logPos)
				|| !this.logPos.equals(this.mob.getHomeHollowLogPos())
				|| !this.mob.isHollowLogSafeFromPredators(this.logPos)) {
				return false;
			}
			return switch (this.phase) {
				case APPROACH_ENTRANCE -> this.phaseTicks < 240;
				case ENTER_LOG -> this.phaseTicks < 60;
				case REST_INSIDE -> this.phaseTicks < this.restDuration || (this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather());
				case EXIT_LOG -> this.phaseTicks < 45;
			};
		}

		@Override
		public void start() {
			this.phase = Phase.APPROACH_ENTRANCE;
			this.phaseTicks = 0;
			this.restDuration = this.mob.isBadWeather()
				? (160 + this.mob.getRandom().nextInt(140))
				: (100 + this.mob.getRandom().nextInt(120));
			this.mob.setInsideHollowLog(false);
			if (this.entrancePos != null) {
				double speed = this.mob.isBadWeather() ? 1.32D : 1.12D;
				this.mob.getNavigation().moveTo(
					this.entrancePos.getX() + 0.5D,
					this.entrancePos.getY(),
					this.entrancePos.getZ() + 0.5D,
					speed
				);
			}
		}

		@Override
		public void tick() {
			if (this.logPos == null || this.entrancePos == null) {
				return;
			}
			this.phaseTicks++;
			switch (this.phase) {
				case APPROACH_ENTRANCE -> {
					Vec3 target = new Vec3(this.entrancePos.getX() + 0.5D, this.entrancePos.getY(), this.entrancePos.getZ() + 0.5D);
					if (this.mob.position().distanceToSqr(target) <= 0.85D) {
						this.mob.getNavigation().stop();
						this.phase = Phase.ENTER_LOG;
						this.phaseTicks = 0;
					} else if (this.phaseTicks % 20 == 0 || this.mob.getNavigation().isDone()) {
						double speed = this.mob.isBadWeather() ? 1.32D : 1.12D;
						this.mob.getNavigation().moveTo(target.x, target.y, target.z, speed);
					}
				}
				case ENTER_LOG -> {
					Vec3 center = new Vec3(this.logPos.getX() + 0.5D, this.logPos.getY() + 0.14D, this.logPos.getZ() + 0.5D);
					Vec3 delta = center.subtract(this.mob.position());
					double dist = delta.length();
					if (dist <= 0.25D) {
						this.mob.setPos(center.x, center.y, center.z);
						this.mob.setDeltaMovement(Vec3.ZERO);
						this.mob.setInsideHollowLog(true);
						this.phase = Phase.REST_INSIDE;
						this.phaseTicks = 0;
					} else {
						Vec3 step = delta.scale(0.14D / Math.max(0.001D, dist));
						this.mob.setDeltaMovement(step.x, Math.max(0.0D, step.y), step.z);
						float yaw = (float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90.0F;
						this.mob.setYRot(yaw);
						this.mob.yBodyRot = yaw;
						this.mob.yHeadRot = yaw;
					}
				}
				case REST_INSIDE -> {
					this.mob.getNavigation().stop();
					this.mob.setInsideHollowLog(true);
					Vec3 center = new Vec3(this.logPos.getX() + 0.5D, this.logPos.getY() + 0.14D, this.logPos.getZ() + 0.5D);
					Vec3 pull = center.subtract(this.mob.position()).scale(0.25D);
					this.mob.setDeltaMovement(pull.x, this.mob.getDeltaMovement().y * 0.2D, pull.z);

					boolean shouldLeave = this.phaseTicks >= this.restDuration
						&& !(this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather());
					if (this.mob.isOnGroundOuting() || shouldLeave) {
						this.phase = Phase.EXIT_LOG;
						this.phaseTicks = 0;
					}
				}
				case EXIT_LOG -> {
					Vec3 exit = new Vec3(this.entrancePos.getX() + 0.5D, this.entrancePos.getY() + 0.05D, this.entrancePos.getZ() + 0.5D);
					Vec3 delta = exit.subtract(this.mob.position());
					double dist = delta.length();
					if (dist <= 0.35D) {
						this.mob.setInsideHollowLog(false);
						this.logPos = null;
					} else {
						Vec3 step = delta.scale(0.15D / Math.max(0.001D, dist));
						this.mob.setDeltaMovement(step.x, Math.max(0.0D, step.y), step.z);
					}
				}
			}
		}

		@Override
		public void stop() {
			this.mob.setInsideHollowLog(false);
			this.mob.getNavigation().stop();
			this.logPos = null;
			this.entrancePos = null;
			this.cooldown = this.mob.isBadWeather() ? 10 : (80 + this.mob.getRandom().nextInt(120));
		}
	}
}
