package com.felgyle.ir.client.pancake;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;

/**
 * Tracks active Pancake Mace squish animations client-side for both surviving and fatally smashed living entities.
 */
public final class PancakeSquishTracker {
	private static final long SURVIVE_TOTAL_MS = 1050L;
	private static final long SURVIVE_DOWN_MS = 90L;
	private static final long SURVIVE_HOLD_END_MS = 360L;
	private static final float FATAL_SQUISH_MS = 150.0F;

	private record Entry(long startMs, boolean fatal) {
	}

	private static final Map<Integer, Entry> ENTRIES = new ConcurrentHashMap<>();

	private PancakeSquishTracker() {
	}

	public static void record(final int entityId, final boolean fatal) {
		ENTRIES.put(entityId, new Entry(System.currentTimeMillis(), fatal));
	}

	/**
	 * Computes current squish factor for an entity.
	 * Returns {@code 0.0F} if not currently squished; positive values flatten toward a pancake,
	 * small negative values indicate elastic rebound overshoot after surviving a smash.
	 */
	public static float sample(final int entityId, final boolean isDying, final float deathTime, final boolean[] outFatal) {
		Entry entry = ENTRIES.get(entityId);
		if (entry == null) {
			outFatal[0] = false;
			return 0.0F;
		}
		long elapsed = System.currentTimeMillis() - entry.startMs();
		if (elapsed < 0L) {
			outFatal[0] = entry.fatal();
			return 0.0F;
		}
		if (entry.fatal() || isDying) {
			outFatal[0] = true;
			if (deathTime > 0.0F) {
				return Mth.clamp(deathTime / 2.5F, 0.0F, 1.0F);
			}
			return Mth.clamp(elapsed / FATAL_SQUISH_MS, 0.0F, 1.0F);
		}
		outFatal[0] = false;
		if (elapsed >= SURVIVE_TOTAL_MS) {
			ENTRIES.remove(entityId, entry);
			return 0.0F;
		}
		if (elapsed <= SURVIVE_DOWN_MS) {
			float u = elapsed / (float) SURVIVE_DOWN_MS;
			return 1.0F - (1.0F - u) * (1.0F - u);
		}
		if (elapsed <= SURVIVE_HOLD_END_MS) {
			return 1.0F;
		}
		float u = (elapsed - SURVIVE_HOLD_END_MS) / (float) (SURVIVE_TOTAL_MS - SURVIVE_HOLD_END_MS);
		float decay = (float) Math.exp(-4.6D * u);
		return decay * (float) Math.cos(u * Math.PI * 2.5D);
	}
}
