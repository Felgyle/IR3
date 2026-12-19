package com.okoro4ok.ir.world.level.block;

import com.okoro4ok.ir.registry.ModBlockEntities;
import com.okoro4ok.ir.world.level.block.entity.SewingTableBlockEntity;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Tailoring / sewing table workstation block with 3x3 crafting grid GUI and directional tabletop + spool-stand hitbox.
 */
public class SewingTableBlock extends HorizontalDirectionalBlock implements EntityBlock {
	public static final BooleanProperty WORKING = BooleanProperty.create("working");

	private static final VoxelShape TABLE_BASE = Shapes.or(
		Block.box(0.0, 7.25, 0.0, 16.0, 12.0, 16.0),
		Block.box(1.0, 0.0, 1.0, 3.0, 10.5, 3.0),
		Block.box(13.0, 0.0, 1.0, 15.0, 10.5, 3.0),
		Block.box(1.0, 0.0, 13.0, 3.0, 10.5, 15.0),
		Block.box(13.0, 0.0, 13.0, 15.0, 10.5, 15.0)
	);

	// Spool stand occupies (10.2..14.2, 12..22.1, 10.2..14.2) in the default NORTH model orientation.
	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
		Direction.NORTH, Shapes.or(TABLE_BASE, Block.box(10.0, 12.0, 10.0, 14.4, 22.0, 14.4)),
		Direction.EAST, Shapes.or(TABLE_BASE, Block.box(1.6, 12.0, 10.0, 6.0, 22.0, 14.4)),
		Direction.SOUTH, Shapes.or(TABLE_BASE, Block.box(1.6, 12.0, 1.6, 6.0, 22.0, 6.0)),
		Direction.WEST, Shapes.or(TABLE_BASE, Block.box(10.0, 12.0, 1.6, 14.4, 22.0, 6.0))
	);

	public SewingTableBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WORKING, false));
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(
		final BlockState state,
		final BlockGetter level,
		final BlockPos pos,
		final CollisionContext context
	) {
		return SHAPES.getOrDefault(state.getValue(FACING), TABLE_BASE);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos worldPosition, final BlockState blockState) {
		return new SewingTableBlockEntity(worldPosition, blockState);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> blockEntityType
	) {
		if (blockEntityType != ModBlockEntities.SEWING_TABLE) {
			return null;
		}
		if (level.isClientSide()) {
			return (lvl, pos, blockState, be) -> SewingTableBlockEntity.clientTick(lvl, pos, blockState, (SewingTableBlockEntity) be);
		}
		return (lvl, pos, blockState, be) -> SewingTableBlockEntity.serverTick(lvl, pos, blockState, (SewingTableBlockEntity) be);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider menuProvider ? menuProvider : null;
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final BlockHitResult hitResult
	) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SewingTableBlockEntity table) {
			player.openMenu(table);
		}
		return InteractionResult.SUCCESS;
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

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, WORKING);
	}
}
