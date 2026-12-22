package com.felgyle.ir.mail.block;

import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.mail.inventory.MailboxMenu;
import com.felgyle.ir.registry.ModBlockEntities;
import com.felgyle.ir.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Block entity for the Envelope Mailbox: 18 inbox slots (0..17) + 1 outgoing dispatch slot (18),
 * world-unique postal address, and unread mail hatch notification.
 */
public class MailboxBlockEntity extends RandomizableContainerBlockEntity {
	public static final int INBOX_SIZE = 18;
	public static final int OUTGOING_SLOT = 18;
	public static final int DAY_FOOD_SLOT = 19;
	public static final int NIGHT_FOOD_SLOT = 20;
	public static final int SNAIL_FOOD_SLOT = 21;
	public static final int CONTAINER_SIZE = 22;

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private String address = "Почтовый ящик";
	private boolean hasUnread = false;

	public MailboxBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModBlockEntities.MAILBOX, pos, state);
	}

	public String getAddress() {
		return this.address;
	}

	public void setAddress(final ServerLevel level, final String newAddress) {
		this.address = newAddress;
		MailDeliveryManager.registerMailbox(level, this.worldPosition, newAddress);
		this.setChanged();
	}

	public boolean receiveMail(final ItemStack mail) {
		for (int i = 0; i < INBOX_SIZE; i++) {
			if (this.items.get(i).isEmpty()) {
				this.items.set(i, mail.copy());
				this.hasUnread = true;
				this.setChanged();
				if (this.level != null) {
					BlockState state = this.getBlockState();
					if (state.hasProperty(MailboxBlock.OPEN) && !state.getValue(MailboxBlock.OPEN)) {
						this.level.setBlock(this.worldPosition, state.setValue(MailboxBlock.OPEN, true), 3);
					}
					this.level.playSound(null, this.worldPosition, ModSounds.MAILBOX_MAIL_RECEIVE, SoundSource.BLOCKS, 1.0F, 1.0F);
				}
				return true;
			}
		}
		return false;
	}

	public void markRead() {
		this.hasUnread = false;
		if (this.level != null) {
			BlockState state = this.getBlockState();
			if (state.hasProperty(MailboxBlock.OPEN) && state.getValue(MailboxBlock.OPEN)) {
				this.level.setBlock(this.worldPosition, state.setValue(MailboxBlock.OPEN, false), 3);
			}
		}
		this.setChanged();
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.literal(this.address);
	}

	@Override
	public Component getDisplayName() {
		return Component.literal(this.address);
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putString("Address", this.address);
		output.putBoolean("HasUnread", this.hasUnread);
		ContainerHelper.saveAllItems(output, this.items);
	}

	@Override
	public void setLevel(final Level level) {
		super.setLevel(level);
		if (level instanceof ServerLevel serverLevel && !this.address.isEmpty()) {
			MailDeliveryManager.registerMailbox(serverLevel, this.worldPosition, this.address);
			MailDeliveryManager.flushForMailbox(this);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.address = input.getStringOr("Address", "Почтовый ящик");
		this.hasUnread = input.getBooleanOr("HasUnread", false);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		if (this.level instanceof ServerLevel serverLevel) {
			MailDeliveryManager.registerMailbox(serverLevel, this.worldPosition, this.address);
			MailDeliveryManager.flushForMailbox(this);
		}
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory playerInventory) {
		return new MailboxMenu(containerId, playerInventory, this);
	}
}
