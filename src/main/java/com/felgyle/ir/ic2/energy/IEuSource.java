package com.felgyle.ir.ic2.energy;

import net.minecraft.core.Direction;

/**
 * EU producer (generator, energy storage output face, transformer output face).
 */
public interface IEuSource extends IEuNode {
	boolean emitsEuTo(Direction side);

	int getSourcePacketSize();

	int getAvailableEu();
}
