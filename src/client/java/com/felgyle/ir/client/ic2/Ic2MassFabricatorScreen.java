package com.felgyle.ir.client.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.menu.Ic2MassFabricatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic IC2 Classic Mass Fabricator screen ({@code gui_matter.png}, 176x166).
 */
public class Ic2MassFabricatorScreen extends AbstractContainerScreen<Ic2MassFabricatorMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/ic2/gui_matter.png");

	public Ic2MassFabricatorScreen(final Ic2MassFabricatorMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 176, 166);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo, yo, 0.0F, 0.0F, 176, 166, 256, 256);

		// Draw recessed progress bar frame + purple UU-Matter fill bar
		graphics.fill(xo + 13, yo + 43, xo + 65, yo + 51, 0xFF373737);
		graphics.fill(xo + 14, yo + 44, xo + 64, yo + 50, 0xFF1F1F1F);
		int permille = this.menu.getProgressPermille();
		if (permille > 0) {
			int w = Math.max(1, (permille * 50) / 1000);
			graphics.fill(xo + 14, yo + 44, xo + 14 + w, yo + 50, 0xFFD24DFF);
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		int pct = this.menu.getProgressPermille() / 10;
		graphics.text(this.font, Component.translatable("gui.ir.ic2.progress", pct + "%"), 12, 32, 0xFF404040, false);
		graphics.text(this.font, Component.translatable("gui.ir.ic2.amplifier", this.menu.getAmplifier()), 12, 56, 0xFF404040, false);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
	}
}
