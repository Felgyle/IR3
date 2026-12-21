package com.felgyle.ir.client.gui;

import com.felgyle.ir.mail.MailNetworking;
import com.felgyle.ir.mail.inventory.MailboxMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Container screen for Envelope Mailbox: 18 inbox slots, 1 outgoing dispatch slot,
 * address rename field, and Send Mail button.
 */
public class MailboxScreen extends AbstractContainerScreen<MailboxMenu> {
	private static final int GUI_WIDTH = 176;
	private static final int GUI_HEIGHT = 196;

	private EditBox addressBox;

	public MailboxScreen(final MailboxMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
		this.inventoryLabelY = 103;
	}

	@Override
	protected void init() {
		super.init();
		int xo = this.leftPos;
		int yo = this.topPos;

		this.addressBox = new EditBox(this.font, xo + 8, yo + 14, 108, 14, Component.literal("Адрес"));
		this.addressBox.setMaxLength(32);
		this.addressBox.setValue(this.title.getString());
		this.addRenderableWidget(this.addressBox);

		this.addRenderableWidget(
			Button.builder(Component.literal("Адрес"), btn -> {
				String next = this.addressBox.getValue().trim();
				if (!next.isEmpty()) {
					ClientPlayNetworking.send(new MailNetworking.MailboxActionPayload(MailNetworking.MailboxActionPayload.ACTION_RENAME, next));
				}
			}).bounds(xo + 120, yo + 13, 48, 16).build()
		);

		this.addRenderableWidget(
			Button.builder(Component.literal("Отправить почту"), btn ->
				ClientPlayNetworking.send(new MailNetworking.MailboxActionPayload(MailNetworking.MailboxActionPayload.ACTION_SEND, ""))
			).bounds(xo + 30, yo + 81, 138, 18).build()
		);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.addressBox != null && this.addressBox.isFocused()) {
			if (event.key() == 256) { // Escape
				this.addressBox.setFocused(false);
				return true;
			}
			return this.addressBox.keyPressed(event);
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;

		// Clean vanilla-styled wooden/metal mailbox panel
		graphics.fill(xo - 1, yo - 1, xo + this.imageWidth + 1, yo + this.imageHeight + 1, 0xFF3A3A3A);
		graphics.fill(xo, yo, xo + this.imageWidth, yo + this.imageHeight, 0xFFC6C6C6);

		// Draw 18 inbox slot frames
		for (int row = 0; row < 2; row++) {
			for (int col = 0; col < 9; col++) {
				drawSlotBg(graphics, xo + 7 + col * 18, yo + 35 + row * 18);
			}
		}
		// Draw outgoing slot frame (gold accent)
		graphics.fill(xo + 6, yo + 80, xo + 26, yo + 100, 0xFFD4A017);
		drawSlotBg(graphics, xo + 7, yo + 81);

		// Player inventory slot frames
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				drawSlotBg(graphics, xo + 7 + col * 18, yo + 113 + row * 18);
			}
		}
		for (int col = 0; col < 9; col++) {
			drawSlotBg(graphics, xo + 7 + col * 18, yo + 171);
		}
	}

	private static void drawSlotBg(final GuiGraphicsExtractor g, final int x, final int y) {
		g.fill(x, y, x + 18, y + 18, 0xFF373737);
		g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
		g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
	}
}
