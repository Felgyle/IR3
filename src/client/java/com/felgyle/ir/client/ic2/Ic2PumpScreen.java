package com.felgyle.ir.client.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.menu.Ic2PumpMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic IC2 Classic Electric Pump screen ({@code gui_pump.png}, 190x166).
 */
public class Ic2PumpScreen extends AbstractContainerScreen<Ic2PumpMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/ic2/gui_pump.png");

	public Ic2PumpScreen(final Ic2PumpMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 190, 166);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo, yo, 0.0F, 0.0F, 190, 166, 256, 256);

		int stored = this.menu.getStoredEu();
		int max = this.menu.getMaxEu();
		if (stored > 0) {
			int h = Math.max(1, Math.min(14, (stored * 14) / max));
			graphics.fill(xo + 63, yo + 36 + (14 - h), xo + 77, yo + 50, 0xFFFFD83A);
		}
		int prog = this.menu.getProgress();
		if (prog > 0) {
			int w = Math.max(1, Math.min(24, (prog * 24) / 200));
			graphics.fill(xo + 90, yo + 36, xo + 90 + w, yo + 44, 0xFF42A5F5);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
		int rx = mouseX - this.leftPos;
		int ry = mouseY - this.topPos;
		if (rx >= 61 && rx < 79 && ry >= 34 && ry < 52) {
			graphics.setTooltipForNextFrame(
				Component.literal(String.format("%,d / %,d EU", this.menu.getStoredEu(), this.menu.getMaxEu())),
				mouseX,
				mouseY
			);
		}
	}
}
