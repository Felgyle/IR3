package com.felgyle.ir.client.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.menu.Ic2ReactorMenu;
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic IC2 Classic 9x6 Nuclear Reactor screen ({@code gui_reactor.png}, 176x238).
 */
public class Ic2ReactorScreen extends AbstractContainerScreen<Ic2ReactorMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/ic2/gui_reactor.png");

	public Ic2ReactorScreen(final Ic2ReactorMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 176, 238);
		this.inventoryLabelY = 145;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		// Real panel ends at y=238; rows 238..247 store the heat gradient sprite!
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo, yo, 0.0F, 0.0F, 176, 238, 256, 256);

		// Shade locked columns when fewer than 6 Reactor Chambers are attached
		int activeCols = this.menu.getActiveCols();
		if (activeCols < Ic2ReactorBlockEntity.MAX_COLS) {
			int lockX = xo + 7 + activeCols * 18;
			int lockW = (Ic2ReactorBlockEntity.MAX_COLS - activeCols) * 18;
			graphics.fill(lockX, yo + 17, lockX + lockW, yo + 17 + 6 * 18, 0xAA3A3A3A);
		}

		// Authentic hull heat gradient bar inside recessed slot (8, 130, 160x8)
		int heat = this.menu.getHullHeat();
		int maxHeat = this.menu.getMaxHeat();
		float frac = Math.min(1.0F, (float) heat / (float) maxHeat);
		int barX = xo + 8;
		int barY = yo + 130;
		int barW = 160;
		graphics.fill(barX, barY, barX + barW, barY + 8, 0xFF2B2B2B);
		int fillW = Math.round(barW * frac);
		if (fillW > 0) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, barX, barY, 0.0F, 238.0F, Math.min(160, fillW), 8, 256, 256);
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		int heat = this.menu.getHullHeat();
		int maxHeat = this.menu.getMaxHeat();
		int pct = Math.round((heat * 100.0F) / maxHeat);
		String euLine = String.format("+%d EU/t  |  %d%% (%d/%d)", this.menu.getOutputEu(), pct, heat, maxHeat);
		int tw = this.font.width(euLine);
		graphics.text(this.font, Component.literal(euLine), Math.max(8, this.imageWidth - 8 - tw), 145, 0xFF303030, false);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
	}
}
