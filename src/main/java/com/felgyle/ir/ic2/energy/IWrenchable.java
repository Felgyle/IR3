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
	default boolean wrenchCanSetFacing(final Level level, final BlockPos pos, final BlockState state, final Direction newFacing, final Player player) {
		return false;
	}

	default boolean wrenchSetFacing(final Level level, final BlockPos pos, final BlockState state, final Direction newFacing, final Player player) {
		return false;
	}

	boolean wrenchDismantle(Level level, BlockPos pos, BlockState state, Player player);
}
