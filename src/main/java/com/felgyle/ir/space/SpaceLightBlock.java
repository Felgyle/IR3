package com.felgyle.ir.space;

import com.felgyle.ir.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible, collision-free creative light block (ir:space_light_0 .. ir:space_light_15).
 * - Emits its fixed light level (0..15) in air or waterlogged.
 * - Invisible to normal players; visible as a numbered lightbulb marker particle client-side
 *   and targetable whenever a player holds ANY space_light_* item in main hand or off hand.
 * - Never melts snow or ice (see SpaceLightMeltingHelper).
 */
public class SpaceLightBlock extends Block implements SimpleWaterloggedBlock {
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	private final int lightEmissionLevel;

	public SpaceLightBlock(final int lightEmissionLevel, final BlockBehaviour.Properties properties) {
		super(properties);
		this.lightEmissionLevel = Math.max(0, Math.min(15, lightEmissionLevel));
		this.registerDefaultState(this.stateDefinition.any().setValue(WATERLOGGED, false));
	}

	public int getLightEmissionLevel() {
		return this.lightEmissionLevel;
	}

	public static boolean isSpaceLightBlock(final Block block) {
		return block instanceof SpaceLightBlock;
	}

	public static boolean isSpaceLightState(final BlockState state) {
		return state != null && state.getBlock() instanceof SpaceLightBlock;
	}

	public static boolean isSpaceLightItem(final Item item) {
		return item instanceof BlockItem blockItem && blockItem.getBlock() instanceof SpaceLightBlock;
	}

	public static boolean isSpaceLightStack(final ItemStack stack) {
		return stack != null && !stack.isEmpty() && isSpaceLightItem(stack.getItem());
	}

	public static boolean isHoldingSpaceLight(final LivingEntity entity) {
		return entity != null && (isSpaceLightStack(entity.getMainHandItem()) || isSpaceLightStack(entity.getOffhandItem()));
	}

	public static boolean isHoldingSpaceLight(final CollisionContext context) {
		if (context instanceof EntityCollisionContext ecc && ecc.getEntity() instanceof LivingEntity living) {
			return isHoldingSpaceLight(living);
		}
		for (Block block : ModBlocks.SPACE_LIGHTS) {
			if (context.isHoldingItem(block.asItem())) {
				return true;
			}
		}
		return false;
	}

	public static BlockState stateForLevel(final int level, final boolean waterlogged) {
		int clamped = Math.max(0, Math.min(15, level));
		BlockState base = ModBlocks.SPACE_LIGHTS[clamped].defaultBlockState();
		return waterlogged ? base.setValue(WATERLOGGED, true) : base;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
		return this.defaultBlockState().setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
	}

	@Override
	protected VoxelShape getShape(
		final BlockState state,
		final BlockGetter level,
		final BlockPos pos,
		final CollisionContext context
	) {
		return isHoldingSpaceLight(context) ? Shapes.block() : Shapes.empty();
	}

	@Override
	protected boolean propagatesSkylightDown(final BlockState state) {
		return state.getFluidState().isEmpty();
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected float getShadeBrightness(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return 1.0F;
	}

	@Override
	protected BlockState updateShape(
		final BlockState state,
		final LevelReader level,
		final ScheduledTickAccess ticks,
		final BlockPos pos,
		final Direction direction,
		final BlockPos neighborPos,
		final BlockState neighborState,
		final RandomSource random
	) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}
}
