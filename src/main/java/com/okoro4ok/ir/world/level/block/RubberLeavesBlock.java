package com.okoro4ok.ir.world.level.block;

import com.okoro4ok.ir.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rubber tree leaves that keep standard decay and falling leaf particles while occasionally
 * spawning or thickening fallen rubber leaf carpets on the ground beneath non-persistent canopies.
 */
public class RubberLeavesBlock extends UntintedParticleLeavesBlock {
	private static final int MAX_DROP_DISTANCE = 14;
	private static final int SPAWN_CHANCE_DENOMINATOR = 24;

	public RubberLeavesBlock(
		final float leafParticleChance,
		final ParticleOptions leafParticle,
		final AmbientLeavesBlockSoundPlayer ambientSoundPlayer,
		final BlockBehaviour.Properties properties
	) {
		super(leafParticleChance, leafParticle, ambientSoundPlayer, properties);
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return super.isRandomlyTicking(state) || !state.getValue(PERSISTENT);
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		super.randomTick(state, level, pos, random);
		if (!level.getBlockState(pos).is(this) || state.getValue(PERSISTENT)) {
			return;
		}
		if (random.nextInt(SPAWN_CHANCE_DENOMINATOR) != 0 || !level.isEmptyBlock(pos.below())) {
			return;
		}
		tryDropLeafCarpet(level, pos, random);
	}

	public static boolean tryDropLeafCarpet(final ServerLevel level, final BlockPos leafPos, final RandomSource random) {
		BlockPos.MutableBlockPos cursor = leafPos.mutable().move(Direction.DOWN);
		for (int depth = 1; depth <= MAX_DROP_DISTANCE; depth++) {
			BlockState belowState = level.getBlockState(cursor);
			if (!belowState.isAir()) {
				if (belowState.getBlock() instanceof RubberLeafCarpetBlock) {
					int stage = belowState.getValue(RubberLeafCarpetBlock.STAGE);
					if (stage < RubberLeafCarpetBlock.MAX_STAGE) {
						level.setBlock(cursor, belowState.setValue(RubberLeafCarpetBlock.STAGE, stage + 1), Block.UPDATE_ALL);
						return true;
					}
					return false;
				}
				if (belowState.getBlock() instanceof LeavesBlock) {
					return false;
				}
				if (belowState.isFaceSturdy(level, cursor, Direction.UP)) {
					BlockPos placePos = cursor.above();
					if (level.isEmptyBlock(placePos)) {
						BlockState carpet = ModBlocks.RUBBER_LEAF_CARPET.defaultBlockState()
							.setValue(RubberLeafCarpetBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random))
							.setValue(RubberLeafCarpetBlock.STAGE, 1);
						level.setBlock(placePos, carpet, Block.UPDATE_ALL);
						return true;
					}
				}
				return false;
			}
			cursor.move(Direction.DOWN);
		}
		return false;
	}
}
