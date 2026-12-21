package com.felgyle.ir.mail.block;

import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Envelope Mailbox block: receives mail by world-unique address, opens hatch when unread mail arrives,
 * can be placed standing or hanging, and opens the 18-slot inbox + outgoing dispatch GUI.
 */
public class MailboxBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	private static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 15.0D, 14.0D);

	public MailboxBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(HANGING, false)
				.setValue(OPEN, false)
		);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HANGING, OPEN);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		boolean hanging = context.getClickedFace() == Direction.DOWN;
		return this.defaultBlockState()
			.setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(HANGING, hanging)
			.setValue(OPEN, false);
	}

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity placer, final ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox) {
			String defaultName = placer != null ? placer.getName().getString() : ("Mailbox-" + pos.getX() + "-" + pos.getZ());
			// Make unique if another mailbox already has the player's name
			if (MailDeliveryManager.findMailbox(defaultName) != null) {
				int suffix = 2;
				while (MailDeliveryManager.findMailbox(defaultName + " #" + suffix) != null) {
					suffix++;
				}
				defaultName = defaultName + " #" + suffix;
			}
			mailbox.setAddress(serverLevel, defaultName);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox) {
			MailDeliveryManager.registerMailbox(serverLevel, pos, mailbox.getAddress());
			MailDeliveryManager.flushForMailbox(mailbox);
			mailbox.markRead();
			level.playSound(null, pos, ModSounds.MAILBOX_OPEN, SoundSource.BLOCKS, 0.85F, 1.0F);
			player.openMenu(mailbox);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		MailDeliveryManager.unregisterMailboxPos(level.dimension(), pos);
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
	}

	@Override
	public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level instanceof ServerLevel serverLevel) {
			MailDeliveryManager.unregisterMailboxPos(serverLevel.dimension(), pos);
			if (level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox) {
				Containers.dropContents(level, pos, mailbox);
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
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
	public @Nullable BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new MailboxBlockEntity(pos, state);
	}
}
