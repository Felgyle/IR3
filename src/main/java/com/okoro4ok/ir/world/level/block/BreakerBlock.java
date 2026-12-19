package com.okoro4ok.ir.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Redstone machine that breaks any breakable block directly in front of it and drops its loot.
 */
public class BreakerBlock extends RedstoneFacingBlock {
	public BreakerBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected void onTriggered(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		Direction facing = state.getValue(FACING);
		BlockPos targetPos = pos.relative(facing);
		if (!level.isInWorldBounds(targetPos)) {
			level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
			return;
		}

		BlockState targetState = level.getBlockState(targetPos);
		if (targetState.isAir()
			|| targetState.getBlock() instanceof LiquidBlock
			|| targetState.getDestroySpeed(level, targetPos) < 0.0F) {
			level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
			return;
		}

		ItemStack tool = selectVirtualTool(targetState);
		BlockEntity blockEntity = targetState.hasBlockEntity() ? level.getBlockEntity(targetPos) : null;

		level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, targetPos, Block.getId(targetState));
		Block.dropResources(targetState, level, targetPos, blockEntity, null, tool);
		if (level.removeBlock(targetPos, false)) {
			level.gameEvent(GameEvent.BLOCK_DESTROY, targetPos, GameEvent.Context.of(targetState));
		}
	}

	private static ItemStack selectVirtualTool(final BlockState targetState) {
		ItemStack[] candidates = {
			new ItemStack(Items.NETHERITE_PICKAXE),
			new ItemStack(Items.NETHERITE_AXE),
			new ItemStack(Items.NETHERITE_SHOVEL),
			new ItemStack(Items.NETHERITE_HOE)
		};
		for (ItemStack candidate : candidates) {
			if (candidate.isCorrectToolForDrops(targetState)) {
				return candidate;
			}
		}
		return targetState.requiresCorrectToolForDrops() ? candidates[0] : ItemStack.EMPTY;
	}
}
