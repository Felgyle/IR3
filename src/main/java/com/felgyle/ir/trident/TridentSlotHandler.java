package com.felgyle.ir.trident;

import com.felgyle.ir.registry.ModAttachments;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;

/**
 * Returns a thrown trident back to the exact hotbar/offhand slot it was thrown from.
 */
public final class TridentSlotHandler {
	private TridentSlotHandler() {
	}

	public static boolean addItemToInventory(final ThrownTrident thrownTrident, final Player player, final ItemStack itemStack) {
		Integer stored = thrownTrident.getAttached(ModAttachments.TRIDENT_SLOT);
		int tridentSlot = stored != null ? stored : -1;
		Inventory inventory = player.getInventory();
		int slot = findSlotAtIndex(inventory, tridentSlot);
		if (slot != -1) {
			inventory.setItem(slot, itemStack.copy());
			inventory.getItem(slot).setPopTime(5);
			itemStack.setCount(0);
			return true;
		}
		return inventory.add(itemStack);
	}

	private static int findSlotAtIndex(final Inventory inventory, final int slot) {
		if (slot != -1 && slot < inventory.getContainerSize() && inventory.getItem(slot).isEmpty()) {
			return slot;
		}
		return inventory.getSelectedItem().isEmpty() ? inventory.getSelectedSlot() : -1;
	}
}
