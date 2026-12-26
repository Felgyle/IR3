package com.felgyle.ir.ic2.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented by IC2 Classic blocks that can be rotated or safely dismantled with the Wrench.
 */
public interface IWrenchable {
	boolean wrenchCanSetFacing(Level level, BlockPos pos, BlockState state, Direction newFacing, Player player);

	boolean wrenchSetFacing(Level level, BlockPos pos, BlockState state, Direction newFacing, Player player);

	boolean wrenchDismantle(Level level, BlockPos pos, BlockState state, Player player);
}
