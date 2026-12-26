package com.felgyle.ir.world.entity;

import com.felgyle.ir.world.level.block.HollowLogBlock;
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
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Clean, lightweight, stuck-proof base for surface-climbing critters (Leopard Gecko, Jumping Spider, Roly-Poly).
 *
 * <p>Design invariants:
 * <ul>
 *   <li>NO passive wall-hijacking during normal ground walking — vanilla {@link GroundPathNavigation}
 *       handles 1-block steps, pits, and strolling crisply without ever catching on corners.</li>
 *   <li>STRICT physical contact invariant: climbing/perching on a wall requires wall contact within
 *       {@code 0.065} blocks (and ceiling clinging within {@code 0.12} blocks), otherwise gravity
 *       immediately resumes — making mid-air levitation mathematically impossible.</li>
 *   <li>Fast, staggered, small-radius world scans keep server TPS completely lag-free even with dozens of critters.</li>
 *   <li>Clean hollow-log housing (1 block = 1 resident) with centered tunnel gliding and stranded-inside recovery.</li>
 * </ul>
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
	private static final EntityDataAccessor<Byte> DATA_WALL_HEADING = SynchedEntityData.defineId(
		AbstractClimbingCritterEntity.class,
		EntityDataSerializers.BYTE
	);

	private static final Direction[] HORIZONTAL_DIRS = {
		Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
	};

	// Strict tight contact distance so critters NEVER hover/levitate in mid-air next to a wall!
	private static final double WALL_CONTACT_PROBE = 0.065D;

	// Persistent home-tree, hollow-log housing (1 block = 1 resident), & daily routine state
	private @Nullable BlockPos homeTreePos;
	private @Nullable BlockPos homeHollowLogPos;
	private @Nullable BlockPos avoidedHollowLogPos;
	private long avoidedHollowLogUntil;
	private @Nullable BlockPos unreachableHollowLogPos;
	private long unreachableHollowLogUntil;
	private int hollowLogScanCooldown;
	private int groundOutingTicksRemaining;
	private int ticksUntilNextOuting;
	private int homeScanCooldown;

	// Server-side climbing control flags, smooth rim-crawl exit state, & anti-spin monitor
	private boolean perchedOnTrunk;
	private boolean goalClimbingActive;
	private boolean hollowLogGoalActive;
	private @Nullable BlockPos rimExitLogPos;
	private @Nullable Direction rimExitDir;
	private int rimExitStage; // 0 = inactive, 1 = climb over 2px rim, 2 = smooth climb down outside bark
	private int rimExitTicks;
	private float antiSpinLastYaw;
	private float antiSpinAccumYaw;
	private Vec3 antiSpinAnchorPos = Vec3.ZERO;
	private int antiSpinTicks;
	private int antiSpinPauseTicks;

	// Client-side smoothed wall & ceiling climbing animation state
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
		// Smooth turn-rate MoveControl prevents violent 90-deg/tick waypoint spinning at block corners
		this.moveControl = new SmoothCritterMoveControl(this);
		// Allow smooth ground pathfinding across tree foliage (#minecraft:leaves)
		this.setPathfindingMalus(PathType.LEAVES, 0.0F);
		this.ticksUntilNextOuting = 240 + this.random.nextInt(320);
		// Stagger initial scans across newly spawned critters to avoid tick spikes
		this.homeScanCooldown = 15 + this.random.nextInt(45);
		this.hollowLogScanCooldown = 20 + this.random.nextInt(50);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_CLIMB_FACE, (byte) 0);
		builder.define(DATA_CLIMB_DESCENDING, false);
		builder.define(DATA_IN_HOLLOW_LOG, false);
		builder.define(DATA_WALL_HEADING, (byte) 0);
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
		GroundPathNavigation nav = new GroundPathNavigation(this, level);
		nav.setCanFloat(true);
		return nav;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// Non-conflicting priority ladder: 3 = HollowLog home, 4 = Tree/Wall/Ceiling climbing, 5 = Ground stroll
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
	}

	public void markHollowLogTemporarilyUnreachable(final BlockPos pos, final long durationTicks) {
		this.unreachableHollowLogPos = pos.immutable();
		this.unreachableHollowLogUntil = this.level().getGameTime() + durationTicks;
	}

	/**
	 * True if this block is a valid dry (non-waterlogged) HollowLogBlock.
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
	 * Capacity check: 1 adult per hollow log block (babies may share their parent's hollow log or claim a free nearby log!).
	 */
	public boolean isHollowLogOccupiedByOther(final BlockPos pos) {
		List<AbstractClimbingCritterEntity> nearby = this.level().getEntitiesOfClass(
			AbstractClimbingCritterEntity.class,
			new AABB(pos).inflate(22.0D),
			other -> other != this && other.isAlive() && pos.equals(other.getHomeHollowLogPos())
		);
		if (nearby.isEmpty()) {
			return false;
		}
		if (this.isBaby()) {
			// Babies may share a hollow log with an adult of the same species!
			for (AbstractClimbingCritterEntity other : nearby) {
				if (other.getClass() == this.getClass() && !other.isBaby()) {
					return false;
				}
			}
			return true;
		}
		// Adults only conflict with OTHER adults (never blocked by babies!)
		for (AbstractClimbingCritterEntity other : nearby) {
			if (!other.isBaby()) {
				return true;
			}
		}
		return false;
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
	 * Walks along connected same-axis dry HollowLogBlocks (up to 5 blocks) to find an unobstructed open exit.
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
			for (int step = 0; step < 5; step++) {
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

	/**
	 * Lightweight hollow-log search (small 8-block radius, Y -2..+2, O(1) block check first).
	 */
	protected @Nullable BlockPos findNearestFreeHollowLog(final int radius) {
		Level level = this.level();
		BlockPos origin = this.blockPosition();
		long now = level.getGameTime();
		BlockPos best = null;
		double bestDistSq = Double.MAX_VALUE;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dy = -2; dy <= 2; dy++) {
			int y = origin.getY() + dy;
			for (int dx = -radius; dx <= radius; dx++) {
				int x = origin.getX() + dx;
				for (int dz = -radius; dz <= radius; dz++) {
					cursor.set(x, y, origin.getZ() + dz);
					BlockState state = level.getBlockState(cursor);
					if (!(state.getBlock() instanceof HollowLogBlock) || state.getValue(HollowLogBlock.WATERLOGGED)) {
						continue;
					}
					double distSq = dx * dx + dy * dy + dz * dz;
					if (distSq >= bestDistSq) {
						continue;
					}
					BlockPos candidate = cursor.immutable();
					if (this.avoidedHollowLogPos != null && now < this.avoidedHollowLogUntil && candidate.distSqr(this.avoidedHollowLogPos) <= 25.0D) {
						continue;
					}
					if (this.unreachableHollowLogPos != null && now < this.unreachableHollowLogUntil && candidate.distSqr(this.unreachableHollowLogPos) <= 9.0D) {
						continue;
					}
					if (this.isHollowLogOccupiedByOther(candidate) || !this.isHollowLogSafeFromPredators(candidate)) {
						continue;
					}
					if (this.findHollowLogEntrance(candidate) == null) {
						continue;
					}
					bestDistSq = distSq;
					best = candidate;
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

	protected boolean usesHomeTreeSchedule() {
		return true;
	}

	protected boolean canStartClimbing() {
		if (this.isBabyTooFarFromParent(3.0D)) {
			return false;
		}
		return !this.isActivelyHunting();
	}

	public boolean isOnGroundOuting() {
		if (!this.usesHomeTreeSchedule()) {
			return false;
		}
		return !this.isBadWeather() && this.groundOutingTicksRemaining > 0;
	}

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

	public byte getWallHeading() {
		return this.entityData.get(DATA_WALL_HEADING);
	}

	protected void setWallHeading(final int heading) {
		byte clamped = (byte) Mth.clamp(heading, -1, 1);
		if (this.entityData.get(DATA_WALL_HEADING) != clamped) {
			this.entityData.set(DATA_WALL_HEADING, clamped);
		}
	}

	public boolean isSmoothRimExitActive() {
		return this.rimExitStage != 0;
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
			this.setWallHeading(0);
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
	}

	@Override
	public void travel(final Vec3 travelVector) {
		Vec3 intended = this.getDeltaMovement();
		boolean suppressVanillaLadderBoost = (this.goalClimbingActive || this.hollowLogGoalActive || this.rimExitStage != 0)
			&& (this.isClimbingCeiling() || this.isClimbDescending() || this.perchedOnTrunk || this.getWallHeading() != 0);
		super.travel(travelVector);
		if (!this.level().isClientSide() && suppressVanillaLadderBoost) {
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
			this.enforceClimbingContactInvariant();
			this.tickAntiSpinMonitor();
			if (this.isClimbing() && ((this.tickCount + this.getId()) & 1) == 0) {
				this.pushApartClimbingNeighbors();
			}
		} else {
			this.updateClientClimbInterpolation();
		}
	}

	/**
	 * Smart anti-spin watchdog: detects if vanilla pathfinding/MoveControl ever gets caught orbiting a
	 * corner or waypoint (accumulating > 210 deg of yaw rotation while moving < 0.35 blocks over 14 ticks)
	 * and cleanly cancels the stuck path so critters NEVER spin in circles!
	 */
	private void tickAntiSpinMonitor() {
		if (this.antiSpinPauseTicks > 0) {
			this.antiSpinPauseTicks--;
			this.getNavigation().stop();
			this.antiSpinTicks = 0;
			this.antiSpinAccumYaw = 0.0F;
			this.antiSpinLastYaw = this.getYRot();
			this.antiSpinAnchorPos = this.position();
			return;
		}
		if (this.isClimbing() || this.isInsideHollowLog() || this.isActivelyHunting() || this.isSmoothRimExitActive()) {
			this.antiSpinTicks = 0;
			this.antiSpinAccumYaw = 0.0F;
			this.antiSpinLastYaw = this.getYRot();
			this.antiSpinAnchorPos = this.position();
			return;
		}
		if (this.antiSpinTicks == 0) {
			this.antiSpinLastYaw = this.getYRot();
			this.antiSpinAnchorPos = this.position();
		}
		float yawDelta = Math.abs(Mth.wrapDegrees(this.getYRot() - this.antiSpinLastYaw));
		this.antiSpinAccumYaw += yawDelta;
		this.antiSpinLastYaw = this.getYRot();
		this.antiSpinTicks++;

		if (this.antiSpinTicks >= 12) {
			double movedSq = this.position().distanceToSqr(this.antiSpinAnchorPos);
			if (movedSq < 0.14D && this.antiSpinAccumYaw > 165.0F) {
				// Caught spinning in place at a corner/waypoint/two-predator pinch -> stop the broken path cleanly!
				this.getNavigation().stop();
				this.antiSpinPauseTicks = 24;
			}
			this.antiSpinTicks = 0;
			this.antiSpinAccumYaw = 0.0F;
			this.antiSpinAnchorPos = this.position();
		}
	}

	public boolean isAntiSpinCoolingDown() {
		return this.antiSpinPauseTicks > 0;
	}

	/**
	 * Smooth turn-rate MoveControl (max 24 deg/tick instead of vanilla 90 deg/tick) so critters turn naturally
	 * and never violently spin in place when rounding corners or approaching narrow entrances.
	 */
	private static final class SmoothCritterMoveControl extends MoveControl {
		private SmoothCritterMoveControl(final AbstractClimbingCritterEntity mob) {
			super(mob);
		}

		@Override
		public void tick() {
			if (this.mob instanceof AbstractClimbingCritterEntity climber
				&& (climber.isSmoothRimExitActive() || climber.isAntiSpinCoolingDown())) {
				this.operation = Operation.WAIT;
				this.mob.setZza(0.0F);
				return;
			}
			if (this.operation == Operation.MOVE_TO) {
				this.operation = Operation.WAIT;
				double dx = this.wantedX - this.mob.getX();
				double dz = this.wantedZ - this.mob.getZ();
				double dy = this.wantedY - this.mob.getY();
				double horizSq = dx * dx + dz * dz;
				if (horizSq < 0.025D) {
					this.mob.setZza(0.0F);
					return;
				}
				float targetYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
				float yawDiff = Math.abs(Mth.wrapDegrees(targetYaw - this.mob.getYRot()));
				this.mob.setYRot(this.rotlerp(this.mob.getYRot(), targetYaw, 24.0F));
				float speed = (float) (this.speedModifier * this.mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));
				// Slow forward speed slightly while making a sharp turn so the critter pivots cleanly instead of orbiting!
				if (yawDiff > 55.0F) {
					speed *= 0.45F;
				}
				this.mob.setSpeed(speed);
				if (dy > this.mob.maxUpStep() && horizSq < Math.max(1.0F, this.mob.getBbWidth())) {
					this.mob.getJumpControl().jump();
					this.operation = Operation.JUMPING;
				}
			} else {
				super.tick();
			}
		}
	}

	/**
	 * Hard physical invariant run every tick:
	 * - No critter may EVER keep {@code noGravity} or a climb face without actually touching a real wall/ceiling!
	 * - When neither climbing goal nor hollow-log goal is active, climbing state is ALWAYS cleared cleanly.
	 */
	private void enforceClimbingContactInvariant() {
		Direction current = this.getClimbFace();
		if (this.isInWater() || this.isPassenger() || !this.canStartClimbing() || this.hurtTime > 0) {
			this.clearAllClimbingState();
			return;
		}

		if (this.rimExitStage != 0) {
			if (current != null) {
				this.resetFallDistance();
			}
			return;
		}

		if (this.hollowLogGoalActive) {
			if (current == Direction.UP) {
				if (!this.isTouchingCeiling()) {
					this.clearAllClimbingState();
				} else {
					this.resetFallDistance();
				}
			} else if (current != null) {
				this.resetFallDistance();
			}
			return;
		}

		if (this.goalClimbingActive) {
			if (current == Direction.UP) {
				if (this.isTouchingCeiling()) {
					this.setPerchedOnTrunk(true);
					this.resetFallDistance();
				} else {
					this.clearAllClimbingState();
				}
				return;
			}
			if (current != null) {
				boolean touchingWall = this.findAdjacentClimbablePos(current) != null;
				if (this.perchedOnTrunk && (!touchingWall || this.onGround())) {
					// Never hover/levitate in mid-air without real wall contact!
					this.clearAllClimbingState();
					return;
				}
				if (touchingWall) {
					this.resetFallDistance();
				} else {
					this.setNoGravity(false);
				}
			}
			return;
		}

		// Neither climb goal nor hollow-log goal is running: ALWAYS keep normal ground physics!
		BlockState curBlock = this.level().getBlockState(this.blockPosition());
		boolean climbingOutVerticalLog = curBlock.getBlock() instanceof HollowLogBlock
			&& curBlock.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y
			&& current != null;
		if (!climbingOutVerticalLog) {
			this.clearAllClimbingState();
		}
	}

	private void clearAllClimbingState() {
		this.setPerchedOnTrunk(false);
		this.setNoGravity(false);
		this.setClimbDescending(false);
		this.setWallHeading(0);
		this.setClimbFace(null);
	}

	/**
	 * Maintains hollow-log ownership (1 adult per block, babies welcome with parent or nearby),
	 * staggered predator eviction, smooth vertical-rim crossing, and stranded-inside-log recovery.
	 */
	private void tickHollowLogMaintenance() {
		if (this.rimExitStage != 0) {
			this.tickSmoothVerticalRimExit();
			return;
		}

		if (this.homeHollowLogPos != null && ((this.tickCount + this.getId()) % 20 == 0)) {
			if (!this.isValidHollowLog(this.homeHollowLogPos) || this.isHollowLogOccupiedByOther(this.homeHollowLogPos)) {
				this.homeHollowLogPos = null;
				this.setInsideHollowLog(false);
			}
		}
		if (this.hollowLogScanCooldown > 0) {
			this.hollowLogScanCooldown--;
		} else if (this.homeHollowLogPos == null) {
			this.hollowLogScanCooldown = 180 + this.random.nextInt(120);
			// Babies prefer sharing their parent's hollow log if nearby, otherwise scan a small local radius
			if (this.isBaby()) {
				Animal parent = this.findNearestAdultParent(10.0D);
				if (parent instanceof AbstractClimbingCritterEntity climbParent
					&& climbParent.getHomeHollowLogPos() != null
					&& this.isValidHollowLog(climbParent.getHomeHollowLogPos())
					&& this.isHollowLogSafeFromPredators(climbParent.getHomeHollowLogPos())) {
					this.homeHollowLogPos = climbParent.getHomeHollowLogPos();
				} else {
					BlockPos freeLog = this.findNearestFreeHollowLog(6);
					if (freeLog != null) {
						this.homeHollowLogPos = freeLog;
					}
				}
			} else {
				BlockPos freeLog = this.findNearestFreeHollowLog(8);
				if (freeLog != null) {
					this.homeHollowLogPos = freeLog;
				}
			}
		}

		// Staggered predator eviction scan (every 25 ticks per predator, staggered by entity ID -> zero lag spikes)
		if ((this instanceof GeckoEntity || this instanceof JumpingSpiderEntity) && (this.tickCount + this.getId()) % 25 == 0) {
			List<RolyPolyEntity> nearbyRolyPolys = this.level().getEntitiesOfClass(
				RolyPolyEntity.class,
				this.getBoundingBox().inflate(7.0D, 3.5D, 7.0D),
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

		// Stranded-inside-hollow-log & vertical-rim safety net (works smoothly for BOTH adults AND babies!):
		if (!this.hollowLogGoalActive && !this.goalClimbingActive && this.isAlive() && !this.isInWater()) {
			BlockPos curBlock = this.blockPosition();
			BlockState curState = this.level().getBlockState(curBlock);
			if (curState.getBlock() instanceof HollowLogBlock) {
				this.setInsideHollowLog(true);
				this.guideOutOfHollowLog(curBlock, curState);
			} else {
				if (this.isInsideHollowLog()) {
					this.setInsideHollowLog(false);
				}
				// If standing or wedged on the thin 2px top rim of a vertical HollowLogBlock (AXIS == Y),
				// initiate a smooth crawl over the rim and head-first climb down the outside bark!
				if (this.onGround() || Math.abs(this.getDeltaMovement().y) < 0.04D) {
					BlockPos rimLog = this.findSupportingVerticalHollowLog();
					if (rimLog != null) {
						this.startSmoothVerticalRimExit(rimLog);
					}
				}
			}
		}
	}

	private @Nullable BlockPos findSupportingVerticalHollowLog() {
		Level level = this.level();
		double yCheck = this.getY() - 0.12D;
		BlockPos centerUnder = BlockPos.containing(this.getX(), yCheck, this.getZ());
		BlockState centerState = level.getBlockState(centerUnder);
		if (centerState.getBlock() instanceof HollowLogBlock && centerState.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y) {
			return centerUnder;
		}
		if (!centerState.getCollisionShape(level, centerUnder).isEmpty()) {
			return null;
		}
		AABB box = this.getBoundingBox();
		double[] xs = { box.minX + 0.02D, box.maxX - 0.02D };
		double[] zs = { box.minZ + 0.02D, box.maxZ - 0.02D };
		for (double px : xs) {
			for (double pz : zs) {
				BlockPos corner = BlockPos.containing(px, yCheck, pz);
				BlockState cs = level.getBlockState(corner);
				if (cs.getBlock() instanceof HollowLogBlock && cs.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y) {
					return corner;
				}
			}
		}
		return null;
	}

	/**
	 * Starts a silky-smooth, velocity-driven crawl over the 2px rim of a vertical HollowLogBlock
	 * (ZERO teleporting / ZERO jerky pushing!), followed by a natural head-first climb down the outside bark!
	 */
	protected boolean startSmoothVerticalRimExit(final BlockPos topVerticalLogPos) {
		Level level = this.level();
		BlockPos topAir = topVerticalLogPos.above();
		Animal parent = this.isBaby() ? this.findNearestAdultParent(16.0D) : null;
		Direction bestSide = null;
		double bestMetric = Double.MAX_VALUE;
		for (Direction side : HORIZONTAL_DIRS) {
			BlockPos out = topAir.relative(side);
			if (!level.getBlockState(out).getCollisionShape(level, out).isEmpty()) {
				continue;
			}
			double metric = parent != null
				? Vec3.atCenterOf(out).distanceToSqr(parent.position())
				: this.random.nextDouble();
			if (metric < bestMetric) {
				bestMetric = metric;
				bestSide = side;
			}
		}
		if (bestSide == null) {
			return false;
		}
		this.rimExitLogPos = topVerticalLogPos.immutable();
		this.rimExitDir = bestSide;
		this.rimExitStage = 1;
		this.rimExitTicks = 0;
		this.getNavigation().stop();
		return true;
	}

	/**
	 * Executes the smooth 2-stage exit from a vertical hollow log:
	 * - Stage 1: smoothly rises past the 2px rim lip and glides continuously across the rim to the outer side (no teleport!).
	 * - Stage 2: if the pillar drops off outside, attaches to the OUTER bark face and climbs smoothly head-first down to the ground!
	 */
	private void tickSmoothVerticalRimExit() {
		if (this.rimExitLogPos == null || this.rimExitDir == null || !this.isAlive() || this.isInWater() || this.hurtTime > 0) {
			this.finishSmoothVerticalRimExit();
			return;
		}
		this.rimExitTicks++;
		this.getNavigation().stop();
		this.resetFallDistance();

		if (this.rimExitStage == 1) {
			// Must rise CLEAR above the 2px wood rim (topLogY + 1.06) BEFORE gliding horizontally across the rim!
			double rimTopY = this.rimExitLogPos.getY() + 1.06D;
			double clearDist = 0.50D + this.getBbWidth() * 0.56D;
			double targetX = this.rimExitLogPos.getX() + 0.5D + this.rimExitDir.getStepX() * clearDist;
			double targetZ = this.rimExitLogPos.getZ() + 0.5D + this.rimExitDir.getStepZ() * clearDist;

			double dx = targetX - this.getX();
			double dz = targetZ - this.getZ();
			double horizDist = Math.hypot(dx, dz);

			// Smoothly rotate toward exit direction
			float desiredYaw = this.rimExitDir.toYRot();
			float nextYaw = Mth.approachDegrees(this.getYRot(), desiredYaw, 20.0F);
			this.setYRot(nextYaw);
			this.yBodyRot = nextYaw;
			this.yHeadRot = nextYaw;

			// Sub-step A: rise straight up past the 2px rim lip (y >= topLogY + 1.04) with zero sideways snagging!
			if (this.getY() < rimTopY - 0.02D) {
				this.setNoGravity(true);
				this.setPerchedOnTrunk(true);
				this.setClimbFace(this.rimExitDir);
				this.setClimbDescending(false);
				this.setWallHeading(0);
				// Keep centered inside the shaft while rising so shoulders never catch the 2px rim
				double vx = Mth.clamp((this.rimExitLogPos.getX() + 0.5D - this.getX()) * 0.35D, -0.05D, 0.05D);
				double vz = Mth.clamp((this.rimExitLogPos.getZ() + 0.5D - this.getZ()) * 0.35D, -0.05D, 0.05D);
				double vy = Math.max(0.11D, Math.min(0.16D, (rimTopY - this.getY()) * 0.60D + 0.06D));
				this.setDeltaMovement(vx, vy, vz);
				if (this.rimExitTicks > 26) {
					this.finishSmoothVerticalRimExit();
				}
				return;
			}

			// Sub-step B: smoothly glide horizontally ABOVE the 2px wood rim (y stays >= topLogY + 1.04) onto the outside!
			this.setNoGravity(true);
			this.setPerchedOnTrunk(true);
			this.setClimbFace(null);
			this.setInsideHollowLog(false);

			// If blocked by another mob on this side after 14 ticks, switch to another open side!
			if (this.rimExitTicks == 16 && horizDist > 0.25D) {
				Direction alt = this.rimExitDir.getClockWise();
				BlockPos altOut = this.rimExitLogPos.above().relative(alt);
				if (this.level().getBlockState(altOut).getCollisionShape(this.level(), altOut).isEmpty()) {
					this.rimExitDir = alt;
				}
			}

			if (horizDist <= 0.12D || this.rimExitTicks > 30) {
				// Cleared the 2px rim completely! Check if there's an exterior vertical drop to climb head-first down the outer bark!
				BlockPos outsidePos = this.rimExitLogPos.relative(this.rimExitDir);
				boolean hasDropOutside = this.level().getBlockState(outsidePos).getCollisionShape(this.level(), outsidePos).isEmpty();
				if (hasDropOutside) {
					this.rimExitStage = 2;
					this.rimExitTicks = 0;
					this.setPerchedOnTrunk(false);
					this.setNoGravity(false);
					Direction outerFace = this.rimExitDir.getOpposite();
					this.setClimbFace(outerFace);
					this.setClimbDescending(true);
					this.setWallHeading(0);
					return;
				}
				this.finishSmoothVerticalRimExit();
				return;
			}

			double step = Math.min(0.12D, Math.max(0.065D, horizDist * 0.38D));
			double vx = (dx / Math.max(0.001D, horizDist)) * step;
			double vz = (dz / Math.max(0.001D, horizDist)) * step;
			// Never dip below topLogY + 1.04 while crossing over the rim!
			double vy = Math.max(0.0D, Mth.clamp((rimTopY - this.getY()) * 0.50D, 0.0D, 0.08D));
			this.setDeltaMovement(vx, vy, vz);
			return;
		}

		// Stage 2: smooth head-first climb down the OUTSIDE bark of the vertical hollow log!
		// Uses steady noGravity descent while touching bark so critters glide briskly & smoothly all the way to the ground!
		Direction outerFace = this.rimExitDir.getOpposite();
		boolean lostBark = this.rimExitTicks > 10 && !this.hasAdjacentClimbableSurface(outerFace);
		if (this.onGround() || this.rimExitTicks > 90 || lostBark) {
			this.finishSmoothVerticalRimExit();
			return;
		}
		this.setPerchedOnTrunk(false);
		this.setNoGravity(true);
		this.setClimbFace(outerFace);
		this.setClimbDescending(true);
		this.setWallHeading(0);
		float wallYaw = outerFace.toYRot();
		this.setYRot(wallYaw);
		this.yBodyRot = wallYaw;
		this.yHeadRot = wallYaw;
		double px = outerFace.getStepX() * 0.09D;
		double pz = outerFace.getStepZ() * 0.09D;
		if (outerFace.getAxis() == Direction.Axis.Z) {
			px += Mth.clamp((this.rimExitLogPos.getX() + 0.5D - this.getX()) * 0.22D, -0.05D, 0.05D);
		} else {
			pz += Mth.clamp((this.rimExitLogPos.getZ() + 0.5D - this.getZ()) * 0.22D, -0.05D, 0.05D);
		}
		this.setDeltaMovement(px, -0.12D, pz);
	}

	private void finishSmoothVerticalRimExit() {
		this.rimExitStage = 0;
		this.rimExitTicks = 0;
		this.rimExitLogPos = null;
		this.rimExitDir = null;
		this.clearAllClimbingState();
		if (!(this.level().getBlockState(this.blockPosition()).getBlock() instanceof HollowLogBlock)) {
			this.setInsideHollowLog(false);
		}
	}

	private void guideOutOfHollowLog(final BlockPos logPos, final BlockState state) {
		Direction.Axis axis = state.getValue(HollowLogBlock.AXIS);
		BlockPos exitPos = this.findNearestOpenHollowExit(logPos, this.position(), false);
		if (exitPos == null) {
			return;
		}
		if (axis == Direction.Axis.Y) {
			BlockPos topLog = exitPos.below();
			// Once approaching the top opening of the vertical hollow log, transition smoothly over the 2px rim (ZERO teleport!)
			if (this.getY() >= topLog.getY() + 0.78D) {
				if (this.startSmoothVerticalRimExit(topLog)) {
					return;
				}
			}
			this.setClimbFace(Direction.NORTH);
			this.setClimbDescending(false);
			this.setPerchedOnTrunk(false);
			this.setNoGravity(true);
			this.setWallHeading(0);
			this.resetFallDistance();
			double vx = Mth.clamp((logPos.getX() + 0.5D - this.getX()) * 0.35D, -0.07D, 0.07D);
			double vz = Mth.clamp((logPos.getZ() + 0.5D - this.getZ()) * 0.35D, -0.07D, 0.07D);
			this.setDeltaMovement(vx, Math.max(0.14D, this.getTrunkClimbSpeed()), vz);
			return;
		}
		this.clearAllClimbingState();
		double tx = exitPos.getX() + 0.5D;
		double tz = exitPos.getZ() + 0.5D;
		double vx;
		double vz;
		if (axis == Direction.Axis.X) {
			double dirX = Math.signum(tx - this.getX());
			vx = (dirX == 0.0D ? 1.0D : dirX) * 0.14D;
			vz = Mth.clamp((logPos.getZ() + 0.5D - this.getZ()) * 0.42D, -0.08D, 0.08D);
		} else {
			double dirZ = Math.signum(tz - this.getZ());
			vz = (dirZ == 0.0D ? 1.0D : dirZ) * 0.14D;
			vx = Mth.clamp((logPos.getX() + 0.5D - this.getX()) * 0.42D, -0.08D, 0.08D);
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

	private void pushApartClimbingNeighbors() {
		Direction face = this.getClimbFace();
		if (face == null) {
			return;
		}
		List<LivingEntity> nearby = this.level().getEntitiesOfClass(
			LivingEntity.class,
			this.getBoundingBox().inflate(0.05D),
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
			double inv = 0.08D / Math.sqrt(distSq);
			pushX += dx * inv;
			pushY += dy * inv;
			pushZ += dz * inv;
		}
		Vec3 cur = this.getDeltaMovement();
		this.setDeltaMovement(
			Mth.clamp(cur.x + pushX, -0.20D, 0.20D),
			Mth.clamp(cur.y + pushY, -0.20D, 0.20D),
			Mth.clamp(cur.z + pushZ, -0.20D, 0.20D)
		);
	}

	/**
	 * Lightweight bee-like daily schedule & home-tree anchor maintenance (runs scan every ~11-17s).
	 */
	private void tickDailyTreeSchedule() {
		if (!this.usesHomeTreeSchedule()) {
			return;
		}
		if (this.homeScanCooldown > 0) {
			this.homeScanCooldown--;
		} else {
			int scanRadius = this.isBadWeather() ? 14 : 10;
			this.homeScanCooldown = this.isBadWeather() ? (80 + this.random.nextInt(40)) : (220 + this.random.nextInt(120));
			boolean valid = this.isValidHomeAnchor(this.homeTreePos);
			boolean isRealTree = valid && this.level().getBlockState(this.homeTreePos).is(BlockTags.LOGS);
			if (!valid || this.homeTreePos.distSqr(this.blockPosition()) > 26 * 26) {
				this.homeTreePos = this.findNearestHomeAnchor(scanRadius);
			} else if (!isRealTree) {
				BlockPos betterTree = this.findNearestHomeAnchor(scanRadius);
				if (betterTree != null && this.level().getBlockState(betterTree).is(BlockTags.LOGS)) {
					this.homeTreePos = betterTree;
				}
			}
		}

		if (this.isBadWeather()) {
			this.groundOutingTicksRemaining = 0;
			if (this.ticksUntilNextOuting < 120) {
				this.ticksUntilNextOuting = 120 + this.random.nextInt(160);
			}
			return;
		}

		if (this.groundOutingTicksRemaining > 0) {
			this.groundOutingTicksRemaining--;
			if (this.groundOutingTicksRemaining == 0) {
				this.ticksUntilNextOuting = 1500 + this.random.nextInt(1100);
			}
			return;
		}

		if (this.isClimbing() || !this.onGround()) {
			boolean daytime = this.level().isBrightOutside();
			if (daytime) {
				this.ticksUntilNextOuting--;
			} else if ((this.tickCount & 3) == 0) {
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
		return this.getSurfacePriority(level.getBlockState(pos), pos, null) >= 1
			&& this.isClimbableSurface(pos.above(), null);
	}

	/**
	 * True for every leaf block in the game (all vanilla #minecraft:leaves, rubber leaves, and any LeavesBlock subclass).
	 */
	protected boolean isAnyLeavesBlock(final BlockState state) {
		return state.is(BlockTags.LEAVES) || state.getBlock() instanceof LeavesBlock;
	}

	/**
	 * True for any solid full block, any leaf block, or the outer underside of a horizontal hollow log
	 * that geckos, jumping spiders, and roly-polys can cling to and crawl upside-down on!
	 */
	public boolean isSolidOrLeavesCeiling(final BlockState state, final BlockPos pos) {
		if (state.isAir()) {
			return false;
		}
		if (this.isAnyLeavesBlock(state)) {
			return true;
		}
		if (state.getBlock() instanceof HollowLogBlock && state.getValue(HollowLogBlock.AXIS) != Direction.Axis.Y) {
			return true;
		}
		return state.isCollisionShapeFullBlock(this.level(), pos);
	}

	/**
	 * Surface climbing priority (ALL full solid blocks, ALL leaf types, and solid bark faces of HollowLogBlock):
	 * 3 = Tree bark (#minecraft:logs), ALL leaves (#minecraft:leaves / LeavesBlock), & solid bark faces of HollowLogBlock
	 * 2 = Wood planks (#minecraft:planks)
	 * 1 = Any other full solid collidable block (stone, bricks, glass, dirt, sandstone, soul sandstone, obsidian, etc.)
	 * 0 = Non-full partial block (trapdoors, slabs, stairs, fences), open end of HollowLogBlock, air/liquid
	 */
	protected int getSurfacePriority(final BlockState state, final BlockPos pos) {
		return this.getSurfacePriority(state, pos, null);
	}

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
		if (state.is(BlockTags.PLANKS)) {
			return 2;
		}
		return 1;
	}

	public boolean isClimbableSurface(final BlockPos pos) {
		return this.getSurfacePriority(this.level().getBlockState(pos), pos, null) > 0;
	}

	public boolean isClimbableSurface(final BlockPos pos, final @Nullable Direction approachDir) {
		return this.getSurfacePriority(this.level().getBlockState(pos), pos, approachDir) > 0;
	}

	/**
	 * Optimized climb-surface finder for ALL solid blocks & ALL leaves:
	 * - Small radius (10 clear / 14 rain), Y range (-2..+3).
	 * - Favors trees/bark/leaves (prio 3) > planks (prio 2) > any solid block wall/pillar/overhang (prio 1).
	 * - Supports both 2+ block tall walls AND 1-block walls directly beneath a solid/leaf ceiling overhang!
	 */
	private @Nullable BlockPos findNearestHomeAnchor(final int radius) {
		Level level = this.level();
		BlockPos origin = this.blockPosition();
		BlockPos bestPos = null;
		double bestScore = Double.MAX_VALUE;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dy = -2; dy <= 3; dy++) {
			int y = origin.getY() + dy;
			for (int dx = -radius; dx <= radius; dx++) {
				int x = origin.getX() + dx;
				for (int dz = -radius; dz <= radius; dz++) {
					cursor.set(x, y, origin.getZ() + dz);
					BlockState state = level.getBlockState(cursor);
					if (state.isAir()) {
						continue;
					}
					int prio = this.getSurfacePriority(state, cursor, null);
					if (prio < 1) {
						continue;
					}
					double priorityPenalty = (3 - prio) * 90.0D;
					double score = dx * dx + dy * dy + dz * dz + priorityPenalty;
					if (score >= bestScore) {
						continue;
					}
					boolean tallWall = this.isClimbableSurface(cursor.above(), null);
					boolean hasOpenSide = false;
					for (Direction side : HORIZONTAL_DIRS) {
						Direction intoWall = side.getOpposite();
						if (!this.isClimbableSurface(cursor, intoWall)) {
							continue;
						}
						BlockPos stand = cursor.relative(side);
						if (level.getBlockState(stand.below()).getCollisionShape(level, stand.below()).isEmpty()
							|| !level.getBlockState(stand).getCollisionShape(level, stand).isEmpty()) {
							continue;
						}
						BlockPos headSpace = stand.above();
						boolean lowCeiling = this.isSolidOrLeavesCeiling(level.getBlockState(headSpace), headSpace);
						boolean openHead = level.getBlockState(headSpace).getCollisionShape(level, headSpace).isEmpty();
						if (lowCeiling || (tallWall && openHead)) {
							hasOpenSide = true;
							break;
						}
					}
					if (hasOpenSide) {
						bestScore = score;
						bestPos = cursor.immutable();
					}
				}
			}
		}
		return bestPos;
	}

	/**
	 * True if a solid ceiling (full block or horizontal hollow log outer underside) sits tightly above the critter
	 * within {@code 0.14} blocks so it can genuinely cling upside-down without floating.
	 */
	protected boolean isTouchingCeiling() {
		double ceilY = this.findCeilingBottomY();
		return !Double.isNaN(ceilY) && (ceilY - this.getBoundingBox().maxY) <= 0.14D;
	}

	protected boolean hasCeilingAbove() {
		return !Double.isNaN(this.findCeilingBottomY());
	}

	/**
	 * Finds the exact world Y of the lowest climbable ceiling directly above the critter's bounding box,
	 * or {@link Double#NaN} if none is overhead within 0.28 blocks.
	 */
	protected double findCeilingBottomY() {
		AABB box = this.getBoundingBox();
		double shrink = 0.08D;
		double minY = box.maxY - 0.04D;
		double maxY = box.maxY + 0.36D;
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
					if (state.isAir()) {
						continue;
					}
					if (this.hollowLogGoalActive
						&& state.getBlock() instanceof HollowLogBlock
						&& state.getValue(HollowLogBlock.AXIS) != Direction.Axis.Y) {
						// Inner flat roof of a horizontal hollow log when actively climbing inside!
						double innerRoof = cursor.getY() + HollowLogBlock.INNER_CEIL_OFFSET;
						if (box.minY >= cursor.getY() + 0.04D
							&& innerRoof >= box.maxY - 0.06D
							&& innerRoof <= box.maxY + 0.38D
							&& innerRoof < bestBottom) {
							bestBottom = innerRoof;
						}
					}
					if (this.isSolidOrLeavesCeiling(state, cursor)) {
						double bottom = cursor.getY();
						if (bottom >= box.maxY - 0.04D && bottom <= box.maxY + 0.36D && bottom < bestBottom) {
							bestBottom = bottom;
						}
					}
				}
			}
		}
		return bestBottom == Double.POSITIVE_INFINITY ? Double.NaN : bestBottom;
	}

	protected boolean hasCeilingAt(final double centerX, final double probeY, final double centerZ) {
		double r = 0.14D;
		Level level = this.level();
		int x0 = Mth.floor(centerX - r);
		int x1 = Mth.floor(centerX + r);
		int y0 = Mth.floor(probeY);
		int y1 = Mth.floor(probeY + 0.20D);
		int z0 = Mth.floor(centerZ - r);
		int z1 = Mth.floor(centerZ + r);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					cursor.set(x, y, z);
					BlockState state = level.getBlockState(cursor);
					if (state.isAir()) {
						continue;
					}
					if (this.isSolidOrLeavesCeiling(state, cursor)) {
						return true;
					}
				}
			}
		}
		return false;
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
	 * Tightly probes flush against the critter's hitbox ({@value #WALL_CONTACT_PROBE} = 0.065 blocks)
	 * so critters ONLY cling when physically touching a real solid wall (or inner wall of a vertical hollow log).
	 */
	protected @Nullable BlockPos findAdjacentClimbablePos(final Direction dir) {
		AABB box = this.getBoundingBox();
		Level level = this.level();

		// Inside a HollowLogBlock:
		// - Vertical hollow logs (AXIS == Y) always allow all 4 inner bark walls (N/S/E/W).
		// - Horizontal hollow logs allow their 2 inner side walls ONLY while HollowLogHomeGoal is actively steering
		//   horizontal sideways wall-crawling (never upright vertical climbing into the roof!).
		BlockPos selfPos = this.blockPosition();
		BlockState selfState = level.getBlockState(selfPos);
		if (selfState.getBlock() instanceof HollowLogBlock) {
			boolean verticalLog = selfState.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y;
			if ((verticalLog || this.hollowLogGoalActive) && HollowLogBlock.hasOuterWallFace(selfState, dir)) {
				double innerDist = switch (dir) {
					case NORTH -> box.minZ - (selfPos.getZ() + HollowLogBlock.INNER_WALL_OFFSET);
					case SOUTH -> (selfPos.getZ() + HollowLogBlock.INNER_CEIL_OFFSET) - box.maxZ;
					case WEST -> box.minX - (selfPos.getX() + HollowLogBlock.INNER_WALL_OFFSET);
					case EAST -> (selfPos.getX() + HollowLogBlock.INNER_CEIL_OFFSET) - box.maxX;
					default -> 99.0D;
				};
				if (innerDist <= WALL_CONTACT_PROBE + 0.06D) {
					return selfPos.immutable();
				}
			}
			return null;
		}

		double shrink = Math.min(0.18D, this.getBbWidth() * 0.30D);
		double minY = box.minY + 0.10D;
		double maxY = Math.max(minY + 0.06D, box.maxY - 0.06D);

		AABB surfaceProbe = switch (dir) {
			case NORTH -> new AABB(box.minX + shrink, minY, box.minZ - WALL_CONTACT_PROBE, box.maxX - shrink, maxY, box.minZ - 0.002D);
			case SOUTH -> new AABB(box.minX + shrink, minY, box.maxZ + 0.002D, box.maxX - shrink, maxY, box.maxZ + WALL_CONTACT_PROBE);
			case WEST -> new AABB(box.minX - WALL_CONTACT_PROBE, minY, box.minZ + shrink, box.minX - 0.002D, maxY, box.maxZ - shrink);
			case EAST -> new AABB(box.maxX + 0.002D, minY, box.minZ + shrink, box.maxX + WALL_CONTACT_PROBE, maxY, box.maxZ - shrink);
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
		this.climbAmount = Mth.clamp(this.climbAmount + Mth.clamp(targetWall - this.climbAmount, -0.24F, 0.24F), 0.0F, 1.0F);
		this.ceilingAmount = Mth.clamp(this.ceilingAmount + Mth.clamp(targetCeil - this.ceilingAmount, -0.22F, 0.22F), 0.0F, 1.0F);
		this.descendAmount = Mth.clamp(this.descendAmount + Mth.clamp(targetDesc - this.descendAmount, -0.20F, 0.20F), 0.0F, 1.0F);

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
			byte wallHeading = this.getWallHeading();
			if (wallHeading != 0) {
				// Smoothly orient horizontally (+/-90 deg) along the wall plane when crawling sideways inside a hollow log!
				targetRoll = wallHeading * 90.0F;
			} else {
				double tangent = switch (face) {
					case NORTH -> dx;
					case SOUTH -> -dx;
					case EAST -> dz;
					case WEST -> -dz;
					default -> 0.0D;
				};
				if (Math.abs(tangent) > 0.004D) {
					double upComponent = Math.max(0.06D, Math.abs(dy));
					targetRoll = Mth.clamp((float) (Math.atan2(tangent, upComponent) * Mth.RAD_TO_DEG * 0.55F), -26.0F, 26.0F);
				}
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
	 * Clean, fast, zero-levitation tree/wall/ceiling climbing goal:
	 * - Approaches a verified 2+ block tall trunk/wall (or hollow log exterior), presses flush against the face,
	 *   climbs up, smoothly crests onto flat tops, transitions cleanly onto ceilings and adjacent faces,
	 *   and climbs head-first back down — aborting cleanly in <1 second if ever obstructed.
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
		private int ceilingEdgePauseTicks;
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
				|| this.mob.isSmoothRimExitActive()
				|| this.mob.level().getBlockState(this.mob.blockPosition()).getBlock() instanceof HollowLogBlock
				|| this.mob.isInWater()
				|| this.mob.hurtTime > 0
				|| !this.mob.onGround()) {
				return false;
			}
			if (this.mob.isOnGroundOuting()) {
				return false;
			}
			// Defer to HollowLogHomeGoal when the critter owns a nearby hollow log during bad weather
			if (this.mob.getHomeHollowLogPos() != null
				&& this.mob.usesHomeTreeSchedule()
				&& this.mob.isBadWeather()
				&& this.mob.isValidHollowLog(this.mob.getHomeHollowLogPos())
				&& this.mob.getHomeHollowLogPos().distSqr(this.mob.blockPosition()) <= 16 * 16) {
				return false;
			}
			if (this.cooldown > 0) {
				this.cooldown--;
				return false;
			}
			// Always gate scan frequency so canUse() NEVER runs expensive work every tick
			this.cooldown = (this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather())
				? 15
				: (25 + this.mob.getRandom().nextInt(30));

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
			int approachBudget = this.mob.isBadWeather() ? 240 : 140;
			return switch (this.phase) {
				case APPROACH -> !this.mob.isOnGroundOuting() && this.phaseTicks < approachBudget && this.stuckTicks < 20;
				case CLIMB_UP -> this.phaseTicks < 260 && this.stuckTicks < 16;
				case CEILING_CRAWL -> this.phaseTicks < this.ceilingDuration + 64 && this.stuckTicks < 14 && this.mob.isTouchingCeiling();
				case PERCH -> !this.mob.onGround() && this.mob.hasAdjacentClimbableSurface(this.climbDir);
				case CLIMB_DOWN -> this.phaseTicks < 260 && this.stuckTicks < 16 && !this.mob.onGround() && this.mob.hasAdjacentClimbableSurface(this.climbDir);
			};
		}

		@Override
		public void start() {
			this.phase = Phase.APPROACH;
			this.phaseTicks = 0;
			this.stuckTicks = 0;
			this.activeSurfacePos = this.trunkBase;
			this.ceilingReturning = false;
			this.ceilingEdgePauseTicks = 0;
			this.ceilingBottomY = Double.NaN;
			this.lastProgressPos = this.mob.position();
			this.mob.setGoalClimbingActive(false);
			this.mob.setClimbDescending(false);
			this.navigateToStandPos();
		}

		private void navigateToStandPos() {
			if (this.standBase != null) {
				double speed = this.mob.isBadWeather() ? 1.30D : 1.12D;
				this.mob.getNavigation().moveTo(
					this.standBase.getX() + 0.5D,
					this.standBase.getY(),
					this.standBase.getZ() + 0.5D,
					speed
				);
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
			double sx = this.standBase.getX() + 0.5D;
			double sz = this.standBase.getZ() + 0.5D;
			double horizDistSq = (sx - this.mob.getX()) * (sx - this.mob.getX()) + (sz - this.mob.getZ()) * (sz - this.mob.getZ());
			double dy = Math.abs(this.standBase.getY() - this.mob.getY());

			if (this.mob.isAntiSpinCoolingDown()) {
				this.stuckTicks = 99;
				return;
			}

			if (this.phaseTicks % 10 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.04D) {
					this.stuckTicks += 10;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}

			// Zero dead-zone: transition smoothly once within 0.85 blocks (or done within 1.02 blocks),
			// otherwise if navigation gave up farther away, abort immediately instead of spinning!
			if ((horizDistSq <= 0.72D && dy <= 0.75D)
				|| (this.mob.getNavigation().isDone() && horizDistSq <= 1.05D && dy <= 0.75D)
				|| this.mob.hasAdjacentClimbableSurface(this.climbDir)) {
				this.mob.getNavigation().stop();
				this.mob.setGoalClimbingActive(true);
				this.phase = Phase.CLIMB_UP;
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.lastProgressPos = this.mob.position();
				return;
			}

			if (this.mob.getNavigation().isDone()) {
				// Path ended too far away -> blocked; abort cleanly right away!
				this.stuckTicks = 99;
			} else if (this.phaseTicks % 24 == 0) {
				this.navigateToStandPos();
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

			// First 12 ticks: walk straight flush into the wall face before trying to climb vertically
			if (!onSurface) {
				this.mob.setNoGravity(false);
				if (this.phaseTicks > 12) {
					// If we already climbed up and cleared the top, try cresting cleanly!
					if (this.activeSurfacePos != null && this.mob.getY() >= this.activeSurfacePos.getY() + 0.60D
						&& this.tryCrestOntoTopFace(this.activeSurfacePos)) {
						return;
					}
					this.stuckTicks = 99;
					return;
				}
				BlockPos refPos = this.activeSurfacePos != null ? this.activeSurfacePos : this.trunkBase;
				double toX = (refPos.getX() + 0.5D) - this.mob.getX();
				double toZ = (refPos.getZ() + 0.5D) - this.mob.getZ();
				double len = Math.max(0.001D, Math.hypot(toX, toZ));
				this.mob.setDeltaMovement((toX / len) * 0.14D, this.mob.getDeltaMovement().y, (toZ / len) * 0.14D);
				return;
			}

			// Physically touching the wall face!
			this.mob.setClimbFace(this.climbDir);
			this.mob.resetFallDistance();

			// 1. Check overhead ceiling BEFORE snout ever touches the roof
			double ceilY = this.mob.findCeilingBottomY();
			if (!Double.isNaN(ceilY) && (ceilY - this.mob.getBoundingBox().maxY) <= 0.18D && !this.mob.onGround()) {
				if (this.tryEnterCeilingCrawl()) {
					return;
				}
				if (this.trySwitchToTouchingAdjacentFace()) {
					return;
				}
				double safeY = ceilY - this.mob.getBbHeight() - 0.10D;
				if (safeY < this.mob.getY()
					&& this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(0.0D, safeY - this.mob.getY(), 0.0D))) {
					this.mob.setPos(this.mob.getX(), safeY, this.mob.getZ());
				}
				this.enterPerch();
				return;
			}

			// 2. Smoothly crest onto flat top face if wall ends above activeSurfacePos;
			//    if activeSurfacePos is a VERTICAL hollow log whose top is an open 2px rim, do NOT hang at the rim edge —
			//    perch lower on the bark or climb down cleanly!
			if (this.activeSurfacePos != null && !this.mob.isClimbableSurface(this.activeSurfacePos.above(), this.climbDir)) {
				BlockState surfaceState = this.mob.level().getBlockState(this.activeSurfacePos);
				boolean isVerticalHollowTop = surfaceState.getBlock() instanceof HollowLogBlock
					&& surfaceState.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y;
				if (isVerticalHollowTop && this.mob.getY() >= this.activeSurfacePos.getY() + 0.32D) {
					// Stay cleanly on the vertical bark wall (never stick halfway over the open 2px rim!)
					this.enterPerch();
					return;
				}
				if (this.mob.getY() >= this.activeSurfacePos.getY() + 0.65D) {
					if (this.tryCrestOntoTopFace(this.activeSurfacePos)) {
						return;
					}
				}
			}

			if (this.mob.getY() >= this.targetClimbY && !this.mob.onGround()) {
				this.enterPerch();
				return;
			}

			// Suspend gravity while physically pressed onto the wall so upward climb is brisk and steady (never fights -0.08 gravity!)
			this.mob.setNoGravity(true);
			Vec3 wallPush = this.computeFlushSurfacePush(0.075D);
			this.mob.setDeltaMovement(wallPush.x, this.mob.getTrunkClimbSpeed(), wallPush.z);

			if (this.phaseTicks % 8 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.02D) {
					this.stuckTicks += 8;
					if (this.stuckTicks >= 16) {
						if (this.activeSurfacePos != null && this.tryCrestOntoTopFace(this.activeSurfacePos)) {
							return;
						}
						this.trySwitchToTouchingAdjacentFace();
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
				|| this.mob.isAnyLeavesBlock(surfaceState)
				|| (surfaceState.getBlock() instanceof HollowLogBlock && surfaceState.getValue(HollowLogBlock.AXIS) != Direction.Axis.Y);
			if (!flatTop) {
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
			this.mob.setDeltaMovement(this.climbDir.getStepX() * 0.08D, 0.0D, this.climbDir.getStepZ() * 0.08D);
			this.mob.clearAllClimbingState();
			this.trunkBase = null;
			return true;
		}

		private boolean trySwitchToTouchingAdjacentFace() {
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
		 * Keeps the critter pressed snugly flush against the vertical wall (zero air gap!) and centered on the block face.
		 */
		private Vec3 computeFlushSurfacePush(final double inwardSpeed) {
			BlockPos refPos = this.activeSurfacePos != null ? this.activeSurfacePos : this.trunkBase;
			double px = this.climbDir.getStepX() * inwardSpeed;
			double pz = this.climbDir.getStepZ() * inwardSpeed;
			if (refPos != null) {
				if (this.climbDir.getAxis() == Direction.Axis.Z) {
					double targetX = refPos.getX() + 0.5D;
					px += Mth.clamp((targetX - this.mob.getX()) * 0.22D, -0.06D, 0.06D);
				} else {
					double targetZ = refPos.getZ() + 0.5D;
					pz += Mth.clamp((targetZ - this.mob.getZ()) * 0.22D, -0.06D, 0.06D);
				}
			}
			return new Vec3(px, 0.0D, pz);
		}

		private boolean tryEnterCeilingCrawl() {
			if (this.climbDir == null) {
				return false;
			}
			double ceilY = this.mob.findCeilingBottomY();
			if (Double.isNaN(ceilY) || (ceilY - this.mob.getBoundingBox().maxY) > 0.22D) {
				return false;
			}
			Level level = this.mob.level();
			AABB curBox = this.mob.getBoundingBox().deflate(0.02D);
			Direction outward = this.climbDir.getOpposite();
			Direction[] candidates = { outward, outward.getClockWise(), outward.getCounterClockWise() };
			for (Direction d : candidates) {
				double stepX = d.getStepX() * 0.28D;
				double stepZ = d.getStepZ() * 0.28D;
				if (level.noCollision(this.mob, curBox.move(stepX, -0.01D, stepZ))
					&& this.mob.hasCeilingAt(this.mob.getX() + d.getStepX() * 0.36D, ceilY + 0.05D, this.mob.getZ() + d.getStepZ() * 0.36D)) {
					// Pull smoothly flush against ceiling underside before switching to CEILING_CRAWL
					double flushY = ceilY - this.mob.getBbHeight() - 0.005D;
					if (flushY > this.mob.getY()
						&& level.noCollision(this.mob, this.mob.getBoundingBox().move(0.0D, flushY - this.mob.getY(), 0.0D))) {
						this.mob.setPos(this.mob.getX(), flushY, this.mob.getZ());
					}
					this.phase = Phase.CEILING_CRAWL;
					this.phaseTicks = 0;
					this.stuckTicks = 0;
					this.ceilingReturning = false;
					this.ceilingDuration = this.mob.isBadWeather()
						? (110 + this.mob.getRandom().nextInt(90))
						: (60 + this.mob.getRandom().nextInt(60));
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
			double vy = Mth.clamp((targetY - this.mob.getY()) * 0.45D, -0.05D, 0.04D);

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
				double nextX = this.mob.getX() + this.ceilingDirX * 0.36D;
				double nextZ = this.mob.getZ() + this.ceilingDirZ * 0.36D;
				boolean hasCeilAhead = this.mob.hasCeilingAt(nextX, probeCeilY, nextZ);
				boolean openAhead = level.noCollision(
					this.mob,
					this.mob.getBoundingBox().deflate(0.02D).move(this.ceilingDirX * 0.14D, -0.01D, this.ceilingDirZ * 0.14D)
				);

				if (!hasCeilAhead || !openAhead) {
					if (!openAhead && this.tryTransitionCeilingToAnyWall()) {
						return;
					}
					// Pause briefly at the overhang edge before turning back so critters never whip-flip 180° immediately
					if (this.ceilingEdgePauseTicks < 18) {
						this.ceilingEdgePauseTicks++;
						this.stuckTicks = 0;
						this.lastProgressPos = this.mob.position();
						this.mob.setDeltaMovement(0.0D, vy, 0.0D);
						return;
					}
					this.ceilingEdgePauseTicks = 0;
					this.ceilingReturning = true;
					this.phaseTicks = Math.max(this.phaseTicks, (this.ceilingDuration * 2) / 3 + 1);
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
					this.mob.setDeltaMovement(0.0D, vy, 0.0D);
					return;
				}
				this.ceilingEdgePauseTicks = 0;

				double vx = this.ceilingDirX * 0.095D;
				double vz = this.ceilingDirZ * 0.095D;
				if (Math.abs(this.ceilingDirX) > 0.5D) {
					vz += Mth.clamp((this.ceilingLaneCoord - this.mob.getZ()) * 0.20D, -0.04D, 0.04D);
				} else {
					vx += Mth.clamp((this.ceilingLaneCoord - this.mob.getX()) * 0.20D, -0.04D, 0.04D);
				}
				float yaw = (float) (Mth.atan2(vz, vx) * Mth.RAD_TO_DEG) - 90.0F;
				float smoothYaw = Mth.approachDegrees(this.mob.getYRot(), yaw, 20.0F);
				this.mob.setYRot(smoothYaw);
				this.mob.yBodyRot = smoothYaw;
				this.mob.yHeadRot = smoothYaw;
				this.mob.setDeltaMovement(vx, vy, vz);

				if (this.phaseTicks % 8 == 0) {
					if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
						this.ceilingReturning = true;
						this.phaseTicks = Math.max(this.phaseTicks, (this.ceilingDuration * 2) / 3 + 1);
					}
					this.lastProgressPos = this.mob.position();
				}
				return;
			}

			// Returning toward trunk or any adjacent wall
			double toX = this.ceilingEntryPos.x - this.mob.getX();
			double toZ = this.ceilingEntryPos.z - this.mob.getZ();
			double horizDist = Math.hypot(toX, toZ);

			if (this.climbDir != null && (this.mob.hasAdjacentClimbableSurface(this.climbDir) || horizDist <= 0.16D)) {
				this.transitionCeilingToVerticalFace();
				return;
			}

			double inv = 1.0D / Math.max(0.001D, horizDist);
			double dirX = toX * inv;
			double dirZ = toZ * inv;
			if (!this.mob.hasCeilingAt(this.mob.getX() + dirX * 0.24D, probeCeilY, this.mob.getZ() + dirZ * 0.24D)) {
				this.stuckTicks = 99;
				return;
			}

			float yaw = (float) (Mth.atan2(dirZ, dirX) * Mth.RAD_TO_DEG) - 90.0F;
			float smoothYaw = Mth.approachDegrees(this.mob.getYRot(), yaw, 20.0F);
			this.mob.setYRot(smoothYaw);
			this.mob.yBodyRot = smoothYaw;
			this.mob.yHeadRot = smoothYaw;
			this.mob.setDeltaMovement(dirX * 0.095D, vy, dirZ * 0.095D);

			if (this.phaseTicks % 8 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
					if (!this.tryTransitionCeilingToAnyWall()) {
						this.stuckTicks += 8;
					}
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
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

		private void transitionCeilingToVerticalFace() {
			if (this.climbDir == null) {
				this.stuckTicks = 99;
				return;
			}
			double baseTop = Double.isNaN(this.ceilingBottomY)
				? (this.ceilingEntryPos.y + this.mob.getBbHeight())
				: this.ceilingBottomY;
			double stepDownY = Math.min(this.mob.getY(), baseTop - this.mob.getBbHeight() - 0.10D);
			double dy = stepDownY - this.mob.getY();
			if (dy < 0.0D && this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(0.0D, dy, 0.0D))) {
				this.mob.setPos(this.mob.getX(), stepDownY, this.mob.getZ());
			}
			if (this.mob.hasAdjacentClimbableSurface(this.climbDir)) {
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
			// Press gently flush against the wall so there is ZERO floating air gap
			this.mob.setDeltaMovement(this.climbDir.getStepX() * 0.03D, 0.0D, this.climbDir.getStepZ() * 0.03D);
		}

		private void tickPerch() {
			this.mob.getNavigation().stop();
			this.mob.setGoalClimbingActive(true);
			this.faceIntoSurface(this.climbDir);
			this.mob.setClimbFace(this.climbDir);
			// Gentle constant inward press keeps hitbox flush with the bark (zero drift/levitation!)
			Vec3 damped = this.mob.getDeltaMovement().scale(0.30D);
			this.mob.setDeltaMovement(
				damped.x + this.climbDir.getStepX() * 0.025D,
				damped.y,
				damped.z + this.climbDir.getStepZ() * 0.025D
			);
			this.mob.resetFallDistance();

			if (this.mob.isOnGroundOuting()) {
				this.enterClimbDown();
				return;
			}

			if (this.phaseTicks >= this.perchDuration) {
				if (!this.mob.usesHomeTreeSchedule()) {
					if (this.mob.hasCeilingAbove() && this.mob.getRandom().nextInt(2) == 0 && this.tryEnterCeilingCrawl()) {
						return;
					}
					this.enterClimbDown();
					return;
				}
				if (this.mob.hasCeilingAbove() && this.tryEnterCeilingCrawl()) {
					return;
				}
				if (!this.mob.isBadWeather() && this.mob.getRandom().nextInt(3) == 0 && !this.mob.hasCeilingAbove()) {
					// Climb higher only if climbable wall continues above; if at the top of a vertical hollow log, climb down!
					if (this.activeSurfacePos != null && this.mob.isClimbableSurface(this.activeSurfacePos.above(), this.climbDir)) {
						this.targetClimbY = this.mob.getY() + 1.5D + this.mob.getRandom().nextDouble() * 2.0D;
						this.phase = Phase.CLIMB_UP;
						this.phaseTicks = 0;
						this.stuckTicks = 0;
						this.lastProgressPos = this.mob.position();
						this.mob.setPerchedOnTrunk(false);
						return;
					}
					if (this.activeSurfacePos != null
						&& this.mob.level().getBlockState(this.activeSurfacePos).getBlock() instanceof HollowLogBlock) {
						this.enterClimbDown();
						return;
					}
				}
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
			Vec3 wallPush = this.computeFlushSurfacePush(0.065D);
			this.mob.setDeltaMovement(wallPush.x, -0.12D, wallPush.z);
		}

		private void tickClimbDown() {
			this.mob.getNavigation().stop();
			this.mob.setGoalClimbingActive(true);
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
			Vec3 wallPush = this.computeFlushSurfacePush(0.065D);
			this.mob.setDeltaMovement(wallPush.x, -0.12D, wallPush.z);

			if (this.phaseTicks % 8 == 0) {
				if (Math.abs(this.mob.getY() - this.lastProgressPos.y) < 0.06D) {
					this.stuckTicks += 8;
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
			if (this.stuckTicks >= 16 && this.trunkBase != null) {
				this.lastFailedAnchor = this.trunkBase.immutable();
				this.failedAnchorUntil = this.mob.level().getGameTime() + 180L;
			}
			this.mob.setGoalClimbingActive(false);
			this.mob.clearAllClimbingState();
			this.mob.getNavigation().stop();
			this.trunkBase = null;
			this.activeSurfacePos = null;
			this.standBase = null;
			this.climbDir = null;
			this.ceilingReturning = false;
			this.ceilingEdgePauseTicks = 0;
			this.ceilingBottomY = Double.NaN;
			this.stuckTicks = 0;
			this.cooldown = (this.mob.usesHomeTreeSchedule() && this.mob.isBadWeather())
				? 15
				: (this.mob.usesHomeTreeSchedule() ? (35 + this.mob.getRandom().nextInt(35)) : (60 + this.mob.getRandom().nextInt(70)));
		}

		private boolean selectClimbTarget() {
			BlockPos origin = this.mob.blockPosition();
			if (!this.mob.usesHomeTreeSchedule()) {
				BlockPos local = this.findLocalReachableAnchor(5);
				return local != null && this.tryBuildApproachForAnchor(local);
			}

			// Use cached home tree first (ZERO extra world scan!)
			BlockPos home = this.mob.getHomeTreePos();
			int maxYDiff = this.mob.isBadWeather() ? 5 : 3;
			if (home != null && this.mob.isValidHomeAnchor(home)
				&& home.distSqr(origin) <= 20 * 20
				&& Math.abs(home.getY() - origin.getY()) <= maxYDiff) {
				if (this.tryBuildApproachForAnchor(home)) {
					return true;
				}
			}

			// Fallback: tiny 4-block local scan (at most 9x9x3 = 243 blocks -> ultra fast!)
			BlockPos local = this.findLocalReachableAnchor(4);
			return local != null && this.tryBuildApproachForAnchor(local);
		}

		private @Nullable BlockPos findLocalReachableAnchor(final int radius) {
			Level level = this.mob.level();
			BlockPos origin = this.mob.blockPosition();
			BlockPos best = null;
			double bestScore = Double.MAX_VALUE;
			BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

			for (int dy = -1; dy <= 1; dy++) {
				int y = origin.getY() + dy;
				for (int dx = -radius; dx <= radius; dx++) {
					int x = origin.getX() + dx;
					for (int dz = -radius; dz <= radius; dz++) {
						cursor.set(x, y, origin.getZ() + dz);
						BlockState state = level.getBlockState(cursor);
						if (state.isAir()) {
							continue;
						}
						int prio = this.mob.getSurfacePriority(state, cursor, null);
						if (prio < 1) {
							continue;
						}
						boolean tallWall = this.mob.isClimbableSurface(cursor.above(), null);
						boolean hasLowCeiling = !tallWall && this.hasAdjacentLowCeiling(cursor);
						if (!tallWall && !hasLowCeiling) {
							continue;
						}
						double score = dx * dx + dy * dy + dz * dz + (3 - prio) * 35.0D;
						if (score < bestScore) {
							bestScore = score;
							best = cursor.immutable();
						}
					}
				}
			}
			return best;
		}

		private boolean hasAdjacentLowCeiling(final BlockPos wallPos) {
			Level level = this.mob.level();
			for (Direction side : HORIZONTAL_DIRS) {
				BlockPos stand = wallPos.relative(side);
				if (level.getBlockState(stand).getCollisionShape(level, stand).isEmpty()
					&& this.mob.isSolidOrLeavesCeiling(level.getBlockState(stand.above()), stand.above())) {
					return true;
				}
			}
			return false;
		}

		private boolean tryBuildApproachForAnchor(final BlockPos anchor) {
			if (this.lastFailedAnchor != null
				&& this.mob.level().getGameTime() < this.failedAnchorUntil
				&& anchor.distSqr(this.lastFailedAnchor) <= 2.25D) {
				return false;
			}
			Level level = this.mob.level();
			BlockPos origin = this.mob.blockPosition();
			BlockPos bestStand = null;
			Direction bestDir = null;
			int bestClimbHeight = 0;
			boolean bestHasLowCeiling = false;
			double bestDistSq = Double.MAX_VALUE;

			// Pick the single closest valid open side FIRST, then run AT MOST 1 A* createPath() call!
			for (Direction side : HORIZONTAL_DIRS) {
				Direction intoWall = side.getOpposite();
				if (!this.mob.isClimbableSurface(anchor, intoWall)) {
					continue;
				}
				BlockPos stand = anchor.relative(side);
				if (level.getBlockState(stand.below()).getCollisionShape(level, stand.below()).isEmpty()
					|| !level.getBlockState(stand).getCollisionShape(level, stand).isEmpty()) {
					continue;
				}
				BlockPos headSpace = stand.above();
				boolean lowCeiling = this.mob.isSolidOrLeavesCeiling(level.getBlockState(headSpace), headSpace);
				int climbableHeight = 0;
				if (lowCeiling) {
					// Low 1-block-headroom overhang (solid ceiling or leaves canopy): climb up 1 block straight onto the ceiling!
					climbableHeight = 1;
				} else if (level.getBlockState(headSpace).getCollisionShape(level, headSpace).isEmpty()) {
					for (int h = 0; h < 18; h++) {
						BlockPos wallAtH = anchor.above(h);
						BlockPos airAtH = stand.above(h);
						if (this.mob.isClimbableSurface(wallAtH, intoWall)
							&& level.getBlockState(airAtH).getCollisionShape(level, airAtH).isEmpty()) {
							climbableHeight = h + 1;
						} else {
							break;
						}
					}
					if (climbableHeight < 2) {
						continue;
					}
				} else {
					continue;
				}
				double distSq = origin.distSqr(stand);
				if (distSq < bestDistSq) {
					bestDistSq = distSq;
					bestStand = stand;
					bestDir = intoWall;
					bestClimbHeight = climbableHeight;
					bestHasLowCeiling = lowCeiling;
				}
			}

			if (bestStand == null || bestDir == null) {
				return false;
			}
			if (bestDistSq > 1.20D || Math.abs(bestStand.getY() - origin.getY()) > 0) {
				Path path = this.mob.getNavigation().createPath(bestStand, 0);
				if (path == null || !path.canReach()) {
					return false;
				}
			}

			this.trunkBase = anchor.immutable();
			this.standBase = bestStand.immutable();
			this.climbDir = bestDir;
			BlockPos ceilingCapPos = bestStand.above(bestClimbHeight);
			boolean hasOverhangCeiling = this.mob.isSolidOrLeavesCeiling(level.getBlockState(ceilingCapPos), ceilingCapPos);
			if (bestHasLowCeiling || hasOverhangCeiling) {
				this.targetClimbY = bestStand.getY() + bestClimbHeight - this.mob.getBbHeight() + 0.05D;
			} else {
				int maxClimb = Math.min(bestClimbHeight - 1, 16);
				int minClimb = Math.min(2, maxClimb);
				int chosenH = this.mob.isBadWeather()
					? maxClimb
					: (minClimb + this.mob.getRandom().nextInt(Math.max(1, maxClimb - minClimb + 1)));
				this.targetClimbY = bestStand.getY() + chosenH + 0.30D;
			}
			return true;
		}
	}

	/**
	 * Smart, silky-smooth HollowLogBlock living & 4-face interior climbing goal for BOTH adults AND babies:
	 * - Horizontal hollow logs: enters centered, freely crawls & climbs on ALL 4 inner faces (floor, left wall sideways,
	 *   inner ceiling upside-down, right wall sideways) across connected hollow log blocks, then smoothly returns to floor and exits!
	 * - Vertical hollow logs: climbs outer bark if needed, smoothly enters top shaft, explores ALL 4 inner bark walls (N/S/E/W)
	 *   and multi-block shaft height, then smoothly crawls over the 2px rim and climbs head-first down the outer bark (ZERO teleports!).
	 */
	private static final class HollowLogHomeGoal extends Goal {
		private enum Phase {
			APPROACH_ENTRANCE,
			CLIMB_OUTSIDE_VERTICAL,
			ALIGN_AND_ENTER,
			LIVE_INSIDE,
			EXIT_LOG
		}

		private enum InnerFace {
			FLOOR,
			WALL_NEG,
			CEILING,
			WALL_POS
		}

		private final AbstractClimbingCritterEntity mob;
		private @Nullable BlockPos logPos;
		private @Nullable BlockPos entrancePos;
		private @Nullable BlockPos climbApproachPos;
		private @Nullable Direction verticalClimbDir;
		private @Nullable BlockPos activeInteriorPos;
		private Direction.Axis logAxis = Direction.Axis.X;
		private InnerFace innerFace = InnerFace.FLOOR;
		private int innerWallHeading = 1;
		private Direction verticalInnerWall = Direction.NORTH;
		private Phase phase = Phase.APPROACH_ENTRANCE;
		private int phaseTicks;
		private int restDuration;
		private int interiorActionTicks;
		private int cooldown;
		private Vec3 lastProgressPos = Vec3.ZERO;
		private int stuckTicks;

		private HollowLogHomeGoal(final AbstractClimbingCritterEntity mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!this.mob.canStartClimbing()
				|| this.mob.isClimbing()
				|| this.mob.isSmoothRimExitActive()
				|| this.mob.isInWater()
				|| this.mob.hurtTime > 0) {
				return false;
			}
			if (this.cooldown > 0) {
				this.cooldown--;
				return false;
			}
			this.cooldown = this.mob.isBadWeather() ? 20 : (40 + this.mob.getRandom().nextInt(40));

			BlockPos home = this.mob.getHomeHollowLogPos();
			if (home == null || !this.mob.isValidHollowLog(home) || this.mob.isHollowLogOccupiedByOther(home)) {
				return false;
			}
			if (!this.mob.isHollowLogSafeFromPredators(home) || home.distSqr(this.mob.blockPosition()) > 16 * 16) {
				return false;
			}
			// Babies only enter hollow logs within their 4-block parent leash radius!
			if (this.mob.isBaby()) {
				Animal parent = this.mob.findNearestAdultParent(18.0D);
				if (parent != null && Vec3.atCenterOf(home).distanceToSqr(parent.position()) > 4.2D * 4.2D) {
					return false;
				}
			}

			boolean urgentShelter = this.mob.isBadWeather() || !this.mob.level().isBrightOutside();
			if (!urgentShelter && this.mob.isOnGroundOuting()) {
				return false;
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
				// Only walk directly to the top opening if already at or above its Y level!
				// Whenever on the ground below (including a 1-block vertical hollow log!), ALWAYS climb the outer bark cleanly
				// instead of vanilla-jumping onto the thin 2px wood rim!
				boolean atTopLevel = this.mob.getY() >= entrance.getY() - 0.15D;
				boolean topReachable = atTopLevel
					&& entrance.distSqr(this.mob.blockPosition()) <= 1.20D
					&& entrance.getY() == this.mob.blockPosition().getY();
				if (atTopLevel && !topReachable) {
					Path topPath = this.mob.getNavigation().createPath(entrance, 0);
					topReachable = topPath != null && topPath.canReach();
				}
				if (!topReachable && !this.findVerticalExteriorApproach(home)) {
					return false;
				}
			} else {
				boolean directlyNear = entrance.distSqr(this.mob.blockPosition()) <= 1.20D
					&& entrance.getY() == this.mob.blockPosition().getY();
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
			for (int i = 0; i < 4; i++) {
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
				if (level.getBlockState(stand.below()).getCollisionShape(level, stand.below()).isEmpty()
					|| !level.getBlockState(stand).getCollisionShape(level, stand).isEmpty()) {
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
			if (this.logPos == null || this.entrancePos == null || this.mob.isSmoothRimExitActive()) {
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
				case APPROACH_ENTRANCE -> this.phaseTicks < 160 && this.stuckTicks < 20;
				case CLIMB_OUTSIDE_VERTICAL -> this.phaseTicks < 120 && this.stuckTicks < 16;
				case ALIGN_AND_ENTER -> this.phaseTicks < 80 && this.stuckTicks < 18;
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
			this.innerFace = InnerFace.FLOOR;
			this.innerWallHeading = this.mob.getRandom().nextBoolean() ? 1 : -1;
			this.verticalInnerWall = HORIZONTAL_DIRS[this.mob.getRandom().nextInt(HORIZONTAL_DIRS.length)];
			this.activeInteriorPos = this.logPos;
			this.lastProgressPos = this.mob.position();
			this.restDuration = this.mob.isBadWeather()
				? (200 + this.mob.getRandom().nextInt(140))
				: (140 + this.mob.getRandom().nextInt(140));
			this.mob.setHollowLogGoalActive(true);
			this.mob.setInsideHollowLog(false);
			this.navigateToApproach();
		}

		private void navigateToApproach() {
			BlockPos dest = this.climbApproachPos != null ? this.climbApproachPos : this.entrancePos;
			if (dest != null) {
				double speed = this.mob.isBadWeather() ? 1.30D : 1.12D;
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
			if (this.mob.isAntiSpinCoolingDown()) {
				this.stuckTicks = 99;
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

			if ((horizDistSq <= 0.72D && dy <= 0.75D)
				|| (this.mob.getNavigation().isDone() && horizDistSq <= 1.05D && dy <= 0.75D)) {
				this.mob.getNavigation().stop();
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.lastProgressPos = this.mob.position();
				this.phase = (this.climbApproachPos != null && this.verticalClimbDir != null)
					? Phase.CLIMB_OUTSIDE_VERTICAL
					: Phase.ALIGN_AND_ENTER;
				return;
			}

			if (this.mob.getNavigation().isDone()) {
				this.stuckTicks = 99;
			} else if (this.phaseTicks % 24 == 0) {
				this.navigateToApproach();
			}
		}

		private void tickClimbOutsideVertical() {
			if (this.verticalClimbDir == null || this.entrancePos == null || this.logPos == null) {
				this.stuckTicks = 99;
				return;
			}
			this.mob.getNavigation().stop();
			// Rise CLEAR above the 2px rim (entrancePos.y + 0.06) BEFORE gliding horizontally into the center of the shaft!
			double rimTopY = this.entrancePos.getY() + 0.06D;

			// Stage B: once feet are cleanly above the 2px rim (y >= entrancePos.y + 0.03), glide smoothly to shaft center!
			if (this.mob.getY() >= rimTopY - 0.03D) {
				double cx = this.entrancePos.getX() + 0.5D;
				double cz = this.entrancePos.getZ() + 0.5D;
				double dx = cx - this.mob.getX();
				double dz = cz - this.mob.getZ();
				double dist = Math.hypot(dx, dz);
				this.mob.setNoGravity(true);
				this.mob.setPerchedOnTrunk(true);
				this.mob.setClimbFace(null);
				if (dist <= 0.04D) {
					this.mob.clearAllClimbingState();
					this.phase = Phase.ALIGN_AND_ENTER;
					this.phaseTicks = 0;
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
					return;
				}
				double step = Math.min(0.11D, Math.max(0.055D, dist * 0.42D));
				this.mob.setDeltaMovement(
					(dx / Math.max(0.001D, dist)) * step,
					Math.max(0.0D, Mth.clamp((rimTopY - this.mob.getY()) * 0.50D, 0.0D, 0.07D)),
					(dz / Math.max(0.001D, dist)) * step
				);
				this.faceMotionSmooth(dx, dz);
				if (this.phaseTicks % 8 == 0) {
					if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.01D) {
						this.stuckTicks += 8;
					} else {
						this.stuckTicks = 0;
						this.lastProgressPos = this.mob.position();
					}
				}
				return;
			}

			// Stage A: first walk flush to the bark wall, then smoothly climb straight up with noGravity=true
			// so vanilla gravity NEVER stalls the critter at the base of the hollow log!
			boolean touchingBark = this.mob.hasAdjacentClimbableSurface(this.verticalClimbDir);
			boolean nearTopLip = this.mob.getY() >= this.entrancePos.getY() - 0.40D;
			float wallYaw = this.verticalClimbDir.toYRot();
			this.mob.setYRot(wallYaw);
			this.mob.yBodyRot = wallYaw;
			this.mob.yHeadRot = wallYaw;

			if (!touchingBark && !nearTopLip) {
				// Still stepping from standPos flush against the bark wall (normal ground walk, don't engage climb yet!)
				this.mob.setNoGravity(false);
				this.mob.setPerchedOnTrunk(false);
				this.mob.setClimbFace(null);
				double toX = (this.logPos.getX() + 0.5D) - this.mob.getX();
				double toZ = (this.logPos.getZ() + 0.5D) - this.mob.getZ();
				double len = Math.max(0.001D, Math.hypot(toX, toZ));
				this.mob.setDeltaMovement((toX / len) * 0.16D, this.mob.getDeltaMovement().y, (toZ / len) * 0.16D);
				if (this.phaseTicks > 14) {
					this.stuckTicks = 99;
				}
				return;
			}

			this.mob.setClimbFace(this.verticalClimbDir);
			this.mob.setClimbDescending(false);
			this.mob.setWallHeading(0);
			this.mob.setNoGravity(true);
			this.mob.setPerchedOnTrunk(nearTopLip);
			this.mob.resetFallDistance();
			double inward = nearTopLip ? 0.01D : 0.075D;
			double px = this.verticalClimbDir.getStepX() * inward;
			double pz = this.verticalClimbDir.getStepZ() * inward;
			if (this.verticalClimbDir.getAxis() == Direction.Axis.Z) {
				px += Mth.clamp((this.logPos.getX() + 0.5D - this.mob.getX()) * 0.25D, -0.05D, 0.05D);
			} else {
				pz += Mth.clamp((this.logPos.getZ() + 0.5D - this.mob.getZ()) * 0.25D, -0.05D, 0.05D);
			}
			this.mob.setDeltaMovement(px, Math.max(0.125D, this.mob.getTrunkClimbSpeed()), pz);

			if (this.phaseTicks % 8 == 0) {
				if (Math.abs(this.mob.getY() - this.lastProgressPos.y) < 0.05D) {
					this.stuckTicks += 8;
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

			if (this.phaseTicks % 8 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
					this.stuckTicks += 8;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}

			if (this.logAxis == Direction.Axis.Y) {
				double cx = this.logPos.getX() + 0.5D;
				double cz = this.logPos.getZ() + 0.5D;
				double targetY = this.logPos.getY() + 0.14D;
				double latErr = Math.hypot(cx - this.mob.getX(), cz - this.mob.getZ());
				if (latErr > 0.035D && this.mob.getY() >= this.entrancePos.getY() - 0.10D) {
					// Strictly center within 0.035 blocks of shaft center above the rim before descending!
					this.mob.setNoGravity(true);
					this.mob.setPerchedOnTrunk(true);
					double vx = Mth.clamp((cx - this.mob.getX()) * 0.45D, -0.10D, 0.10D);
					double vz = Mth.clamp((cz - this.mob.getZ()) * 0.45D, -0.10D, 0.10D);
					double vy = Math.max(0.0D, (this.entrancePos.getY() + 0.04D - this.mob.getY()) * 0.45D);
					this.mob.setDeltaMovement(vx, vy, vz);
					return;
				}
				this.mob.setInsideHollowLog(true);
				if (this.mob.getY() <= targetY + 0.14D) {
					this.mob.setClimbFace(this.verticalInnerWall);
					this.mob.setClimbDescending(false);
					this.mob.setWallHeading(0);
					this.mob.setPerchedOnTrunk(true);
					this.mob.setDeltaMovement(Vec3.ZERO);
					this.phase = Phase.LIVE_INSIDE;
					this.phaseTicks = 0;
					this.stuckTicks = 0;
					this.interiorActionTicks = 0;
					return;
				}
				this.mob.setClimbFace(this.verticalInnerWall);
				this.mob.setClimbDescending(true);
				this.mob.setWallHeading(0);
				this.mob.setNoGravity(true);
				this.mob.setPerchedOnTrunk(false);
				this.mob.resetFallDistance();
				double vx = Mth.clamp((cx - this.mob.getX()) * 0.40D, -0.06D, 0.06D);
				double vz = Mth.clamp((cz - this.mob.getZ()) * 0.40D, -0.06D, 0.06D);
				this.mob.setDeltaMovement(vx, -0.12D, vz);
				return;
			}

			// Horizontal hollow log: center laterally FIRST, then glide smoothly onto the 2px inner floor!
			double centerX = this.logPos.getX() + 0.5D;
			double centerZ = this.logPos.getZ() + 0.5D;
			double floorY = this.logPos.getY() + HollowLogBlock.INNER_WALL_OFFSET + 0.005D;
			boolean inLogBlock = this.mob.level().getBlockState(this.mob.blockPosition()).getBlock() instanceof HollowLogBlock;
			if (inLogBlock) {
				this.mob.setInsideHollowLog(true);
			}

			double latErr = (this.logAxis == Direction.Axis.X) ? (centerZ - this.mob.getZ()) : (centerX - this.mob.getX());
			double axisErr = (this.logAxis == Direction.Axis.X) ? (centerX - this.mob.getX()) : (centerZ - this.mob.getZ());

			this.faceMotionSmooth(centerX - this.mob.getX(), centerZ - this.mob.getZ());

			if (!inLogBlock && Math.abs(latErr) > 0.035D) {
				double corr = Mth.clamp(latErr * 0.48D, -0.11D, 0.11D);
				double vx = (this.logAxis == Direction.Axis.X) ? 0.0D : corr;
				double vz = (this.logAxis == Direction.Axis.X) ? corr : 0.0D;
				this.mob.setDeltaMovement(vx, this.mob.getDeltaMovement().y, vz);
				return;
			}

			if (Math.abs(axisErr) <= 0.16D && Math.abs(latErr) <= 0.10D) {
				this.mob.setInsideHollowLog(true);
				this.mob.setDeltaMovement(Vec3.ZERO);
				this.activeInteriorPos = this.logPos;
				this.innerFace = InnerFace.FLOOR;
				this.phase = Phase.LIVE_INSIDE;
				this.phaseTicks = 0;
				this.stuckTicks = 0;
				this.interiorActionTicks = 0;
				return;
			}

			double forward = Math.signum(axisErr) * Math.min(0.13D, Math.max(0.06D, Math.abs(axisErr) * 0.35D));
			double lateralCorr = Mth.clamp(latErr * 0.50D, -0.08D, 0.08D);
			double vx = (this.logAxis == Direction.Axis.X) ? forward : lateralCorr;
			double vz = (this.logAxis == Direction.Axis.X) ? lateralCorr : forward;

			if (this.mob.getY() < floorY && Math.abs(axisErr) <= 1.25D) {
				double liftY = Math.min(floorY, this.mob.getY() + 0.07D);
				AABB lifted = this.mob.getBoundingBox().move(0.0D, liftY - this.mob.getY(), 0.0D);
				if (this.mob.level().noCollision(this.mob, lifted)) {
					this.mob.setPos(this.mob.getX(), liftY, this.mob.getZ());
				}
			}
			this.mob.setDeltaMovement(vx, Math.min(0.0D, this.mob.getDeltaMovement().y), vz);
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
				this.tickLiveInsideVertical();
				return;
			}

			// Horizontal hollow log: freely climb & explore ALL 4 inner faces (FLOOR, WALL_NEG, CEILING, WALL_POS)
			// AND crawl smoothly across connected hollow log blocks on any of those 4 faces!
			BlockPos targetPos = this.activeInteriorPos != null ? this.activeInteriorPos : this.logPos;
			if (this.interiorActionTicks >= 55) {
				this.interiorActionTicks = 0;
				int roll = this.mob.getRandom().nextInt(10);
				if (roll < 5) {
					// Smoothly transition to an ADJACENT inner face around the 4-sided tunnel!
					this.innerFace = this.pickAdjacentInnerFace(this.innerFace);
					this.innerWallHeading = this.mob.getRandom().nextBoolean() ? 1 : -1;
				} else if (roll < 8) {
					// Crawl along the tunnel to a connected hollow log block while staying on current inner face!
					BlockPos neighbor = this.pickConnectedTunnelNeighbor(targetPos);
					if (neighbor != null) {
						this.activeInteriorPos = neighbor;
						targetPos = neighbor;
					}
				}
			}

			this.steerAlongHorizontalInnerFace(targetPos, this.innerFace);
		}

		private void tickLiveInsideVertical() {
			BlockPos targetPos = this.activeInteriorPos != null ? this.activeInteriorPos : this.logPos;
			if (targetPos == null) {
				return;
			}
			// Periodically switch smoothly among all 4 inner bark walls (N/E/S/W) or climb up/down multi-block vertical log!
			if (this.interiorActionTicks >= 55) {
				this.interiorActionTicks = 0;
				int roll = this.mob.getRandom().nextInt(10);
				if (roll < 5) {
					this.verticalInnerWall = this.mob.getRandom().nextBoolean()
						? this.verticalInnerWall.getClockWise()
						: this.verticalInnerWall.getCounterClockWise();
				} else if (roll < 8) {
					Direction upDown = this.mob.getRandom().nextBoolean() ? Direction.UP : Direction.DOWN;
					BlockPos next = targetPos.relative(upDown);
					BlockState st = this.mob.level().getBlockState(next);
					if (this.logPos != null
						&& next.distSqr(this.logPos) <= 9.0D
						&& st.getBlock() instanceof HollowLogBlock
						&& st.getValue(HollowLogBlock.AXIS) == Direction.Axis.Y
						&& !st.getValue(HollowLogBlock.WATERLOGGED)) {
						this.activeInteriorPos = next.immutable();
						targetPos = this.activeInteriorPos;
					}
				}
			}

			double halfW = this.mob.getBbWidth() * 0.5D;
			double tx = switch (this.verticalInnerWall) {
				case WEST -> targetPos.getX() + HollowLogBlock.INNER_WALL_OFFSET + halfW;
				case EAST -> targetPos.getX() + HollowLogBlock.INNER_CEIL_OFFSET - halfW;
				default -> targetPos.getX() + 0.5D;
			};
			double tz = switch (this.verticalInnerWall) {
				case NORTH -> targetPos.getZ() + HollowLogBlock.INNER_WALL_OFFSET + halfW;
				case SOUTH -> targetPos.getZ() + HollowLogBlock.INNER_CEIL_OFFSET - halfW;
				default -> targetPos.getZ() + 0.5D;
			};
			double ty = targetPos.getY() + 0.25D;

			double dx = tx - this.mob.getX();
			double dy = ty - this.mob.getY();
			double dz = tz - this.mob.getZ();

			this.mob.setClimbFace(this.verticalInnerWall);
			this.mob.setClimbDescending(dy < -0.10D);
			this.mob.setWallHeading(0);
			this.mob.setPerchedOnTrunk(true);
			this.mob.resetFallDistance();
			float wallYaw = this.verticalInnerWall.toYRot();
			this.mob.setYRot(Mth.approachDegrees(this.mob.getYRot(), wallYaw, 20.0F));
			this.mob.yBodyRot = this.mob.getYRot();
			this.mob.yHeadRot = this.mob.getYRot();

			if (dx * dx + dy * dy + dz * dz <= 0.01D) {
				this.mob.setDeltaMovement(Vec3.ZERO);
			} else {
				this.mob.setDeltaMovement(
					Mth.clamp(dx * 0.30D, -0.07D, 0.07D),
					Mth.clamp(dy * 0.30D, -0.09D, 0.09D),
					Mth.clamp(dz * 0.30D, -0.07D, 0.07D)
				);
			}
		}

		private InnerFace pickAdjacentInnerFace(final InnerFace current) {
			boolean cw = this.mob.getRandom().nextBoolean();
			return switch (current) {
				case FLOOR -> cw ? InnerFace.WALL_NEG : InnerFace.WALL_POS;
				case WALL_NEG -> cw ? InnerFace.CEILING : InnerFace.FLOOR;
				case CEILING -> cw ? InnerFace.WALL_POS : InnerFace.WALL_NEG;
				case WALL_POS -> cw ? InnerFace.FLOOR : InnerFace.CEILING;
			};
		}

		private void steerAlongHorizontalInnerFace(final BlockPos targetPos, final InnerFace face) {
			double halfW = this.mob.getBbWidth() * 0.5D;
			double bbH = this.mob.getBbHeight();

			double targetAxis = (this.logAxis == Direction.Axis.X) ? (targetPos.getX() + 0.5D) : (targetPos.getZ() + 0.5D);
			double targetLatBase = (this.logAxis == Direction.Axis.X) ? targetPos.getZ() : targetPos.getX();
			double targetLat = switch (face) {
				case FLOOR, CEILING -> targetLatBase + 0.5D;
				case WALL_NEG -> targetLatBase + HollowLogBlock.INNER_WALL_OFFSET + halfW;
				case WALL_POS -> targetLatBase + HollowLogBlock.INNER_CEIL_OFFSET - halfW;
			};
			double targetY = switch (face) {
				case FLOOR -> targetPos.getY() + HollowLogBlock.INNER_WALL_OFFSET + 0.005D;
				case CEILING -> targetPos.getY() + HollowLogBlock.INNER_CEIL_OFFSET - bbH - 0.005D;
				case WALL_NEG, WALL_POS -> targetPos.getY() + 0.50D - bbH * 0.5D;
			};

			double curAxis = (this.logAxis == Direction.Axis.X) ? this.mob.getX() : this.mob.getZ();
			double curLat = (this.logAxis == Direction.Axis.X) ? this.mob.getZ() : this.mob.getX();
			double axisErr = targetAxis - curAxis;
			double latErr = targetLat - curLat;
			double yErr = targetY - this.mob.getY();

			Direction climbFace = switch (face) {
				case FLOOR -> null;
				case CEILING -> Direction.UP;
				case WALL_NEG -> (this.logAxis == Direction.Axis.X) ? Direction.NORTH : Direction.WEST;
				case WALL_POS -> (this.logAxis == Direction.Axis.X) ? Direction.SOUTH : Direction.EAST;
			};

			if (climbFace == null) {
				this.mob.clearAllClimbingState();
			} else if (climbFace == Direction.UP) {
				this.mob.setClimbFace(Direction.UP);
				this.mob.setClimbDescending(false);
				this.mob.setWallHeading(0);
				this.mob.setPerchedOnTrunk(true);
				this.mob.resetFallDistance();
			} else {
				this.mob.setClimbFace(climbFace);
				this.mob.setClimbDescending(false);
				// Compute exact sideways +/-90 deg heading along the inner wall matching travel direction!
				if (Math.abs(axisErr) > 0.14D) {
					double sign = Math.signum(axisErr);
					// Tangent +1 direction for each face: NORTH -> +X, SOUTH -> -X, EAST -> +Z, WEST -> -Z
					this.innerWallHeading = switch (climbFace) {
						case NORTH, EAST -> sign >= 0.0D ? 1 : -1;
						case SOUTH, WEST -> sign >= 0.0D ? -1 : 1;
						default -> 1;
					};
				}
				this.mob.setWallHeading(this.innerWallHeading);
				this.mob.setPerchedOnTrunk(true);
				this.mob.resetFallDistance();
			}

			// Rest completely still once smoothly aligned (zero micro-jitter / zero spinning!)
			if (Math.abs(axisErr) <= 0.12D && Math.abs(latErr) <= 0.04D && (face == InnerFace.FLOOR || Math.abs(yErr) <= 0.04D)) {
				this.mob.setDeltaMovement(0.0D, face == InnerFace.FLOOR ? this.mob.getDeltaMovement().y * 0.35D : 0.0D, 0.0D);
				return;
			}

			double forward = Math.abs(axisErr) > 0.12D
				? Math.signum(axisErr) * Math.min(0.085D, Math.abs(axisErr) * 0.28D)
				: 0.0D;
			double latMove = Mth.clamp(latErr * 0.36D, -0.075D, 0.075D);
			double vx = (this.logAxis == Direction.Axis.X) ? forward : latMove;
			double vz = (this.logAxis == Direction.Axis.X) ? latMove : forward;
			double vy = (face == InnerFace.FLOOR)
				? this.mob.getDeltaMovement().y * 0.35D
				: Mth.clamp(yErr * 0.34D, -0.075D, 0.075D);

			this.mob.setDeltaMovement(vx, vy, vz);
			if (Math.abs(forward) > 0.02D && (face == InnerFace.FLOOR || face == InnerFace.CEILING)) {
				this.faceMotionSmooth(this.logAxis == Direction.Axis.X ? forward : 0.0D, this.logAxis == Direction.Axis.Z ? forward : 0.0D);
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
			this.innerFace = InnerFace.FLOOR;
			this.mob.setWallHeading(0);
			this.mob.setPerchedOnTrunk(false);
			this.mob.setNoGravity(false);
			if (this.logAxis != Direction.Axis.Y) {
				this.mob.setClimbFace(null);
			}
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

			if (this.phaseTicks % 8 == 0) {
				if (this.mob.position().distanceToSqr(this.lastProgressPos) < 0.015D) {
					this.stuckTicks += 8;
				} else {
					this.stuckTicks = 0;
					this.lastProgressPos = this.mob.position();
				}
			}

			if (this.logAxis == Direction.Axis.Y) {
				BlockPos topLog = this.entrancePos.below();
				if (this.mob.getY() >= topLog.getY() + 0.78D) {
					// Smooth non-jerky crawl over the 2px rim & head-first descent down outer bark!
					this.mob.startSmoothVerticalRimExit(topLog);
					this.logPos = null;
					return;
				}
				this.mob.setClimbFace(this.verticalInnerWall);
				this.mob.setClimbDescending(false);
				this.mob.setWallHeading(0);
				this.mob.setPerchedOnTrunk(false);
				this.mob.setNoGravity(true);
				this.mob.resetFallDistance();
				double vx = Mth.clamp((this.logPos.getX() + 0.5D - this.mob.getX()) * 0.35D, -0.07D, 0.07D);
				double vz = Mth.clamp((this.logPos.getZ() + 0.5D - this.mob.getZ()) * 0.35D, -0.07D, 0.07D);
				this.mob.setDeltaMovement(vx, Math.max(0.14D, this.mob.getTrunkClimbSpeed()), vz);
				return;
			}

			// Horizontal exit: align dead-center (latErr <= 0.035) before pushing out so shoulders NEVER snag on the 2px rim!
			this.mob.clearAllClimbingState();
			double exitX = this.entrancePos.getX() + 0.5D;
			double exitZ = this.entrancePos.getZ() + 0.5D;
			double latErr = (this.logAxis == Direction.Axis.X) ? (exitZ - this.mob.getZ()) : (exitX - this.mob.getX());
			double axisErr = (this.logAxis == Direction.Axis.X) ? (exitX - this.mob.getX()) : (exitZ - this.mob.getZ());

			boolean outOfLog = !(this.mob.level().getBlockState(this.mob.blockPosition()).getBlock() instanceof HollowLogBlock);
			if (outOfLog && Math.abs(axisErr) <= 0.32D) {
				this.mob.setInsideHollowLog(false);
				this.logPos = null;
				return;
			}

			double forward = Math.abs(latErr) > 0.05D ? 0.0D : Math.signum(axisErr) * 0.14D;
			double lateralCorr = Mth.clamp(latErr * 0.52D, -0.09D, 0.09D);
			double vx = (this.logAxis == Direction.Axis.X) ? forward : lateralCorr;
			double vz = (this.logAxis == Direction.Axis.X) ? lateralCorr : forward;
			this.mob.setDeltaMovement(vx, Math.min(0.0D, this.mob.getDeltaMovement().y), vz);
			if (Math.abs(forward) > 0.01D) {
				this.faceMotionSmooth(this.logAxis == Direction.Axis.X ? forward : 0.0D, this.logAxis == Direction.Axis.Z ? forward : 0.0D);
			}
		}

		private void faceMotionSmooth(final double vx, final double vz) {
			if (vx * vx + vz * vz > 1.0E-4D) {
				float targetYaw = (float) (Mth.atan2(vz, vx) * Mth.RAD_TO_DEG) - 90.0F;
				float nextYaw = Mth.approachDegrees(this.mob.getYRot(), targetYaw, 18.0F);
				this.mob.setYRot(nextYaw);
				this.mob.yBodyRot = nextYaw;
				this.mob.yHeadRot = nextYaw;
			}
		}

		@Override
		public void stop() {
			if ((this.phase == Phase.APPROACH_ENTRANCE || this.phase == Phase.CLIMB_OUTSIDE_VERTICAL || this.phase == Phase.ALIGN_AND_ENTER)
				&& this.stuckTicks >= 16
				&& this.logPos != null) {
				this.mob.markHollowLogTemporarilyUnreachable(this.logPos, 240L);
			}
			this.mob.setHollowLogGoalActive(false);
			if (!this.mob.isSmoothRimExitActive()) {
				this.mob.clearAllClimbingState();
			}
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
			this.cooldown = this.mob.isBadWeather() ? 20 : (100 + this.mob.getRandom().nextInt(120));
		}
	}
}
