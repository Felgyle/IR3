package com.felgyle.ir.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cosmic Black Hole hazard ported from bSpace-v2.4:
 * Emits swirling dark violet vortex particles; SpaceManager pulls nearby survival players/entities
 * inside its event horizon and kills on contact.
 */
public class BlackHoleBlock extends Block {
	public BlackHoleBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		double cx = pos.getX() + 0.5D;
		double cy = pos.getY() + 0.5D;
		double cz = pos.getZ() + 0.5D;
		for (int i = 0; i < 4; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0D;
			double dist = 1.6D + random.nextDouble() * 3.8D;
			double dy = (random.nextDouble() - 0.5D) * 2.2D;
			double px = cx + Math.cos(angle) * dist;
			double py = cy + dy;
			double pz = cz + Math.sin(angle) * dist;
			level.addParticle(
				i == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.PORTAL,
				px, py, pz,
				(cx - px) * 0.45D,
				(cy - py) * 0.45D,
				(cz - pz) * 0.45D
			);
		}
		if (random.nextInt(3) == 0) {
			level.addParticle(ParticleTypes.SMOKE, cx + (random.nextDouble() - 0.5D), cy + (random.nextDouble() - 0.5D), cz + (random.nextDouble() - 0.5D), 0.0D, 0.0D, 0.0D);
		}
	}
}
