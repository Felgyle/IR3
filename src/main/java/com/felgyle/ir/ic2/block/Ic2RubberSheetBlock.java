package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2Sounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Classic IC2 Rubber Sheet (Trampoline!): cushions 100% of fall damage and bounces entities high upward!
 */
public class Ic2RubberSheetBlock extends Block {
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);

	public Ic2RubberSheetBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	public void fallOn(final Level level, final BlockState state, final BlockPos pos, final Entity entity, final double fallDistance) {
		// Negate all fall damage when landing on Rubber Sheet!
		entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
		if (!entity.isSuppressingBounce() && fallDistance >= 0.4D) {
			Vec3 vel = entity.getDeltaMovement();
			double bounce = Math.min(1.5D, Math.sqrt(fallDistance) * 0.38D + 0.35D);
			entity.setDeltaMovement(vel.x, bounce, vel.z);
			if (!level.isClientSide() && fallDistance >= 1.5D) {
				level.playSound(null, pos, Ic2Sounds.TRAMPOLINE, SoundSource.BLOCKS, 0.9F, 1.0F);
			}
		}
	}
}
