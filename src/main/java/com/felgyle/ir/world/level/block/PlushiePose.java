package com.felgyle.ir.world.level.block;

import net.minecraft.util.StringRepresentable;

/**
 * The 4 display poses for a placed player Plushie (cycled with Shift + Right Click).
 */
public enum PlushiePose implements StringRepresentable {
	SIT_DOWN("sit_down"),
	SIT_UP("sit_up"),
	STAND("stand"),
	STAR("star");

	private final String name;

	PlushiePose(final String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}

	public PlushiePose next() {
		PlushiePose[] all = values();
		return all[(this.ordinal() + 1) % all.length];
	}
}
