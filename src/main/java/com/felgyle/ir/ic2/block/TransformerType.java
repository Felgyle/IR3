package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.energy.EuTier;

/**
 * Specifications for Stage 1 IC2 Classic EU Voltage Transformers (LV, MV, HV).
 */
public enum TransformerType {
	LV("lv_transformer", EuTier.LV, EuTier.MV),
	MV("mv_transformer", EuTier.MV, EuTier.HV),
	HV("hv_transformer", EuTier.HV, EuTier.EV);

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
