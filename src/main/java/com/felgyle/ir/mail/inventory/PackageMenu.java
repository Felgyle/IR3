package com.felgyle.ir.mail.inventory;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModMenus;
import com.felgyle.ir.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 6-slot packing container menu used by Paper Box and Payback Box to wrap items into a deliverable Package.
 */
public class PackageMenu extends AbstractContainerMenu {
	public static final int PACKAGE_SLOTS = 6;

	private final SimpleContainer container = new SimpleContainer(PACKAGE_SLOTS);
	private final InteractionHand sourceHand;
	private final boolean paybackMode;
	private boolean packed = false;

	public PackageMenu(final int containerId, final Inventory playerInventory) {
		this(containerId, playerInventory, InteractionHand.MAIN_HAND, false);
	}

	public PackageMenu(final int containerId, final Inventory playerInventory, final InteractionHand sourceHand, final boolean paybackMode) {
		super(ModMenus.PACKAGE_PACKING, containerId);
		this.sourceHand = sourceHand;
		this.paybackMode = paybackMode;

		// 2x3 packing grid aligned pixel-perfectly to Envelope's packing.png (62, 33)
		for (int row = 0; row < 2; row++) {
			for (int col = 0; col < 3; col++) {
				this.addSlot(new Slot(this.container, col + row * 3, 62 + col * 18, 33 + row * 18) {
					@Override
					public boolean mayPlace(final ItemStack stack) {
						return stack.getItem() != ModItems.PACKAGE
							&& stack.getItem() != ModItems.SEALED_PACKAGE
							&& stack.getItem() != ModItems.PAYBACK_PACKAGE;
					}
				});
			}
		}

		// Player inventory aligned to packing.png (y=96 / hotbar y=154)
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 96 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 154));
		}
	}

	public void packBox(final ServerPlayer player, final String label) {
		List<ItemStack> items = new ArrayList<>();
		boolean hasAny = false;
		for (int i = 0; i < PACKAGE_SLOTS; i++) {
			ItemStack s = this.container.getItem(i);
			items.add(s.copy());
			if (!s.isEmpty()) {
				hasAny = true;
			}
		}
		if (!hasAny) {
			player.sendOverlayMessage(Component.literal("Положите хотя бы 1 предмет в коробку!").withStyle(ChatFormatting.RED));
			return;
		}

		ItemStack held = player.getItemInHand(this.sourceHand);
		boolean isBox = held.getItem() == ModItems.PAPER_BOX || held.getItem() == ModItems.PAYBACK_BOX;
		if (!isBox && !player.isCreative()) {
			return;
		}
		ItemStack result = new ItemStack(this.paybackMode ? ModItems.PAYBACK_PACKAGE : ModItems.PACKAGE, 1);
		MailData.setPackageContents(result, items);
		MailData.setSender(result, player.getName().getString());
		if (label != null && !label.trim().isEmpty()) {
			MailData.setAddress(result, label.trim());
		}

		for (int i = 0; i < PACKAGE_SLOTS; i++) {
			this.container.setItem(i, ItemStack.EMPTY);
		}
		this.packed = true;

		if (isBox && !player.isCreative()) {
			if (held.getCount() == 1) {
				player.setItemInHand(this.sourceHand, result);
			} else {
				held.shrink(1);
				MailData.giveOrDrop(player, result);
			}
		} else {
			MailData.giveOrDrop(player, result);
		}

		player.level().playSound(null, player.blockPosition(), ModSounds.ITEM_PACKAGE_PACK, SoundSource.PLAYERS, 0.9F, 1.0F);
		player.closeContainer();
	}

	@Override
	public boolean stillValid(final Player player) {
		return true;
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		ItemStack copy = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			copy = stack.copy();
			if (index < PACKAGE_SLOTS) {
				if (!this.moveItemStackTo(stack, PACKAGE_SLOTS, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.moveItemStackTo(stack, 0, PACKAGE_SLOTS, false)) {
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
		if (!this.packed) {
			this.clearContainer(player, this.container);
		}
	}

	public Container getContainer() {
		return this.container;
	}
}
