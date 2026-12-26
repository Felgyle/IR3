package com.felgyle.ir.client.ic2;

import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Pixel-accurate IC2 Classic steel panel screen for all Stage 5–8 specialized machines,
 * utilities, armor configurator, industrial worktable, toolbox, and transport tube filters.
 */
public class Ic2GenericMachineScreen extends AbstractContainerScreen<Ic2GenericMachineMenu> {
	public Ic2GenericMachineScreen(final Ic2GenericMachineMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, 176, 166);
	}

	@Override
	protected void init() {
		super.init();
		Ic2PanelLayout layout = this.menu.getLayout();
		if (layout.button1Key() != null) {
			int bx = this.leftPos + (layout == Ic2PanelLayout.TELEPORTER_HUB ? 74 : (layout == Ic2PanelLayout.TUBE_FILTER ? 48 : 66));
			int by = this.topPos + (layout == Ic2PanelLayout.TELEPORTER_HUB ? 22 : (layout == Ic2PanelLayout.TUBE_FILTER ? 56 : 58));
			int bw = layout == Ic2PanelLayout.TELEPORTER_HUB ? 68 : 74;
			this.addRenderableWidget(Button.builder(Component.translatable(layout.button1Key()), btn -> {
				if (this.minecraft != null && this.minecraft.gameMode != null) {
					this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
				}
			}).bounds(bx, by, bw, 16).build());
		}
		if (layout.button2Key() != null) {
			this.addRenderableWidget(Button.builder(Component.translatable(layout.button2Key()), btn -> {
				if (this.minecraft != null && this.minecraft.gameMode != null) {
					this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 1);
				}
			}).bounds(this.leftPos + 74, this.topPos + 42, 68, 16).build());
		}
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		int w = this.imageWidth;
		int h = this.imageHeight;

		// Classic IC2 steel beveled panel
		graphics.fill(xo, yo, xo + w, yo + h, 0xFFC6C6C6);
		graphics.fill(xo, yo, xo + w - 1, yo + 2, 0xFFFFFFFF);
		graphics.fill(xo, yo, xo + 2, yo + h - 1, 0xFFFFFFFF);
		graphics.fill(xo + 1, yo + h - 2, xo + w, yo + h, 0xFF555555);
		graphics.fill(xo + w - 2, yo + 1, xo + w, yo + h, 0xFF555555);
		graphics.fill(xo + 2, yo + 2, xo + w - 2, yo + h - 2, 0xFFC6C6C6);

		// Draw crisp recessed 18x18 slot frames for all container & player slots
		Ic2PanelLayout layout = this.menu.getLayout();
		for (Ic2PanelLayout.SlotSpec spec : layout.slots()) {
			drawSlotFrame(graphics, xo + spec.x() - 1, yo + spec.y() - 1, spec.role());
		}
		// Standard player inventory slots (3x9 + hotbar)
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 9; c++) {
				drawSlotFrame(graphics, xo + 7 + c * 18, yo + 83 + r * 18, Ic2PanelLayout.SlotRole.INPUT);
			}
		}
		for (int c = 0; c < 9; c++) {
			drawSlotFrame(graphics, xo + 7 + c * 18, yo + 141, Ic2PanelLayout.SlotRole.INPUT);
		}

		// Classic vertical EU bar (16x32)
		if (layout.hasEnergyBar()) {
			int ex = xo + layout.energyX();
			int ey = yo + layout.energyY();
			graphics.fill(ex, ey, ex + 16, ey + 32, 0xFF373737);
			graphics.fill(ex + 1, ey + 1, ex + 15, ey + 31, 0xFF1F1F1F);
			int stored = this.menu.getStoredEu();
			int max = this.menu.getMaxEu();
			if (stored > 0) {
				int fillH = Math.max(1, Math.min(30, (int) ((long) stored * 30L / max)));
				int col = layout == Ic2PanelLayout.FUSION_REACTOR || layout == Ic2PanelLayout.PLASMAFIER
					? 0xFF55FFFF
					: (layout == Ic2PanelLayout.STEAM_REACTOR || layout == Ic2PanelLayout.STEAM_TURBINE ? 0xFFE8F4FF : 0xFFFF3A3A);
				graphics.fill(ex + 2, ey + 31 - fillH, ex + 14, ey + 31, col);
			}
		}

		// Classic horizontal progress bar (24x12)
		if (layout.hasProgressBar() && layout.progressX() >= 0) {
			int px = xo + layout.progressX();
			int py = yo + layout.progressY() + 2;
			graphics.fill(px, py, px + 24, py + 12, 0xFF373737);
			graphics.fill(px + 1, py + 1, px + 23, py + 11, 0xFF555555);
			int prog = this.menu.getProgress();
			int maxP = this.menu.getMaxProgress();
			if (prog > 0) {
				int fillW = Math.max(1, Math.min(22, (int) ((long) prog * 22L / maxP)));
				int col = layout == Ic2PanelLayout.PERSONAL_TANK ? 0xFF3388FF : 0xFF55DD55;
				graphics.fill(px + 1, py + 1, px + 1 + fillW, py + 11, col);
			}
		}
	}

	private static void drawSlotFrame(final GuiGraphicsExtractor g, final int x, final int y, final Ic2PanelLayout.SlotRole role) {
		g.fill(x, y, x + 18, y + 18, 0xFF373737);
		g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
		int inner = switch (role) {
			case BATTERY -> 0xFF8C7E7E;
			case ARMOR -> 0xFF7B8C9C;
			case MODULE -> 0xFF7E8C7B;
			case OUTPUT -> 0xFF8B8B96;
			default -> 0xFF8B8B8B;
		};
		g.fill(x + 1, y + 1, x + 17, y + 17, inner);
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		Ic2PanelLayout layout = this.menu.getLayout();
		String info = switch (layout) {
			case ROCKET_MINER -> "Y=" + this.menu.getModeValue() + " | #" + this.menu.getExtraValue();
			case CROP_HARVESTER -> "Harvested: " + this.menu.getExtraValue();
			case CROP_LIBRARY -> "Best: " + this.menu.getModeValue() + "/" + this.menu.getExtraValue();
			case VILLAGER_O_MAT -> "Trade #" + (this.menu.getModeValue() + 1) + "/12";
			case FUSION_REACTOR -> "+" + this.menu.getExtraValue() + " EU/t";
			case STEAM_REACTOR -> "Steam: " + this.menu.getExtraValue() + " mB";
			case STEAM_TURBINE -> "+" + this.menu.getExtraValue() + " EU/t";
			case PERSONAL_TANK -> this.menu.getProgress() + " / " + this.menu.getMaxProgress() + " mB";
			case ENERGY_O_MAT -> "Price: " + Math.max(1, this.menu.getModeValue()) + " Cr";
			case FLUID_O_MAT -> "Type #" + (this.menu.getModeValue() + 1);
			case TELEPORTER_HUB -> "Slot #" + (this.menu.getModeValue() + 1);
			case TUBE_FILTER -> this.menu.getModeValue() == 0 ? "Whitelist" : "Blacklist";
			default -> null;
		};
		if (info != null) {
			graphics.text(this.font, info, 8, 72, 0xFF404040, false);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		this.extractTooltip(graphics, mouseX, mouseY);
		Ic2PanelLayout layout = this.menu.getLayout();
		if (layout.hasEnergyBar()) {
			int rx = mouseX - this.leftPos;
			int ry = mouseY - this.topPos;
			if (rx >= layout.energyX() && rx < layout.energyX() + 16 && ry >= layout.energyY() && ry < layout.energyY() + 32) {
				graphics.setTooltipForNextFrame(
					Component.literal(String.format("%,d / %,d EU", this.menu.getStoredEu(), this.menu.getMaxEu())),
					mouseX,
					mouseY
				);
			}
		}
	}
}
