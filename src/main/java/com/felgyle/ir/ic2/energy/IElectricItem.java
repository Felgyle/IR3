package com.felgyle.ir.ic2.energy;

import net.minecraft.world.item.ItemStack;

/**
 * Classic IC2 rechargeable / electric item interface (batteries, crystals, tools, armor).
 */
public interface IElectricItem {
	int getMaxEu(ItemStack stack);

	EuTier getTier(ItemStack stack);

	int getTransferLimit(ItemStack stack);

	boolean canProvideEnergy(ItemStack stack);
}
