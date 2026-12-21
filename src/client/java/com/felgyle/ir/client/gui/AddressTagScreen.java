package com.felgyle.ir.client.gui;

import com.felgyle.ir.mail.MailNetworking;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Screen for writing an Address Tag (or Payback Tag), including clickable quick-fill buttons
 * for all existing Mailboxes registered in the world!
 */
public class AddressTagScreen extends Screen {
	private final int handOrdinal;
	private final String initialAddress;
	private final String initialPayback;
	private final boolean paybackMode;
	private final List<String> knownAddresses;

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
		this.knownAddresses = knownAddresses;
	}

	@Override
	protected void init() {
		int w = 220;
		int h = this.paybackMode ? 195 : 165;
		int left = (this.width - w) / 2;
		int top = (this.height - h) / 2;

		this.addressBox = new EditBox(this.font, left + 12, top + 28, w - 24, 18, Component.literal("Адрес"));
		this.addressBox.setMaxLength(40);
		this.addressBox.setValue(this.initialAddress);
		this.addRenderableWidget(this.addressBox);
		this.setInitialFocus(this.addressBox);

		int nextY = top + 54;
		if (this.paybackMode) {
			this.paybackBox = new EditBox(this.font, left + 12, nextY + 12, w - 24, 18, Component.literal("Условия обмена"));
			this.paybackBox.setMaxLength(64);
			this.paybackBox.setValue(this.initialPayback);
			this.addRenderableWidget(this.paybackBox);
			nextY += 38;
		}

		// Quick-pick buttons for up to 4 known mailboxes in the world
		int shown = Math.min(4, this.knownAddresses.size());
		for (int i = 0; i < shown; i++) {
			String addr = this.knownAddresses.get(i);
			int bx = left + 12 + (i % 2) * 100;
			int by = nextY + 14 + (i / 2) * 20;
			this.addRenderableWidget(
				Button.builder(Component.literal(addr), btn -> this.addressBox.setValue(addr))
					.bounds(bx, by, 96, 18)
					.build()
			);
		}

		this.addRenderableWidget(
			Button.builder(Component.literal("Сохранить"), btn -> {
				String addr = this.addressBox.getValue().trim();
				String note = this.paybackBox != null ? this.paybackBox.getValue().trim() : "";
				ClientPlayNetworking.send(new MailNetworking.SaveAddressTagPayload(this.handOrdinal, addr, note));
				this.onClose();
			}).bounds(left + 12, top + h - 28, 94, 20).build()
		);
		this.addRenderableWidget(
			Button.builder(Component.literal("Отмена"), btn -> this.onClose())
				.bounds(left + w - 106, top + h - 28, 94, 20)
				.build()
		);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int w = 220;
		int h = this.paybackMode ? 195 : 165;
		int left = (this.width - w) / 2;
		int top = (this.height - h) / 2;

		graphics.fill(left - 2, top - 2, left + w + 2, top + h + 2, 0xFF5A432C);
		graphics.fill(left, top, left + w, top + h, 0xFFE8D8B9);

		graphics.centeredText(this.font, this.title, this.width / 2, top + 8, 0xFF2B2118);
		graphics.text(this.font, "Адрес получателя:", left + 12, top + 18, 0xFF4A3826, false);
		if (this.paybackMode) {
			graphics.text(this.font, "Запрос обмена:", left + 12, top + 54, 0xFF4A3826, false);
		}
		if (!this.knownAddresses.isEmpty()) {
			int labelY = this.paybackMode ? top + 94 : top + 56;
			graphics.text(this.font, "Почтовые ящики мира:", left + 12, labelY, 0xFF4A3826, false);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
