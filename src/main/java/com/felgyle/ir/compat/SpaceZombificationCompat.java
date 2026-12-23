package com.felgyle.ir.compat;

import com.felgyle.ir.space.SpaceZombificationHelper;
import net.minecraft.world.entity.LivingEntity;

/**
 * Version-isolated adapter for Piglin / Hoglin zombification prevention inside ir:space Nether spheres (MC 26.3).
 */
public final class SpaceZombificationCompat {
	private SpaceZombificationCompat() {
	}

	public static boolean adjustIsConverting(final LivingEntity entity, final boolean originalConverting) {
		if (!originalConverting) {
			return false;
		}
		return !SpaceZombificationHelper.shouldPreventZombification(entity);
	}
}
