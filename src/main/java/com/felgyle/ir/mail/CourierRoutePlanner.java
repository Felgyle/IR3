package com.felgyle.ir.mail;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Lightweight 3D obstacle- and hazard-avoiding flight pathfinder for live mail couriers
 * (Pigeons, Charred Pigeons, and Courier Bats) flying between mailboxes inside the loaded simulation area.
 */
public final class CourierRoutePlanner {
	private static final int MAX_ITERATIONS = 1800;
	private static final int[][] DIRS = {
		{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
		{0, 1, 0}, {0, -1, 0},
		{1, 0, 1}, {1, 0, -1}, {-1, 0, 1}, {-1, 0, -1},
		{1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1}
	};

	private CourierRoutePlanner() {
	}

	private record Node(BlockPos pos, double g, double f) {
	}

	public static boolean isHazardous(final ServerLevel level, final BlockPos pos, final boolean fireImmune) {
		if (!level.isLoaded(pos)) {
			return true;
		}
		BlockState state = level.getBlockState(pos);
		Block block = state.getBlock();
		if (!fireImmune) {
			if (block == Blocks.LAVA || block == Blocks.FIRE || block == Blocks.SOUL_FIRE
				|| block == Blocks.CAMPFIRE || block == Blocks.SOUL_CAMPFIRE || block == Blocks.MAGMA_BLOCK) {
				return true;
			}
		}
		return block == Blocks.CACTUS
			|| block == Blocks.SWEET_BERRY_BUSH
			|| block == Blocks.WITHER_ROSE
			|| block == Blocks.COBWEB
			|| block == Blocks.POWDER_SNOW
			|| block == Blocks.POINTED_DRIPSTONE;
	}

	public static boolean isFlyable(final ServerLevel level, final BlockPos pos, final boolean fireImmune) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		if (isHazardous(level, pos, fireImmune)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		if (!state.getCollisionShape(level, pos).isEmpty()) {
			return false;
		}
		// Avoid diving straight into water when flying
		if (state.getBlock() == Blocks.WATER && !state.getFluidState().isEmpty()) {
			return false;
		}
		return true;
	}

	public static List<Vec3> computeRoute(
		final ServerLevel level,
		final BlockPos originMailbox,
		final BlockPos targetMailbox,
		final boolean fireImmune
	) {
		BlockPos start = originMailbox.above();
		BlockPos goal = targetMailbox.above();
		double directDist = start.distToCenterSqr(Vec3.atCenterOf(goal));
		if (directDist <= 2.25D) {
			return List.of(perchPoint(targetMailbox));
		}

		// For very long loaded distances (> 72 blocks), return an empty list so the courier uses
		// dynamic local obstacle- & hazard-avoiding steering without spending CPU on a huge A* grid.
		if (directDist > 72.0D * 72.0D) {
			return List.of();
		}

		PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::f));
		Map<BlockPos, Double> gScore = new HashMap<>();
		Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
		Set<BlockPos> closed = new HashSet<>();

		double startH = heuristic(start, goal);
		open.add(new Node(start, 0.0D, startH));
		gScore.put(start, 0.0D);

		BlockPos bestNode = start;
		double bestH = startH;
		int minAllowedY = Math.min(start.getY(), goal.getY()) - 4;
		int maxAllowedY = Math.min(level.getMaxY() - 2, Math.max(start.getY(), goal.getY()) + 28);

		int iterations = 0;
		while (!open.isEmpty() && iterations++ < MAX_ITERATIONS) {
			Node cur = open.poll();
			if (!closed.add(cur.pos())) {
				continue;
			}
			if (cur.pos().equals(goal)) {
				return smoothPath(level, reconstruct(cameFrom, goal, targetMailbox), fireImmune);
			}
			double curH = heuristic(cur.pos(), goal);
			if (curH < bestH) {
				bestH = curH;
				bestNode = cur.pos();
			}

			for (int[] d : DIRS) {
				BlockPos next = cur.pos().offset(d[0], d[1], d[2]);
				if (next.getY() < minAllowedY || next.getY() > maxAllowedY || closed.contains(next)) {
					continue;
				}
				if (!next.equals(goal) && !isFlyable(level, next, fireImmune)) {
					continue;
				}
				// Diagonal corner-cut check
				if (d[0] != 0 && d[2] != 0) {
					if (!isFlyable(level, cur.pos().offset(d[0], 0, 0), fireImmune)
						|| !isFlyable(level, cur.pos().offset(0, 0, d[2]), fireImmune)) {
						continue;
					}
				}
				double stepCost = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
				// Extra penalty right above lava/fire/cactus so couriers fly safely higher
				if (!fireImmune && isHazardous(level, next.below(), false)) {
					stepCost += 6.0D;
				}
				// Slight preference for cruising 1..4 blocks higher over walls/fences
				if (d[1] > 0 && cur.pos().getY() <= Math.max(start.getY(), goal.getY()) + 3) {
					stepCost -= 0.08D;
				}
				double tentativeG = cur.g() + stepCost;
				Double existing = gScore.get(next);
				if (existing == null || tentativeG < existing) {
					gScore.put(next, tentativeG);
					cameFrom.put(next, cur.pos());
					open.add(new Node(next, tentativeG, tentativeG + heuristic(next, goal)));
				}
			}
		}

		// Partial route fallback if obstacle maze exceeded cap
		if (!bestNode.equals(start)) {
			List<Vec3> partial = new ArrayList<>(smoothPath(level, reconstruct(cameFrom, bestNode, bestNode), fireImmune));
			partial.add(perchPoint(targetMailbox));
			return partial;
		}
		return List.of();
	}

	/**
	 * Computes a safe obstacle- & hazard-avoiding steering vector toward {@code target}
	 * (used both between waypoints and as a fallback for very long loaded distances).
	 */
	public static Vec3 steerSafely(
		final ServerLevel level,
		final Vec3 currentPos,
		final Vec3 target,
		final double speed,
		final boolean fireImmune
	) {
		Vec3 delta = target.subtract(currentPos);
		double dist = delta.length();
		if (dist < 0.001D) {
			return Vec3.ZERO;
		}
		Vec3 dir = delta.scale(1.0D / dist);
		BlockPos ahead = BlockPos.containing(currentPos.add(dir.scale(Math.min(1.35D, dist))));
		if (isFlyable(level, ahead, fireImmune) && (fireImmune || !isHazardous(level, ahead.below(), false))) {
			return dir.scale(Math.min(speed, dist));
		}

		// Try candidate escape directions: slightly left, right, up, up-left, up-right
		Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
		Vec3 right = new Vec3(-dir.z, 0.0D, dir.x);
		if (right.lengthSqr() > 0.0001D) {
			right = right.normalize();
		}
		Vec3[] candidates = {
			dir.add(up.scale(1.1D)).normalize(),
			up,
			dir.add(right.scale(1.15D)).normalize(),
			dir.add(right.scale(-1.15D)).normalize(),
			dir.add(up.scale(0.8D)).add(right.scale(0.8D)).normalize(),
			dir.add(up.scale(0.8D)).add(right.scale(-0.8D)).normalize(),
			right,
			right.scale(-1.0D)
		};
		for (Vec3 cand : candidates) {
			BlockPos probe = BlockPos.containing(currentPos.add(cand.scale(1.15D)));
			if (isFlyable(level, probe, fireImmune)) {
				return cand.scale(speed);
			}
		}
		// Last resort: gently rise over obstacle
		return new Vec3(dir.x * 0.35D, speed, dir.z * 0.35D);
	}

	public static Vec3 perchPoint(final BlockPos mailboxPos) {
		return new Vec3(mailboxPos.getX() + 0.5D, mailboxPos.getY() + 1.08D, mailboxPos.getZ() + 0.5D);
	}

	/**
	 * Finds a safe non-colliding perch point adjacent to a mailbox so couriers never land inside walls or ceilings.
	 */
	public static Vec3 findSafePerchPoint(final ServerLevel level, final BlockPos mailboxPos, final double topOffset) {
		BlockPos above = mailboxPos.above();
		if (level.isLoaded(above) && level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
			return new Vec3(mailboxPos.getX() + 0.5D, mailboxPos.getY() + topOffset, mailboxPos.getZ() + 0.5D);
		}
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos nb = mailboxPos.relative(dir);
			if (level.isLoaded(nb) && level.getBlockState(nb).getCollisionShape(level, nb).isEmpty()) {
				return new Vec3(nb.getX() + 0.5D, nb.getY() + 0.35D, nb.getZ() + 0.5D);
			}
		}
		BlockPos below = mailboxPos.below();
		if (level.isLoaded(below) && level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
			return new Vec3(below.getX() + 0.5D, below.getY() + 0.35D, below.getZ() + 0.5D);
		}
		return new Vec3(mailboxPos.getX() + 0.5D, mailboxPos.getY() + topOffset, mailboxPos.getZ() + 0.5D);
	}

	private static double heuristic(final BlockPos a, final BlockPos b) {
		int dx = a.getX() - b.getX();
		int dy = a.getY() - b.getY();
		int dz = a.getZ() - b.getZ();
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private static List<Vec3> reconstruct(final Map<BlockPos, BlockPos> cameFrom, final BlockPos end, final BlockPos targetMailbox) {
		List<Vec3> path = new ArrayList<>();
		BlockPos cur = end;
		while (cur != null) {
			path.add(new Vec3(cur.getX() + 0.5D, cur.getY() + 0.35D, cur.getZ() + 0.5D));
			cur = cameFrom.get(cur);
		}
		Collections.reverse(path);
		if (!path.isEmpty()) {
			path.set(path.size() - 1, perchPoint(targetMailbox));
		}
		return path;
	}

	private static List<Vec3> smoothPath(final ServerLevel level, final List<Vec3> raw, final boolean fireImmune) {
		if (raw.size() <= 2) {
			return raw;
		}
		List<Vec3> smoothed = new ArrayList<>();
		int idx = 0;
		smoothed.add(raw.get(0));
		while (idx < raw.size() - 1) {
			int farthest = idx + 1;
			for (int probe = Math.min(raw.size() - 1, idx + 8); probe > idx + 1; probe--) {
				if (hasClearLine(level, raw.get(idx), raw.get(probe), fireImmune)) {
					farthest = probe;
					break;
				}
			}
			smoothed.add(raw.get(farthest));
			idx = farthest;
		}
		return smoothed;
	}

	private static boolean hasClearLine(final ServerLevel level, final Vec3 from, final Vec3 to, final boolean fireImmune) {
		double dist = from.distanceTo(to);
		int steps = Math.max(1, (int) Math.ceil(dist * 2.0D));
		for (int i = 1; i < steps; i++) {
			Vec3 sample = from.lerp(to, (double) i / steps);
			BlockPos bp = BlockPos.containing(sample);
			if (!isFlyable(level, bp, fireImmune)) {
				return false;
			}
		}
		return true;
	}
}
