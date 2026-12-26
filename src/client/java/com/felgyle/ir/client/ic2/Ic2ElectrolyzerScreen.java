package com.felgyle.ir.client.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.menu.Ic2ElectrolyzerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class Ic2ElectrolyzerScreen extends AbstractContainerScreen<Ic2ElectrolyzerMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/ic2/gui_electrolyzer.png");

	public Ic2ElectrolyzerScreen(final Ic2ElectrolyzerMenu menu, final Inventory playerInventory, final Component title) {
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
		graphics.fill(xo + 73, yo + 39, xo + 109, yo + 47, 0xFF373737);
		graphics.fill(xo + 74, yo + 40, xo + 108, yo + 46, 0xFF1F1F1F);
		if (stored > 0) {
			int w = Math.max(1, Math.min(34, (int) ((long) stored * 34L / max)));
			int color = this.menu.isDischarging() ? 0xFFFF9800 : 0xFF29B6F6;
			graphics.fill(xo + 74, yo + 40, xo + 74 + w, yo + 46, color);
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		graphics.text(
			this.font,
			Component.translatable(this.menu.isDischarging() ? "gui.ir.ic2.discharging" : "gui.ir.ic2.charging"),
			62,
			22,
			0xFF404040,
			false
		);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
	}
}
