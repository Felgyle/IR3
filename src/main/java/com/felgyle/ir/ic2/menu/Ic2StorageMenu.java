package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2StorageBlockEntity;
import com.felgyle.ir.ic2.block.StorageType;
import com.felgyle.ir.ic2.energy.IElectricItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Container menu for BatBox, MFE, and MFSU:
 * charge slot (56, 17), discharge slot (56, 53), 4 player armor slots (8, 8..62),
 * and redstone behavior button (buttonId == 0).
 */
public class Ic2StorageMenu extends AbstractContainerMenu {
	private static final int CONTAINER_SLOTS = Ic2StorageBlockEntity.CONTAINER_SIZE;
	private static final int DATA_COUNT = 6;
	private static final EquipmentSlot[] ARMOR_SLOTS = {
		EquipmentSlot.HEAD,
		EquipmentSlot.CHEST,
		EquipmentSlot.LEGS,
		EquipmentSlot.FEET
	};

	private final Container container;
	private final ContainerData data;
	private final @Nullable Ic2StorageBlockEntity storageBlockEntity;

	public Ic2StorageMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT), null);
	}

	public Ic2StorageMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data,
		final @Nullable Ic2StorageBlockEntity storageBlockEntity
	) {
		super(Ic2Menus.STORAGE, containerId);
		checkContainerSize(container, CONTAINER_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		this.storageBlockEntity = storageBlockEntity;
		container.startOpen(playerInventory.player);

		// Charge slot (56, 17)
		this.addSlot(new Slot(container, Ic2StorageBlockEntity.SLOT_CHARGE, 56, 17) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.getItem() instanceof IElectricItem;
			}
		});
		// Discharge slot (56, 53)
		this.addSlot(new Slot(container, Ic2StorageBlockEntity.SLOT_DISCHARGE, 56, 53) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.getItem() instanceof IElectricItem;
			}
		});

		// 4 player armor slots on the left column (8, 8..62) matching gui_electric_block.png!
		for (int i = 0; i < 4; i++) {
			final EquipmentSlot equipSlot = ARMOR_SLOTS[i];
			this.addSlot(new Slot(playerInventory, 39 - i, 8, 8 + i * 18) {
				@Override
				public int getMaxStackSize() {
					return 1;
				}

				@Override
				public boolean mayPlace(final ItemStack stack) {
					return playerInventory.player.getEquipmentSlotForItem(stack) == equipSlot;
				}
			});
		}

		this.addStandardInventorySlots(playerInventory, 8, 84);
		this.addDataSlots(data);
	}

	@Override
	public boolean clickMenuButton(final Player player, final int id) {
		if (id == 0 && this.storageBlockEntity != null) {
			this.storageBlockEntity.cycleRedstoneMode();
			return true;
		}
		return false;
	}

	public int getStoredEu() {
		return (this.data.get(0) & 0xFFFF) | ((this.data.get(1) & 0xFFFF) << 16);
	}

	public int getCapacity() {
		return Math.max(1, (this.data.get(2) & 0xFFFF) | ((this.data.get(3) & 0xFFFF) << 16));
	}

	public int getRedstoneMode() {
		return this.data.get(4);
	}

	public StorageType getStorageType() {
		return StorageType.byOrdinal(this.data.get(5));
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		ItemStack moved = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			moved = stack.copy();
			int invStart = CONTAINER_SLOTS + 4;
			if (index < CONTAINER_SLOTS) {
				if (!this.moveItemStackTo(stack, invStart, invStart + 36, true)) {
					return ItemStack.EMPTY;
				}
			} else if (stack.getItem() instanceof IElectricItem) {
				if (!this.moveItemStackTo(stack, 0, CONTAINER_SLOTS, false)) {
					return ItemStack.EMPTY;
				}
			} else {
				return ItemStack.EMPTY;
			}
			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
		}
		return moved;
	}
}
