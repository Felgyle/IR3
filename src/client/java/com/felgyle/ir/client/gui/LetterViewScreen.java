package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Authentic Envelope letter viewer using letter.png / letter_service.png / letter_tattered.png (176x192).
 */
public class LetterViewScreen extends Screen {
	private static final Identifier LETTER_TEX = IndustrialReNew.id("textures/gui/letter.png");
	private static final Identifier SERVICE_TEX = IndustrialReNew.id("textures/gui/letter_service.png");
	private static final Identifier TATTERED_TEX = IndustrialReNew.id("textures/gui/letter_tattered.png");
	private static final Identifier TATTERED_OVERLAY = IndustrialReNew.id("textures/gui/letter_tattered_overlay.png");
	private static final int BG_W = 176;
	private static final int BG_H = 192;

	private final String text;
	private final String author;
	private final String address;
	private final int letterStyle; // 0 = normal, 1 = service, 2 = tattered

	public LetterViewScreen(final String text, final String author, final String address, final int letterStyle) {
		super(Component.literal("Письмо"));
		this.text = text == null ? "" : text;
		this.author = author == null ? "" : author;
		this.address = address == null ? "" : address;
		this.letterStyle = letterStyle;
	}

	@Override
	protected void init() {
		int left = (this.width - BG_W) / 2;
		int top = (this.height - BG_H) / 2 - 12;
		this.addRenderableWidget(
			Button.builder(Component.literal("Закрыть"), btn -> this.onClose())
				.bounds(left + (BG_W - 96) / 2, top + BG_H + 4, 96, 20)
				.build()
		);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		int left = (this.width - BG_W) / 2;
		int top = (this.height - BG_H) / 2 - 12;

		Identifier tex = this.letterStyle == 1 ? SERVICE_TEX : (this.letterStyle == 2 ? TATTERED_TEX : LETTER_TEX);
		graphics.blit(RenderPipelines.GUI_TEXTURED, tex, left, top, 0.0F, 0.0F, BG_W, BG_H, 256, 256);

		int y = top + 16;
		if (!this.address.isEmpty()) {
			graphics.text(this.font, "Кому: " + this.address, left + 16, y, 0xFF7A4E1D, false);
			y += 11;
		}
		if (!this.author.isEmpty()) {
			graphics.text(this.font, "От: " + this.author, left + 16, y, 0xFF5C4B3B, false);
			y += 13;
		}
		String display = this.text.isEmpty() ? "(Пустое письмо)" : this.text;
		graphics.textWithWordWrap(this.font, Component.literal(display), left + 16, y, BG_W - 32, 0xFF2B2118, false);

		if (this.letterStyle == 2) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, TATTERED_OVERLAY, left, top, 0.0F, 0.0F, BG_W, BG_H, 256, 256);
		}
		super.extractRenderState(graphics, mouseX, mouseY, a);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
