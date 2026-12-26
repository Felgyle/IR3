package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2TradeOMatBlock;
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
 * Trade-O-Mat menu (owner configures Demand/Offer & 18 stock slots; customers interact with Pay/Receive slots).
 */
public class Ic2TradeOMatMenu extends AbstractContainerMenu {
	private final Container container;
	private final ContainerData data;

	public Ic2TradeOMatMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.CONTAINER_SIZE), new SimpleContainerData(1), true);
	}

	public Ic2TradeOMatMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data,
		final boolean isOwner
	) {
		super(Ic2Menus.TRADE_O_MAT, containerId);
		this.container = container;
		this.data = data;

		// Demand (0) and Offer (1) template slots
		this.addSlot(new Slot(container, Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_DEMAND, 26, 20) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return isOwner;
			}

			@Override
			public boolean mayPickup(final Player player) {
				return isOwner;
			}
		});
		this.addSlot(new Slot(container, Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_OFFER, 26, 48) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return isOwner;
			}

			@Override
			public boolean mayPickup(final Player player) {
				return isOwner;
			}
		});
		// Customer Pay In (2) and Goods Out (3)
		this.addSlot(new Slot(container, Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_PAY_IN, 116, 20));
		this.addSlot(new Slot(container, Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_GOODS_OUT, 116, 48) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}
		});
		// Owner stock 2x9 grid (slots 4..21)
		for (int row = 0; row < 2; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(container, 4 + row * 9 + col, 8 + col * 18, 80 + row * 18) {
					@Override
					public boolean mayPlace(final ItemStack stack) {
						return isOwner;
					}

					@Override
					public boolean mayPickup(final Player player) {
						return isOwner;
					}
				});
			}
		}

		// Player inventory
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 135 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 193));
		}
		this.addDataSlots(data);
	}

	public int getTotalTrades() {
		return this.data.get(0);
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem() || !slot.mayPickup(player)) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		if (slotIndex < 22) {
			if (!this.moveItemStackTo(stack, 22, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!this.moveItemStackTo(stack, 2, 3, false)) {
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
