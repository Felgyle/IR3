package com.okoro4ok.ir.world.level.levelgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.okoro4ok.ir.registry.ModWorldgen;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

/**
 * Generates sequoia-inspired tropical-coniferous trunks with tiered horizontal branches for
 * single (1x1), medium diagonal (1+1), and mega (2x2) rubber trees.
 */
public class RubberSequoiaTrunkPlacer extends TrunkPlacer {
	public static final MapCodec<RubberSequoiaTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(
		instance -> trunkPlacerParts(instance).and(
			Codec.STRING.optionalFieldOf("shape", "single").forGetter(placer -> placer.shape)
		).apply(instance, RubberSequoiaTrunkPlacer::new)
	);

	private final String shape;

	public RubberSequoiaTrunkPlacer(
		final int baseHeight,
		final int heightRandA,
		final int heightRandB,
		final String shape
	) {
		super(baseHeight, heightRandA, heightRandB);
		this.shape = shape;
	}

	@Override
	protected TrunkPlacerType<?> type() {
		return ModWorldgen.RUBBER_SEQUOIA_TRUNK_PLACER;
	}

	@Override
	public List<FoliagePlacer.FoliageAttachment> placeTrunk(
		final WorldGenLevel level,
		final BiConsumer<BlockPos, BlockState> blockSetter,
		final RandomSource random,
		final int treeHeight,
		final BlockPos origin,
		final TreeFeature tree
	) {
		return switch (this.shape) {
			case "diagonal_nw_se" -> this.placeDiagonalTrunk(level, blockSetter, random, treeHeight, origin, tree, true);
			case "diagonal_ne_sw" -> this.placeDiagonalTrunk(level, blockSetter, random, treeHeight, origin, tree, false);
			case "mega_spruce" -> this.placeMegaTrunk(level, blockSetter, random, treeHeight, origin, tree, false);
			case "mega_pine" -> this.placeMegaTrunk(level, blockSetter, random, treeHeight, origin, tree, true);
			default -> this.placeSingleTrunk(level, blockSetter, random, treeHeight, origin, tree);
		};
	}

	private List<FoliagePlacer.FoliageAttachment> placeSingleTrunk(
		final WorldGenLevel level,
		final BiConsumer<BlockPos, BlockState> blockSetter,
		final RandomSource random,
		final int treeHeight,
		final BlockPos origin,
		final TreeFeature tree
	) {
		placeBelowTrunkBlock(level, blockSetter, random, origin.below(), tree);
		for (int y = 0; y < treeHeight; y++) {
			this.placeLog(level, blockSetter, random, origin.above(y), tree);
		}

		List<FoliagePlacer.FoliageAttachment> attachments = new ArrayList<>();
		int branchStart = Math.max(3, treeHeight / 3);
		int branchEnd = Math.max(branchStart + 1, treeHeight - 3);
		Direction[] dirs = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);
		int dirIndex = random.nextInt(dirs.length);

		for (int y = branchStart; y <= branchEnd; y += 2) {
			if (random.nextFloat() < 0.85F) {
				Direction dir = dirs[dirIndex % dirs.length];
				dirIndex += 1 + random.nextInt(2);
				int length = (y <= treeHeight - 5 && random.nextBoolean()) ? 2 : 1;
				this.placeBranch(level, blockSetter, random, origin.above(y), dir, length, length >= 2, tree, attachments);
			}
		}

		attachments.add(new FoliagePlacer.FoliageAttachment(origin.above(treeHeight - 1), 0, 0, 1, 1));
		return attachments;
	}

	private List<FoliagePlacer.FoliageAttachment> placeDiagonalTrunk(
		final WorldGenLevel level,
		final BiConsumer<BlockPos, BlockState> blockSetter,
		final RandomSource random,
		final int treeHeight,
		final BlockPos origin,
		final TreeFeature tree,
		final boolean nwSe
	) {
		// NW-SE uses (0,0) and (1,1); NE-SW uses (1,0) and (0,1)
		BlockPos posA = nwSe ? origin : origin.offset(1, 0, 0);
		BlockPos posB = nwSe ? origin.offset(1, 0, 1) : origin.offset(0, 0, 1);
		boolean swapMain = random.nextBoolean();
		BlockPos mainBase = swapMain ? posB : posA;
		BlockPos sideBase = swapMain ? posA : posB;

		placeBelowTrunkBlock(level, blockSetter, random, mainBase.below(), tree);
		placeBelowTrunkBlock(level, blockSetter, random, sideBase.below(), tree);

		for (int y = 0; y < treeHeight; y++) {
			this.placeLog(level, blockSetter, random, mainBase.above(y), tree);
		}

		// Secondary diagonal partner trunk rises partway, forks outward into a lower canopy shoulder
		int sideHeight = 5 + random.nextInt(4);
		for (int y = 0; y < sideHeight; y++) {
			this.placeLog(level, blockSetter, random, sideBase.above(y), tree);
		}

		List<FoliagePlacer.FoliageAttachment> attachments = new ArrayList<>();
		int stepX = Integer.compare(sideBase.getX(), mainBase.getX());
		int stepZ = Integer.compare(sideBase.getZ(), mainBase.getZ());
		Direction sideOutX = stepX > 0 ? Direction.EAST : Direction.WEST;
		Direction sideOutZ = stepZ > 0 ? Direction.SOUTH : Direction.NORTH;
		Direction shoulderDir = random.nextBoolean() ? sideOutX : sideOutZ;

		BlockPos shoulderTop = sideBase.above(sideHeight - 1);
		BlockPos shoulderEnd = shoulderTop.relative(shoulderDir);
		this.placeLog(
			level,
			blockSetter,
			random,
			shoulderEnd,
			tree,
			state -> state.setValue(RotatedPillarBlock.AXIS, shoulderDir.getAxis())
		);
		this.placeLog(level, blockSetter, random, shoulderEnd.above(), tree);
		attachments.add(new FoliagePlacer.FoliageAttachment(shoulderEnd.above(), 0, 1, 1, 1));

		// Side branch on secondary stem
		if (sideHeight >= 6) {
			Direction altDir = shoulderDir == sideOutX ? sideOutZ : sideOutX;
			this.placeBranch(level, blockSetter, random, sideBase.above(sideHeight - 3), altDir, 1, false, tree, attachments);
		}

		// Tiered branches along the tall main stem
		Direction[] dirs = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);
		int dirIndex = random.nextInt(dirs.length);
		int branchStart = Math.max(5, sideHeight - 1);
		int branchEnd = treeHeight - 3;

		for (int y = branchStart; y <= branchEnd; y += 2) {
			Direction dir = dirs[dirIndex % dirs.length];
			dirIndex += 1 + random.nextInt(2);
			int maxLen = (y < treeHeight - 6) ? 3 : 2;
			int length = (random.nextInt(3) == 0) ? Math.max(1, maxLen - 1) : maxLen;
			this.placeBranch(level, blockSetter, random, mainBase.above(y), dir, length, length >= 2 && random.nextBoolean(), tree, attachments);

			// Add a second opposing branch on dense lower-mid tiers
			if (y < treeHeight - 7 && random.nextInt(3) == 0) {
				Direction opp = dir.getOpposite();
				this.placeBranch(level, blockSetter, random, mainBase.above(y), opp, 2, true, tree, attachments);
			}
		}

		attachments.add(new FoliagePlacer.FoliageAttachment(mainBase.above(treeHeight - 1), 1, 0, 1, 1));
		return attachments;
	}

	private List<FoliagePlacer.FoliageAttachment> placeMegaTrunk(
		final WorldGenLevel level,
		final BiConsumer<BlockPos, BlockState> blockSetter,
		final RandomSource random,
		final int treeHeight,
		final BlockPos origin,
		final TreeFeature tree,
		final boolean pineStyle
	) {
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				placeBelowTrunkBlock(level, blockSetter, random, origin.offset(dx, -1, dz), tree);
			}
		}

		for (int y = 0; y < treeHeight; y++) {
			for (int dx = 0; dx <= 1; dx++) {
				for (int dz = 0; dz <= 1; dz++) {
					this.placeLog(level, blockSetter, random, origin.offset(dx, y, dz), tree);
				}
			}
		}

		List<FoliagePlacer.FoliageAttachment> attachments = new ArrayList<>();
		int branchStart = pineStyle ? Math.max(8, (treeHeight * 55) / 100) : Math.max(5, treeHeight / 3);
		int branchEnd = treeHeight - 4;
		int stepY = pineStyle ? 3 : 2;
		int tierOffset = random.nextInt(4);

		for (int y = branchStart; y <= branchEnd; y += stepY) {
			float progress = (float) (y - branchStart) / (float) Math.max(1, branchEnd - branchStart);
			for (int side = 0; side < 4; side++) {
				if ((side + tierOffset) % 2 != 0 && random.nextFloat() < (pineStyle ? 0.65F : 0.45F)) {
					continue;
				}
				Direction dir = Direction.from2DDataValue(side);
				BlockPos anchor = megaEdgeAnchor(origin, y, dir, random);
				int length = progress < 0.5F
					? (random.nextInt(3) == 0 ? 3 : 2)
					: (progress < 0.85F ? 2 : 1);
				this.placeBranch(level, blockSetter, random, anchor, dir, length, length >= 2 && random.nextFloat() < 0.7F, tree, attachments);
			}
			tierOffset++;
		}

		attachments.add(new FoliagePlacer.FoliageAttachment(origin.above(treeHeight - 1), pineStyle ? 1 : 0, 2, 2, 2));
		return attachments;
	}

	private static BlockPos megaEdgeAnchor(
		final BlockPos origin,
		final int y,
		final Direction dir,
		final RandomSource random
	) {
		int sub = random.nextInt(2);
		return switch (dir) {
			case NORTH -> origin.offset(sub, y, 0);
			case SOUTH -> origin.offset(sub, y, 1);
			case WEST -> origin.offset(0, y, sub);
			case EAST -> origin.offset(1, y, sub);
			default -> origin.offset(0, y, 0);
		};
	}

	private void placeBranch(
		final WorldGenLevel level,
		final BiConsumer<BlockPos, BlockState> blockSetter,
		final RandomSource random,
		final BlockPos start,
		final Direction dir,
		final int length,
		final boolean liftTip,
		final TreeFeature tree,
		final List<FoliagePlacer.FoliageAttachment> attachments
	) {
		BlockPos tip = start;
		for (int step = 1; step <= length; step++) {
			BlockPos pos = start.relative(dir, step);
			if (step == length && liftTip) {
				pos = pos.above();
			}
			this.placeLog(level, blockSetter, random, pos, tree, state -> state.setValue(RotatedPillarBlock.AXIS, dir.getAxis()));
			tip = pos;
		}
		// Keep (length + leafRadius <= 4) so 2-block branches carry wide radius-2 boughs while 3-block branches use compact radius-1 tips.
		int radiusOffset = (length == 2) ? 1 : 0;
		attachments.add(new FoliagePlacer.FoliageAttachment(tip.above(), radiusOffset, -1, 1, 1));
	}
}
