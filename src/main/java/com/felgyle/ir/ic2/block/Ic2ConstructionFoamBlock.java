package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Classic IC2 wet Construction Foam: soft, walkable-through foam that hardens over time
 * (or instantly on right-click with Sand) into durable {@code ir:cf_wall}!
 */
public class Ic2ConstructionFoamBlock extends Block {
	public Ic2ConstructionFoamBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(3) == 0) {
			level.setBlock(pos, Ic2Blocks.CF_WALL.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack stack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hitResult
	) {
		if (stack.is(Items.SAND) || stack.is(Items.RED_SAND)) {
			if (!level.isClientSide()) {
				level.setBlock(pos, Ic2Blocks.CF_WALL.defaultBlockState(), Block.UPDATE_ALL);
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.85F, 1.1F);
			}
			return InteractionResult.SUCCESS;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}
}
