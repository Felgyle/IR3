package com.okoro4ok.ir.world.level.levelgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.okoro4ok.ir.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/**
 * Tropical-coniferous sequoia rubber tree foliage placer:
 * renders spires and tiered crowns for 1x1, diagonal medium, and 2x2 mega tops,
 * plus flat pine-like bough pads on branch tips ({@code foliageHeightOffset < 0}).
 */
public class RubberFoliagePlacer extends FoliagePlacer {
	public static final MapCodec<RubberFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(
		instance -> foliagePlacerParts(instance).apply(instance, RubberFoliagePlacer::new)
	);

	public RubberFoliagePlacer(final IntProvider radius, final IntProvider offset) {
		super(radius, offset);
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return ModWorldgen.RUBBER_FOLIAGE_PLACER;
	}

	@Override
	protected void createFoliage(
		final WorldGenLevel level,
		final FoliageSetter foliageSetter,
		final RandomSource random,
		final TreeFeature tree,
		final int treeHeight,
		final FoliageAttachment foliageAttachment,
		final int foliageHeight,
		final int leafRadius,
		final int offset
	) {
		BlockPos origin = foliageAttachment.pos().above(offset);
		int mode = foliageAttachment.foliageHeightOffset();
		if (mode < 0) {
			this.createBranchBough(level, foliageSetter, random, tree, origin, foliageAttachment.radiusOffsetXZ());
			return;
		}
		if (foliageAttachment.doubleTrunk() || mode == 2) {
			this.createMegaCrown(level, foliageSetter, random, tree, origin, foliageAttachment.radiusOffsetXZ());
			return;
		}
		if (mode == 1) {
			this.createShoulderCrown(level, foliageSetter, random, tree, origin);
			return;
		}
		this.createMainTopCrown(level, foliageSetter, random, tree, origin, leafRadius, foliageAttachment.radiusOffsetXZ());
	}

	private void createBranchBough(
		final WorldGenLevel level,
		final FoliageSetter foliageSetter,
		final RandomSource random,
		final TreeFeature tree,
		final BlockPos origin,
		final int radiusOffset
	) {
		int boughRadius = radiusOffset > 0 ? 2 : 1;
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 1, 1, false);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, boughRadius, 0, false);
		if (boughRadius >= 2) {
			this.placeLeavesRow(level, foliageSetter, random, tree, origin, 1, -1, false);
		}
	}

	private void createShoulderCrown(
		final WorldGenLevel level,
		final FoliageSetter foliageSetter,
		final RandomSource random,
		final TreeFeature tree,
		final BlockPos origin
	) {
		tryPlaceLeaf(level, foliageSetter, random, tree, origin.above(2));
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 1, 1, false);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 2, 0, false);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 2, -1, false);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 1, -2, false);
	}

	private void createMainTopCrown(
		final WorldGenLevel level,
		final FoliageSetter foliageSetter,
		final RandomSource random,
		final TreeFeature tree,
		final BlockPos origin,
		final int leafRadius,
		final int radiusOffset
	) {
		int spireHeight = radiusOffset > 0 ? (3 + random.nextInt(2)) : (random.nextInt(4) == 0 ? 3 : 2);
		for (int y = 2; y <= spireHeight; y++) {
			tryPlaceLeaf(level, foliageSetter, random, tree, origin.above(y));
		}

		int mainR = Math.max(2, leafRadius);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 1, 1, false);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, mainR, 0, false);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 1, -1, false);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, Math.min(3, mainR + radiusOffset), -2, false);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, mainR, -3, false);
		if (radiusOffset > 0) {
			this.placeLeavesRow(level, foliageSetter, random, tree, origin, 1, -4, false);
		}
	}

	private void createMegaCrown(
		final WorldGenLevel level,
		final FoliageSetter foliageSetter,
		final RandomSource random,
		final TreeFeature tree,
		final BlockPos origin,
		final int radiusOffset
	) {
		// 2x2 top spire centered over one inner column with a small leaf tuft
		BlockPos spireCol = origin.offset(random.nextInt(2), 0, random.nextInt(2));
		int spireTop = 3 + random.nextInt(2);
		for (int y = 3; y <= spireTop; y++) {
			tryPlaceLeaf(level, foliageSetter, random, tree, spireCol.above(y));
		}
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 0, 2, true);
		this.placeLeavesRow(level, foliageSetter, random, tree, origin, 1, 1, true);

		// Tiered sequoia layers alternating wider pine-like boughs and narrower waist layers around the 2x2 trunk
		int[] tierRadii = radiusOffset > 0
			? new int[]{2, 1, 3, 2, 1, 3, 2, 1}
			: new int[]{2, 1, 2, 3, 1, 2, 1};
		for (int i = 0; i < tierRadii.length; i++) {
			this.placeLeavesRow(level, foliageSetter, random, tree, origin, tierRadii[i], -i, true);
		}
	}

	@Override
	public int foliageHeight(final RandomSource random, final int treeHeight, final TreeFeature tree) {
		return 5;
	}

	@Override
	protected boolean shouldSkipLocation(
		final RandomSource random, final int dx, final int y, final int dz, final int currentRadius, final boolean doubleTrunk
	) {
		if (doubleTrunk) {
			if (currentRadius == 0) {
				return false;
			}
			if (currentRadius >= 3) {
				return dx + dz > 4 || (dx == currentRadius && dz == currentRadius);
			}
			return dx == currentRadius && dz == currentRadius && random.nextInt(3) != 0;
		}
		if (y == 1) {
			return dx + dz > 1;
		}
		if (y == 0 && currentRadius <= 1) {
			return dx == 1 && dz == 1 && random.nextBoolean();
		}
		if (currentRadius >= 3) {
			return dx + dz > 4 || (dx == currentRadius && dz == currentRadius);
		}
		if (y <= -3) {
			return dx == currentRadius && dz == currentRadius && random.nextInt(3) == 0;
		}
		return dx == currentRadius && dz == currentRadius && (random.nextInt(3) != 0 || y == -1);
	}
}
