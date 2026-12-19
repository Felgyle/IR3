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
	private @Nullable BlockPos unreachableHollowLogPos;
	private long unreachableHollowLogUntil;
	private int hollowLogScanCooldown;
	private int groundOutingTicksRemaining;
	private int ticksUntilNextOuting = 360;
	private int homeScanCooldown;

	// Server-side flag when gravity is suspended (perched on vertical surface or crawling upside-down on ceiling)
	private boolean perchedOnTrunk;
	private boolean goalClimbingActive;
	private boolean hollowLogGoalActive;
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
		// Priority 3: hollow log shelter/interior living; Priority 4: tree/bark/exterior climbing (no equal-priority fighting!)
		this.goalSelector.addGoal(3, new HollowLogHomeGoal(this));
		this.goalSelector.addGoal(4, new HomeTreeClimbAndShelterGoal(this));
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

	public boolean isHollowLogGoalActive() {
		return this.hollowLogGoalActive;
	}

	protected void setHollowLogGoalActive(final boolean active) {
		this.hollowLogGoalActive = active;
		if (active) {
			this.passiveClimbTicks = 0;
		}
	}

	public void markHollowLogTemporarilyUnreachable(final BlockPos pos, final long durationTicks) {
		this.unreachableHollowLogPos = pos.immutable();
		this.unreachableHollowLogUntil = this.level().getGameTime() + durationTicks;
	}

	/**
	 * True if this block is a valid dry (non-waterlogged) horizontal or vertical HollowLogBlock.
	 */
	public boolean isValidHollowLog(final @Nullable BlockPos pos) {
		if (pos == null) {
			return false;
		}
		Level level = this.level();
		if (!level.isLoaded(pos)) {
			return true;
		}
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof HollowLogBlock && !state.getValue(HollowLogBlock.WATERLOGGED);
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
			// Pop cleanly out through an open end of the connected hollow log tunnel away from the predator!
			BlockState state = this.level().getBlockState(oldHome);
			if (state.getBlock() instanceof HollowLogBlock) {
				BlockPos exitPos = this.findNearestOpenHollowExit(oldHome, threatPos, true);
				if (exitPos != null) {
					this.setPos(exitPos.getX() + 0.5D, exitPos.getY() + 0.05D, exitPos.getZ() + 0.5D);
					if (threatPos != null) {
						Vec3 away = this.position().subtract(threatPos);
						double len = Math.max(0.001D, Math.hypot(away.x, away.z));
						this.setDeltaMovement((away.x / len) * 0.36D, 0.20D, (away.z / len) * 0.36D);
					}
				}
			}
		}
	}

	/**
	 * Walks along connected same-axis dry HollowLogBlocks to find the best open air exit block.
	 * When {@code preferAwayFromRef} is true, chooses the exit farthest from {@code refPos};
	 * otherwise chooses the exit closest to {@code refPos}.
	 */
	protected @Nullable BlockPos findNearestOpenHollowExit(
		final BlockPos logPos,
		final @Nullable Vec3 refPos,
		final boolean preferAwayFromRef
	) {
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
		double bestMetric = preferAwayFromRef ? -1.0D : Double.MAX_VALUE;
		for (Direction d : ends) {
			BlockPos probe = logPos.relative(d);
			boolean blockedByWater = false;
			for (int step = 0; step < 6; step++) {
				BlockState pState = level.getBlockState(probe);
				if (pState.getBlock() instanceof HollowLogBlock && pState.getValue(HollowLogBlock.AXIS) == axis) {
					if (pState.getValue(HollowLogBlock.WATERLOGGED)) {
						blockedByWater = true;
						break;
					}
					probe = probe.relative(d);
				} else {
					break;
				}
			}
			if (blockedByWater) {
				continue;
			}
			if (!level.getBlockState(probe).getCollisionShape(level, probe).isEmpty()) {
				continue;
			}
			// For horizontal logs, require solid standable ground at exit (or 1 block down) so critters don't walk off cliffs!
			if (axis != Direction.Axis.Y) {
				boolean hasFloor = !level.getBlockState(probe.below()).getCollisionShape(level, probe.below()).isEmpty()
					|| !level.getBlockState(probe.below(2)).getCollisionShape(level, probe.below(2)).isEmpty();
				if (!hasFloor) {
					continue;
				}
			}
			double metric = refPos != null
				? Vec3.atCenterOf(probe).distanceToSqr(refPos)
				: this.blockPosition().distSqr(probe);
			if ((preferAwayFromRef && metric > bestMetric) || (!preferAwayFromRef && metric < bestMetric)) {
				bestMetric = metric;
				best = probe.immutable();
			}
		}
		return best;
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
					if (!(state.getBlock() instanceof HollowLogBlock) || state.getValue(HollowLogBlock.WATERLOGGED)) {
						continue;
					}
					BlockPos candidate = cursor.immutable();
					if (this.avoidedHollowLogPos != null && now < this.avoidedHollowLogUntil && candidate.distSqr(this.avoidedHollowLogPos) <= 25.0D) {
						continue;
					}
					if (this.unreachableHollowLogPos != null && now < this.unreachableHollowLogUntil && candidate.distSqr(this.unreachableHollowLogPos) <= 9.0D) {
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
		return this.findNearestOpenHollowExit(logPos, this.position(), false);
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

		// Stranded-inside-hollow-log safety net: GroundPathNavigation treats HollowLogBlock as BLOCKED,
		// so if a critter ever ends up inside a hollow log while HollowLogHomeGoal is NOT running
		// (e.g. after panic, combat, reload, or being pushed in), smoothly guide it dead-center out the open end!
		if (!this.hollowLogGoalActive && !this.goalClimbingActive && this.isAlive() && !this.isInWater()) {
			BlockPos curBlock = this.blockPosition();
			BlockState curState = this.level().getBlockState(curBlock);
			if (curState.getBlock() instanceof HollowLogBlock) {
				this.setInsideHollowLog(true);
				this.guideOutOfHollowLog(curBlock, curState);
			} else if (this.isInsideHollowLog()) {
				this.setInsideHollowLog(false);
			}
		}
	}

	/**
	 * Smoothly guides a critter out of a hollow log tunnel when no hollow-log goal is steering it,
	 * keeping it centered on the tunnel axis (or climbing up the inner bark wall for vertical logs)
	 * so it NEVER gets trapped inside a HollowLogBlock.
	 */
	private void guideOutOfHollowLog(final BlockPos logPos, final BlockState state) {
		Direction.Axis axis = state.getValue(HollowLogBlock.AXIS);
		BlockPos exitPos = this.findNearestOpenHollowExit(logPos, this.position(), false);
		if (exitPos == null) {
			return;
		}
		if (axis == Direction.Axis.Y) {
			// Climb cleanly up the inner north bark wall out through the top opening!
			this.setClimbFace(Direction.NORTH);
			this.setClimbDescending(false);
			this.setPerchedOnTrunk(false);
			this.resetFallDistance();
			double cx = logPos.getX() + 0.5D;
			double cz = logPos.getZ() + 0.5D;
			double vx = Mth.clamp((cx - this.getX()) * 0.30D, -0.08D, 0.08D);
			double vz = Mth.clamp((cz - this.getZ()) * 0.30D, -0.08D, 0.08D);
			this.setDeltaMovement(vx, Math.max(0.14D, this.getTrunkClimbSpeed()), vz);
			return;
		}
		this.setClimbFace(null);
		this.setPerchedOnTrunk(false);
		this.setNoGravity(false);
		double tx = exitPos.getX() + 0.5D;
		double tz = exitPos.getZ() + 0.5D;
		double vx;
		double vz;
		if (axis == Direction.Axis.X) {
			double dirX = Math.signum(tx - this.getX());
			vx = (dirX == 0.0D ? 1.0D : dirX) * 0.14D;
			vz = Mth.clamp((logPos.getZ() + 0.5D - this.getZ()) * 0.38D, -0.08D, 0.08D);
		} else {
			double dirZ = Math.signum(tz - this.getZ());
			vz = (dirZ == 0.0D ? 1.0D : dirZ) * 0.14D;
			vx = Mth.clamp((logPos.getX() + 0.5D - this.getX()) * 0.38D, -0.08D, 0.08D);
		}
		double vy = this.getDeltaMovement().y;
		if (this.getY() < logPos.getY() + HollowLogBlock.INNER_WALL_OFFSET) {
			vy = Math.max(vy, 0.08D);
		}
		this.setDeltaMovement(vx, vy, vz);
		float yaw = (float) (Mth.atan2(vz, vx) * Mth.RAD_TO_DEG) - 90.0F;
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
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
	 * Surface climbing priority (full solid blocks AND the 4 solid 16x16 bark walls of HollowLogBlock —
	 * never trapdoors, slabs, stairs, fences, or open ends of hollow logs!):
	 * 3 = Tree bark / wooden logs (#minecraft:logs) & solid bark walls of HollowLogBlock
	 * 2 = Any foliage (#minecraft:leaves) or wood planks (#minecraft:planks)
	 * 1 = Any other full solid collidable block face
	 * 0 = Non-full / partial block, open tunnel end of a HollowLogBlock, or air / liquid
	 */
	protected int getSurfacePriority(final BlockState state, final BlockPos pos) {
		return this.getSurfacePriority(state, pos, null);
	}

	protected int getSurfacePriority(final BlockState state, final BlockPos pos, final @Nullable Direction approachDir) {
		if (state.getBlock() instanceof HollowLogBlock) {
			if (approachDir == null || HollowLogBlock.hasOuterWallFace(state, approachDir)) {
				return 3;
			}
			return 0;
		}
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
		return this.getSurfacePriority(this.level().getBlockState(pos), pos, null) > 0;
	}

	protected boolean isClimbableSurface(final BlockPos pos, final @Nullable Direction approachDir) {
		return this.getSurfacePriority(this.level().getBlockState(pos), pos, approachDir) > 0;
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

		// When HollowLogHomeGoal is actively steering (entering, inner-ceiling clinging, vertical shaft climbing, exiting),
		// let it manage climbFace / gravity cleanly without fighting it!
		if (this.hollowLogGoalActive) {
			if (current != null) {
				this.resetFallDistance();
			}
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

		boolean currentlyInHollowLog = this.isInsideHollowLog()
			|| this.level().getBlockState(this.blockPosition()).getBlock() instanceof HollowLogBlock;
		if (currentlyInHollowLog) {
			this.passiveClimbTicks = 0;
			// Leave climb face untouched only if guideOutOfHollowLog is actively climbing out of a vertical hollow log
			BlockState curState = this.level().getBlockState(this.blockPosition());
			if (!(curState.getBlock() instanceof HollowLogBlock && curState.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y)) {
				this.setClimbFace(null);
			}
			return;
		}

		boolean activelyPushing = this.getNavigation().isInProgress()
			|| this.moveControl.hasWanted()
			|| this.getDeltaMovement().horizontalDistanceSqr() > 0.0020D;
		if (this.horizontalCollision
			&& activelyPushing
			&& !this.isNearHollowLogOpenEnd()
			&& (this.onGround() || this.passiveClimbTicks > 0)
			&& this.passiveClimbTicks < 22) {
			Direction detected = this.detectBestClimbableFace();
			if (detected != null) {
				BlockPos adj = this.findAdjacentClimbablePos(detected);
				if (adj != null) {
					this.passiveClimbTicks++;
					this.setClimbFace(detected);
					this.resetFallDistance();
					// Smoothly lift up 1-block steps / walls and crest cleanly onto the top edge!
					double up = Math.max(this.getDeltaMovement().y, this.getTrunkClimbSpeed());
					this.setDeltaMovement(
						detected.getStepX() * 0.09D,
						up,
						detected.getStepZ() * 0.09D
					);
					return;
				}
			}
		} else if (this.passiveClimbTicks > 0 && current != null && current.getAxis().isHorizontal()) {
			// Just cleared the top of a 1-block wall while passively climbing: nudge forward onto the top face!
			Vec3 vel = this.getDeltaMovement();
			this.setDeltaMovement(current.getStepX() * 0.14D, Math.max(vel.y, 0.06D), current.getStepZ() * 0.14D);
		}
		this.passiveClimbTicks = 0;
		this.setClimbFace(null);

		// Anti-edge-hang fix: ONLY when standing idle (never fight active walking/pathfinding!)
		if (this.onGround()
			&& !this.getNavigation().isInProgress()
			&& this.getDeltaMovement().horizontalDistanceSqr() < 0.002D) {
			this.resolveBlockEdgeHanging();
		}
	}

	/**
	 * True if the mob is standing right outside an open end of a horizontal HollowLogBlock
	 * so passive wall-climbing doesn't accidentally yank it upward when approaching the tunnel opening.
	 */
	private boolean isNearHollowLogOpenEnd() {
		Level level = this.level();
		BlockPos pos = this.blockPosition();
		for (Direction dir : HORIZONTAL_DIRS) {
			BlockState adj = level.getBlockState(pos.relative(dir));
			if (HollowLogBlock.isOpenEnd(adj, dir)) {
				return true;
			}
		}
		return false;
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
	 * Checks whether any solid collidable ceiling sits directly above the critter —
	 * including full blocks, the outer underside of horizontal HollowLogBlocks, AND the inner roof
	 * when crawling inside a horizontal HollowLogBlock!
	 */
	protected boolean hasCeilingAbove() {
		return !Double.isNaN(this.findCeilingBottomY());
	}

	/**
	 * Finds the exact world Y of the lowest climbable ceiling underside directly above the critter's bounding box,
	 * or {@link Double#NaN} if no climbable ceiling is overhead.
	 */
	protected double findCeilingBottomY() {
		AABB box = this.getBoundingBox();
		double shrink = 0.08D;
		double minY = box.maxY - 0.06D;
		double maxY = box.maxY + 0.34D;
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
					if (state.getBlock() instanceof HollowLogBlock && state.getValue(HollowLogBlock.AXIS) != Direction.Axis.Y) {
						// Case 1: mob is OUTSIDE below a horizontal hollow log -> outer flat underside at cursor.getY()
						double outerBottom = cursor.getY();
						if (outerBottom >= box.maxY - 0.06D && outerBottom <= box.maxY + 0.32D && outerBottom < bestBottom) {
							bestBottom = outerBottom;
						}
						// Case 2: mob is INSIDE a horizontal hollow log -> inner flat roof at cursor.getY() + INNER_CEIL_OFFSET
						double innerRoof = cursor.getY() + HollowLogBlock.INNER_CEIL_OFFSET;
						if (box.minY >= cursor.getY() + 0.04D
							&& innerRoof >= box.maxY - 0.06D
							&& innerRoof <= box.maxY + 0.38D
							&& innerRoof < bestBottom) {
							bestBottom = innerRoof;
						}
					} else if (state.isCollisionShapeFullBlock(level, cursor)) {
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
	 * Verifies that a full solid ceiling (or horizontal HollowLogBlock outer/inner ceiling) covers a centered probe
	 * footprint at {@code (centerX, probeY, centerZ)} before stepping outward.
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
					if (state.getBlock() instanceof HollowLogBlock && state.getValue(HollowLogBlock.AXIS) != Direction.Axis.Y) {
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
				int prio = this.getSurfacePriority(this.level().getBlockState(adj), adj, dir);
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
		return pos != null && (this.level().getBlockState(pos).is(BlockTags.LOGS)
			|| this.level().getBlockState(pos).getBlock() instanceof HollowLogBlock);
	}

	protected boolean hasAdjacentClimbableSurface(final Direction dir) {
		return this.findAdjacentClimbablePos(dir) != null;
	}

	/**
	 * Probes directly flush against the critter's side for any climbable vertical surface —
	 * including BOTH the solid outer bark walls AND the inner bark walls of HollowLogBlocks!
	 */
	protected @Nullable BlockPos findAdjacentClimbablePos(final Direction dir) {
		AABB box = this.getBoundingBox();
		Level level = this.level();

		// Check if currently inside a VERTICAL HollowLogBlock (AXIS == Y) touching one of its inner bark walls.
		// NEVER climb vertical inner side walls of a HORIZONTAL hollow log (only 12px tall -> would jam snout into roof!).
		BlockPos selfPos = this.blockPosition();
		BlockState selfState = level.getBlockState(selfPos);
		if (selfState.getBlock() instanceof HollowLogBlock) {
			if (selfState.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y && HollowLogBlock.hasOuterWallFace(selfState, dir)) {
				double innerDist = switch (dir) {
					case NORTH -> box.minZ - (selfPos.getZ() + HollowLogBlock.INNER_WALL_OFFSET);
					case SOUTH -> (selfPos.getZ() + HollowLogBlock.INNER_CEIL_OFFSET) - box.maxZ;
					case WEST -> box.minX - (selfPos.getX() + HollowLogBlock.INNER_WALL_OFFSET);
					case EAST -> (selfPos.getX() + HollowLogBlock.INNER_CEIL_OFFSET) - box.maxX;
					default -> 99.0D;
				};
				if (innerDist <= 0.18D) {
					return selfPos.immutable();
				}
			}
			return null;
		}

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
					int prio = this.getSurfacePriority(level.getBlockState(cursor), cursor, dir);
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
			WRAP_CORNER,
			PERCH,
			CLIMB_DOWN
		}

		private final AbstractClimbingCritterEntity mob;
		private @Nullable BlockPos trunkBase;
		private @Nullable BlockPos activeSurfacePos;
		private @Nullable BlockPos standBase;
		private @Nullable Direction climbDir;
		private @Nullable Direction wrapTargetDir;
		private Vec3 wrapTargetPos = Vec3.ZERO;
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
		private @Nullable BlockPos lastFailedAnchor;
		private long failedAnchorUntil;

		private HomeTreeClimbAndShelterGoal(final AbstractClimbingCritterEntity mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!this.mob.canStartClimbing()
				|| this.mob.isInsideHollowLog()
				|| this.mob.isHollowLogGoalActive()
				|| this.mob.level().getBlockState(this.mob.blockPosition()).getBlock() instanceof HollowLogBlock
				|| this.mob.isInWater()
				|| this.mob.hurtTime > 0
				|| !this.mob.onGround()) {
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
			int approachBudget = this.mob.isBadWeather() ? 300 : 180;
			int stuckBudget = this.mob.isBadWeather() ? 28 : 20;
			return switch (this.phase) {
				case APPROACH -> !this.mob.isOnGroundOuting() && this.phaseTicks < approachBudget && this.stuckTicks < stuckBudget;
				case CLIMB_UP -> this.phaseTicks < 320 && this.stuckTicks < 18;
				case CEILING_CRAWL -> this.phaseTicks < this.ceilingDuration + 50 && this.stuckTicks < 16 && this.mob.hasCeilingAbove();
				case WRAP_CORNER -> this.phaseTicks < 32 && this.stuckTicks < 16 && this.wrapTargetDir != null;
				case PERCH -> !this.mob.onGround() && this.mob.hasAdjacentClimbableSurface(this.climbDir);
				case CLIMB_DOWN -> this.phaseTicks < 320 && this.stuckTicks < 18 && !this.mob.onGround() && this.mob.hasAdjacentClimbableSurface(this.climbDir);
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
				case WRAP_CORNER -> this.tickWrapCorner();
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

			if (this.phaseTicks % 8 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.03D) {
					this.stuckTicks += 8;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}

			if (horizDistSq <= 0.52D
				|| this.mob.hasAdjacentClimbableSurface(this.climbDir)
				|| (this.mob.getNavigation().isDone() && horizDistSq <= 1.25D)) {
				this.mob.getNavigation().stop();
				this.mob.setGoalClimbingActive(true);
				this.phase = Phase.CLIMB_UP;
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.lastProgressPos = this.mob.position();
				return;
			}

			if (this.phaseTicks % 16 == 0) {
				this.navigateToSurfaceEdge();
			} else if (this.mob.getNavigation().isDone() && horizDistSq > 1.25D) {
				this.stuckTicks += 6;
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

			// 1. Check for overhead ceiling BEFORE our snout reaches the ceiling block!
			double ceilY = this.mob.findCeilingBottomY();
			boolean nearCeiling = !Double.isNaN(ceilY) && (ceilY - this.mob.getBoundingBox().maxY) <= 0.22D;
			if (nearCeiling && !this.mob.onGround()) {
				if (onSurface && this.tryEnterCeilingCrawl()) {
					return;
				}
				if (this.trySwitchToAdjacentVerticalFace()) {
					return;
				}
				if (onSurface) {
					// Step down slightly below ceiling so snout never clips into the overhead block while perching!
					double safeY = ceilY - this.mob.getBbHeight() - 0.12D;
					if (safeY < this.mob.getY()
						&& this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(0.0D, safeY - this.mob.getY(), 0.0D))) {
						this.mob.setPos(this.mob.getX(), safeY, this.mob.getZ());
					}
					this.enterPerch();
					return;
				}
			}

			// 2. Smoothly crest onto the top face as soon as we reach the top of a 1-block ledge, log, or wall!
			if (this.activeSurfacePos != null && this.phaseTicks > 4 && this.mob.getY() >= this.activeSurfacePos.getY() + 0.56D) {
				if (this.tryCrestOntoTopFace(this.activeSurfacePos)) {
					return;
				}
			}

			boolean reachedHeight = this.mob.getY() >= this.targetClimbY;
			if (reachedHeight && onSurface && !this.mob.onGround()) {
				this.enterPerch();
				return;
			}

			// If we climbed off the top without a standable top, step cleanly onto an adjacent face or perch
			if (!onSurface && !this.mob.onGround() && this.phaseTicks > 6) {
				if (this.trySwitchToAdjacentVerticalFace()) {
					return;
				}
				if (this.mob.getY() > this.standBase.getY() + 0.65D) {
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
			}

			if (!onSurface && this.phaseTicks > 18) {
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

			// True 3D stuck detection every 8 ticks (works even when off-surface or wedged in a corner!)
			if (this.phaseTicks % 8 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.018D) {
					this.stuckTicks += 8;
					if (this.stuckTicks >= 16) {
						if (this.activeSurfacePos != null && this.tryCrestOntoTopFace(this.activeSurfacePos)) {
							return;
						}
						if (this.trySwitchToAdjacentVerticalFace()) {
							return;
						}
					}
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}
		}

		private boolean tryCrestOntoTopFace(final BlockPos surfacePos) {
			Level level = this.mob.level();
			BlockPos topSpace = surfacePos.above();
			BlockState surfaceState = level.getBlockState(surfacePos);
			if (!level.getBlockState(topSpace).getCollisionShape(level, topSpace).isEmpty()) {
				return false;
			}
			boolean flatTop = surfaceState.isCollisionShapeFullBlock(level, surfacePos)
				|| (surfaceState.getBlock() instanceof HollowLogBlock && surfaceState.getValue(HollowLogBlock.AXIS) != Direction.Axis.Y);
			if (!flatTop) {
				return false;
			}
			// Only crest if there isn't a continuing wall directly above on the same face
			if (this.mob.isClimbableSurface(topSpace, this.climbDir)) {
				return false;
			}
			double destX = surfacePos.getX() + 0.5D;
			double destY = surfacePos.getY() + 1.02D;
			double destZ = surfacePos.getZ() + 0.5D;
			AABB crestBox = this.mob.getBoundingBox().move(destX - this.mob.getX(), destY - this.mob.getY(), destZ - this.mob.getZ());
			if (!level.noCollision(this.mob, crestBox)) {
				return false;
			}
			this.mob.setPos(destX, destY, destZ);
			this.mob.setDeltaMovement(this.climbDir.getStepX() * 0.10D, 0.0D, this.climbDir.getStepZ() * 0.10D);
			this.mob.setClimbFace(null);
			this.mob.setPerchedOnTrunk(false);
			this.mob.setNoGravity(false);
			this.trunkBase = null;
			return true;
		}

		/**
		 * Inner-corner face switch: if an adjacent vertical wall (CW or CCW) is already touching our side,
		 * smoothly transition climbing onto that neighboring face!
		 */
		private boolean trySwitchToAdjacentVerticalFace() {
			if (this.climbDir == null) {
				return false;
			}
			Direction first = this.mob.getRandom().nextBoolean() ? this.climbDir.getClockWise() : this.climbDir.getCounterClockWise();
			Direction[] sides = { first, first.getOpposite() };
			for (Direction nextDir : sides) {
				BlockPos adj = this.mob.findAdjacentClimbablePos(nextDir);
				if (adj != null) {
					this.climbDir = nextDir;
					this.activeSurfacePos = adj;
					this.stuckTicks = 0;
					this.phaseTicks = 0;
					this.lastProgressPos = this.mob.position();
					this.mob.setClimbFace(nextDir);
					this.faceIntoSurface(nextDir);
					return true;
				}
			}
			return false;
		}

		/**
		 * Outer-corner wrap: crawls smoothly sideways around the corner of the current block/trunk/hollow log
		 * onto an adjacent vertical face (e.g. NORTH face -> EAST or WEST face)!
		 */
		private boolean tryStartOuterCornerWrap() {
			if (this.climbDir == null || this.activeSurfacePos == null) {
				return false;
			}
			Level level = this.mob.level();
			Direction first = this.mob.getRandom().nextBoolean() ? this.climbDir.getClockWise() : this.climbDir.getCounterClockWise();
			Direction[] sides = { first, first.getOpposite() };
			for (Direction side : sides) {
				// Target face on the same block is facing toward `side`, so our new climbDir into the block is `side.getOpposite()`!
				Direction newClimbDir = side.getOpposite();
				if (!this.mob.isClimbableSurface(this.activeSurfacePos, newClimbDir)) {
					continue;
				}
				// Check both the intermediate diagonal corner space and the destination side space are open
				BlockPos cornerAir = this.activeSurfacePos.relative(this.climbDir.getOpposite()).relative(side);
				BlockPos destAir = this.activeSurfacePos.relative(side);
				if (!level.getBlockState(cornerAir).getCollisionShape(level, cornerAir).isEmpty()
					|| !level.getBlockState(destAir).getCollisionShape(level, destAir).isEmpty()) {
					continue;
				}
				double tx = this.activeSurfacePos.getX() + 0.5D + side.getStepX() * (0.5D + this.mob.getBbWidth() * 0.52D);
				double tz = this.activeSurfacePos.getZ() + 0.5D + side.getStepZ() * (0.5D + this.mob.getBbWidth() * 0.52D);
				AABB destBox = this.mob.getBoundingBox().move(tx - this.mob.getX(), 0.0D, tz - this.mob.getZ());
				if (!level.noCollision(this.mob, destBox)) {
					continue;
				}
				this.wrapTargetDir = newClimbDir;
				this.wrapTargetPos = new Vec3(tx, this.mob.getY(), tz);
				this.phase = Phase.WRAP_CORNER;
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.lastProgressPos = this.mob.position();
				this.mob.setPerchedOnTrunk(true);
				return true;
			}
			return false;
		}

		private void tickWrapCorner() {
			if (this.wrapTargetDir == null || this.activeSurfacePos == null) {
				this.stuckTicks = 99;
				return;
			}
			this.mob.getNavigation().stop();
			this.mob.setGoalClimbingActive(true);
			this.mob.setPerchedOnTrunk(true);
			this.mob.resetFallDistance();

			double dx = this.wrapTargetPos.x - this.mob.getX();
			double dz = this.wrapTargetPos.z - this.mob.getZ();
			double dist = Math.hypot(dx, dz);

			if (dist <= 0.16D || this.mob.hasAdjacentClimbableSurface(this.wrapTargetDir)) {
				this.climbDir = this.wrapTargetDir;
				this.wrapTargetDir = null;
				this.mob.setClimbFace(this.climbDir);
				this.faceIntoSurface(this.climbDir);
				this.enterPerch();
				return;
			}

			double step = Math.min(0.11D, dist);
			double vx = (dx / Math.max(0.001D, dist)) * step;
			double vz = (dz / Math.max(0.001D, dist)) * step;
			// Once halfway around the corner, switch climbFace to the new face for smooth visual turn!
			if (dist <= 0.45D) {
				this.mob.setClimbFace(this.wrapTargetDir);
				this.faceIntoSurface(this.wrapTargetDir);
			}
			this.mob.setDeltaMovement(vx, 0.0D, vz);

			if (this.phaseTicks % 8 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
					this.stuckTicks += 8;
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
				double stepX = d.getStepX() * 0.26D;
				double stepZ = d.getStepZ() * 0.26D;
				if (level.noCollision(this.mob, curBox.move(stepX, -0.02D, stepZ))
					&& this.mob.hasCeilingAt(this.mob.getX() + d.getStepX() * 0.34D, ceilY + 0.05D, this.mob.getZ() + d.getStepZ() * 0.34D)) {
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
					// If we met a climbable vertical wall under the ceiling, seamlessly transition onto that vertical face!
					if (!openAhead && this.tryTransitionCeilingToAnyWall()) {
						return;
					}
					// Otherwise reached outer edge of branch/canopy — pause snugly upside-down if sheltering, then turn back cleanly!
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

		private boolean tryTransitionCeilingToAnyWall() {
			for (Direction dir : HORIZONTAL_DIRS) {
				BlockPos adj = this.mob.findAdjacentClimbablePos(dir);
				if (adj != null) {
					this.climbDir = dir;
					this.activeSurfacePos = adj;
					this.transitionCeilingToVerticalFace();
					return true;
				}
			}
			return false;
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
				// Free-climbing critters (spiders, roly-polys) explore ceilings, wrap onto adjacent faces, or climb down
				if (!this.mob.usesHomeTreeSchedule()) {
					int roll = this.mob.getRandom().nextInt(3);
					if (roll == 0 && this.mob.hasCeilingAbove() && this.tryEnterCeilingCrawl()) {
						return;
					}
					if (roll == 1 && (this.tryStartOuterCornerWrap() || this.trySwitchToAdjacentVerticalFace())) {
						return;
					}
					this.enterClimbDown();
					return;
				}
				// Still tree time or raining/thundering -> NEVER leave the tree!
				// Explore upside-down under branches/leaves, wrap around to an adjacent bark face, or climb higher!
				if (this.mob.hasCeilingAbove() && this.tryEnterCeilingCrawl()) {
					return;
				}
				if (!this.mob.isBadWeather() && this.mob.getRandom().nextInt(3) == 0) {
					if (this.tryStartOuterCornerWrap() || this.trySwitchToAdjacentVerticalFace()) {
						return;
					}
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
			if (this.stuckTicks >= 18 && this.trunkBase != null) {
				this.lastFailedAnchor = this.trunkBase.immutable();
				this.failedAnchorUntil = this.mob.level().getGameTime() + 140L;
			}
			this.mob.setGoalClimbingActive(false);
			this.mob.setPerchedOnTrunk(false);
			this.mob.setClimbDescending(false);
			this.mob.setClimbFace(null);
			this.mob.getNavigation().stop();
			this.trunkBase = null;
			this.activeSurfacePos = null;
			this.standBase = null;
			this.climbDir = null;
			this.wrapTargetDir = null;
			this.ceilingReturning = false;
			this.ceilingBottomY = Double.NaN;
			this.stuckTicks = 0;
			this.cooldown = (this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather())
				? 8
				: (this.mob.usesHomeTreeSchedule() ? (18 + this.mob.getRandom().nextInt(24)) : (45 + this.mob.getRandom().nextInt(65)));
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
			if (this.lastFailedAnchor != null
				&& this.mob.level().getGameTime() < this.failedAnchorUntil
				&& anchor.distSqr(this.lastFailedAnchor) <= 2.25D) {
				return false;
			}
			Level level = this.mob.level();
			BlockPos origin = this.mob.blockPosition();
			BlockState anchorState = level.getBlockState(anchor);
			boolean isHollowLog = anchorState.getBlock() instanceof HollowLogBlock;
			BlockPos bestStand = null;
			Direction bestDir = null;
			int bestClimbHeight = 0;
			double bestScore = Double.MAX_VALUE;

			for (Direction side : HORIZONTAL_DIRS) {
				Direction intoWall = side.getOpposite();
				if (!this.mob.isClimbableSurface(anchor, intoWall)) {
					continue;
				}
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
					if (this.mob.isClimbableSurface(wallAtH, intoWall)
						&& level.getBlockState(airAtH).getCollisionShape(level, airAtH).isEmpty()) {
						climbableHeight = h + 1;
					} else {
						break;
					}
				}
				int minRequired = 1;
				if (climbableHeight < minRequired) {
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
					bestDir = intoWall;
					bestClimbHeight = climbableHeight;
				}
			}

			if (bestStand == null || bestDir == null) {
				return false;
			}
			this.trunkBase = anchor.immutable();
			this.standBase = bestStand.immutable();
			this.climbDir = bestDir;
			int maxClimb = Math.max(1, Math.min(bestClimbHeight - (isHollowLog && bestClimbHeight == 1 ? 0 : 1), 20));
			int minClimb = Math.min(isHollowLog ? 1 : 2, maxClimb);
			int chosenH = this.mob.isBadWeather()
				? maxClimb
				: (minClimb + this.mob.getRandom().nextInt(Math.max(1, maxClimb - minClimb + 1)));
			this.targetClimbY = bestStand.getY() + chosenH + 0.35D;
			return true;
		}
	}

	/**
	 * Smooth, stuck-proof HollowLogBlock living & climbing goal for geckos, jumping spiders, and roly-polys:
	 * - Enforces strictly 1 inhabitant per hollow log block.
	 * - For horizontal hollow logs: navigates to an open entrance, aligns strictly to the tunnel centerline
	 *   before stepping over the inner floor lip, crawls cleanly across connected hollow log blocks,
	 *   can cling & crawl upside-down along the inner roof of the hollow log, and exits cleanly out either open end!
	 * - For vertical hollow logs: climbs up the outer bark (or approaches top), climbs head-first down the inner
	 *   bark wall into the shaft, rests/clings inside, and climbs cleanly up the inner bark wall out through the top!
	 * - Built-in stuck detection in every single phase ensures critters NEVER stall or freeze around hollow logs.
	 */
	private static final class HollowLogHomeGoal extends Goal {
		private enum Phase {
			APPROACH_ENTRANCE,
			CLIMB_OUTSIDE_VERTICAL,
			ALIGN_AND_ENTER,
			LIVE_INSIDE,
			EXIT_LOG
		}

		private final AbstractClimbingCritterEntity mob;
		private @Nullable BlockPos logPos;
		private @Nullable BlockPos entrancePos;
		private @Nullable BlockPos climbApproachPos;
		private @Nullable Direction verticalClimbDir;
		private @Nullable BlockPos activeInteriorPos;
		private Direction.Axis logAxis = Direction.Axis.X;
		private Phase phase = Phase.APPROACH_ENTRANCE;
		private int phaseTicks;
		private int restDuration;
		private int interiorActionTicks;
		private boolean clingingInnerCeiling;
		private boolean crawlingTunnel;
		private int cooldown;
		private Vec3 lastProgressPos = Vec3.ZERO;
		private int stuckTicks;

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
			if (home.distSqr(this.mob.blockPosition()) > 20 * 20) {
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
				if (this.mob.getRandom().nextInt(16) != 0) {
					return false;
				}
			}

			BlockState logState = this.mob.level().getBlockState(home);
			if (!(logState.getBlock() instanceof HollowLogBlock)) {
				return false;
			}
			Direction.Axis axis = logState.getValue(HollowLogBlock.AXIS);
			BlockPos entrance = this.mob.findHollowLogEntrance(home);
			if (entrance == null) {
				return false;
			}

			this.climbApproachPos = null;
			this.verticalClimbDir = null;

			if (axis == Direction.Axis.Y) {
				// For vertical hollow logs, either pathfind directly to top opening (if at same height)
				// or climb up an accessible outside bark face of the vertical column!
				boolean topDirectlyReachable = entrance.distSqr(this.mob.blockPosition()) <= 2.25D;
				if (!topDirectlyReachable) {
					Path topPath = this.mob.getNavigation().createPath(entrance, 0);
					topDirectlyReachable = topPath != null && topPath.canReach();
				}
				if (!topDirectlyReachable) {
					if (!this.findVerticalExteriorApproach(home)) {
						return false;
					}
				}
			} else {
				boolean directlyNear = entrance.distSqr(this.mob.blockPosition()) <= 2.25D
					&& Math.abs(entrance.getY() - this.mob.blockPosition().getY()) <= 1;
				if (!directlyNear) {
					Path path = this.mob.getNavigation().createPath(entrance, 0);
					if (path == null || !path.canReach()) {
						return false;
					}
				}
			}

			this.logPos = home.immutable();
			this.entrancePos = entrance.immutable();
			this.logAxis = axis;
			return true;
		}

		private boolean findVerticalExteriorApproach(final BlockPos targetLog) {
			Level level = this.mob.level();
			BlockPos base = targetLog;
			for (int i = 0; i < 6; i++) {
				BlockPos below = base.below();
				BlockState bs = level.getBlockState(below);
				if (bs.getBlock() instanceof HollowLogBlock && bs.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y) {
					base = below;
				} else {
					break;
				}
			}
			for (Direction side : HORIZONTAL_DIRS) {
				BlockPos stand = base.relative(side);
				if (level.getBlockState(stand.below()).getCollisionShape(level, stand.below()).isEmpty()) {
					continue;
				}
				if (!level.getBlockState(stand).getCollisionShape(level, stand).isEmpty()) {
					continue;
				}
				boolean reachable = stand.distSqr(this.mob.blockPosition()) <= 2.25D;
				if (!reachable) {
					Path p = this.mob.getNavigation().createPath(stand, 0);
					reachable = p != null && p.canReach();
				}
				if (reachable) {
					this.climbApproachPos = stand.immutable();
					this.verticalClimbDir = side.getOpposite();
					return true;
				}
			}
			return false;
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
				case APPROACH_ENTRANCE -> this.phaseTicks < 220 && this.stuckTicks < 32;
				case CLIMB_OUTSIDE_VERTICAL -> this.phaseTicks < 160 && this.stuckTicks < 24;
				case ALIGN_AND_ENTER -> this.phaseTicks < 110 && this.stuckTicks < 26;
				case LIVE_INSIDE -> this.phaseTicks < this.restDuration || (this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather());
				case EXIT_LOG -> this.phaseTicks < 90;
			};
		}

		@Override
		public void start() {
			this.phase = Phase.APPROACH_ENTRANCE;
			this.phaseTicks = 0;
			this.stuckTicks = 0;
			this.interiorActionTicks = 0;
			this.clingingInnerCeiling = false;
			this.crawlingTunnel = false;
			this.activeInteriorPos = this.logPos;
			this.lastProgressPos = this.mob.position();
			this.restDuration = this.mob.isBadWeather()
				? (180 + this.mob.getRandom().nextInt(140))
				: (120 + this.mob.getRandom().nextInt(140));
			this.mob.setHollowLogGoalActive(true);
			this.mob.setInsideHollowLog(false);
			this.navigateToApproach();
		}

		private void navigateToApproach() {
			BlockPos dest = this.climbApproachPos != null ? this.climbApproachPos : this.entrancePos;
			if (dest != null) {
				double speed = this.mob.isBadWeather() ? 1.32D : 1.15D;
				this.mob.getNavigation().moveTo(dest.getX() + 0.5D, dest.getY(), dest.getZ() + 0.5D, speed);
			}
		}

		@Override
		public void tick() {
			if (this.logPos == null || this.entrancePos == null) {
				return;
			}
			this.phaseTicks++;
			switch (this.phase) {
				case APPROACH_ENTRANCE -> this.tickApproach();
				case CLIMB_OUTSIDE_VERTICAL -> this.tickClimbOutsideVertical();
				case ALIGN_AND_ENTER -> this.tickAlignAndEnter();
				case LIVE_INSIDE -> this.tickLiveInside();
				case EXIT_LOG -> this.tickExitLog();
			}
		}

		private void tickApproach() {
			BlockPos dest = this.climbApproachPos != null ? this.climbApproachPos : this.entrancePos;
			if (dest == null) {
				return;
			}
			double tx = dest.getX() + 0.5D;
			double ty = dest.getY();
			double tz = dest.getZ() + 0.5D;
			double horizDistSq = (tx - this.mob.getX()) * (tx - this.mob.getX()) + (tz - this.mob.getZ()) * (tz - this.mob.getZ());
			double dy = Math.abs(ty - this.mob.getY());

			if (this.phaseTicks % 10 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.04D) {
					this.stuckTicks += 10;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}

			if (horizDistSq <= 0.52D && dy <= 0.85D) {
				this.mob.getNavigation().stop();
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.lastProgressPos = this.mob.position();
				if (this.climbApproachPos != null && this.verticalClimbDir != null) {
					this.phase = Phase.CLIMB_OUTSIDE_VERTICAL;
				} else {
					this.phase = Phase.ALIGN_AND_ENTER;
				}
				return;
			}

			if (this.phaseTicks % 16 == 0) {
				this.navigateToApproach();
			} else if (this.mob.getNavigation().isDone() && horizDistSq > 0.70D) {
				this.stuckTicks += 8;
			}
		}

		private void tickClimbOutsideVertical() {
			if (this.verticalClimbDir == null || this.entrancePos == null || this.logPos == null) {
				this.stuckTicks = 99;
				return;
			}
			this.mob.getNavigation().stop();
			double topY = this.entrancePos.getY() + 0.05D;
			if (this.mob.getY() >= topY - 0.12D) {
				// Reached top rim of vertical hollow log — step cleanly over the rim toward the center!
				double cx = this.entrancePos.getX() + 0.5D;
				double cz = this.entrancePos.getZ() + 0.5D;
				AABB overRim = this.mob.getBoundingBox().move(cx - this.mob.getX(), topY - this.mob.getY(), cz - this.mob.getZ());
				if (this.mob.level().noCollision(this.mob, overRim)) {
					this.mob.setPos(cx, topY, cz);
				}
				this.mob.setClimbFace(null);
				this.mob.setPerchedOnTrunk(false);
				this.phase = Phase.ALIGN_AND_ENTER;
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.lastProgressPos = this.mob.position();
				return;
			}

			this.mob.setClimbFace(this.verticalClimbDir);
			this.mob.setClimbDescending(false);
			this.mob.resetFallDistance();
			float wallYaw = this.verticalClimbDir.toYRot();
			this.mob.setYRot(wallYaw);
			this.mob.yBodyRot = wallYaw;
			this.mob.yHeadRot = wallYaw;
			double px = this.verticalClimbDir.getStepX() * 0.10D;
			double pz = this.verticalClimbDir.getStepZ() * 0.10D;
			if (this.verticalClimbDir.getAxis() == Direction.Axis.Z) {
				px += Mth.clamp((this.logPos.getX() + 0.5D - this.mob.getX()) * 0.25D, -0.06D, 0.06D);
			} else {
				pz += Mth.clamp((this.logPos.getZ() + 0.5D - this.mob.getZ()) * 0.25D, -0.06D, 0.06D);
			}
			this.mob.setDeltaMovement(px, this.mob.getTrunkClimbSpeed(), pz);

			if (this.phaseTicks % 10 == 0) {
				if (Math.abs(this.mob.getY() - this.lastProgressPos.y) < 0.08D) {
					this.stuckTicks += 10;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}
		}

		private void tickAlignAndEnter() {
			if (this.logPos == null || this.entrancePos == null) {
				return;
			}
			this.mob.getNavigation().stop();

			if (this.phaseTicks % 10 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
					this.stuckTicks += 10;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}

			if (this.logAxis == Direction.Axis.Y) {
				// Vertical hollow log: align dead-center over shaft, then climb head-first down inner bark wall!
				double cx = this.logPos.getX() + 0.5D;
				double cz = this.logPos.getZ() + 0.5D;
				double targetY = this.logPos.getY() + 0.12D;
				double latErr = Math.hypot(cx - this.mob.getX(), cz - this.mob.getZ());
				if (latErr > 0.07D && this.mob.getY() >= this.entrancePos.getY() - 0.15D) {
					double vx = Mth.clamp((cx - this.mob.getX()) * 0.35D, -0.10D, 0.10D);
					double vz = Mth.clamp((cz - this.mob.getZ()) * 0.35D, -0.10D, 0.10D);
					this.mob.setDeltaMovement(vx, Math.max(0.0D, this.mob.getDeltaMovement().y), vz);
					return;
				}
				this.mob.setInsideHollowLog(true);
				if (this.mob.getY() <= targetY + 0.15D) {
					this.mob.setClimbFace(Direction.NORTH);
					this.mob.setClimbDescending(false);
					this.mob.setPerchedOnTrunk(true);
					this.mob.setDeltaMovement(Vec3.ZERO);
					this.phase = Phase.LIVE_INSIDE;
					this.phaseTicks = 0;
					this.stuckTicks = 0;
					this.interiorActionTicks = 0;
					return;
				}
				this.mob.setClimbFace(Direction.NORTH);
				this.mob.setClimbDescending(true);
				this.mob.setPerchedOnTrunk(false);
				this.mob.resetFallDistance();
				double vx = Mth.clamp((cx - this.mob.getX()) * 0.35D, -0.06D, 0.06D);
				double vz = Mth.clamp((cz - this.mob.getZ()) * 0.35D, -0.06D, 0.06D);
				this.mob.setDeltaMovement(vx, -0.11D, vz);
				return;
			}

			// Horizontal hollow log (X or Z):
			// Step 1: Strictly align laterally onto the tunnel centerline BEFORE crossing into the hollow log!
			double centerX = this.logPos.getX() + 0.5D;
			double centerZ = this.logPos.getZ() + 0.5D;
			double floorY = this.logPos.getY() + HollowLogBlock.INNER_WALL_OFFSET + 0.01D;
			boolean inLogBlock = this.mob.level().getBlockState(this.mob.blockPosition()).getBlock() instanceof HollowLogBlock;
			if (inLogBlock) {
				this.mob.setInsideHollowLog(true);
			}

			double latErr = (this.logAxis == Direction.Axis.X) ? (centerZ - this.mob.getZ()) : (centerX - this.mob.getX());
			double axisErr = (this.logAxis == Direction.Axis.X) ? (centerX - this.mob.getX()) : (centerZ - this.mob.getZ());

			if (!inLogBlock && Math.abs(latErr) > 0.055D) {
				double corr = Mth.clamp(latErr * 0.45D, -0.11D, 0.11D);
				double vx = (this.logAxis == Direction.Axis.X) ? 0.0D : corr;
				double vz = (this.logAxis == Direction.Axis.X) ? corr : 0.0D;
				this.mob.setDeltaMovement(vx, this.mob.getDeltaMovement().y, vz);
				this.faceMotion(vx, vz);
				return;
			}

			if (Math.abs(axisErr) <= 0.18D && Math.abs(latErr) <= 0.12D) {
				this.mob.setInsideHollowLog(true);
				this.mob.setDeltaMovement(Vec3.ZERO);
				this.activeInteriorPos = this.logPos;
				this.phase = Phase.LIVE_INSIDE;
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.interiorActionTicks = 0;
				return;
			}

			// Step 2: Glide dead-center along the tunnel axis and step smoothly onto the 1.5px inner floor!
			double forward = Math.signum(axisErr) * Math.min(0.13D, Math.max(0.06D, Math.abs(axisErr) * 0.35D));
			double lateralCorr = Mth.clamp(latErr * 0.50D, -0.08D, 0.08D);
			double vx = (this.logAxis == Direction.Axis.X) ? forward : lateralCorr;
			double vz = (this.logAxis == Direction.Axis.X) ? lateralCorr : forward;

			// Gently step over the 1.5px (0.09375) bottom bark lip at the entrance without snagging
			if (this.mob.getY() < floorY && Math.abs(axisErr) <= 1.25D) {
				double liftY = Math.min(floorY, this.mob.getY() + 0.06D);
				AABB lifted = this.mob.getBoundingBox().move(0.0D, liftY - this.mob.getY(), 0.0D);
				if (this.mob.level().noCollision(this.mob, lifted)) {
					this.mob.setPos(this.mob.getX(), liftY, this.mob.getZ());
				}
			}
			double vy = this.mob.getY() < floorY ? 0.02D : Math.min(0.0D, this.mob.getDeltaMovement().y);
			this.mob.setDeltaMovement(vx, vy, vz);
			this.faceMotion(vx, vz);
		}

		private void tickLiveInside() {
			if (this.logPos == null) {
				return;
			}
			this.mob.getNavigation().stop();
			this.mob.setInsideHollowLog(true);
			this.interiorActionTicks++;

			boolean shouldLeave = this.phaseTicks >= this.restDuration
				&& !(this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather());
			if (this.mob.isOnGroundOuting() || shouldLeave) {
				this.beginExit();
				return;
			}

			if (this.logAxis == Direction.Axis.Y) {
				// Cling snugly to an inner bark wall inside the vertical hollow log
				this.mob.setClimbFace(Direction.NORTH);
				this.mob.setClimbDescending(false);
				this.mob.setPerchedOnTrunk(true);
				this.mob.resetFallDistance();
				this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.25D));
				return;
			}

			// Horizontal hollow log interior behavior: alternate between cozy resting,
			// crawling along connected tunnel blocks, and clinging upside-down on the inner roof!
			BlockPos targetPos = this.activeInteriorPos != null ? this.activeInteriorPos : this.logPos;
			double targetX = targetPos.getX() + 0.5D;
			double targetZ = targetPos.getZ() + 0.5D;

			if (this.interiorActionTicks >= 55) {
				this.interiorActionTicks = 0;
				int roll = this.mob.getRandom().nextInt(10);
				if (roll < 3 && !this.clingingInnerCeiling) {
					// Flip upside-down onto the inner roof of the hollow log!
					double ceilY = targetPos.getY() + HollowLogBlock.INNER_CEIL_OFFSET;
					double targetTopY = ceilY - this.mob.getBbHeight() - 0.005D;
					if (targetTopY > targetPos.getY() + HollowLogBlock.INNER_WALL_OFFSET + 0.05D) {
						this.clingingInnerCeiling = true;
						this.mob.setClimbFace(Direction.UP);
						this.mob.setPerchedOnTrunk(true);
					}
				} else if (roll < 5 && this.clingingInnerCeiling) {
					// Smoothly release inner ceiling back down to the inner floor
					this.clingingInnerCeiling = false;
					this.mob.setClimbFace(null);
					this.mob.setPerchedOnTrunk(false);
					this.mob.setNoGravity(false);
				} else if (roll < 8) {
					// Crawl to an adjacent connected hollow log block in the same tunnel if free!
					BlockPos neighbor = this.pickConnectedTunnelNeighbor(targetPos);
					if (neighbor != null) {
						this.activeInteriorPos = neighbor;
						this.crawlingTunnel = true;
					}
				}
			}

			targetPos = this.activeInteriorPos != null ? this.activeInteriorPos : this.logPos;
			targetX = targetPos.getX() + 0.5D;
			targetZ = targetPos.getZ() + 0.5D;

			double latErr = (this.logAxis == Direction.Axis.X) ? (targetZ - this.mob.getZ()) : (targetX - this.mob.getX());
			double axisErr = (this.logAxis == Direction.Axis.X) ? (targetX - this.mob.getX()) : (targetZ - this.mob.getZ());

			double forward = 0.0D;
			if (Math.abs(axisErr) > 0.12D) {
				forward = Math.signum(axisErr) * Math.min(0.085D, Math.abs(axisErr) * 0.30D);
			} else {
				this.crawlingTunnel = false;
			}
			double lateralCorr = Mth.clamp(latErr * 0.40D, -0.06D, 0.06D);
			double vx = (this.logAxis == Direction.Axis.X) ? forward : lateralCorr;
			double vz = (this.logAxis == Direction.Axis.X) ? lateralCorr : forward;

			if (this.clingingInnerCeiling) {
				double innerRoofY = targetPos.getY() + HollowLogBlock.INNER_CEIL_OFFSET;
				double desiredY = innerRoofY - this.mob.getBbHeight() - 0.005D;
				double vy = Mth.clamp((desiredY - this.mob.getY()) * 0.35D, -0.06D, 0.09D);
				this.mob.setClimbFace(Direction.UP);
				this.mob.setPerchedOnTrunk(true);
				this.mob.resetFallDistance();
				this.mob.setDeltaMovement(vx, vy, vz);
			} else {
				this.mob.setClimbFace(null);
				this.mob.setPerchedOnTrunk(false);
				this.mob.setNoGravity(false);
				this.mob.setDeltaMovement(vx, this.mob.getDeltaMovement().y * 0.35D, vz);
			}

			if (this.crawlingTunnel && Math.abs(forward) > 0.01D) {
				this.faceMotion(vx, vz);
			}
		}

		private @Nullable BlockPos pickConnectedTunnelNeighbor(final BlockPos current) {
			Direction[] dirs = (this.logAxis == Direction.Axis.X)
				? new Direction[]{ Direction.EAST, Direction.WEST }
				: new Direction[]{ Direction.SOUTH, Direction.NORTH };
			Direction first = dirs[this.mob.getRandom().nextInt(2)];
			Direction[] order = { first, first.getOpposite() };
			for (Direction d : order) {
				BlockPos next = current.relative(d);
				if (this.logPos != null && next.distSqr(this.logPos) > 9.0D) {
					continue;
				}
				BlockState st = this.mob.level().getBlockState(next);
				if (st.getBlock() instanceof HollowLogBlock
					&& st.getValue(HollowLogBlock.AXIS) == this.logAxis
					&& !st.getValue(HollowLogBlock.WATERLOGGED)
					&& !this.mob.isHollowLogOccupiedByOther(next)) {
					return next.immutable();
				}
			}
			return null;
		}

		private void beginExit() {
			this.clingingInnerCeiling = false;
			this.crawlingTunnel = false;
			this.mob.setClimbFace(null);
			this.mob.setPerchedOnTrunk(false);
			this.mob.setNoGravity(false);
			BlockPos curLog = this.activeInteriorPos != null ? this.activeInteriorPos : this.logPos;
			if (curLog != null) {
				BlockPos nearestExit = this.mob.findNearestOpenHollowExit(curLog, this.mob.position(), false);
				if (nearestExit != null) {
					this.entrancePos = nearestExit;
				}
			}
			this.phase = Phase.EXIT_LOG;
			this.phaseTicks = 0;
			this.stuckTicks = 0;
			this.lastProgressPos = this.mob.position();
		}

		private void tickExitLog() {
			if (this.entrancePos == null || this.logPos == null) {
				return;
			}
			this.mob.getNavigation().stop();

			if (this.phaseTicks % 10 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
					this.stuckTicks += 10;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}

			if (this.logAxis == Direction.Axis.Y) {
				double topY = this.entrancePos.getY() + 0.05D;
				if (this.mob.getY() >= topY - 0.08D) {
					// Step cleanly off the top rim onto an open side block if available!
					for (Direction side : HORIZONTAL_DIRS) {
						BlockPos out = this.entrancePos.relative(side);
						if (this.mob.level().getBlockState(out).getCollisionShape(this.mob.level(), out).isEmpty()) {
							double ox = out.getX() + 0.5D;
							double oz = out.getZ() + 0.5D;
							AABB box = this.mob.getBoundingBox().move(ox - this.mob.getX(), topY - this.mob.getY(), oz - this.mob.getZ());
							if (this.mob.level().noCollision(this.mob, box)) {
								this.mob.setPos(ox, topY, oz);
								break;
							}
						}
					}
					this.mob.setClimbFace(null);
					this.mob.setPerchedOnTrunk(false);
					this.mob.setInsideHollowLog(false);
					this.logPos = null;
					return;
				}
				this.mob.setClimbFace(Direction.NORTH);
				this.mob.setClimbDescending(false);
				this.mob.setPerchedOnTrunk(false);
				this.mob.resetFallDistance();
				double cx = this.logPos.getX() + 0.5D;
				double cz = this.logPos.getZ() + 0.5D;
				double vx = Mth.clamp((cx - this.mob.getX()) * 0.35D, -0.07D, 0.07D);
				double vz = Mth.clamp((cz - this.mob.getZ()) * 0.35D, -0.07D, 0.07D);
				this.mob.setDeltaMovement(vx, Math.max(0.14D, this.mob.getTrunkClimbSpeed()), vz);
				return;
			}

			// Horizontal exit: walk strictly centered along the tunnel axis straight out into entrancePos
			double exitX = this.entrancePos.getX() + 0.5D;
			double exitZ = this.entrancePos.getZ() + 0.5D;
			double latErr = (this.logAxis == Direction.Axis.X) ? (exitZ - this.mob.getZ()) : (exitX - this.mob.getX());
			double axisErr = (this.logAxis == Direction.Axis.X) ? (exitX - this.mob.getX()) : (exitZ - this.mob.getZ());

			boolean outOfLog = !(this.mob.level().getBlockState(this.mob.blockPosition()).getBlock() instanceof HollowLogBlock);
			if (outOfLog && Math.abs(axisErr) <= 0.35D) {
				this.mob.setInsideHollowLog(false);
				this.logPos = null;
				return;
			}

			if (this.stuckTicks >= 22) {
				// Clean failsafe: step cleanly out to the verified open exit block so a mob is NEVER trapped!
				double ey = this.entrancePos.getY() + 0.05D;
				AABB exitBox = this.mob.getBoundingBox().move(exitX - this.mob.getX(), ey - this.mob.getY(), exitZ - this.mob.getZ());
				if (this.mob.level().noCollision(this.mob, exitBox)) {
					this.mob.setPos(exitX, ey, exitZ);
				}
				this.mob.setInsideHollowLog(false);
				this.logPos = null;
				return;
			}

			double forward = Math.signum(axisErr) * 0.14D;
			double lateralCorr = Mth.clamp(latErr * 0.50D, -0.08D, 0.08D);
			double vx = (this.logAxis == Direction.Axis.X) ? forward : lateralCorr;
			double vz = (this.logAxis == Direction.Axis.X) ? lateralCorr : forward;
			this.mob.setDeltaMovement(vx, Math.min(0.0D, this.mob.getDeltaMovement().y), vz);
			this.faceMotion(vx, vz);
		}

		private void faceMotion(final double vx, final double vz) {
			if (vx * vx + vz * vz > 1.0E-5D) {
				float yaw = (float) (Mth.atan2(vz, vx) * Mth.RAD_TO_DEG) - 90.0F;
				this.mob.setYRot(yaw);
				this.mob.yBodyRot = yaw;
				this.mob.yHeadRot = yaw;
			}
		}

		@Override
		public void stop() {
			if ((this.phase == Phase.APPROACH_ENTRANCE || this.phase == Phase.CLIMB_OUTSIDE_VERTICAL || this.phase == Phase.ALIGN_AND_ENTER)
				&& this.stuckTicks >= 20
				&& this.logPos != null) {
				this.mob.markHollowLogTemporarilyUnreachable(this.logPos, 200L);
			}
			this.clingingInnerCeiling = false;
			this.crawlingTunnel = false;
			this.mob.setHollowLogGoalActive(false);
			this.mob.setClimbFace(null);
			this.mob.setPerchedOnTrunk(false);
			this.mob.setClimbDescending(false);
			this.mob.setNoGravity(false);
			if (!(this.mob.level().getBlockState(this.mob.blockPosition()).getBlock() instanceof HollowLogBlock)) {
				this.mob.setInsideHollowLog(false);
			}
			this.mob.getNavigation().stop();
			this.logPos = null;
			this.entrancePos = null;
			this.climbApproachPos = null;
			this.verticalClimbDir = null;
			this.activeInteriorPos = null;
			this.stuckTicks = 0;
			this.cooldown = this.mob.isBadWeather() ? 15 : (90 + this.mob.getRandom().nextInt(130));
		}
	}
}
