package com.felgyle.ir.ic2.transport;

/**
 * All 16 authentic IC2 Classic Item Transport Tube variants.
 */
public enum TubeType {
	BASE("transport_tube", false),
	EXTRACTION("extraction_tube", false),
	FILTERED_EXTRACTION("filtered_extraction_tube", true),
	INSERTION("insertion_tube", false),
	FILTER("filter_tube", true),
	ROUND_ROBIN("round_robin_tube", false),
	REQUEST("request_tube", true),
	PROVIDER("provider_tube", false),
	STACKING("stacking_tube", false),
	TELEPORT("teleport_tube", false),
	VOID("void_tube", false),
	PICKUP("pickup_tube", false),
	DIRECTIONAL("directional_tube", false),
	LIMITER("limiter_tube", true),
	REDSTONE("redstone_tube", false),
	SPEED("speed_tube", false),
	// Stage 10 Extra Tubes
	HOVER("hover_tube", false),
	SWITCH("switch_tube", false),
	DROPPING("dropping_tube", false),
	DYEING("dyeing_tube", false),
	COLOR_FILTER("color_filter_tube", true),
	FLUID("fluid_tube", false),
	STICKY("sticky_tube", false);

	private final String id;
	private final boolean hasFilterGui;

	TubeType(final String id, final boolean hasFilterGui) {
		this.id = id;
		this.hasFilterGui = hasFilterGui;
	}

	public String id() {
		return this.id;
	}

	public boolean hasFilterGui() {
		return this.hasFilterGui;
	}
}
