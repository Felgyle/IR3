package com.felgyle.ir.client.ic2;

import com.felgyle.ir.ic2.menu.Ic2MachineMenu;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic IC2 Classic Electric Machine screen (Electric Furnace, Macerator, Extractor, Compressor, Recycler, Induction Furnace).
 */
public class Ic2MachineScreen extends AbstractContainerScreen<Ic2MachineMenu> {
	public Ic2MachineScreen(final Ic2MachineMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 176, 166);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		Ic2MachineType type = this.menu.getMachineType();
		Identifier tex = type.guiTexture();
		graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo, yo, 0.0F, 0.0F, 176, 166, 256, 256);

		int stored = this.menu.getStoredEu();
		int maxEu = this.menu.getMaxEu();
		if (stored > 0) {
			int h = Math.max(1, (int) ((long) stored * 14L / maxEu));
			h = Math.min(14, h);
			graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo + 56, yo + 36 + (14 - h), 176.0F, (float) (14 - h), 14, h, 256, 256);
		}
		int prog = this.menu.getProgress();
		if (prog > 0) {
			int w = Math.max(1, (prog * 24) / this.menu.getMaxProgress());
			graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo + 79, yo + 34, 176.0F, 14.0F, Math.min(24, w), 17, 256, 256);
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		Ic2MachineType type = this.menu.getMachineType();
		if (type.usesHeatSpeedup()) {
			String heatStr = (this.menu.getHeat() / 100) + "%";
			graphics.text(this.font, Component.translatable("gui.ir.ic2.heat", heatStr), 10, 38, 0xFF404040, false);
		} else if (type.isColossal()) {
			String batchStr = this.menu.getHeat() >= 10000 ? "3x3 (16x)" : "4x";
			graphics.text(this.font, batchStr, 8, 38, 0xFF404040, false);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
		int rx = mouseX - this.leftPos;
		int ry = mouseY - this.topPos;
		if (rx >= 56 && rx < 70 && ry >= 36 && ry < 50) {
			graphics.setTooltipForNextFrame(
				Component.literal(String.format("%,d / %,d EU", this.menu.getStoredEu(), this.menu.getMaxEu())),
				mouseX,
				mouseY
			);
		}
	}
}
