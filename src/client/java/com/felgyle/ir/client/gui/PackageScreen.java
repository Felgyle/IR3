package com.felgyle.ir.client.gui;

import com.felgyle.ir.mail.MailNetworking;
import com.felgyle.ir.mail.inventory.PackageMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 6-slot packing screen for Cardboard Paper Box / Payback Box: put items in, optionally type an address, and click Pack!
 */
public class PackageScreen extends AbstractContainerScreen<PackageMenu> {
	private static final int GUI_WIDTH = 176;
	private static final int GUI_HEIGHT = 166;

	private EditBox addressBox;

	public PackageScreen(final PackageMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
		this.inventoryLabelY = 73;
	}

	@Override
	protected void init() {
		super.init();
		int xo = this.leftPos;
		int yo = this.topPos;

		this.addressBox = new EditBox(this.font, xo + 8, yo + 63, 94, 14, Component.literal("Адрес"));
		this.addressBox.setMaxLength(32);
		this.addressBox.setHint(Component.literal("Адрес (необяз.)"));
		this.addRenderableWidget(this.addressBox);

		this.addRenderableWidget(
			Button.builder(Component.literal("Упаковать"), btn ->
				ClientPlayNetworking.send(new MailNetworking.PackBoxPayload(this.addressBox.getValue().trim()))
			).bounds(xo + 106, yo + 62, 62, 16).build()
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

		graphics.fill(xo - 1, yo - 1, xo + this.imageWidth + 1, yo + this.imageHeight + 1, 0xFF5A432C);
		graphics.fill(xo, yo, xo + this.imageWidth, yo + this.imageHeight, 0xFFD9C39E);

		for (int row = 0; row < 2; row++) {
			for (int col = 0; col < 3; col++) {
				drawSlotBg(graphics, xo + 61 + col * 18, yo + 25 + row * 18);
			}
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				drawSlotBg(graphics, xo + 7 + col * 18, yo + 83 + row * 18);
			}
		}
		for (int col = 0; col < 9; col++) {
			drawSlotBg(graphics, xo + 7 + col * 18, yo + 141);
		}
	}

	private static void drawSlotBg(final GuiGraphicsExtractor g, final int x, final int y) {
		g.fill(x, y, x + 18, y + 18, 0xFF6B533B);
		g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFF2E6CE);
		g.fill(x + 1, y + 1, x + 17, y + 17, 0xFFB09A79);
	}
}
