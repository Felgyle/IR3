package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.energy.EuTier;

/**
 * Specifications for IC2 Classic EU Voltage Transformers (LV, MV, HV, EV, IV, and Adjustable).
 */
public enum TransformerType {
	LV("lv_transformer", EuTier.LV, EuTier.MV),
	MV("mv_transformer", EuTier.MV, EuTier.HV),
	HV("hv_transformer", EuTier.HV, EuTier.EV),
	EV("ev_transformer", EuTier.EV, EuTier.IV),
	IV("iv_transformer", EuTier.IV, EuTier.LUV),
	ADJUSTABLE("adjustable_transformer", EuTier.LV, EuTier.LUV);

	private final String id;
	private final EuTier lowTier;
	private final EuTier highTier;

	TransformerType(final String id, final EuTier lowTier, final EuTier highTier) {
		this.id = id;
		this.lowTier = lowTier;
		this.highTier = highTier;
	}

	public String id() {
		return this.id;
	}

	public EuTier lowTier() {
		return this.lowTier;
	}

	public EuTier highTier() {
		return this.highTier;
	}
}
