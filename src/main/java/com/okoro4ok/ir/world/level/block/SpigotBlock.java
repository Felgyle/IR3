package com.okoro4ok.ir.world.level.block;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Wall-, floor-, or ceiling-mounted plumbing spigot/tap block.
 * Right-click toggles OPEN state as a stub until fluid/resin flow is added.
 */
public class SpigotBlock extends Block {
	public static final EnumProperty<AttachFace> FACE = BlockStateProperties.ATTACH_FACE;
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	private static final Map<Direction, VoxelShape> WALL_SHAPES = Map.of(
		Direction.NORTH, Block.box(4.0, 0.5, 3.5, 12.0, 15.2, 16.0),
		Direction.SOUTH, Block.box(4.0, 0.5, 0.0, 12.0, 15.2, 12.5),
		Direction.EAST, Block.box(0.0, 0.5, 4.0, 12.5, 15.2, 12.0),
		Direction.WEST, Block.box(3.5, 0.5, 4.0, 16.0, 15.2, 12.0)
	);
	private static final VoxelShape FLOOR_SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 13.0, 13.0);
	private static final VoxelShape CEILING_SHAPE = Block.box(3.0, 3.0, 3.0, 13.0, 16.0, 13.0);

	public SpigotBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACE, AttachFace.WALL)
				.setValue(FACING, Direction.NORTH)
				.setValue(OPEN, false)
		);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction clickedFace = context.getClickedFace();
		if (clickedFace == Direction.UP) {
			return this.defaultBlockState()
				.setValue(FACE, AttachFace.FLOOR)
				.setValue(FACING, context.getHorizontalDirection().getOpposite())
				.setValue(OPEN, false);
		}
		if (clickedFace == Direction.DOWN) {
			return this.defaultBlockState()
				.setValue(FACE, AttachFace.CEILING)
				.setValue(FACING, context.getHorizontalDirection().getOpposite())
				.setValue(OPEN, false);
		}
		return this.defaultBlockState()
			.setValue(FACE, AttachFace.WALL)
			.setValue(FACING, clickedFace)
			.setValue(OPEN, false);
	}

	/**
	 * Direction from this spigot block toward the block/pipe its back flange attaches to.
	 */
	public static Direction getAttachedDirection(final BlockState state) {
		return switch (state.getValue(FACE)) {
			case FLOOR -> Direction.DOWN;
			case CEILING -> Direction.UP;
			case WALL -> state.getValue(FACING).getOpposite();
		};
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final BlockHitResult hitResult
	) {
		boolean nowOpen = !state.getValue(OPEN);
		level.setBlock(pos, state.setValue(OPEN, nowOpen), Block.UPDATE_ALL);
		level.playSound(
			player,
			pos,
			SoundEvents.LEVER_CLICK,
			SoundSource.BLOCKS,
			0.35F,
			nowOpen ? 0.6F : 0.5F
		);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return switch (state.getValue(FACE)) {
			case FLOOR -> FLOOR_SHAPE;
			case CEILING -> CEILING_SHAPE;
			case WALL -> WALL_SHAPES.get(state.getValue(FACING));
		};
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACE, FACING, OPEN);
	}
}
