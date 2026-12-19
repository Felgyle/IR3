package com.okoro4ok.ir.world.level.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 4-stage fallen rubber leaf carpet with directional placement, stacking up to stage 4,
 * and gradual aging over random ticks (green -> wilted -> yellowed -> dried -> silver).
 */
public class RubberLeafCarpetBlock extends VegetationBlock {
	public static final int MAX_STAGE = 4;
	private static final int AGE_CHANCE_DENOMINATOR = 12;
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final IntegerProperty STAGE = IntegerProperty.create("stage", 1, MAX_STAGE);
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

	private final @Nullable Supplier<Block> nextAgingBlock;

	public RubberLeafCarpetBlock(final BlockBehaviour.Properties properties, final @Nullable Supplier<Block> nextAgingBlock) {
		super(properties);
		this.nextAgingBlock = nextAgingBlock;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STAGE, 1));
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return this.nextAgingBlock != null;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (this.nextAgingBlock != null && random.nextInt(AGE_CHANCE_DENOMINATOR) == 0) {
			Block next = this.nextAgingBlock.get();
			BlockState agedState = next.defaultBlockState()
				.setValue(FACING, state.getValue(FACING))
				.setValue(STAGE, state.getValue(STAGE));
			level.setBlock(pos, agedState, Block.UPDATE_ALL);
		}
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		BlockPos belowPos = pos.below();
		return level.getBlockState(belowPos).isFaceSturdy(level, belowPos, Direction.UP);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean canBeReplaced(final BlockState state, final BlockPlaceContext context) {
		if (!context.isSecondaryUseActive() && context.getItemInHand().is(this.asItem()) && state.getValue(STAGE) < MAX_STAGE) {
			return true;
		}
		return super.canBeReplaced(state, context);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
		if (existing.is(this)) {
			return existing.setValue(STAGE, Math.min(MAX_STAGE, existing.getValue(STAGE) + 1));
		}
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
		builder.add(FACING, STAGE);
	}
}
