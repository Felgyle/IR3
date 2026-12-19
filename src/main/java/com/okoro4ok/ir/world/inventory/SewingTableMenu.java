package com.okoro4ok.ir.world.inventory;

import com.okoro4ok.ir.registry.ModMenus;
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
 * Container menu for the Sewing Table: 3x3 cloth crafting grid (slots 0..8), 1 output slot (9),
 * and standard player inventory (10..45) with synced progress data.
 */
public class SewingTableMenu extends AbstractContainerMenu {
	public static final int GRID_SIZE = 3;
	public static final int INPUT_SLOT_COUNT = GRID_SIZE * GRID_SIZE;
	public static final int OUTPUT_SLOT = INPUT_SLOT_COUNT;
	public static final int CONTAINER_SLOT_COUNT = INPUT_SLOT_COUNT + 1;
	public static final int DATA_COUNT = 3;

	private static final int INV_START = CONTAINER_SLOT_COUNT;
	private static final int HOTBAR_START = INV_START + 27;
	private static final int INV_END = HOTBAR_START + 9;

	public static final int GRID_ORIGIN_X = 20;
	public static final int GRID_ORIGIN_Y = 15;
	public static final int OUTPUT_SLOT_X = 137;
	public static final int OUTPUT_SLOT_Y = 64;

	private final Container container;
	private final ContainerData data;

	public SewingTableMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(CONTAINER_SLOT_COUNT), new SimpleContainerData(DATA_COUNT));
	}

	public SewingTableMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data
	) {
		super(ModMenus.SEWING_TABLE, containerId);
		checkContainerSize(container, CONTAINER_SLOT_COUNT);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(playerInventory.player);

		for (int row = 0; row < GRID_SIZE; row++) {
			for (int col = 0; col < GRID_SIZE; col++) {
				int index = row * GRID_SIZE + col;
				this.addSlot(new Slot(container, index, GRID_ORIGIN_X + col * 18, GRID_ORIGIN_Y + row * 18));
			}
		}

		this.addSlot(new Slot(container, OUTPUT_SLOT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}
		});

		this.addStandardInventorySlots(playerInventory, 8, 105);
		this.addDataSlots(data);
	}

	public int getProgress() {
		return this.data.get(0);
	}

	public int getMaxProgress() {
		return Math.max(1, this.data.get(1));
	}

	public boolean isWorking() {
		return this.data.get(2) != 0;
	}

	public boolean isForContainer(final Container target) {
		return this.container == target;
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int slotIndex) {
		ItemStack moved = ItemStack.EMPTY;
		Slot slot = this.slots.get(slotIndex);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			moved = stack.copy();
			if (slotIndex == OUTPUT_SLOT) {
				if (!this.moveItemStackTo(stack, INV_START, INV_END, true)) {
					return ItemStack.EMPTY;
				}
				slot.onQuickCraft(stack, moved);
			} else if (slotIndex < INPUT_SLOT_COUNT) {
				if (!this.moveItemStackTo(stack, INV_START, INV_END, false)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.moveItemStackTo(stack, 0, INPUT_SLOT_COUNT, false)) {
				if (slotIndex < HOTBAR_START) {
					if (!this.moveItemStackTo(stack, HOTBAR_START, INV_END, false)) {
						return ItemStack.EMPTY;
					}
				} else if (!this.moveItemStackTo(stack, INV_START, HOTBAR_START, false)) {
					return ItemStack.EMPTY;
				}
			}

			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}

			if (stack.getCount() == moved.getCount()) {
				return ItemStack.EMPTY;
			}

			slot.onTake(player, stack);
		}
		return moved;
	}

	@Override
	public void removed(final Player player) {
		super.removed(player);
		this.container.stopOpen(player);
	}
}
