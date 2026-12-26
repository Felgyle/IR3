package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2MassFabricatorBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class Ic2MassFabricatorMenu extends AbstractContainerMenu {
	private final Container container;
	private final ContainerData data;

	public Ic2MassFabricatorMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(Ic2MassFabricatorBlockEntity.CONTAINER_SIZE), new SimpleContainerData(3));
	}

	public Ic2MassFabricatorMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data
	) {
		super(Ic2Menus.MASS_FABRICATOR, containerId);
		this.container = container;
		this.data = data;

		// Output UU-Matter slot
		this.addSlot(new Slot(container, Ic2MassFabricatorBlockEntity.SLOT_OUTPUT, 84, 15) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}
		});
		// Amplifier slot (Scrap / Scrap Box)
		this.addSlot(new Slot(container, Ic2MassFabricatorBlockEntity.SLOT_AMPLIFIER, 80, 56) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.is(Ic2Items.SCRAP) || stack.is(Ic2Items.SCRAP_BOX);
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

	public int getProgressPermille() {
		return this.data.get(0);
	}

	public int getAmplifier() {
		return (this.data.get(1) & 0xFFFF) | ((this.data.get(2) & 0xFFFF) << 16);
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
		if (slotIndex < 2) {
			if (!this.moveItemStackTo(stack, 2, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.is(Ic2Items.SCRAP) || stack.is(Ic2Items.SCRAP_BOX)) {
			if (!this.moveItemStackTo(stack, 1, 2, false)) {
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
