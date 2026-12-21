package com.felgyle.ir.client.renderer.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Render state for Envelope Pigeon and Charred Pigeon (plumage variant, wing flap, cargo mode:
 * 0 = none, 1 = package [hat + backpack], 2 = letter [hat + 3D letter in beak]).
 */
public class PigeonRenderState extends LivingEntityRenderState {
	public static final int CARGO_NONE = 0;
	public static final int CARGO_PACKAGE = 1;
	public static final int CARGO_LETTER = 2;

	public int variant = 0;
	public int cargoType = CARGO_NONE;
	public boolean charred = false;
	public float flapAngle = 0.0F;
	public boolean flying = false;
}
