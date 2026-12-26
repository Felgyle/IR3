package com.felgyle.ir.ic2.energy;

import net.minecraft.core.Direction;

/**
 * EU consumer (machine, energy storage input face, transformer input face).
 */
public interface IEuSink extends IEuNode {
	boolean acceptsEuFrom(Direction side);

	int getMaxInputPacket();

	int getDemandedEu();

	/**
	 * Injects EU into this sink. Returns the amount of EU actually accepted.
	 */
	int injectEu(Direction fromSide, int amount, int packetVoltage);
}
