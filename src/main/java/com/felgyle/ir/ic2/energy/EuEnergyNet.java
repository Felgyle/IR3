package com.felgyle.ir.ic2.energy;

import com.felgyle.ir.ic2.Ic2Sounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Classic IC2 EU packet router:
 * - Finds lowest-loss cable paths from an emitting source to all reachable sinks (Dijkstra).
 * - Enforces cable voltage limits (melts overloaded cables) and machine tier limits (explodes over-volted machines).
 * - Applies classic per-block EU cable loss and notifies traversed cables (Detector, EU-Reader, bare-wire shock).
 */
public final class EuEnergyNet {
	private static final int MAX_VISITED_NODES = 1024;

	private record PathNode(BlockPos pos, double loss, List<BlockPos> cablePath) {
	}

	private record SinkTarget(BlockPos pos, Direction hitSide, IEuSink sink, double loss, List<BlockPos> cablePath) {
	}

	private EuEnergyNet() {
	}

	/**
	 * Emits up to {@code availableEu} in packets of size {@code packetSize} from {@code sourcePos}.
	 * Returns total EU consumed from the source.
	 */
	public static int emitEu(
		final ServerLevel level,
		final BlockPos sourcePos,
		final IEuSource source,
		final int packetSize,
		final int availableEu
	) {
		if (availableEu <= 0 || packetSize <= 0) {
			return 0;
		}
		int maxToEmit = Math.min(availableEu, packetSize);

		// Dijkstra over connected cables to discover all reachable demanding sinks at minimal cable loss
		Map<BlockPos, Double> bestLoss = new HashMap<>();
		PriorityQueue<PathNode> queue = new PriorityQueue<>(Comparator.comparingDouble(PathNode::loss));
		List<SinkTarget> sinks = new ArrayList<>();
		Map<BlockPos, SinkTarget> sinkByPos = new HashMap<>();

		bestLoss.put(sourcePos, 0.0D);

		for (Direction dir : Direction.values()) {
			if (!source.emitsEuTo(dir)) {
				continue;
			}
			BlockPos nextPos = sourcePos.relative(dir);
			if (!level.isLoaded(nextPos)) {
				continue;
			}
			BlockEntity be = level.getBlockEntity(nextPos);
			Direction incoming = dir.getOpposite();
			if (be instanceof IEuSink sink && sink.acceptsEuFrom(incoming)) {
				if (sink.getDemandedEu() > 0) {
					SinkTarget target = new SinkTarget(nextPos, incoming, sink, 0.0D, List.of());
					sinkByPos.put(nextPos, target);
				}
			}
			if (be instanceof IEuConductor cable && cable.canConnectEu(incoming) && cable.isConducting()) {
				double loss = cable.getEuLossPerBlock();
				if (loss < bestLoss.getOrDefault(nextPos, Double.MAX_VALUE)) {
					bestLoss.put(nextPos, loss);
					List<BlockPos> path = new ArrayList<>(1);
					path.add(nextPos);
					queue.add(new PathNode(nextPos, loss, path));
				}
			}
		}

		int visited = 0;
		while (!queue.isEmpty() && visited < MAX_VISITED_NODES) {
			PathNode cur = queue.poll();
			if (cur.loss() > bestLoss.getOrDefault(cur.pos(), Double.MAX_VALUE) + 1.0E-6) {
				continue;
			}
			visited++;
			BlockEntity curBe = level.getBlockEntity(cur.pos());
			if (!(curBe instanceof IEuConductor curCable) || !curCable.isConducting()) {
				continue;
			}

			for (Direction dir : Direction.values()) {
				if (!curCable.canConnectEu(dir)) {
					continue;
				}
				BlockPos nextPos = cur.pos().relative(dir);
				if (nextPos.equals(sourcePos) || !level.isLoaded(nextPos)) {
					continue;
				}
				BlockEntity nextBe = level.getBlockEntity(nextPos);
				Direction incoming = dir.getOpposite();
				if (nextBe instanceof IEuSink sink && sink.acceptsEuFrom(incoming)) {
					if (sink.getDemandedEu() > 0) {
						SinkTarget existing = sinkByPos.get(nextPos);
						if (existing == null || cur.loss() < existing.loss()) {
							sinkByPos.put(nextPos, new SinkTarget(nextPos, incoming, sink, cur.loss(), cur.cablePath()));
						}
					}
				}
				if (nextBe instanceof IEuConductor nextCable && nextCable.canConnectEu(incoming) && nextCable.isConducting()) {
					double nextLoss = cur.loss() + nextCable.getEuLossPerBlock();
					if (nextLoss < maxToEmit && nextLoss + 1.0E-6 < bestLoss.getOrDefault(nextPos, Double.MAX_VALUE)) {
						bestLoss.put(nextPos, nextLoss);
						List<BlockPos> nextPath = new ArrayList<>(cur.cablePath().size() + 1);
						nextPath.addAll(cur.cablePath());
						nextPath.add(nextPos);
						queue.add(new PathNode(nextPos, nextLoss, nextPath));
					}
				}
			}
		}

		if (sinkByPos.isEmpty()) {
			return 0;
		}
		sinks.addAll(sinkByPos.values());
		sinks.sort(Comparator.comparingDouble(SinkTarget::loss));

		int remaining = maxToEmit;
		int totalDrawn = 0;

		for (SinkTarget target : sinks) {
			if (remaining <= 0) {
				break;
			}
			// Check every cable along this path for voltage overload first!
			boolean melted = false;
			for (BlockPos cablePos : target.cablePath()) {
				BlockEntity cbe = level.getBlockEntity(cablePos);
				if (cbe instanceof IEuConductor cable && packetSize > cable.getMaxPacket()) {
					cable.onCableOverload(packetSize);
					melted = true;
					break;
				}
			}
			if (melted) {
				continue;
			}

			int lossInt = (int) Math.floor(target.loss());
			int deliverable = remaining - lossInt;
			if (deliverable <= 0) {
				continue;
			}

			// Classic IC2 machine voltage explosion when packet exceeds sink's max input packet!
			if (packetSize > target.sink().getMaxInputPacket()) {
				explodeOverloadedMachine(level, target.pos(), packetSize);
				continue;
			}

			int demand = target.sink().getDemandedEu();
			if (demand <= 0) {
				continue;
			}
			int toInject = Math.min(deliverable, demand);
			int accepted = target.sink().injectEu(target.hitSide(), toInject, packetSize);
			if (accepted > 0) {
				int drawn = Math.min(remaining, accepted + lossInt);
				remaining -= drawn;
				totalDrawn += drawn;
				for (BlockPos cablePos : target.cablePath()) {
					BlockEntity cbe = level.getBlockEntity(cablePos);
					if (cbe instanceof IEuConductor cable) {
						cable.onEuPassed(accepted, packetSize);
					}
				}
			}
		}

		return totalDrawn;
	}

	public static void explodeOverloadedMachine(final ServerLevel level, final BlockPos pos, final int packetVoltage) {
		level.playSound(null, pos, Ic2Sounds.OVERLOAD, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.sendParticles(
			ParticleTypes.LARGE_SMOKE,
			pos.getX() + 0.5,
			pos.getY() + 0.5,
			pos.getZ() + 0.5,
			16,
			0.4,
			0.4,
			0.4,
			0.05
		);
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		float power = packetVoltage >= EuTier.HV.maxPacket() ? 3.0F : 2.0F;
		level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, power, Level.ExplosionInteraction.BLOCK);
	}
}
