package com.felgyle.ir.ic2.transport;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 6-way connecting IC2 Classic Item Transport Tube block covering all 16 tube types.
 */
public class Ic2TransportTubeBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;
	public static final BooleanProperty UP = BlockStateProperties.UP;
	public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

	private static final VoxelShape CORE = Block.box(4.5, 4.5, 4.5, 11.5, 11.5, 11.5);
	private static final VoxelShape ARM_N = Block.box(5, 5, 0, 11, 11, 5);
	private static final VoxelShape ARM_S = Block.box(5, 5, 11, 11, 11, 16);
	private static final VoxelShape ARM_W = Block.box(0, 5, 5, 5, 11, 11);
	private static final VoxelShape ARM_E = Block.box(11, 5, 5, 16, 11, 11);
	private static final VoxelShape ARM_U = Block.box(5, 11, 5, 11, 16, 11);
	private static final VoxelShape ARM_D = Block.box(5, 0, 5, 11, 5, 11);

	private final TubeType tubeType;

	public Ic2TransportTubeBlock(final TubeType tubeType, final BlockBehaviour.Properties properties) {
		super(properties);
		this.tubeType = tubeType;
		this.registerDefaultState(this.stateDefinition.any()
			.setValue(NORTH, false).setValue(SOUTH, false)
			.setValue(EAST, false).setValue(WEST, false)
			.setValue(UP, false).setValue(DOWN, false));
	}

	public TubeType getTubeType() {
		return this.tubeType;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN);
	}

	private boolean connectsTo(final LevelReader level, final BlockPos neighborPos) {
		BlockState st = level.getBlockState(neighborPos);
		if (st.getBlock() instanceof Ic2TransportTubeBlock) {
			return true;
		}
		return level.getBlockEntity(neighborPos) instanceof net.minecraft.world.Container;
	}

	private BlockState computeConnections(final LevelReader level, final BlockPos pos, final BlockState base) {
		return base
			.setValue(NORTH, connectsTo(level, pos.north()))
			.setValue(SOUTH, connectsTo(level, pos.south()))
			.setValue(EAST, connectsTo(level, pos.east()))
			.setValue(WEST, connectsTo(level, pos.west()))
			.setValue(UP, connectsTo(level, pos.above()))
			.setValue(DOWN, connectsTo(level, pos.below()));
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return computeConnections(context.getLevel(), context.getClickedPos(), this.defaultBlockState());
	}

	@Override
	protected BlockState updateShape(
		final BlockState state, final LevelReader level, final ScheduledTickAccess scheduledTickAccess,
		final BlockPos pos, final Direction direction, final BlockPos neighborPos, final BlockState neighborState, final RandomSource random
	) {
		return computeConnections(level, pos, state);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		VoxelShape shape = CORE;
		if (state.getValue(NORTH)) shape = Shapes.or(shape, ARM_N);
		if (state.getValue(SOUTH)) shape = Shapes.or(shape, ARM_S);
		if (state.getValue(EAST)) shape = Shapes.or(shape, ARM_E);
		if (state.getValue(WEST)) shape = Shapes.or(shape, ARM_W);
		if (state.getValue(UP)) shape = Shapes.or(shape, ARM_U);
		if (state.getValue(DOWN)) shape = Shapes.or(shape, ARM_D);
		return shape;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2TransportTubeBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.TRANSPORT_TUBE ? null
			: (lvl, p, st, be) -> Ic2TransportTubeBlockEntity.serverTick(lvl, p, st, (Ic2TransportTubeBlockEntity) be);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider mp ? mp : null;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Ic2TransportTubeBlockEntity be) {
			if (this.tubeType.hasFilterGui()) {
				player.openMenu(be);
			} else if (this.tubeType == TubeType.TELEPORT) {
				be.cycleChannel();
				player.sendOverlayMessage(be.getStatusMessage());
			} else {
				player.sendOverlayMessage(be.getStatusMessage());
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isSignalSource(final BlockState state) {
		return this.tubeType == TubeType.REDSTONE;
	}

	@Override
	protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
		if (this.tubeType == TubeType.REDSTONE && level.getBlockEntity(pos) instanceof Ic2TransportTubeBlockEntity be) {
			return be.isEmittingRedstone() ? 15 : 0;
		}
		return 0;
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Ic2TransportTubeBlockEntity be) {
			Containers.dropContents(level, pos, be);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}
}
