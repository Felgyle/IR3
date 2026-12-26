package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.energy.EuTier;

/**
 * Specifications for all IC2 Classic EU Energy Storage blocks (BatBox, MFE, MFSU, PESU, ESU, ISU,
 * plus UUID-locked Personal BatBox / MFE / MFSU).
 */
public enum StorageType {
	BATBOX("batbox", EuTier.LV, 40_000, false),
	MFE("mfe", EuTier.MV, 600_000, false),
	MFSU("mfsu", EuTier.HV, 10_000_000, false),
	PESU("pesu", EuTier.EV, 100_000_000, false),
	ESU("esu", EuTier.IV, 250_000_000, false),
	ISU("isu", EuTier.LUV, 500_000_000, false),
	PERSONAL_BATBOX("personal_batbox", EuTier.LV, 40_000, true),
	PERSONAL_MFE("personal_mfe", EuTier.MV, 600_000, true),
	PERSONAL_MFSU("personal_mfsu", EuTier.HV, 10_000_000, true);

	private final String id;
	private final EuTier tier;
	private final int capacity;
	private final boolean personal;

	StorageType(final String id, final EuTier tier, final int capacity, final boolean personal) {
		this.id = id;
		this.tier = tier;
		this.capacity = capacity;
		this.personal = personal;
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

	public boolean isPersonal() {
		return this.personal;
	}

	public static StorageType byOrdinal(final int ordinal) {
		StorageType[] all = values();
		return all[Math.max(0, Math.min(all.length - 1, ordinal))];
	}
}
