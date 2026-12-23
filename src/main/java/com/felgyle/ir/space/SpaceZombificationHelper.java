package com.felgyle.ir.space;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Prevents Nether mobs that zombify outside the Nether (Piglin, PiglinBrute, Hoglin) from zombifying
 * while inside any Nether-biome sphere in ir:space.
 */
public final class SpaceZombificationHelper {
	private SpaceZombificationHelper() {
	}

	public static boolean shouldPreventZombification(final LivingEntity entity) {
		Level level = entity.level();
		if (!SpaceDimensions.isSpace(level)) {
			return false;
		}
		Holder<Biome> biome = level.getBiome(entity.blockPosition());
		if (biome.is(BiomeTags.IS_NETHER)) {
			return true;
		}
		return biome.unwrapKey()
			.map(k -> BiomeDomeBuilder.isNetherFamily(BiomeDomeBuilder.classify(k.identifier(), biome.value())))
			.orElse(false);
	}
}
