package com.okoro4ok.ir.world.level.block;

import com.okoro4ok.ir.world.level.block.entity.PlacerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Redstone machine that places blocks from its 3x3 inventory in row-major order.
 */
public class PlacerBlock extends RedstoneFacingBlock implements EntityBlock {
	public PlacerBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos worldPosition, final BlockState blockState) {
		return new PlacerBlockEntity(worldPosition, blockState);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider menuProvider ? menuProvider : null;
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult
	) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PlacerBlockEntity placer) {
			player.openMenu(placer);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onTriggered(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (!(level.getBlockEntity(pos) instanceof PlacerBlockEntity placer)) {
			return;
		}

		Direction facing = state.getValue(FACING);
		BlockPos targetPos = pos.relative(facing);
		if (!level.isInWorldBounds(targetPos)) {
			level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
			return;
		}

		Direction clickedFace = level.isEmptyBlock(targetPos.below()) ? facing : Direction.UP;

		for (int slot = 0; slot < placer.getContainerSize(); slot++) {
			ItemStack stack = placer.getItem(slot);
			if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
				continue;
			}

			DirectionalPlaceContext context = new PlacerPlaceContext(level, targetPos, facing, stack, clickedFace, random);
			if (blockItem.place(context).consumesAction()) {
				placer.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
				placer.setChanged();
				return;
			}
		}

		level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	protected boolean hasAnalogOutputSignal(final BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos, final Direction direction) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	/**
	 * Placement context that randomizes lateral attachment order 50/50 so wall-mounted blocks
	 * do not always favor one side when only left and right supports exist.
	 */
	private static final class PlacerPlaceContext extends DirectionalPlaceContext {
		private final Direction[] lookingDirections;

		private PlacerPlaceContext(
			final Level level,
			final BlockPos pos,
			final Direction direction,
			final ItemStack dispensed,
			final Direction clickedFace,
			final RandomSource random
		) {
			super(level, pos, direction, dispensed, clickedFace);
			this.lookingDirections = buildLookingDirections(direction, random);
		}

		@Override
		public Direction[] getNearestLookingDirections() {
			return this.lookingDirections;
		}

		private static Direction[] buildLookingDirections(final Direction facing, final RandomSource random) {
			if (facing.getAxis().isHorizontal()) {
				Direction right = facing.getClockWise();
				Direction left = facing.getCounterClockWise();
				boolean leftFirst = random.nextBoolean();
				Direction firstSide = leftFirst ? left : right;
				Direction secondSide = leftFirst ? right : left;
				return new Direction[]{Direction.DOWN, facing, firstSide, secondSide, Direction.UP, facing.getOpposite()};
			}

			Direction[] horizontal = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
			for (int i = horizontal.length - 1; i > 0; i--) {
				int j = random.nextInt(i + 1);
				Direction tmp = horizontal[i];
				horizontal[i] = horizontal[j];
				horizontal[j] = tmp;
			}

			return facing == Direction.UP
				? new Direction[]{Direction.DOWN, Direction.UP, horizontal[0], horizontal[1], horizontal[2], horizontal[3]}
				: new Direction[]{Direction.DOWN, horizontal[0], horizontal[1], horizontal[2], horizontal[3], Direction.UP};
		}
	}
}
