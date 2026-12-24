package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.LetterFormatting;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Authentic Envelope letter viewer using letter.png / letter_service.png / letter_tattered.png (176x192)
 * with real §-code formatting support and smooth mouse-wheel scrolling for long letters.
 */
public class LetterViewScreen extends Screen {
	private static final Identifier LETTER_TEX = IndustrialReNew.id("textures/gui/letter.png");
	private static final Identifier SERVICE_TEX = IndustrialReNew.id("textures/gui/letter_service.png");
	private static final Identifier TATTERED_TEX = IndustrialReNew.id("textures/gui/letter_tattered.png");
	private static final Identifier TATTERED_OVERLAY = IndustrialReNew.id("textures/gui/letter_tattered_overlay.png");
	private static final int BG_W = 176;
	private static final int BG_H = 192;
	private static final int LINE_HEIGHT = 9;
	private static final int BODY_BOTTOM_PAD = 22;

	private final String text;
	private final String author;
	private final String address;
	private final int letterStyle; // 0 = normal, 1 = service, 2 = tattered
	private double scrollAmount = 0.0D;
	private List<FormattedCharSequence> wrappedBody = List.of();
	private int bodyTopOffset = 16;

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
		this.bodyTopOffset = 16;
		if (!this.address.isEmpty()) {
			this.bodyTopOffset += 11;
		}
		if (!this.author.isEmpty()) {
			this.bodyTopOffset += 13;
		}
		String display = this.text.isEmpty() ? "(Пустое письмо)" : this.text;
		Component styled = LetterFormatting.toComponent(display, 0xFF2B2118);
		this.wrappedBody = this.font.split(styled, BG_W - 32);
		this.scrollAmount = Mth.clamp(this.scrollAmount, 0.0D, maxScrollAmount());
	}

	private int maxScrollAmount() {
		int viewH = BG_H - this.bodyTopOffset - BODY_BOTTOM_PAD;
		int contentH = this.wrappedBody.size() * LINE_HEIGHT;
		return Math.max(0, contentH - viewH);
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		int max = maxScrollAmount();
		if (max > 0) {
			this.scrollAmount = Mth.clamp(this.scrollAmount - scrollY * LINE_HEIGHT, 0.0D, max);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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

		int clipBot = top + BG_H - BODY_BOTTOM_PAD;
		graphics.enableScissor(left + 14, y, left + BG_W - 14, clipBot);
		for (int i = 0; i < this.wrappedBody.size(); i++) {
			int ly = (int) Math.round(y + i * LINE_HEIGHT - this.scrollAmount);
			if (ly + LINE_HEIGHT >= y && ly <= clipBot) {
				graphics.text(this.font, this.wrappedBody.get(i), left + 16, ly, 0xFF2B2118, false);
			}
		}
		graphics.disableScissor();

		if (maxScrollAmount() > 0) {
			int trackX = left + BG_W - 13;
			int trackH = clipBot - y;
			graphics.fill(trackX, y, trackX + 3, clipBot, 0x55A0794C);
			int thumbH = Math.max(12, Math.round((float) trackH * trackH / (this.wrappedBody.size() * LINE_HEIGHT)));
			int thumbY = y + (int) Math.round((trackH - thumbH) * (this.scrollAmount / maxScrollAmount()));
			graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xFF8C643B);
		}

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
