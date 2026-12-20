package com.okoro4ok.ir.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.okoro4ok.ir.world.level.block.BridgerBlockManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PistonBaseBlock.class)
public abstract class PistonPushAntiDupeMixin {
	@ModifyReturnValue(method = "isPushable", at = @At("RETURN"))
	private static boolean ir$preventPushingBridgerBlocks(
		final boolean original,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Direction movementDirection,
		final boolean allowDestroy,
		final Direction pistonFacing
	) {
		if (original && BridgerBlockManager.isGenerated(level, pos)) {
			return false;
		}
		return original;
	}
}
