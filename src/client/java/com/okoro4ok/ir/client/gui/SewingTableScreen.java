package com.okoro4ok.ir.client.gui;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.world.inventory.SewingTableMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Client container screen for the Sewing Table using the artist's 176x188 sewing_table_gui.png layout.
 * Renders left-to-right progress over the spool + horizontal needle sprite (39x19) leading into the output slot.
 */
public class SewingTableScreen extends AbstractContainerScreen<SewingTableMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/container/sewing_table.png");
	private static final int GUI_WIDTH = 176;
	private static final int GUI_HEIGHT = 188;

	// Exact coordinates of the filled spool (15x19, bottom-up) + horizontal needle (22x19, left-to-right)
	private static final int PROGRESS_DST_X = 95;
	private static final int PROGRESS_DST_Y = 62;
	private static final float PROGRESS_SRC_U = 179.0F;
	private static final float PROGRESS_SRC_V = 7.0F;
	private static final int PROGRESS_H = 19;
	private static final int SPOOL_W = 15;
	private static final int NEEDLE_OFFSET_X = 17;
	private static final int NEEDLE_W = 22;

	public SewingTableScreen(final SewingTableMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo, yo, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);

		int progress = this.menu.getProgress();
		int spoolFilledTopY = Integer.MAX_VALUE;
		if (progress > 0) {
			int maxProgress = this.menu.getMaxProgress();
			float ratio = Math.min(1.0F, (float) progress / (float) maxProgress);

			// Phase 1 (0..50%): fill the spool bottom-to-top
			float spoolRatio = Math.min(1.0F, ratio * 2.0F);
			int spoolFillHeight = Math.round((float) PROGRESS_H * spoolRatio);
			if (spoolFillHeight > 0) {
				int yOffset = PROGRESS_H - spoolFillHeight;
				spoolFilledTopY = yo + PROGRESS_DST_Y + yOffset;
				graphics.blit(
					RenderPipelines.GUI_TEXTURED,
					TEXTURE,
					xo + PROGRESS_DST_X,
					spoolFilledTopY,
					PROGRESS_SRC_U,
					PROGRESS_SRC_V + yOffset,
					SPOOL_W,
					spoolFillHeight,
					256,
					256
				);
			}

			// Phase 2 (50..100%): push thread along the needle left-to-right
			if (ratio > 0.5F) {
				float needleRatio = (ratio - 0.5F) * 2.0F;
				int needleFillWidth = Math.round((float) NEEDLE_W * needleRatio);
				if (needleFillWidth > 0) {
					graphics.blit(
						RenderPipelines.GUI_TEXTURED,
						TEXTURE,
						xo + PROGRESS_DST_X + NEEDLE_OFFSET_X,
						yo + PROGRESS_DST_Y,
						PROGRESS_SRC_U + NEEDLE_OFFSET_X,
						PROGRESS_SRC_V,
						needleFillWidth,
						PROGRESS_H,
						256,
						256
					);
				}
			}
		}

		// Animate thread windings spinning across the spool whenever the sewing table is active (open GUI or crafting).
		if (this.menu.isWorking()) {
			int phase = (int) ((System.currentTimeMillis() / 90L) % 3L);
			for (int row = 0; row < 10; row++) {
				if ((row + phase) % 3 == 0) {
					int y = yo + PROGRESS_DST_Y + 4 + row;
					int stripeColor = (y >= spoolFilledTopY) ? 0x33707070 : 0x55FFFFFF;
					graphics.fill(xo + PROGRESS_DST_X + 3, y, xo + PROGRESS_DST_X + 10, y + 1, stripeColor);
				}
			}
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int xm, final int ym) {
		// Custom cloth-patch frame fills the upper area cleanly; omit vanilla text labels to avoid overlap.
	}
}
