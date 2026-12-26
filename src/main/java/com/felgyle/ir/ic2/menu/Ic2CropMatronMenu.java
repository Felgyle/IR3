package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2CropMatronBlock;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class Ic2CropMatronMenu extends AbstractContainerMenu {
	private final Container container;
	private final ContainerData data;

	public Ic2CropMatronMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(Ic2CropMatronBlock.Ic2CropMatronBlockEntity.CONTAINER_SIZE), new SimpleContainerData(2));
	}

	public Ic2CropMatronMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data
	) {
		super(Ic2Menus.CROP_MATRON, containerId);
		this.container = container;
		this.data = data;

		// 3x3 supply columns matching gui_crop_matron.png (x = 62, 98, 134; y = 20, 38, 56)
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) {
				this.addSlot(new Slot(container, row * 3 + col, 62 + col * 36, 20 + row * 18) {
					@Override
					public boolean mayPlace(final ItemStack stack) {
						return stack.is(Ic2Items.FERTILIZER) || stack.is(Ic2Items.HYDRATION_CELL) || stack.is(Ic2Items.WEED_EX);
					}
				});
			}
		}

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
		if (slotIndex < 9) {
			if (!this.moveItemStackTo(stack, 9, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.is(Ic2Items.FERTILIZER) || stack.is(Ic2Items.HYDRATION_CELL) || stack.is(Ic2Items.WEED_EX)) {
			if (!this.moveItemStackTo(stack, 0, 9, false)) {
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
