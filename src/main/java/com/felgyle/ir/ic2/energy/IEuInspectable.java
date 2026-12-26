package com.felgyle.ir.ic2.energy;

import net.minecraft.network.chat.Component;

/**
 * Implemented by IC2 Classic cables, generators, storages, transformers, and machines
 * to report live EU telemetry when right-clicked with the EU-Reader.
 */
public interface IEuInspectable {
	Component getEuReaderReport();
}
