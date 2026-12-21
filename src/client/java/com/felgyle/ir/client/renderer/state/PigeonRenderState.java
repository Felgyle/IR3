package com.felgyle.ir.client.renderer.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Render state for Envelope Pigeon and Charred Pigeon (variant plumage, wing flap, courier hat/backpack).
 */
public class PigeonRenderState extends LivingEntityRenderState {
	public int variant = 0;
	public boolean delivering = false;
	public boolean charred = false;
	public float flapAngle = 0.0F;
	public boolean flying = false;
}
