package com.felgyle.ir.ic2.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Implemented by IC2 tools and armor that respond to the IC2 Mode Switch key ({@code M}).
 */
public interface IModeSwitchable {
	void switchMode(ServerPlayer player, ItemStack stack);
}
