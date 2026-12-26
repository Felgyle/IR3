package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlockEntity;
import com.felgyle.ir.ic2.reactor.ReactorComponentItem;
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
 * 9x6 Nuclear Reactor container menu matching authentic IC2 Classic {@code gui_reactor.png} (176x238).
 */
public class Ic2ReactorMenu extends AbstractContainerMenu {
	private final Container container;
	private final ContainerData data;

	public Ic2ReactorMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(Ic2ReactorBlockEntity.CONTAINER_SIZE), new SimpleContainerData(5));
	}

	public Ic2ReactorMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data
	) {
		super(Ic2Menus.NUCLEAR_REACTOR, containerId);
		this.container = container;
		this.data = data;

		// 6 rows x 9 cols starting at (8, 18), 18px spacing
		for (int r = 0; r < Ic2ReactorBlockEntity.ROWS; r++) {
			for (int c = 0; c < Ic2ReactorBlockEntity.MAX_COLS; c++) {
				final int col = c;
				this.addSlot(new Slot(container, r * Ic2ReactorBlockEntity.MAX_COLS + c, 8 + c * 18, 18 + r * 18) {
					@Override
					public boolean mayPlace(final ItemStack stack) {
						return col < getActiveCols() && stack.getItem() instanceof ReactorComponentItem;
					}

					@Override
					public boolean isActive() {
						return col < getActiveCols();
					}

					@Override
					public int getMaxStackSize() {
						return 1;
					}
				});
			}
		}

		// Player inventory (matches 176x238 panel: inv starts at y=156, hotbar at y=214)
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 156 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 214));
		}

		this.addDataSlots(data);
	}

	public int getHullHeat() {
		return this.data.get(0);
	}

	public int getMaxHeat() {
		return Math.max(1, this.data.get(1));
	}

	public int getOutputEu() {
		return this.data.get(2);
	}

	public int getActiveCols() {
		return Math.max(3, Math.min(9, this.data.get(3)));
	}

	public boolean isActive() {
		return this.data.get(4) != 0;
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
		int reactorSlots = Ic2ReactorBlockEntity.CONTAINER_SIZE;
		if (slotIndex < reactorSlots) {
			if (!this.moveItemStackTo(stack, reactorSlots, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.getItem() instanceof ReactorComponentItem) {
			if (!this.moveItemStackTo(stack, 0, reactorSlots, false)) {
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
