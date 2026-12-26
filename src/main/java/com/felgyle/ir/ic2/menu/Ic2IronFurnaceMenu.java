package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container menu for the classic IC2 Iron Furnace (exact pixel layout matching gui_iron_furnace.png).
 */
public class Ic2IronFurnaceMenu extends AbstractContainerMenu {
	private static final int CONTAINER_SLOTS = Ic2IronFurnaceBlockEntity.CONTAINER_SIZE;
	private static final int DATA_COUNT = 4;

	private final Container container;
	private final ContainerData data;

	public Ic2IronFurnaceMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public Ic2IronFurnaceMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data
	) {
		super(Ic2Menus.IRON_FURNACE, containerId);
		checkContainerSize(container, CONTAINER_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(playerInventory.player);

		this.addSlot(new Slot(container, Ic2IronFurnaceBlockEntity.SLOT_INPUT, 56, 17));
		this.addSlot(new Slot(container, Ic2IronFurnaceBlockEntity.SLOT_FUEL, 56, 53));
		this.addSlot(new Slot(container, Ic2IronFurnaceBlockEntity.SLOT_OUTPUT, 116, 35) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}
		});

		this.addStandardInventorySlots(playerInventory, 8, 84);
		this.addDataSlots(data);
	}

	public int getBurnTime() {
		return this.data.get(0);
	}

	public int getBurnDuration() {
		return Math.max(1, this.data.get(1));
	}

	public int getCookProgress() {
		return this.data.get(2);
	}

	public int getCookTotal() {
		return Math.max(1, this.data.get(3));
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
			if (index < CONTAINER_SLOTS) {
				if (!this.moveItemStackTo(stack, CONTAINER_SLOTS, CONTAINER_SLOTS + 36, true)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.moveItemStackTo(stack, 0, 2, false)) {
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
