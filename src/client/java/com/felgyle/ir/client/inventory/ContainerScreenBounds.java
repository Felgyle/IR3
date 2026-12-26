package com.felgyle.ir.client.inventory;

/**
 * Exposes protected container screen origin coordinates ({@code leftPos}, {@code topPos})
 * to client integrations such as JEI GUI handlers without reflection.
 */
public interface ContainerScreenBounds {
	int ir$getLeftPos();

	int ir$getTopPos();

	int ir$getImageWidth();
}
