package com.okoro4ok.ir.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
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
 * Hollow wooden log ported from Pebbleodium: rotatable along X/Y/Z axis, waterloggable,
 * with a true hollow 4-wall collision tunnel (2px bark walls, 12x12 open interior).
 */
public class HollowLogBlock extends RotatedPillarBlock implements SimpleWaterloggedBlock {
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	public static final double INNER_WALL_OFFSET = 1.5D / 16.0D;
	public static final double INNER_CEIL_OFFSET = 14.5D / 16.0D;

	private static final VoxelShape SHAPE_Y = Shapes.or(
		Block.box(0.0, 0.0, 0.0, 2.0, 16.0, 16.0),
		Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0),
		Block.box(2.0, 0.0, 0.0, 14.0, 16.0, 2.0),
		Block.box(2.0, 0.0, 14.0, 14.0, 16.0, 16.0)
	);
	private static final VoxelShape SHAPE_Z = Shapes.or(
		Block.box(0.0, 0.0, 0.0, 2.0, 16.0, 16.0),
		Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0),
		Block.box(2.0, 0.0, 0.0, 14.0, 2.0, 16.0),
		Block.box(2.0, 14.0, 0.0, 14.0, 16.0, 16.0)
	);
	private static final VoxelShape SHAPE_X = Shapes.or(
		Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 2.0),
		Block.box(0.0, 0.0, 14.0, 16.0, 16.0, 16.0),
		Block.box(0.0, 0.0, 2.0, 16.0, 2.0, 14.0),
		Block.box(0.0, 14.0, 2.0, 16.0, 16.0, 14.0)
	);

	// Slightly roomier 1.5px inner collision walls (13x13px interior tunnel) so small critters
	// (geckos, spiders, roly-polys) crawl & climb cleanly inside without scraping or snagging.
	private static final VoxelShape COLLISION_Y = Shapes.or(
		Block.box(0.0, 0.0, 0.0, 1.5, 16.0, 16.0),
		Block.box(14.5, 0.0, 0.0, 16.0, 16.0, 16.0),
		Block.box(1.5, 0.0, 0.0, 14.5, 16.0, 1.5),
		Block.box(1.5, 0.0, 14.5, 14.5, 16.0, 16.0)
	);
	private static final VoxelShape COLLISION_Z = Shapes.or(
		Block.box(0.0, 0.0, 0.0, 1.5, 16.0, 16.0),
		Block.box(14.5, 0.0, 0.0, 16.0, 16.0, 16.0),
		Block.box(1.5, 0.0, 0.0, 14.5, 1.5, 16.0),
		Block.box(1.5, 14.5, 0.0, 14.5, 16.0, 16.0)
	);
	private static final VoxelShape COLLISION_X = Shapes.or(
		Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 1.5),
		Block.box(0.0, 0.0, 14.5, 16.0, 16.0, 16.0),
		Block.box(0.0, 0.0, 1.5, 16.0, 1.5, 14.5),
		Block.box(0.0, 14.5, 1.5, 16.0, 16.0, 14.5)
	);

	public static boolean hasOuterWallFace(final BlockState state, final Direction dir) {
		return state.getBlock() instanceof HollowLogBlock && dir.getAxis() != state.getValue(AXIS);
	}

	public static boolean isOpenEnd(final BlockState state, final Direction dir) {
		return state.getBlock() instanceof HollowLogBlock && dir.getAxis() == state.getValue(AXIS);
	}

	public HollowLogBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(AXIS, Direction.Axis.Y)
				.setValue(WATERLOGGED, false)
		);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
		return this.defaultBlockState()
			.setValue(AXIS, context.getClickedFace().getAxis())
			.setValue(WATERLOGGED, fluidState.getType() == Fluids.WATER);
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
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return switch (state.getValue(AXIS)) {
			case X -> SHAPE_X;
			case Z -> SHAPE_Z;
			case Y -> SHAPE_Y;
		};
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return switch (state.getValue(AXIS)) {
			case X -> COLLISION_X;
			case Z -> COLLISION_Z;
			case Y -> COLLISION_Y;
		};
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, WATERLOGGED);
	}
}
