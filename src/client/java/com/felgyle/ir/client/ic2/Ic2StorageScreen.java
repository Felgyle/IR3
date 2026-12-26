package com.felgyle.ir.client.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.block.StorageType;
import com.felgyle.ir.ic2.menu.Ic2StorageMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic IC2 Classic BatBox / MFE / MFSU screen with EU bar, armor slots, and Redstone Mode toggle button.
 */
public class Ic2StorageScreen extends AbstractContainerScreen<Ic2StorageMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/ic2/gui_electric_block.png");
	private Button redstoneBtn;

	public Ic2StorageScreen(final Ic2StorageMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 176, 166);
	}

	@Override
	protected void init() {
		super.init();
		this.redstoneBtn = this.addRenderableWidget(
			Button.builder(Component.literal("RS"), btn -> {
				if (this.minecraft != null && this.minecraft.gameMode != null) {
					this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
				}
			}).bounds(this.leftPos + 152, this.topPos + 5, 18, 16).build()
		);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo, yo, 0.0F, 0.0F, 176, 166, 256, 256);
		// Composite the charge/discharge/EU-bar sub-panel from bottom-left of gui_electric_block.png
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo + 55, yo + 16, 0.0F, 166.0F, 54, 54, 256, 256);

		int stored = this.menu.getStoredEu();
		int cap = this.menu.getCapacity();
		if (stored > 0) {
			int w = Math.max(1, (int) ((long) stored * 24L / cap));
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo + 79, yo + 35, 176.0F, 14.0F, Math.min(24, w), 17, 256, 256);
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		graphics.text(this.font, this.title, 32, 6, 0xFF404040, false);
		StorageType type = this.menu.getStorageType();
		graphics.text(this.font, formatCompact(this.menu.getStoredEu()), 112, 26, 0xFF404040, false);
		graphics.text(this.font, "/" + formatCompact(this.menu.getCapacity()), 112, 38, 0xFF404040, false);
		graphics.text(this.font, type.tier().maxPacket() + " EU/t", 112, 54, 0xFF404040, false);
	}

	private static String formatCompact(final int value) {
		if (value >= 1_000_000) return String.format("%.1fM", value / 1_000_000.0);
		if (value >= 10_000) return String.format("%.1fK", value / 1_000.0);
		return String.format("%,d", value);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
		if (this.redstoneBtn != null && this.redstoneBtn.isHovered()) {
			graphics.setTooltipForNextFrame(
				Component.translatable("gui.ir.ic2.redstone_mode." + this.menu.getRedstoneMode()),
				mouseX,
				mouseY
			);
		}
	}
}
