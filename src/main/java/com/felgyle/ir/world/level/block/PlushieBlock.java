package com.felgyle.ir.world.level.block;

import com.felgyle.ir.registry.ModSounds;
import com.felgyle.ir.world.item.PlushieItem;
import com.felgyle.ir.world.level.block.entity.PlushieBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Placeable player Plushie block:
 * - Right Click: squash-and-stretch deformation animation + random squeaky/meow sound!
 * - Shift + Right Click: cycle between 4 poses (SIT_DOWN -> SIT_UP -> STAND -> STAR -> SIT_DOWN).
 * - Preserves the owning player's ResolvableProfile when picked or broken.
 */
public class PlushieBlock extends BaseEntityBlock {
	// 8 directions (4 cardinals + 4 diagonals, 45° steps). 0 = North (-Z), 1 = NE, 2 = East (+X), ..., 7 = NW.
	public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 7);
	public static final EnumProperty<PlushiePose> POSE = EnumProperty.create("pose", PlushiePose.class);
	public static final BooleanProperty SHOW_CAPE = BooleanProperty.create("show_cape");

	private static final VoxelShape SHAPE_SITTING = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 11.0D, 12.0D);
	private static final VoxelShape SHAPE_STANDING = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 14.0D, 12.0D);

	public PlushieBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(ROTATION, 0)
				.setValue(POSE, PlushiePose.SIT_DOWN)
				.setValue(SHOW_CAPE, true)
		);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new PlushieBlockEntity(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		PlushiePose pose = state.getValue(POSE);
		return (pose == PlushiePose.STAND || pose == PlushiePose.STAR) ? SHAPE_STANDING : SHAPE_SITTING;
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		int rot = Mth.floor((context.getRotation() * 8.0F / 360.0F) + 0.5F) & 7;
		boolean showCape = PlushieItem.isCapeEnabled(context.getItemInHand());
		return this.defaultBlockState()
			.setValue(ROTATION, rot)
			.setValue(POSE, PlushiePose.SIT_DOWN)
			.setValue(SHOW_CAPE, showCape);
	}

	@Override
	public void setPlacedBy(
		final Level level,
		final BlockPos pos,
		final BlockState state,
		final @Nullable LivingEntity placer,
		final ItemStack stack
	) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PlushieBlockEntity be) {
			ResolvableProfile profile = stack.get(net.minecraft.core.component.DataComponents.PROFILE);
			if (profile == null && placer instanceof net.minecraft.server.level.ServerPlayer sp) {
				profile = ResolvableProfile.createResolved(sp.getGameProfile());
			}
			if (profile != null) {
				be.setOwnerProfile(profile);
			}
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
		if (player.isShiftKeyDown()) {
			return cyclePose(level, pos, state);
		}
		return triggerTap(level, pos, state);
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
		if (player.isShiftKeyDown()) {
			if (stack.getItem() instanceof PlushieItem) {
				// Let Shift + Right Click with another plushie place it next to this one normally
				return InteractionResult.TRY_WITH_EMPTY_HAND;
			}
			return cyclePose(level, pos, state);
		}
		return triggerTap(level, pos, state);
	}

	private InteractionResult triggerTap(final Level level, final BlockPos pos, final BlockState state) {
		if (!level.isClientSide()) {
			level.blockEvent(pos, this, PlushieBlockEntity.EVENT_TAP, 0);
			float pitch = 0.94F + level.getRandom().nextFloat() * 0.14F;
			level.playSound(null, pos, ModSounds.PLUSHIE_TAP, SoundSource.BLOCKS, 1.0F, pitch);
		}
		return InteractionResult.SUCCESS;
	}

	public void toggleCape(final Level level, final BlockPos pos, final BlockState state) {
		if (!level.isClientSide()) {
			boolean next = !state.getValue(SHOW_CAPE);
			level.setBlock(pos, state.setValue(SHOW_CAPE, next), Block.UPDATE_ALL);
			level.blockEvent(pos, this, PlushieBlockEntity.EVENT_TAP, 0);
			float pitch = 0.94F + level.getRandom().nextFloat() * 0.14F;
			level.playSound(null, pos, ModSounds.PLUSHIE_TAP, SoundSource.BLOCKS, 1.0F, pitch);
		}
	}

	private InteractionResult cyclePose(final Level level, final BlockPos pos, final BlockState state) {
		if (!level.isClientSide()) {
			PlushiePose next = state.getValue(POSE).next();
			level.setBlock(pos, state.setValue(POSE, next), Block.UPDATE_ALL);
			level.blockEvent(pos, this, PlushieBlockEntity.EVENT_TAP, 0);
			level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1.15F + next.ordinal() * 0.08F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected ItemStack getCloneItemStack(
		final LevelReader level,
		final BlockPos pos,
		final BlockState state,
		final boolean includeData
	) {
		if (level.getBlockEntity(pos) instanceof PlushieBlockEntity be) {
			return be.createItemStack();
		}
		return super.getCloneItemStack(level, pos, state, includeData);
	}

	@Override
	protected List<ItemStack> getDrops(final BlockState state, final LootParams.Builder builder) {
		BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		if (be instanceof PlushieBlockEntity plushieBe) {
			return List.of(plushieBe.createItemStack());
		}
		return super.getDrops(state, builder);
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		int delta = switch (rotation) {
			case CLOCKWISE_90 -> 2;
			case CLOCKWISE_180 -> 4;
			case COUNTERCLOCKWISE_90 -> 6;
			default -> 0;
		};
		return state.setValue(ROTATION, (state.getValue(ROTATION) + delta) & 7);
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		int r = state.getValue(ROTATION);
		return switch (mirror) {
			case LEFT_RIGHT -> state.setValue(ROTATION, (4 - r) & 7);
			case FRONT_BACK -> state.setValue(ROTATION, (8 - r) & 7);
			default -> state;
		};
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ROTATION, POSE, SHOW_CAPE);
	}
}
