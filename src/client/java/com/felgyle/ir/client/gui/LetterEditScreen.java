package com.felgyle.ir.client.gui;

import com.felgyle.ir.mail.MailNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Parchment letter writing screen opened by Letter and Quill.
 */
public class LetterEditScreen extends Screen {
	private final int handOrdinal;
	private final String initialText;
	private MultiLineEditBox editor;

	public LetterEditScreen(final int handOrdinal, final String initialText) {
		super(Component.literal("Написать письмо"));
		this.handOrdinal = handOrdinal;
		this.initialText = initialText == null ? "" : initialText;
	}

	@Override
	protected void init() {
		int w = 220;
		int h = 196;
		int left = (this.width - w) / 2;
		int top = (this.height - h) / 2;

		this.editor = MultiLineEditBox.builder()
			.setX(left + 10)
			.setY(top + 24)
			.setPlaceholder(Component.literal("Введите текст письма..."))
			.setTextColor(0xFF2B2118)
			.setTextShadow(false)
			.setCursorColor(0xFF2B2118)
			.setShowBackground(false)
			.setShowDecorations(false)
			.build(this.font, w - 20, 128, Component.literal("Текст письма"));
		this.editor.setCharacterLimit(1024);
		this.editor.setValue(this.initialText);
		this.addRenderableWidget(this.editor);
		this.setInitialFocus(this.editor);

		this.addRenderableWidget(
			Button.builder(Component.literal("Черновик"), btn -> {
				ClientPlayNetworking.send(new MailNetworking.SaveLetterPayload(this.handOrdinal, this.editor.getValue(), false));
				this.onClose();
			}).bounds(left + 10, top + h - 28, 95, 20).build()
		);
		this.addRenderableWidget(
			Button.builder(Component.literal("Готово (Письмо)"), btn -> {
				ClientPlayNetworking.send(new MailNetworking.SaveLetterPayload(this.handOrdinal, this.editor.getValue(), true));
				this.onClose();
			}).bounds(left + w - 105, top + h - 28, 95, 20).build()
		);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int w = 220;
		int h = 196;
		int left = (this.width - w) / 2;
		int top = (this.height - h) / 2;

		graphics.fill(left - 2, top - 2, left + w + 2, top + h + 2, 0xFF6B4F35);
		graphics.fill(left, top, left + w, top + h, 0xFFF2E6CE);
		graphics.fill(left + 6, top + 20, left + w - 6, top + h - 34, 0xFFFAF1DF);
		graphics.centeredText(this.font, this.title, this.width / 2, top + 7, 0xFF3E2D1E);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
