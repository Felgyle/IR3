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
		super(menu, playerInventory, title, 176, 166);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo, yo, 0.0F, 0.0F, 176, 166, 256, 256);

		int stored = this.menu.getStoredEu();
		int max = this.menu.getMaxEu();
		if (stored > 0) {
			int h = Math.max(1, Math.min(14, (int) ((long) stored * 14L / max)));
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo + 63, yo + 36 + (14 - h), 176.0F, (float) (14 - h), 14, h, 256, 256);
		}
		int prog = this.menu.getProgress();
		if (prog > 0) {
			int w = Math.max(1, Math.min(24, (prog * 24) / 200));
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo + 90, yo + 35, 176.0F, 14.0F, w, 17, 256, 256);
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
