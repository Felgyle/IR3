package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.MailNetworking;
import com.felgyle.ir.mail.inventory.PackageMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Authentic Envelope cardboard packing screen using packing.png (176x178) with exact slot alignment!
 */
public class PackageScreen extends AbstractContainerScreen<PackageMenu> {
	private static final Identifier PACKING_TEX = IndustrialReNew.id("textures/gui/packing.png");
	private static final int GUI_WIDTH = 176;
	private static final int GUI_HEIGHT = 178;

	private EditBox addressBox;

	public PackageScreen(final PackageMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
		this.inventoryLabelY = 85;
	}

	@Override
	protected void init() {
		super.init();
		int xo = this.leftPos;
		int yo = this.topPos;

		this.addressBox = new EditBox(this.font, xo + 8, yo + 72, 98, 13, Component.literal("Адрес"));
		this.addressBox.setMaxLength(32);
		this.addressBox.setHint(Component.literal("Адрес (необяз.)"));
		this.addRenderableWidget(this.addressBox);

		this.addRenderableWidget(
			Button.builder(Component.literal("Упаковать"), btn ->
				ClientPlayNetworking.send(new MailNetworking.PackBoxPayload(this.addressBox.getValue().trim()))
			).bounds(xo + 110, yo + 70, 58, 16).build()
		);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.addressBox != null && this.addressBox.isFocused()) {
			if (event.key() == 256) {
				this.addressBox.setFocused(false);
				return true;
			}
			return this.addressBox.keyPressed(event);
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		graphics.blit(RenderPipelines.GUI_TEXTURED, PACKING_TEX, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
	}
}
