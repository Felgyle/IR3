package com.okoro4ok.ir.world.level.block;

import com.okoro4ok.ir.registry.ModBlockEntities;
import com.okoro4ok.ir.world.level.block.entity.CrucibleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Melting crucible block with a directional pouring spout, 4-input + 1-output container GUI,
 * lava bucket filling, progressive slag darkening (4/8/16/32 ingots), and slag dumping.
 */
public class CrucibleBlock extends HorizontalDirectionalBlock implements EntityBlock {
	public static final EnumProperty<CrucibleContent> CONTENT = EnumProperty.create("content", CrucibleContent.class);
	/** Matches vanilla {@link Entity#lavaIgnite()} duration (15 seconds = 300 ticks). */
	public static final int LAVA_BURN_TICKS = 15 * 20;

	private static final VoxelShape INSIDE = Block.box(2.0, 4.0, 2.0, 14.0, 16.0, 14.0);
	private static final VoxelShape LIQUID_COLLISION_SHAPE = Block.box(2.0, 4.0, 2.0, 14.0, 14.0, 14.0);
	private static final VoxelShape SHAPE = Shapes.join(
		Shapes.block(),
		Shapes.or(
			Block.box(0.0, 0.0, 4.0, 16.0, 3.0, 12.0),
			Block.box(4.0, 0.0, 0.0, 12.0, 3.0, 16.0),
			Block.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0),
			INSIDE
		),
		BooleanOp.ONLY_FIRST
	);

	public CrucibleBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(CONTENT, CrucibleContent.EMPTY)
		);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState()
			.setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(CONTENT, CrucibleContent.EMPTY);
	}

	@Override
	protected VoxelShape getShape(
		final BlockState state,
		final BlockGetter level,
		final BlockPos pos,
		final CollisionContext context
	) {
		return SHAPE;
	}

	@Override
	protected VoxelShape getInteractionShape(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return INSIDE;
	}

	@Override
	protected VoxelShape getEntityInsideCollisionShape(
		final BlockState state,
		final BlockGetter level,
		final BlockPos pos,
		final Entity entity
	) {
		return state.getValue(CONTENT).hasLiquid() ? LIQUID_COLLISION_SHAPE : Shapes.empty();
	}

	@Override
	protected void entityInside(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Entity entity,
		final InsideBlockEffectApplier effectApplier,
		final boolean isPrecise
	) {
		CrucibleContent content = state.getValue(CONTENT);
		if (!content.hasLiquid()) {
			return;
		}
		effectApplier.apply(InsideBlockEffectType.CLEAR_FREEZE);
		effectApplier.apply(InsideBlockEffectType.LAVA_IGNITE);
		effectApplier.runAfter(InsideBlockEffectType.LAVA_IGNITE, Entity::lavaHurt);

		if (!level.isClientSide() && entity instanceof LivingEntity living) {
			if (content.appliesNausea()) {
				applyDurationEffect(living, MobEffects.NAUSEA, LAVA_BURN_TICKS);
			}
			if (content.appliesPoison()) {
				applyDurationEffect(living, MobEffects.POISON, LAVA_BURN_TICKS);
			}
		}
	}

	private static void applyDurationEffect(
		final LivingEntity living,
		final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
		final int durationTicks
	) {
		MobEffectInstance existing = living.getEffect(effect);
		if (existing == null || existing.getDuration() < durationTicks - 20) {
			living.addEffect(new MobEffectInstance(effect, durationTicks, 0));
		}
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack itemStack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hitResult
	) {
		CrucibleContent content = state.getValue(CONTENT);

		// Pour fresh lava into an empty crucible.
		if (content == CrucibleContent.EMPTY && itemStack.is(Items.LAVA_BUCKET)) {
			if (!level.isClientSide()) {
				player.setItemInHand(hand, ItemUtils.createFilledResult(itemStack, player, new ItemStack(Items.BUCKET)));
				if (level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
					crucible.resetMeltState();
				}
				level.setBlock(pos, state.setValue(CONTENT, CrucibleContent.LAVA), Block.UPDATE_ALL);
				level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
				level.gameEvent(player, GameEvent.FLUID_PLACE, pos);
			}
			return InteractionResult.SUCCESS;
		}

		// Scoop clean lava back into a Lava Bucket.
		if (content == CrucibleContent.LAVA && itemStack.is(Items.BUCKET)) {
			if (!level.isClientSide()) {
				player.setItemInHand(hand, ItemUtils.createFilledResult(itemStack, player, new ItemStack(Items.LAVA_BUCKET)));
				if (level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
					crucible.resetMeltState();
				}
				level.setBlock(pos, state.setValue(CONTENT, CrucibleContent.EMPTY), Block.UPDATE_ALL);
				level.playSound(null, pos, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
				level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
			}
			return InteractionResult.SUCCESS;
		}

		// Dump used slag / waste using an empty bucket (bucket stays empty).
		if (content.isSlag() && itemStack.is(Items.BUCKET)) {
			dumpSlag(level, pos, state, player);
			return InteractionResult.SUCCESS;
		}

		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos worldPosition, final BlockState blockState) {
		return new CrucibleBlockEntity(worldPosition, blockState);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> blockEntityType
	) {
		if (level.isClientSide() || blockEntityType != ModBlockEntities.CRUCIBLE) {
			return null;
		}
		return (lvl, pos, blockState, be) -> CrucibleBlockEntity.serverTick(lvl, pos, blockState, (CrucibleBlockEntity) be);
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
		// Allow Shift + right-click with an empty hand to dump waste slag directly.
		if (player.isShiftKeyDown() && state.getValue(CONTENT).isSlag()) {
			dumpSlag(level, pos, state, player);
			return InteractionResult.SUCCESS;
		}

		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
			player.openMenu(crucible);
		}
		return InteractionResult.SUCCESS;
	}

	private static void dumpSlag(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (!level.isClientSide()) {
			if (level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
				crucible.resetMeltState();
			}
			level.setBlock(pos, state.setValue(CONTENT, CrucibleContent.EMPTY), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1.0F);
			if (level instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
					ParticleTypes.LARGE_SMOKE,
					pos.getX() + 0.5,
					pos.getY() + 0.9,
					pos.getZ() + 0.5,
					8,
					0.2,
					0.15,
					0.2,
					0.02
				);
			}
			level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
		}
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
		builder.add(FACING, CONTENT);
	}
}
