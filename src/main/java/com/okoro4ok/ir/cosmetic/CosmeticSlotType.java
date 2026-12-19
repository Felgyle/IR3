package com.okoro4ok.ir.cosmetic;

import com.okoro4ok.ir.registry.ModItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Defines each functional cosmetic equipment slot, its InventoryMenu index, GUI position, and accepted item tag.
 */
public enum CosmeticSlotType {
	GLASSES(0, 46, 77, 8, ModItemTags.GLASSES),
	HAT(1, 47, 96, 8, ModItemTags.HATS),
	MASK(2, 48, 77, 8, ModItemTags.MASKS),
	EARS(3, 49, 96, 8, ModItemTags.EARS);

	public static final int SLOT_COUNT = values().length;

	private final int containerIndex;
	private final int menuSlotIndex;
	private final int slotX;
	private final int slotY;
	private final TagKey<Item> itemTag;

	CosmeticSlotType(
		final int containerIndex,
		final int menuSlotIndex,
		final int slotX,
		final int slotY,
		final TagKey<Item> itemTag
	) {
		this.containerIndex = containerIndex;
		this.menuSlotIndex = menuSlotIndex;
		this.slotX = slotX;
		this.slotY = slotY;
		this.itemTag = itemTag;
	}

	public int containerIndex() {
		return this.containerIndex;
	}

	public int menuSlotIndex() {
		return this.menuSlotIndex;
	}

	public int slotX() {
		return this.slotX;
	}

	public int slotY() {
		return this.slotY;
	}

	public TagKey<Item> itemTag() {
		return this.itemTag;
	}

	public boolean matches(final ItemStack stack) {
		return !stack.isEmpty() && stack.is(this.itemTag);
	}

	public static @Nullable CosmeticSlotType forStack(final ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		for (CosmeticSlotType type : values()) {
			if (stack.is(type.itemTag)) {
				return type;
			}
		}
		return null;
	}

	public static @Nullable CosmeticSlotType byContainerIndex(final int index) {
		for (CosmeticSlotType type : values()) {
			if (type.containerIndex == index) {
				return type;
			}
		}
		return null;
	}
}
