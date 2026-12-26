package com.felgyle.ir.client.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.menu.Ic2CropMatronMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class Ic2CropMatronScreen extends AbstractContainerScreen<Ic2CropMatronMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/ic2/gui_crop_matron.png");

	public Ic2CropMatronScreen(final Ic2CropMatronMenu menu, final Inventory playerInventory, final Component title) {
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
			int h = Math.max(1, Math.min(36, (stored * 36) / max));
			graphics.fill(xo + 24, yo + 24 + (36 - h), xo + 34, yo + 60, 0xFFFFD83A);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
		int rx = mouseX - this.leftPos;
		int ry = mouseY - this.topPos;
		if (rx >= 22 && rx < 36 && ry >= 22 && ry < 62) {
			graphics.setTooltipForNextFrame(
				Component.literal(String.format("%,d / %,d EU", this.menu.getStoredEu(), this.menu.getMaxEu())),
				mouseX,
				mouseY
			);
		}
	}
}
