package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.MailNetworking;
import com.felgyle.ir.mail.inventory.MailboxMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic Envelope Mailbox screen using mailbox.png (308x170 on 512x256 sheet):
 * - Left panel: 18 inbox slots + mailbox address rename bar
 * - Top-right: Sun (Pigeon food), Moon (Courier Bat food), Outgoing Mail slot & Send button
 * - Bottom-right: Player inventory
 */
public class MailboxScreen extends AbstractContainerScreen<MailboxMenu> {
	private static final Identifier MAILBOX_TEX = IndustrialReNew.id("textures/gui/mailbox.png");
	private static final int GUI_WIDTH = 308;
	private static final int GUI_HEIGHT = 170;

	private EditBox addressBox;

	public MailboxScreen(final MailboxMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
		this.titleLabelX = 10;
		this.titleLabelY = 6;
		this.inventoryLabelX = 140;
		this.inventoryLabelY = 77;
	}

	@Override
	protected void init() {
		super.init();
		int xo = this.leftPos;
		int yo = this.topPos;

		this.addressBox = new EditBox(this.font, xo + 12, yo + 140, 74, 15, Component.literal("Адрес"));
		this.addressBox.setMaxLength(32);
		this.addressBox.setValue(this.title.getString());
		this.addRenderableWidget(this.addressBox);

		this.addRenderableWidget(
			Button.builder(Component.literal("OK"), btn -> {
				String next = this.addressBox.getValue().trim();
				if (!next.isEmpty()) {
					ClientPlayNetworking.send(new MailNetworking.MailboxActionPayload(MailNetworking.MailboxActionPayload.ACTION_RENAME, next));
				}
			}).bounds(xo + 90, yo + 139, 28, 17).build()
		);

		this.addRenderableWidget(
			Button.builder(Component.literal("Отправить"), btn ->
				ClientPlayNetworking.send(new MailNetworking.MailboxActionPayload(MailNetworking.MailboxActionPayload.ACTION_SEND, ""))
			).bounds(xo + 244, yo + 36, 56, 18).build()
		);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.addressBox != null && this.addressBox.isFocused()) {
			if (event.key() == 256) {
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

		graphics.blit(RenderPipelines.GUI_TEXTURED, MAILBOX_TEX, xo, yo, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 512, 256);

		// Draw crisp slot backgrounds for the 18 inbox slots (6x3) inside the left inbox panel
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 6; col++) {
				int sx = xo + 13 + col * 18;
				int sy = yo + 25 + row * 18;
				graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF373737);
				graphics.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
				graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
			}
		}
	}
}
