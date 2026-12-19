package com.okoro4ok.ir.world.level.levelgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.registry.ModWorldgen;
import com.okoro4ok.ir.world.level.block.RubberSapLogBlock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/**
 * Replaces a configurable portion of rubber tree trunk logs with outward-facing directional resinous sap logs.
 */
public class RubberSapTreeDecorator extends TreeDecorator {
	public static final MapCodec<RubberSapTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(
		instance -> instance.group(
			Codec.floatRange(0.0F, 1.0F).optionalFieldOf("probability", 0.25F).forGetter(decorator -> decorator.probability),
			Codec.intRange(0, 64).optionalFieldOf("min_count", 1).forGetter(decorator -> decorator.minCount),
			Codec.intRange(0, 64).optionalFieldOf("max_count", 64).forGetter(decorator -> decorator.maxCount)
		).apply(instance, RubberSapTreeDecorator::new)
	);

	private final float probability;
	private final int minCount;
	private final int maxCount;

	public RubberSapTreeDecorator(final float probability, final int minCount, final int maxCount) {
		this.probability = probability;
		this.minCount = minCount;
		this.maxCount = maxCount;
	}

	@Override
	protected TreeDecoratorType<?> type() {
		return ModWorldgen.RUBBER_SAP_DECORATOR;
	}

	@Override
	public void place(final Context context) {
		var logs = context.logs();
		if (logs.size() < 2) {
			return;
		}

		Set<BlockPos> logSet = new HashSet<>(logs);
		int maxY = Integer.MIN_VALUE;
		for (BlockPos pos : logs) {
			if (pos.getY() > maxY) {
				maxY = pos.getY();
			}
		}

		List<BlockPos> candidates = new ArrayList<>();
		for (BlockPos pos : logs) {
			boolean verticalTrunk = context.checkBlock(
				pos,
				state -> state.getOptionalValue(RotatedPillarBlock.AXIS).orElse(Direction.Axis.Z) == Direction.Axis.Y
			);
			if (verticalTrunk && pos.getY() < maxY && !outwardDirections(pos, logSet).isEmpty()) {
				candidates.add(pos);
			}
		}

		if (candidates.isEmpty()) {
			return;
		}

		RandomSource random = context.random();
		shuffle(candidates, random);

		int targetMin = Math.min(this.minCount, candidates.size());
		int targetMax = Math.min(Math.max(targetMin, this.maxCount), candidates.size());

		List<BlockPos> selected = new ArrayList<>();
		List<BlockPos> remaining = new ArrayList<>();
		for (BlockPos pos : candidates) {
			if (selected.size() < targetMax && random.nextFloat() < this.probability) {
				selected.add(pos);
			} else {
				remaining.add(pos);
			}
		}

		int remainingIndex = 0;
		while (selected.size() < targetMin && remainingIndex < remaining.size()) {
			selected.add(remaining.get(remainingIndex++));
		}

		for (BlockPos pos : selected) {
			List<Direction> outward = outwardDirections(pos, logSet);
			placeSapLog(context, pos, outward, random);
		}
	}

	private static List<Direction> outwardDirections(final BlockPos pos, final Set<BlockPos> logSet) {
		List<Direction> directions = new ArrayList<>(4);
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			if (!logSet.contains(pos.relative(direction))) {
				directions.add(direction);
			}
		}
		return directions;
	}

	private static void shuffle(final List<BlockPos> list, final RandomSource random) {
		for (int i = list.size() - 1; i > 0; i--) {
			int j = random.nextInt(i + 1);
			BlockPos swap = list.get(i);
			list.set(i, list.get(j));
			list.set(j, swap);
		}
	}

	private static void placeSapLog(
		final Context context,
		final BlockPos pos,
		final List<Direction> outwardDirections,
		final RandomSource random
	) {
		Direction facing = outwardDirections.get(random.nextInt(outwardDirections.size()));
		int variant = 1 + random.nextInt(4);
		BlockState sapState = ModBlocks.RUBBER_LOG_SAP.defaultBlockState()
			.setValue(RubberSapLogBlock.FACING, facing)
			.setValue(RubberSapLogBlock.VARIANT, variant);
		context.setBlock(pos, sapState);
	}
}
