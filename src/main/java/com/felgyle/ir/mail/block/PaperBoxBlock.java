package com.felgyle.ir.mail.block;

import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stackable cardboard Paper Box block (1..5 boxes in 1 block space) that crushes and breaks if fallen on from height!
 */
public class PaperBoxBlock extends Block {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final IntegerProperty BOXES = IntegerProperty.create("boxes", 1, 5);

	private static final VoxelShape[] SHAPES = {
		Block.box(1.0D, 0.0D, 1.0D, 15.0D, 4.0D, 15.0D),
		Block.box(1.0D, 0.0D, 1.0D, 15.0D, 7.0D, 15.0D),
		Block.box(1.0D, 0.0D, 1.0D, 15.0D, 10.0D, 15.0D),
		Block.box(1.0D, 0.0D, 1.0D, 15.0D, 13.0D, 15.0D),
		Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D)
	};

	public PaperBoxBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(AXIS, Direction.Axis.X)
				.setValue(BOXES, 1)
		);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, BOXES);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES[Math.max(0, Math.min(4, state.getValue(BOXES) - 1))];
	}

	@Override
	protected boolean canBeReplaced(final BlockState state, final BlockPlaceContext context) {
		if (!context.isSecondaryUseActive() && context.getItemInHand().is(ModItems.PAPER_BOX) && state.getValue(BOXES) < 5) {
			return true;
		}
		return super.canBeReplaced(state, context);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
		if (existing.is(this)) {
			return existing.setValue(BOXES, Math.min(5, existing.getValue(BOXES) + 1));
		}
		return this.defaultBlockState()
			.setValue(AXIS, context.getHorizontalDirection().getAxis())
			.setValue(BOXES, 1);
	}

	@Override
	public void fallOn(final Level level, final BlockState state, final BlockPos pos, final Entity entity, final double fallDistance) {
		if (!level.isClientSide() && fallDistance >= 1.5D) {
			level.playSound(null, pos, ModSounds.PAPER_FALL, SoundSource.BLOCKS, 1.0F, 0.9F);
			level.destroyBlock(pos, true, entity);
			entity.causeFallDamage(fallDistance, 0.35F, level.damageSources().fall());
			return;
		}
		super.fallOn(level, state, pos, entity, fallDistance);
	}
}
