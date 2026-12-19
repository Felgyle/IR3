package com.okoro4ok.ir.world.level.block;

import com.okoro4ok.ir.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.jspecify.annotations.Nullable;

/**
 * Custom sapling block for rubber trees supporting:
 * <ul>
 *     <li>2x2 arrangement &rarr; giant mega sequoia rubber tree</li>
 *     <li>2-sapling diagonal arrangement (NW-SE or NE-SW) &rarr; medium tall forked rubber tree</li>
 *     <li>1x1 single sapling &rarr; branched sequoia rubber tree</li>
 * </ul>
 */
public class RubberSaplingBlock extends SaplingBlock {
	private static final int[][] DIAGONAL_OFFSETS = {
		{1, 1},
		{-1, -1},
		{1, -1},
		{-1, 1}
	};

	public RubberSaplingBlock(final TreeGrower treeGrower, final BlockBehaviour.Properties properties) {
		super(treeGrower, properties);
	}

	@Override
	public void advanceTree(
		final ServerLevel level,
		final BlockPos pos,
		final BlockState state,
		final RandomSource random
	) {
		if (state.getValue(STAGE) == 0) {
			super.advanceTree(level, pos, state, random);
			return;
		}

		// Let 2x2 mega placement take priority over diagonal pairs.
		if (this.hasTwoByTwoArrangement(level, pos)) {
			super.advanceTree(level, pos, state, random);
			return;
		}

		BlockPos partner = this.findDiagonalPartner(level, pos);
		if (partner != null) {
			this.growDiagonalMediumTree(level, pos, partner, random);
			return;
		}

		super.advanceTree(level, pos, state, random);
	}

	private boolean hasTwoByTwoArrangement(final BlockGetter level, final BlockPos pos) {
		for (int ox = 0; ox >= -1; ox--) {
			for (int oz = 0; oz >= -1; oz--) {
				if (isTwoByTwoAt(level, pos.offset(ox, 0, oz), this)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean isTwoByTwoAt(final BlockGetter level, final BlockPos origin, final Block sapling) {
		return level.getBlockState(origin).is(sapling)
			&& level.getBlockState(origin.offset(1, 0, 0)).is(sapling)
			&& level.getBlockState(origin.offset(0, 0, 1)).is(sapling)
			&& level.getBlockState(origin.offset(1, 0, 1)).is(sapling);
	}

	private @Nullable BlockPos findDiagonalPartner(final BlockGetter level, final BlockPos pos) {
		for (int[] offset : DIAGONAL_OFFSETS) {
			BlockPos candidate = pos.offset(offset[0], 0, offset[1]);
			if (level.getBlockState(candidate).is(this)) {
				return candidate;
			}
		}
		return null;
	}

	private void growDiagonalMediumTree(
		final ServerLevel level,
		final BlockPos posA,
		final BlockPos posB,
		final RandomSource random
	) {
		int dx = posB.getX() - posA.getX();
		int dz = posB.getZ() - posA.getZ();
		boolean nwSe = (dx == dz);
		ResourceKey<Feature> featureKey = nwSe
			? ModWorldgen.MEDIUM_RUBBER_TREE_NW_SE_FEATURE
			: ModWorldgen.MEDIUM_RUBBER_TREE_NE_SW_FEATURE;

		Holder<Feature> holder = level.registryAccess()
			.lookupOrThrow(Registries.FEATURE)
			.get(featureKey)
			.orElse(null);
		if (holder == null) {
			return;
		}

		BlockState stateA = level.getBlockState(posA);
		BlockState stateB = level.getBlockState(posB);
		BlockPos origin = new BlockPos(
			Math.min(posA.getX(), posB.getX()),
			posA.getY(),
			Math.min(posA.getZ(), posB.getZ())
		);

		level.setBlock(posA, Blocks.AIR.defaultBlockState(), Block.UPDATE_NONE);
		level.setBlock(posB, Blocks.AIR.defaultBlockState(), Block.UPDATE_NONE);

		boolean placed = holder.value().place(level, level.getChunkSource().getGenerator(), random, origin);
		if (!placed) {
			level.setBlock(posA, stateA, Block.UPDATE_NONE);
			level.setBlock(posB, stateB, Block.UPDATE_NONE);
		}
	}
}
