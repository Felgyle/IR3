package com.felgyle.ir.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Parchment letter reader screen displaying the written message, author signature, and postal address.
 */
public class LetterViewScreen extends Screen {
	private final String text;
	private final String author;
	private final String address;

	public LetterViewScreen(final String text, final String author, final String address) {
		super(Component.literal("Письмо"));
		this.text = text == null ? "" : text;
		this.author = author == null ? "" : author;
		this.address = address == null ? "" : address;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int top = (this.height - 190) / 2;
		this.addRenderableWidget(
			Button.builder(Component.literal("Закрыть"), btn -> this.onClose())
				.bounds(cx - 50, top + 162, 100, 20)
				.build()
		);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int w = 220;
		int h = 190;
		int left = (this.width - w) / 2;
		int top = (this.height - h) / 2;

		// Warm parchment frame
		graphics.fill(left - 2, top - 2, left + w + 2, top + h + 2, 0xFF6B4F35);
		graphics.fill(left, top, left + w, top + h, 0xFFF2E6CE);
		graphics.fill(left + 4, top + 4, left + w - 4, top + h - 34, 0xFFFAF1DF);

		int y = top + 10;
		if (!this.address.isEmpty()) {
			graphics.text(this.font, "Кому: " + this.address, left + 10, y, 0xFF7A4E1D, false);
			y += 12;
		}
		if (!this.author.isEmpty()) {
			graphics.text(this.font, "От: " + this.author, left + 10, y, 0xFF5C4B3B, false);
			y += 14;
		}
		String display = this.text.isEmpty() ? "(Пустое письмо)" : this.text;
		graphics.textWithWordWrap(this.font, Component.literal(display), left + 10, y, w - 20, 0xFF2B2118, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
