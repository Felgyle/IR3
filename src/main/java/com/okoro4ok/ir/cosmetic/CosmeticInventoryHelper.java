package com.okoro4ok.ir.cosmetic;

import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Pure helper holding InventoryMenu cosmetic slot registration and Shift-click routing logic outside the Mixin.
 */
public final class CosmeticInventoryHelper {
	@FunctionalInterface
	public interface MoveItemCallback {
		boolean move(ItemStack stack, int startIndex, int endIndex, boolean reverse);
	}

	private CosmeticInventoryHelper() {
	}

	public static void appendCosmeticSlots(final Player owner, final Consumer<Slot> addSlot) {
		CosmeticEquipmentContainer container = new CosmeticEquipmentContainer(owner);
		for (CosmeticSlotType type : CosmeticSlotType.values()) {
			addSlot.accept(new CosmeticSlot(container, owner, type));
		}
	}

	/**
	 * Handles Creative-mode slot updates for our appended cosmetic slots (46..49),
	 * which vanilla ServerGamePacketListenerImpl rejects due to its hardcoded <= 45 bound.
	 */
	public static boolean tryHandleCreativeSlot(final ServerPlayer player, final int slotNum, final ItemStack itemStack) {
		if (!player.hasInfiniteMaterials()) {
			return false;
		}
		if (slotNum < CosmeticSlotType.GLASSES.menuSlotIndex() || slotNum >= player.inventoryMenu.slots.size()) {
			return false;
		}
		Slot slot = player.inventoryMenu.getSlot(slotNum);
		if (!(slot instanceof CosmeticSlot cosmeticSlot)) {
			return false;
		}
		if (!itemStack.isItemEnabled(player.level().enabledFeatures())) {
			return true;
		}
		boolean validItem = itemStack.isEmpty()
			|| (itemStack.getCount() <= cosmeticSlot.getMaxStackSize() && cosmeticSlot.mayPlace(itemStack));
		if (validItem) {
			cosmeticSlot.setByPlayer(itemStack);
			player.inventoryMenu.setRemoteSlot(slotNum, itemStack);
			player.inventoryMenu.broadcastChanges();
		}
		return true;
	}

	/**
	 * Handles Shift-click (quickMoveStack) to/from cosmetic slots.
	 * Returns {@code null} when vanilla quickMoveStack should handle the click normally.
	 */
	public static @Nullable ItemStack tryQuickMove(
		final InventoryMenu menu,
		final Player player,
		final int slotIndex,
		final MoveItemCallback moveCallback
	) {
		if (slotIndex < 0 || slotIndex >= menu.slots.size()) {
			return null;
		}
		Slot slot = menu.slots.get(slotIndex);
		if (!slot.hasItem()) {
			return null;
		}

		// Shift-clicking out of a cosmetic slot moves back into main inventory / hotbar.
		if (slot instanceof CosmeticSlot) {
			ItemStack stack = slot.getItem();
			ItemStack original = stack.copy();
			if (!moveCallback.move(stack, InventoryMenu.INV_SLOT_START, InventoryMenu.USE_ROW_SLOT_END, false)) {
				return ItemStack.EMPTY;
			}
			finalizeQuickMove(slot, player, stack, original);
			return original;
		}

		// Shift-clicking a wearable cosmetic item from main inventory / hotbar equips it into its matching cosmetic slot.
		if (slotIndex >= InventoryMenu.INV_SLOT_START && slotIndex < InventoryMenu.USE_ROW_SLOT_END) {
			ItemStack stack = slot.getItem();
			CosmeticSlotType targetType = CosmeticSlotType.forStack(stack);
			if (targetType != null) {
				int targetIndex = targetType.menuSlotIndex();
				if (targetIndex < menu.slots.size() && !menu.slots.get(targetIndex).hasItem()) {
					ItemStack original = stack.copy();
					if (!moveCallback.move(stack, targetIndex, targetIndex + 1, false)) {
						return ItemStack.EMPTY;
					}
					finalizeQuickMove(slot, player, stack, original);
					return original;
				}
			}
		}

		return null;
	}

	private static void finalizeQuickMove(final Slot slot, final Player player, final ItemStack remaining, final ItemStack original) {
		if (remaining.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, original);
		} else {
			slot.setChanged();
		}
		if (remaining.getCount() != original.getCount()) {
			slot.onTake(player, remaining);
		}
	}
}
