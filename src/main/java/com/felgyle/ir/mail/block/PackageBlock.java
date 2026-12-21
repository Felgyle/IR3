package com.felgyle.ir.mail.block;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Placeable 3D Package / Sealed Package block that preserves its packed items and wax seal!
 */
public class PackageBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	private static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 10.0D, 14.0D);

	public PackageBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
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
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity placer, final ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PackageBlockEntity be) {
			be.setStoredPackage(stack.copyWithCount(1));
		}
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PackageBlockEntity be) {
			ItemStack pkg = be.getStoredPackage();
			if (pkg.isEmpty()) {
				pkg = new ItemStack(this.asItem());
			}
			if (pkg.getItem() == ModItems.SEALED_PACKAGE) {
				if (!MailData.canUnseal(pkg, player)) {
					player.sendOverlayMessage(Component.literal("Запечатано душевной печатью! Только адресат может открыть.").withStyle(ChatFormatting.RED));
					return InteractionResult.CONSUME;
				}
				ItemStack unsealed = MailData.createUnsealedCopy(pkg);
				be.setStoredPackage(unsealed);
				level.playSound(null, pos, ModSounds.ITEM_PAPER_TEAR, SoundSource.BLOCKS, 0.9F, 1.0F);
				player.sendOverlayMessage(Component.literal("Печать сломана! Нажмите ПКМ ещё раз, чтобы распаковать.").withStyle(ChatFormatting.YELLOW));
				return InteractionResult.SUCCESS;
			}
			// Unpack contents and break block cleanly
			for (ItemStack content : MailData.getPackageContents(pkg)) {
				if (!content.isEmpty()) {
					if (!player.getInventory().add(content.copy())) {
						level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, content.copy()));
					}
				}
			}
			be.setStoredPackage(ItemStack.EMPTY);
			level.playSound(null, pos, ModSounds.PAPER_BREAK, SoundSource.BLOCKS, 0.9F, 1.0F);
			level.removeBlock(pos, false);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (!level.isClientSide() && !player.isCreative() && level.getBlockEntity(pos) instanceof PackageBlockEntity be) {
			ItemStack pkg = be.getStoredPackage();
			if (!pkg.isEmpty()) {
				level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.3D, pos.getZ() + 0.5D, pkg.copy()));
				be.setStoredPackage(ItemStack.EMPTY);
				level.removeBlock(pos, false);
				return state;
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
		return new PackageBlockEntity(pos, state);
	}
}
