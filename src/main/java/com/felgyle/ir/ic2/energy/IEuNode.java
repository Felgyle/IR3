package com.felgyle.ir.ic2.energy;

import net.minecraft.core.Direction;

/**
 * Marker interface for any block entity participating in the IC2 EU energy network.
 */
public interface IEuNode {
	boolean canConnectEu(Direction side);
}
