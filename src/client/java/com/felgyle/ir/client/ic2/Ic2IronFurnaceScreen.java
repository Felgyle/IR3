package com.felgyle.ir.client.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.menu.Ic2IronFurnaceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic IC2 Classic Iron Furnace screen.
 */
public class Ic2IronFurnaceScreen extends AbstractContainerScreen<Ic2IronFurnaceMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/ic2/gui_iron_furnace.png");

	public Ic2IronFurnaceScreen(final Ic2IronFurnaceMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 176, 166);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo, yo, 0.0F, 0.0F, 176, 166, 256, 256);

		int burn = this.menu.getBurnTime();
		if (burn > 0) {
			int h = Math.max(1, (burn * 14) / this.menu.getBurnDuration());
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo + 56, yo + 36 + (14 - h), 176.0F, (float) (14 - h), 14, h, 256, 256);
		}
		int prog = this.menu.getCookProgress();
		if (prog > 0) {
			int w = Math.max(1, (prog * 24) / this.menu.getCookTotal());
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo + 79, yo + 34, 176.0F, 14.0F, Math.min(24, w), 17, 256, 256);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
	}
}
