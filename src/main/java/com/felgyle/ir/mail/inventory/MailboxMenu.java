package com.felgyle.ir.mail.inventory;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Container menu for MailboxBlock: 18 inbox slots (2x9 grid) + 1 outgoing mail dispatch slot.
 */
public class MailboxMenu extends AbstractContainerMenu {
	private final Container container;
	private final @Nullable MailboxBlockEntity mailbox;

	public MailboxMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(MailboxBlockEntity.CONTAINER_SIZE), null);
	}

	public MailboxMenu(final int containerId, final Inventory playerInventory, final MailboxBlockEntity mailbox) {
		this(containerId, playerInventory, mailbox, mailbox);
	}

	private MailboxMenu(
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final @Nullable MailboxBlockEntity mailbox
	) {
		super(ModMenus.MAILBOX, containerId);
		this.container = container;
		this.mailbox = mailbox;
		container.startOpen(playerInventory.player);

		// 18 inbox slots (2 rows of 9)
		for (int row = 0; row < 2; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(container, col + row * 9, 8 + col * 18, 36 + row * 18));
			}
		}

		// Slot 18: Outgoing dispatch slot (accepts letters & packages)
		this.addSlot(new Slot(container, MailboxBlockEntity.OUTGOING_SLOT, 8, 82) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return MailData.isMailable(stack);
			}
		});

		// Player inventory
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 114 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 172));
		}
	}

	public @Nullable MailboxBlockEntity getMailbox() {
		return this.mailbox;
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		ItemStack copy = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			copy = stack.copy();
			if (index < MailboxBlockEntity.CONTAINER_SIZE) {
				if (!this.moveItemStackTo(stack, MailboxBlockEntity.CONTAINER_SIZE, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (MailData.isMailable(stack)) {
				if (!this.moveItemStackTo(stack, MailboxBlockEntity.OUTGOING_SLOT, MailboxBlockEntity.CONTAINER_SIZE, false)) {
					if (!this.moveItemStackTo(stack, 0, MailboxBlockEntity.INBOX_SIZE, false)) {
						return ItemStack.EMPTY;
					}
				}
			} else if (!this.moveItemStackTo(stack, 0, MailboxBlockEntity.INBOX_SIZE, false)) {
				return ItemStack.EMPTY;
			}
			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
		}
		return copy;
	}

	@Override
	public void removed(final Player player) {
		super.removed(player);
		this.container.stopOpen(player);
	}
}
