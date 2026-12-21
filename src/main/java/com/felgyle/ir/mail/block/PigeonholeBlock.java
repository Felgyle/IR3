package com.felgyle.ir.mail.block;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.registry.ModBlockEntities;
import com.felgyle.ir.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Envelope Pigeonhole block: houses up to 3 courier pigeons, accumulates waste over time
 * (scoopable with a shovel for Bone Meal), and dispatches couriers for nearby mailboxes.
 */
public class PigeonholeBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final IntegerProperty WASTE_LEVEL = IntegerProperty.create("waste_level", 0, 5);

	public PigeonholeBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(WASTE_LEVEL, 0)
		);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, WASTE_LEVEL);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState()
			.setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(WASTE_LEVEL, 0);
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack stack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hit
	) {
		int waste = state.getValue(WASTE_LEVEL);
		if (waste > 0 && stack.is(ItemTags.SHOVELS)) {
			if (!level.isClientSide()) {
				level.setBlock(pos, state.setValue(WASTE_LEVEL, 0), 3);
				ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, Math.max(1, waste));
				MailData.giveOrDrop(player, boneMeal);
				level.playSound(null, pos, ModSounds.PIGEONHOLE_SCOOP, SoundSource.BLOCKS, 0.9F, 1.0F);
			}
			return InteractionResult.SUCCESS;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PigeonholeBlockEntity hole) {
			if (player.isShiftKeyDown() && level instanceof ServerLevel serverLevel && hole.getPigeonCount() > 0) {
				hole.releaseOnePigeon(serverLevel, false);
			} else {
				player.sendOverlayMessage(
					Component.literal("Голубятня: " + hole.getPigeonCount() + "/3 голубей (отходы: " + state.getValue(WASTE_LEVEL) + "/5)")
						.withStyle(ChatFormatting.YELLOW)
				);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof PigeonholeBlockEntity hole) {
			hole.releaseAllPigeons(serverLevel);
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
		return new PigeonholeBlockEntity(pos, state);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return null;
		}
		return createTickerHelper(type, ModBlockEntities.PIGEONHOLE, PigeonholeBlockEntity::serverTick);
	}
}
