package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/**
 * 6-way directional IC2 Classic Transformer (LV / MV / HV):
 * - 3-dot face ({@link #FACING}) is the high-voltage side.
 * - Unpowered: steps DOWN highTier -> 4x lowTier packets on the 5 single-dot sides.
 * - Redstone-powered ({@link #POWERED}): steps UP lowTier -> highTier packet on the 3-dot side!
 */
public class Ic2TransformerBlock extends Block implements EntityBlock, IWrenchable {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	private final TransformerType transformerType;

	public Ic2TransformerBlock(final TransformerType transformerType, final BlockBehaviour.Properties properties) {
		super(properties);
		this.transformerType = transformerType;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
	}

	public TransformerType getTransformerType() {
		return this.transformerType;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, POWERED);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
		return this.defaultBlockState()
			.setValue(FACING, context.getNearestLookingDirection().getOpposite())
			.setValue(POWERED, powered);
	}

	@Override
	protected void neighborChanged(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Block neighborBlock,
		final net.minecraft.world.level.redstone.@Nullable Orientation orientation,
		final boolean movedByPiston
	) {
		super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
		if (!level.isClientSide()) {
			boolean powered = level.hasNeighborSignal(pos);
			if (state.getValue(POWERED) != powered) {
				level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2TransformerBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.TRANSFORMER) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2TransformerBlockEntity.serverTick(lvl, p, st, (Ic2TransformerBlockEntity) be);
	}

	@Override
	public boolean wrenchCanSetFacing(final Level level, final BlockPos pos, final BlockState state, final Direction newFacing, final Player player) {
		return state.getValue(FACING) != newFacing;
	}

	@Override
	public boolean wrenchSetFacing(final Level level, final BlockPos pos, final BlockState state, final Direction newFacing, final Player player) {
		level.setBlock(pos, state.setValue(FACING, newFacing), Block.UPDATE_ALL);
		return true;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}
}
