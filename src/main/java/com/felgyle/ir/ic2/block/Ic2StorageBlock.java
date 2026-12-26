package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * 6-way directional IC2 Classic EU Energy Storage block (BatBox, MFE, MFSU).
 * The dot face ({@link #FACING}) outputs EU; all other 5 faces accept EU!
 */
public class Ic2StorageBlock extends Block implements EntityBlock, IWrenchable {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	private final StorageType storageType;

	public Ic2StorageBlock(final StorageType storageType, final BlockBehaviour.Properties properties) {
		super(properties);
		this.storageType = storageType;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	public StorageType getStorageType() {
		return this.storageType;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2StorageBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.STORAGE) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2StorageBlockEntity.serverTick(lvl, p, st, (Ic2StorageBlockEntity) be);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider provider ? provider : null;
	}

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final net.minecraft.world.entity.@Nullable LivingEntity placer, final ItemStack stack) {
		if (!level.isClientSide() && this.storageType.isPersonal() && placer instanceof Player p
			&& level.getBlockEntity(pos) instanceof Ic2StorageBlockEntity storage) {
			storage.setOwner(p.getUUID(), p.getScoreboardName());
		}
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final BlockHitResult hitResult
	) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Ic2StorageBlockEntity storage) {
			if (this.storageType.isPersonal() && !storage.canAccess(player)) {
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.ir.ic2.personal_locked", storage.getOwnerName()));
				return InteractionResult.CONSUME;
			}
			player.openMenu(storage);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isSignalSource(final BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
		if (level.getBlockEntity(pos) instanceof Ic2StorageBlockEntity storage) {
			return storage.isEmittingRedstone() ? 15 : 0;
		}
		return 0;
	}

	@Override
	protected boolean hasAnalogOutputSignal(final BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos, final Direction direction) {
		if (level.getBlockEntity(pos) instanceof Ic2StorageBlockEntity storage) {
			int cap = Math.max(1, this.storageType.capacity());
			return Math.min(15, (int) ((long) storage.getStoredEu() * 15L / cap));
		}
		return 0;
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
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
		if (level.getBlockEntity(pos) instanceof Ic2StorageBlockEntity storage) {
			Containers.dropContents(level, pos, storage);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}
}
