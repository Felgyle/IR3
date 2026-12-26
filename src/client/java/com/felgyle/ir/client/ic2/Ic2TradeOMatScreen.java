package com.felgyle.ir.client.ic2;

import com.felgyle.ir.ic2.menu.Ic2TradeOMatMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Clean beveled IC2 Classic Trade-O-Mat panel matching every slot of {@link Ic2TradeOMatMenu}
 * (Demand/Offer setup, Customer Pay/Receive, 2x9 owner stock, and player inventory).
 */
public class Ic2TradeOMatScreen extends AbstractContainerScreen<Ic2TradeOMatMenu> {
	public Ic2TradeOMatScreen(final Ic2TradeOMatMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 176, 217);
		this.inventoryLabelY = 123;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		int w = this.imageWidth;
		int h = this.imageHeight;
		// Crisp beveled IC2 steel panel
		graphics.fill(xo, yo, xo + w, yo + h, 0xFF000000);
		graphics.fill(xo + 1, yo + 1, xo + w - 1, yo + h - 1, 0xFFC6C6C6);
		graphics.fill(xo + 1, yo + 1, xo + w - 2, yo + 3, 0xFFFFFFFF);
		graphics.fill(xo + 1, yo + 1, xo + 3, yo + h - 2, 0xFFFFFFFF);
		graphics.fill(xo + 2, yo + h - 3, xo + w - 1, yo + h - 1, 0xFF555555);
		graphics.fill(xo + w - 3, yo + 2, xo + w - 1, yo + h - 1, 0xFF555555);
		// Recessed slot frames matching Ic2TradeOMatMenu exact coordinates
		drawSlot(graphics, xo + 25, yo + 19, 0xFF8C8278); // demand
		drawSlot(graphics, xo + 25, yo + 47, 0xFF7B8C78); // offer
		drawSlot(graphics, xo + 115, yo + 19, 0xFF8B8B8B); // pay in
		drawSlot(graphics, xo + 115, yo + 47, 0xFF8B8B9A); // goods out
		for (int row = 0; row < 2; row++) {
			for (int col = 0; col < 9; col++) {
				drawSlot(graphics, xo + 7 + col * 18, yo + 79 + row * 18, 0xFF8B8B8B);
			}
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				drawSlot(graphics, xo + 7 + col * 18, yo + 134 + row * 18, 0xFF8B8B8B);
			}
		}
		for (int col = 0; col < 9; col++) {
			drawSlot(graphics, xo + 7 + col * 18, yo + 192, 0xFF8B8B8B);
		}
		// Subtle horizontal divider above stock grid
		graphics.fill(xo + 8, yo + 72, xo + w - 8, yo + 73, 0xFF888888);
		graphics.fill(xo + 8, yo + 73, xo + w - 8, yo + 74, 0xFFE6E6E6);
	}

	private static void drawSlot(final GuiGraphicsExtractor g, final int x, final int y, final int inner) {
		g.fill(x, y, x + 18, y + 18, 0xFF373737);
		g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
		g.fill(x + 1, y + 1, x + 17, y + 17, inner);
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		graphics.text(this.font, "→", 98, 24, 0xFF404040, false);
		graphics.text(this.font, "←", 98, 52, 0xFF404040, false);
		Component tradesText = Component.translatable("gui.ir.ic2.trades", this.menu.getTotalTrades());
		int tw = this.font.width(tradesText);
		graphics.text(this.font, tradesText, (this.imageWidth - tw) / 2, 38, 0xFF303030, false);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
	}
}
