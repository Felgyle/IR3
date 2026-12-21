package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.MailNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Authentic Envelope parchment letter writing screen using letter_and_quill.png (176x192).
 */
public class LetterEditScreen extends Screen {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/letter_and_quill.png");
	private static final int BG_W = 176;
	private static final int BG_H = 192;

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
		int left = (this.width - BG_W) / 2;
		int top = (this.height - BG_H) / 2 - 12;

		this.editor = MultiLineEditBox.builder()
			.setX(left + 14)
			.setY(top + 18)
			.setPlaceholder(Component.literal("Введите текст письма..."))
			.setTextColor(0xFF3E2D1E)
			.setTextShadow(false)
			.setCursorColor(0xFF3E2D1E)
			.setShowBackground(false)
			.setShowDecorations(false)
			.build(this.font, BG_W - 28, BG_H - 36, Component.literal("Текст письма"));
		this.editor.setCharacterLimit(1024);
		this.editor.setValue(this.initialText);
		this.addRenderableWidget(this.editor);
		this.setInitialFocus(this.editor);

		this.addRenderableWidget(
			Button.builder(Component.literal("Черновик"), btn -> {
				ClientPlayNetworking.send(new MailNetworking.SaveLetterPayload(this.handOrdinal, this.editor.getValue(), false));
				this.onClose();
			}).bounds(left, top + BG_H + 4, 84, 20).build()
		);
		this.addRenderableWidget(
			Button.builder(Component.literal("Готово"), btn -> {
				ClientPlayNetworking.send(new MailNetworking.SaveLetterPayload(this.handOrdinal, this.editor.getValue(), true));
				this.onClose();
			}).bounds(left + BG_W - 84, top + BG_H + 4, 84, 20).build()
		);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		int left = (this.width - BG_W) / 2;
		int top = (this.height - BG_H) / 2 - 12;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left, top, 0.0F, 0.0F, BG_W, BG_H, 256, 256);
		super.extractRenderState(graphics, mouseX, mouseY, a);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
