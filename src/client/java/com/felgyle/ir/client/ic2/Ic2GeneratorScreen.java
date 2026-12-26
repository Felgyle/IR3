package com.felgyle.ir.client.ic2;

import com.felgyle.ir.ic2.block.GeneratorType;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlockEntity;
import com.felgyle.ir.ic2.menu.Ic2GeneratorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic IC2 Classic Generator screen supporting Generator, Geothermal, Solar/Compact Solars, Water Mill, and Wind Mill.
 */
public class Ic2GeneratorScreen extends AbstractContainerScreen<Ic2GeneratorMenu> {
	public Ic2GeneratorScreen(final Ic2GeneratorMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 176, 166);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		GeneratorType type = this.menu.getGeneratorType();
		Identifier tex = type.guiTexture();
		graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo, yo, 0.0F, 0.0F, 176, 166, 256, 256);

		int stored = this.menu.getStoredEu();
		int maxEu = this.menu.getMaxEu();
		int prod = this.menu.getProduction();

		if (type.isSolar()) {
			if (prod > 0) {
				graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo + 81, yo + 45, 176.0F, 0.0F, 14, 14, 256, 256);
			}
		} else if (type.isWaterLike()) {
			if (prod > 0 || this.menu.getBurnTicks() > 0) {
				graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo + 81, yo + 36, 176.0F, 0.0F, 14, 14, 256, 256);
			}
		} else if (type.isGeothermalLike()) {
			int lava = this.menu.getLavaMb();
			if (lava > 0) {
				int h = Math.max(1, (lava * 14) / Ic2GeneratorBlockEntity.MAX_LAVA_MB);
				graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo + 66, yo + 36 + (14 - h), 176.0F, (float) (14 - h), 14, h, 256, 256);
			}
			if (stored > 0) {
				int w = Math.max(1, Math.min(24, (stored * 24) / maxEu));
				graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo + 94, yo + 35, 176.0F, 14.0F, w, 17, 256, 256);
			}
		} else if (type != GeneratorType.WIND_MILL && type != GeneratorType.WIND_TURBINE) {
			int burn = this.menu.getBurnTicks();
			if (burn > 0) {
				int maxBurn = this.menu.getMaxBurnTicks();
				int h = Math.max(1, (burn * 14) / maxBurn);
				graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo + 66, yo + 36 + (14 - h), 176.0F, (float) (14 - h), 14, h, 256, 256);
			}
			if (stored > 0) {
				int w = Math.max(1, Math.min(24, (stored * 24) / maxEu));
				graphics.blit(RenderPipelines.GUI_TEXTURED, tex, xo + 94, yo + 35, 176.0F, 14.0F, w, 17, 256, 256);
			}
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		int prod = this.menu.getProduction();
		int stored = this.menu.getStoredEu();
		int maxEu = this.menu.getMaxEu();
		GeneratorType type = this.menu.getGeneratorType();
		if (type == GeneratorType.WIND_MILL || type == GeneratorType.WIND_TURBINE || type.isSolar()) {
			String line = String.format("+%d EU/t  (%,d / %,d)", prod, stored, maxEu);
			int w = this.font.width(line);
			graphics.text(this.font, line, (this.imageWidth - w) / 2, 62, 0xFF404040, false);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
		int rx = mouseX - this.leftPos;
		int ry = mouseY - this.topPos;
		GeneratorType type = this.menu.getGeneratorType();
		if ((type == GeneratorType.GENERATOR || type == GeneratorType.GEOTHERMAL) && rx >= 94 && rx < 118 && ry >= 35 && ry < 52) {
			graphics.setTooltipForNextFrame(
				Component.literal(String.format("%,d / %,d EU (+%d EU/t)", this.menu.getStoredEu(), this.menu.getMaxEu(), this.menu.getProduction())),
				mouseX,
				mouseY
			);
		} else if (type == GeneratorType.GEOTHERMAL && rx >= 66 && rx < 80 && ry >= 36 && ry < 50) {
			graphics.setTooltipForNextFrame(
				Component.literal(String.format("Lava: %,d / %,d mB", this.menu.getLavaMb(), Ic2GeneratorBlockEntity.MAX_LAVA_MB)),
				mouseX,
				mouseY
			);
		}
	}
}
