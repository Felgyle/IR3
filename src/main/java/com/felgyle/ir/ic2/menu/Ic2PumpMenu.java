package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2PumpBlockEntity;
import com.felgyle.ir.ic2.energy.IElectricItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Ic2PumpMenu extends AbstractContainerMenu {
	private final Container container;
	private final ContainerData data;

	public Ic2PumpMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(Ic2PumpBlockEntity.CONTAINER_SIZE), new SimpleContainerData(3));
	}

	public Ic2PumpMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data
	) {
		super(Ic2Menus.PUMP, containerId);
		this.container = container;
		this.data = data;

		this.addSlot(new Slot(container, Ic2PumpBlockEntity.SLOT_CONTAINER_IN, 122, 17) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.is(Ic2Items.EMPTY_CELL) || stack.is(Items.BUCKET);
			}
		});
		this.addSlot(new Slot(container, Ic2PumpBlockEntity.SLOT_CONTAINER_OUT, 122, 53) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}
		});
		this.addSlot(new Slot(container, Ic2PumpBlockEntity.SLOT_BATTERY, 62, 53) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.getItem() instanceof IElectricItem;
			}
		});

		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
		}

		this.addDataSlots(data);
	}

	public int getStoredEu() {
		return this.data.get(0);
	}

	public int getMaxEu() {
		return Math.max(1, this.data.get(1));
	}

	public int getProgress() {
		return this.data.get(2);
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		if (slotIndex < 3) {
			if (!this.moveItemStackTo(stack, 3, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.is(Ic2Items.EMPTY_CELL) || stack.is(Items.BUCKET)) {
			if (!this.moveItemStackTo(stack, 0, 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.getItem() instanceof IElectricItem) {
			if (!this.moveItemStackTo(stack, 2, 3, false)) {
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
		return copy;
	}
}
