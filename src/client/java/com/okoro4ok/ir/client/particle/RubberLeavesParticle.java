package com.okoro4ok.ir.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FallingLeavesParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Falling rubber leaf particle whose visual quad scale compensates for the artist's 16x16 canvas
 * (where the leaf occupies ~4x5 pixels in the center, compared to vanilla's tightly cropped 5x5 leaf sprites)
 * without altering the source PNG textures or enlarging the ground collision box.
 */
public final class RubberLeavesParticle extends FallingLeavesParticle {
	private static final float CANVAS_TO_VANILLA_LEAF_RATIO = 16.0F / 5.0F;

	private RubberLeavesParticle(final ClientLevel level, final double x, final double y, final double z, final TextureAtlasSprite sprite) {
		super(level, x, y, z, sprite, 0.07F, 10.0F, true, false, 2.0F, 0.021F);
		this.quadSize *= CANVAS_TO_VANILLA_LEAF_RATIO;
	}

	public static final class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(final SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(
			final SimpleParticleType options,
			final ClientLevel level,
			final double x,
			final double y,
			final double z,
			final double xAux,
			final double yAux,
			final double zAux,
			final RandomSource random
		) {
			return new RubberLeavesParticle(level, x, y, z, this.sprites.get(random));
		}
	}
}
