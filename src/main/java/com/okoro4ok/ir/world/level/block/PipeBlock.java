package com.okoro4ok.ir.world.level.block;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 6-way connectable plumbing pipe block. Fluid transport logic is intentionally stubbed for a future milestone.
 */
public class PipeBlock extends Block implements SimpleWaterloggedBlock {
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;
	public static final BooleanProperty UP = BlockStateProperties.UP;
	public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = Map.of(
		Direction.NORTH, NORTH,
		Direction.EAST, EAST,
		Direction.SOUTH, SOUTH,
		Direction.WEST, WEST,
		Direction.UP, UP,
		Direction.DOWN, DOWN
	);

	private static final VoxelShape CORE_SHAPE = Block.box(4.0, 4.0, 4.0, 12.0, 12.0, 12.0);
	private static final Map<Direction, VoxelShape> ARM_SHAPES = Map.of(
		Direction.NORTH, Block.box(4.0, 4.0, 0.0, 12.0, 12.0, 4.0),
		Direction.SOUTH, Block.box(4.0, 4.0, 12.0, 12.0, 12.0, 16.0),
		Direction.WEST, Block.box(0.0, 4.0, 4.0, 4.0, 12.0, 12.0),
		Direction.EAST, Block.box(12.0, 4.0, 4.0, 16.0, 12.0, 12.0),
		Direction.DOWN, Block.box(4.0, 0.0, 4.0, 12.0, 4.0, 12.0),
		Direction.UP, Block.box(4.0, 12.0, 4.0, 12.0, 16.0, 12.0)
	);

	public PipeBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(NORTH, false)
				.setValue(EAST, false)
				.setValue(SOUTH, false)
				.setValue(WEST, false)
				.setValue(UP, false)
				.setValue(DOWN, false)
				.setValue(WATERLOGGED, false)
		);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockGetter level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		FluidState fluidState = level.getFluidState(pos);
		BlockState state = this.defaultBlockState().setValue(WATERLOGGED, fluidState.getType() == Fluids.WATER);
		for (Direction direction : Direction.values()) {
			state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), canConnectTo(level.getBlockState(pos.relative(direction)), direction));
		}
		return state;
	}

	@Override
	protected BlockState updateShape(
		final BlockState state,
		final LevelReader level,
		final ScheduledTickAccess ticks,
		final BlockPos pos,
		final Direction directionToNeighbour,
		final BlockPos neighbourPos,
		final BlockState neighbourState,
		final RandomSource random
	) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), canConnectTo(neighbourState, directionToNeighbour));
	}

	public static boolean canConnectTo(final BlockState neighbourState, final Direction directionToNeighbour) {
		if (neighbourState.getBlock() instanceof PipeBlock) {
			return true;
		}
		if (neighbourState.getBlock() instanceof SpigotBlock) {
			return SpigotBlock.getAttachedDirection(neighbourState) == directionToNeighbour.getOpposite();
		}
		return false;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		VoxelShape shape = CORE_SHAPE;
		for (Direction direction : Direction.values()) {
			if (state.getValue(PROPERTY_BY_DIRECTION.get(direction))) {
				shape = Shapes.or(shape, ARM_SHAPES.get(direction));
			}
		}
		return shape;
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return state
			.setValue(NORTH, state.getValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.NORTH))))
			.setValue(EAST, state.getValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.EAST))))
			.setValue(SOUTH, state.getValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.SOUTH))))
			.setValue(WEST, state.getValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.WEST))));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.rotate(mirror.getRotation(Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, WATERLOGGED);
	}
}
