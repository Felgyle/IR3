package com.felgyle.ir.ic2.reactor;

import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Classic IC2 Reactor Chamber: place adjacent to a Nuclear Reactor (up to 6) to expand its internal grid by +1 column each!
 * Right-clicking opens the linked Nuclear Reactor GUI.
 */
public class Ic2ReactorChamberBlock extends Block implements EntityBlock, IWrenchable {
	public Ic2ReactorChamberBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final BlockHitResult hitResult
	) {
		if (!level.isClientSide()) {
			for (Direction dir : Direction.values()) {
				if (level.getBlockEntity(pos.relative(dir)) instanceof Ic2ReactorBlockEntity core) {
					player.openMenu(core);
					return InteractionResult.SUCCESS;
				}
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		level.removeBlock(pos, false);
		Block.popResource(level, pos, new ItemStack(this.asItem()));
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2ReactorChamberBlockEntity(pos, state);
	}
}
