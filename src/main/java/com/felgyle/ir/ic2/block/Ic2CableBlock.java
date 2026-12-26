package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.energy.IEuNode;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 6-way auto-connecting IC2 Classic EU cable block.
 * Supports dynamic rubber insulation right-click, Detector redstone emission, and Splitter redstone cutoff.
 */
public class Ic2CableBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;
	public static final BooleanProperty UP = BlockStateProperties.UP;
	public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = Map.of(
		Direction.NORTH, NORTH,
		Direction.EAST, EAST,
		Direction.SOUTH, SOUTH,
		Direction.WEST, WEST,
		Direction.UP, UP,
		Direction.DOWN, DOWN
	);

	private final CableType cableType;
	private final VoxelShape coreShape;
	private final Map<Direction, VoxelShape> armShapes;

	public Ic2CableBlock(final CableType cableType, final BlockBehaviour.Properties properties) {
		super(properties);
		this.cableType = cableType;
		double min = 8.0 - cableType.thicknessPx() * 0.5;
		double max = 8.0 + cableType.thicknessPx() * 0.5;
		this.coreShape = Block.box(min, min, min, max, max, max);
		this.armShapes = new EnumMap<>(Direction.class);
		this.armShapes.put(Direction.NORTH, Block.box(min, min, 0.0, max, max, min));
		this.armShapes.put(Direction.SOUTH, Block.box(min, min, max, max, max, 16.0));
		this.armShapes.put(Direction.WEST, Block.box(0.0, min, min, min, max, max));
		this.armShapes.put(Direction.EAST, Block.box(max, min, min, 16.0, max, max));
		this.armShapes.put(Direction.DOWN, Block.box(min, 0.0, min, max, min, max));
		this.armShapes.put(Direction.UP, Block.box(min, max, min, max, 16.0, max));

		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(NORTH, false)
				.setValue(EAST, false)
				.setValue(SOUTH, false)
				.setValue(WEST, false)
				.setValue(UP, false)
				.setValue(DOWN, false)
				.setValue(WATERLOGGED, false)
				.setValue(POWERED, false)
		);
	}

	public CableType getCableType() {
		return this.cableType;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, WATERLOGGED, POWERED);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		FluidState fluid = level.getFluidState(pos);
		BlockState state = this.defaultBlockState().setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
		for (Direction dir : Direction.values()) {
			state = state.setValue(PROPERTY_BY_DIRECTION.get(dir), canConnectTo(level, pos, dir));
		}
		if (this.cableType.special() == CableType.Special.SPLITTER) {
			state = state.setValue(POWERED, level.hasNeighborSignal(pos));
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
		return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), canConnectTo(level, pos, directionToNeighbour));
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
		if (!level.isClientSide() && this.cableType.special() == CableType.Special.SPLITTER) {
			boolean signal = level.hasNeighborSignal(pos);
			if (state.getValue(POWERED) != signal) {
				level.setBlock(pos, state.setValue(POWERED, signal), Block.UPDATE_ALL);
			}
		}
	}

	public static boolean canConnectTo(final BlockGetter level, final BlockPos pos, final Direction dir) {
		BlockPos neighborPos = pos.relative(dir);
		BlockState neighborState = level.getBlockState(neighborPos);
		if (neighborState.getBlock() instanceof Ic2CableBlock) {
			return true;
		}
		BlockEntity be = level.getBlockEntity(neighborPos);
		if (be instanceof IEuNode node) {
			return node.canConnectEu(dir.getOpposite());
		}
		// Fallback check by block type so placement preview works even before BE loads
		return neighborState.getBlock() instanceof Ic2GeneratorBlock
			|| neighborState.getBlock() instanceof Ic2StorageBlock
			|| neighborState.getBlock() instanceof Ic2TransformerBlock
			|| neighborState.getBlock() instanceof Ic2MachineBlock
			|| neighborState.getBlock() instanceof com.felgyle.ir.ic2.reactor.Ic2ReactorBlock
			|| neighborState.getBlock() instanceof com.felgyle.ir.ic2.reactor.Ic2ReactorChamberBlock
			|| neighborState.getBlock() instanceof Ic2MassFabricatorBlock
			|| neighborState.getBlock() instanceof Ic2MinerBlock
			|| neighborState.getBlock() instanceof Ic2PumpBlock
			|| neighborState.getBlock() instanceof Ic2TeleporterBlock
			|| neighborState.getBlock() instanceof Ic2MagnetizerBlock
			|| neighborState.getBlock() instanceof Ic2LuminatorBlock
			|| neighborState.getBlock() instanceof Ic2TeslaCoilBlock
			|| neighborState.getBlock() instanceof Ic2ElectrolyzerBlock
			|| neighborState.getBlock() instanceof Ic2TerraformerBlock
			|| neighborState.getBlock() instanceof Ic2CropMatronBlock;
	}

	public static BlockState copyConnections(final BlockState from, final BlockState to) {
		BlockState result = to
			.setValue(WATERLOGGED, from.getValue(WATERLOGGED))
			.setValue(POWERED, from.getValue(POWERED));
		for (BooleanProperty prop : PROPERTY_BY_DIRECTION.values()) {
			result = result.setValue(prop, from.getValue(prop));
		}
		return result;
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack stack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hitResult
	) {
		if (stack.is(Ic2Items.RUBBER)) {
			Block nextBlock = this.cableType.insulatedVariant();
			if (nextBlock != null) {
				if (!level.isClientSide()) {
					level.setBlock(pos, copyConnections(state, nextBlock.defaultBlockState()), Block.UPDATE_ALL);
					if (!player.getAbilities().instabuild) {
						stack.shrink(1);
					}
					level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1.2F);
				}
				return InteractionResult.SUCCESS;
			}
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}

	@Override
	protected VoxelShape getShape(
		final BlockState state,
		final BlockGetter level,
		final BlockPos pos,
		final CollisionContext context
	) {
		VoxelShape shape = this.coreShape;
		for (Map.Entry<Direction, BooleanProperty> entry : PROPERTY_BY_DIRECTION.entrySet()) {
			if (state.getValue(entry.getValue())) {
				shape = Shapes.or(shape, this.armShapes.get(entry.getKey()));
			}
		}
		return shape;
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected boolean isSignalSource(final BlockState state) {
		return this.cableType.special() == CableType.Special.DETECTOR;
	}

	@Override
	protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
		return this.cableType.special() == CableType.Special.DETECTOR && state.getValue(POWERED) ? 15 : 0;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2CableBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.CABLE) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2CableBlockEntity.serverTick(lvl, p, st, (Ic2CableBlockEntity) be);
	}
}
