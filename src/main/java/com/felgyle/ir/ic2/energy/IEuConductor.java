package com.felgyle.ir.ic2.energy;

/**
 * Conductive EU cable block entity.
 */
public interface IEuConductor extends IEuNode {
	int getMaxPacket();

	double getEuLossPerBlock();

	boolean isConducting();

	boolean isInsulated();

	void onEuPassed(int euDelivered, int packetVoltage);

	void onCableOverload(int packetVoltage);
}
