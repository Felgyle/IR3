package com.felgyle.ir.ic2.transport;

/**
 * All 8 authentic IC2 Classic Fluid Transport Pipe & Pump variants.
 */
public enum PipeType {
	SMALL("small_pipe", 1000, 100),
	CAPACITY("capacity_pipe", 4000, 500),
	PRESSURE("pressure_pipe", 4000, 1000),
	DETECTOR("detector_pipe", 2000, 250),
	SPLITTER("splitter_pipe", 2000, 250),
	VOID("void_pipe", 4000, 1000),
	SIMPLE_PUMP("simple_fluid_pump", 2000, 200),
	ELECTRIC_PUMP("electric_fluid_pump", 4000, 1000);

	private final String id;
	private final int capacityMb;
	private final int transferRate;

	PipeType(final String id, final int capacityMb, final int transferRate) {
		this.id = id;
		this.capacityMb = capacityMb;
		this.transferRate = transferRate;
	}

	public String id() {
		return this.id;
	}

	public int capacityMb() {
		return this.capacityMb;
	}

	public int transferRate() {
		return this.transferRate;
	}
}
