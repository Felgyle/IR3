package com.felgyle.ir.client.pancake;

/**
 * Duck interface implemented on {@code LivingEntityRenderState} by {@code LivingEntityPancakeRenderStateMixin}.
 */
public interface PancakeRenderStateAccess {
	float ir$getPancakeSquish();

	boolean ir$isPancakeFatal();

	void ir$setPancakeSquish(float squish, boolean fatal);
}
