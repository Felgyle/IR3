package com.okoro4ok.ir.cosmetic;

import com.okoro4ok.ir.registry.ModAttachments;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Container adapter backed directly by the player's synced {@link ModAttachments#COSMETIC_EQUIPMENT} attachment.
 */
public final class CosmeticEquipmentContainer implements Container {
	private final Player owner;

	public CosmeticEquipmentContainer(final Player owner) {
		this.owner = owner;
	}

	@Override
	public int getContainerSize() {
		return CosmeticSlotType.SLOT_COUNT;
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean isEmpty() {
		return ModAttachments.getCosmeticEquipment(this.owner).isEmpty();
	}

	@Override
	public ItemStack getItem(final int slot) {
		CosmeticSlotType type = CosmeticSlotType.byContainerIndex(slot);
		if (type == null) {
			return ItemStack.EMPTY;
		}
		return ModAttachments.getCosmeticEquipment(this.owner).get(type).copy();
	}

	@Override
	public ItemStack removeItem(final int slot, final int amount) {
		if (amount <= 0) {
			return ItemStack.EMPTY;
		}
		CosmeticSlotType type = CosmeticSlotType.byContainerIndex(slot);
		if (type == null) {
			return ItemStack.EMPTY;
		}
		CosmeticEquipmentData data = ModAttachments.getCosmeticEquipment(this.owner);
		ItemStack existing = data.get(type);
		if (existing.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack mutable = existing.copy();
		ItemStack taken = mutable.split(amount);
		ModAttachments.setCosmeticEquipment(this.owner, data.with(type, mutable));
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(final int slot) {
		CosmeticSlotType type = CosmeticSlotType.byContainerIndex(slot);
		if (type == null) {
			return ItemStack.EMPTY;
		}
		CosmeticEquipmentData data = ModAttachments.getCosmeticEquipment(this.owner);
		ItemStack existing = data.get(type);
		if (existing.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ModAttachments.setCosmeticEquipment(this.owner, data.with(type, ItemStack.EMPTY));
		return existing.copy();
	}

	@Override
	public void setItem(final int slot, final ItemStack stack) {
		CosmeticSlotType type = CosmeticSlotType.byContainerIndex(slot);
		if (type == null) {
			return;
		}
		CosmeticEquipmentData data = ModAttachments.getCosmeticEquipment(this.owner);
		ItemStack clamped = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(Math.min(stack.getCount(), this.getMaxStackSize()));
		ModAttachments.setCosmeticEquipment(this.owner, data.with(type, clamped));
	}

	@Override
	public void setChanged() {
	}

	@Override
	public boolean stillValid(final Player player) {
		return player == this.owner;
	}

	@Override
	public void clearContent() {
		ModAttachments.setCosmeticEquipment(this.owner, CosmeticEquipmentData.EMPTY);
	}
}
