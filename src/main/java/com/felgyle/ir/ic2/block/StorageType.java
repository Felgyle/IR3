package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.energy.EuTier;

/**
 * Specifications for Stage 1 IC2 Classic EU Energy Storage blocks (BatBox, MFE, MFSU).
 */
public enum StorageType {
	BATBOX("batbox", EuTier.LV, 40_000),
	MFE("mfe", EuTier.MV, 600_000),
	MFSU("mfsu", EuTier.HV, 10_000_000);

	private final String id;
	private final EuTier tier;
	private final int capacity;

	StorageType(final String id, final EuTier tier, final int capacity) {
		this.id = id;
		this.tier = tier;
		this.capacity = capacity;
	}

	public String id() {
		return this.id;
	}

	public EuTier tier() {
		return this.tier;
	}

	public int capacity() {
		return this.capacity;
	}

	public static StorageType byOrdinal(final int ordinal) {
		StorageType[] all = values();
		return all[Math.max(0, Math.min(all.length - 1, ordinal))];
	}
}
