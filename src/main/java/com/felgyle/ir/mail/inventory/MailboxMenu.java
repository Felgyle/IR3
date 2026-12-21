package com.felgyle.ir.mail.inventory;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModMenus;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Container menu aligned pixel-perfectly to Envelope's mailbox.png (308x170):
 * - Slots 0..17: 6x3 inbox inside the left mail list panel
 * - Slot 18: Outgoing dispatch slot (222, 37)
 * - Slot 19: Daytime Pigeon Food slot (194, 21)
 * - Slot 20: Nighttime Courier Bat Food slot (194, 53)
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

		// 18 inbox slots (6 cols x 3 rows) inside left inbox panel
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 6; col++) {
				this.addSlot(new Slot(container, col + row * 6, 14 + col * 18, 26 + row * 18));
			}
		}

		// Slot 18: Outgoing mail dispatch slot (aligned to mailbox.png dispatch box)
		this.addSlot(new Slot(container, MailboxBlockEntity.OUTGOING_SLOT, 222, 37) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return MailData.isMailable(stack);
			}
		});

		// Slot 19: Daytime Pigeon Food (Sun slot at 194, 21)
		this.addSlot(new Slot(container, MailboxBlockEntity.DAY_FOOD_SLOT, 194, 21) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return isDayFood(stack);
			}
		});

		// Slot 20: Nighttime Courier Bat Food (Moon slot at 194, 53)
		this.addSlot(new Slot(container, MailboxBlockEntity.NIGHT_FOOD_SLOT, 194, 53) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return isNightFood(stack);
			}
		});

		// Player inventory (aligned to mailbox.png at x=140, y=88 / hotbar y=146)
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 140 + col * 18, 88 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.addSlot(new Slot(playerInventory, col, 140 + col * 18, 146));
		}
	}

	public @Nullable MailboxBlockEntity getMailbox() {
		return this.mailbox;
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}

	public static boolean isDayFood(final ItemStack stack) {
		return stack.is(ConventionalItemTags.SEEDS)
			|| stack.is(ItemTags.CHICKEN_FOOD)
			|| stack.is(Items.WHEAT_SEEDS)
			|| stack.is(Items.PUMPKIN_SEEDS)
			|| stack.is(Items.MELON_SEEDS)
			|| stack.is(Items.BEETROOT_SEEDS)
			|| stack.is(Items.TORCHFLOWER_SEEDS)
			|| stack.is(Items.PITCHER_POD)
			|| stack.is(Items.WHEAT)
			|| stack.is(Items.BREAD)
			|| stack.is(ConventionalItemTags.BREAD_FOODS);
	}

	public static boolean isNightFood(final ItemStack stack) {
		return stack.is(Items.SWEET_BERRIES)
			|| stack.is(Items.GLOW_BERRIES)
			|| stack.is(Items.SPIDER_EYE)
			|| stack.is(ModItems.PHANTOM_EYE)
			|| stack.is(Items.COD)
			|| stack.is(Items.SALMON)
			|| stack.is(Items.TROPICAL_FISH)
			|| stack.is(Items.PUFFERFISH);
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
				if (!this.moveItemStackTo(stack, MailboxBlockEntity.OUTGOING_SLOT, MailboxBlockEntity.OUTGOING_SLOT + 1, false)) {
					if (!this.moveItemStackTo(stack, 0, MailboxBlockEntity.INBOX_SIZE, false)) {
						return ItemStack.EMPTY;
					}
				}
			} else if (isDayFood(stack)) {
				if (!this.moveItemStackTo(stack, MailboxBlockEntity.DAY_FOOD_SLOT, MailboxBlockEntity.DAY_FOOD_SLOT + 1, false)) {
					if (!this.moveItemStackTo(stack, 0, MailboxBlockEntity.INBOX_SIZE, false)) {
						return ItemStack.EMPTY;
					}
				}
			} else if (isNightFood(stack)) {
				if (!this.moveItemStackTo(stack, MailboxBlockEntity.NIGHT_FOOD_SLOT, MailboxBlockEntity.NIGHT_FOOD_SLOT + 1, false)) {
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
