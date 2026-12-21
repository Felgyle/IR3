package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.MailNetworking;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Authentic Envelope Address Tag & Payback Tag screen using address_tag.png (181x40) / payback_tag.png (181x161),
 * with quick-pick suggestions for all player Mailboxes AND built-in Envelope Postal Service Addresses!
 */
public class AddressTagScreen extends Screen {
	private static final Identifier ADDRESS_TAG_TEX = IndustrialReNew.id("textures/gui/address_tag.png");
	private static final Identifier PAYBACK_TAG_TEX = IndustrialReNew.id("textures/gui/payback_tag.png");
	private static final int TAG_W = 181;

	private final int handOrdinal;
	private final String initialAddress;
	private final String initialPayback;
	private final boolean paybackMode;
	private final List<String> suggestions;

	private EditBox addressBox;
	private EditBox paybackBox;

	public AddressTagScreen(
		final int handOrdinal,
		final String initialAddress,
		final String initialPayback,
		final boolean paybackMode,
		final List<String> knownAddresses
	) {
		super(Component.literal(paybackMode ? "Метка обмена" : "Адресная метка"));
		this.handOrdinal = handOrdinal;
		this.initialAddress = initialAddress == null ? "" : initialAddress;
		this.initialPayback = initialPayback == null ? "" : initialPayback;
		this.paybackMode = paybackMode;
		this.suggestions = new ArrayList<>();
		this.suggestions.add("Почтовая служба");
		this.suggestions.add("Служба снабжения");
		this.suggestions.add("Облачное хранилище");
		for (String a : knownAddresses) {
			if (!this.suggestions.contains(a)) {
				this.suggestions.add(a);
			}
		}
	}

	@Override
	protected void init() {
		int left = (this.width - TAG_W) / 2;
		int top = (this.height - (this.paybackMode ? 175 : 140)) / 2;

		this.addressBox = new EditBox(this.font, left + 12, top + 15, 138, 16, Component.literal("Адрес"));
		this.addressBox.setMaxLength(40);
		this.addressBox.setBordered(false);
		this.addressBox.setTextColor(0xFF3E2D1E);
		this.addressBox.setValue(this.initialAddress);
		this.addRenderableWidget(this.addressBox);
		this.setInitialFocus(this.addressBox);

		int btnStartY = top + 46;
		if (this.paybackMode) {
			this.paybackBox = new EditBox(this.font, left + 12, top + 48, 156, 16, Component.literal("Запрос обмена"));
			this.paybackBox.setMaxLength(64);
			this.paybackBox.setValue(this.initialPayback);
			this.paybackBox.setHint(Component.literal("Например: алмаз x1"));
			this.addRenderableWidget(this.paybackBox);
			btnStartY = top + 72;
		}

		// Quick-pick suggestions (Envelope service addresses + player mailboxes)
		int shown = Math.min(6, this.suggestions.size());
		for (int i = 0; i < shown; i++) {
			String addr = this.suggestions.get(i);
			int bx = left + (i % 2) * 92;
			int by = btnStartY + (i / 2) * 20;
			this.addRenderableWidget(
				Button.builder(Component.literal(addr), btn -> this.addressBox.setValue(addr))
					.bounds(bx, by, 89, 18)
					.build()
			);
		}

		int footerY = btnStartY + ((shown + 1) / 2) * 20 + 6;
		this.addRenderableWidget(
			Button.builder(Component.literal("Сохранить"), btn -> {
				String addr = this.addressBox.getValue().trim();
				String note = this.paybackBox != null ? this.paybackBox.getValue().trim() : "";
				ClientPlayNetworking.send(new MailNetworking.SaveAddressTagPayload(this.handOrdinal, addr, note));
				this.onClose();
			}).bounds(left, footerY, 88, 20).build()
		);
		this.addRenderableWidget(
			Button.builder(Component.literal("Отмена"), btn -> this.onClose())
				.bounds(left + TAG_W - 88, footerY, 88, 20)
				.build()
		);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		int left = (this.width - TAG_W) / 2;
		int top = (this.height - (this.paybackMode ? 175 : 140)) / 2;

		graphics.blit(
			RenderPipelines.GUI_TEXTURED,
			this.paybackMode ? PAYBACK_TAG_TEX : ADDRESS_TAG_TEX,
			left,
			top,
			0.0F,
			0.0F,
			TAG_W,
			40,
			256,
			256
		);
		super.extractRenderState(graphics, mouseX, mouseY, a);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
