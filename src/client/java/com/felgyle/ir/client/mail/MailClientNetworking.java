package com.felgyle.ir.client.mail;

import com.felgyle.ir.client.gui.AddressTagScreen;
import com.felgyle.ir.client.gui.LetterEditScreen;
import com.felgyle.ir.client.gui.LetterViewScreen;
import com.felgyle.ir.mail.MailNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/**
 * Registers client-side S2C receivers to open Envelope letter and address tag screens.
 */
public final class MailClientNetworking {
	private MailClientNetworking() {
	}

	public static void initialize() {
		ClientPlayNetworking.registerGlobalReceiver(MailNetworking.OpenScreenPayload.TYPE, (payload, context) -> {
			Minecraft mc = context.client();
			mc.execute(() -> {
				switch (payload.screenKind()) {
					case MailNetworking.OpenScreenPayload.KIND_LETTER_EDIT ->
						mc.gui.setScreen(new LetterEditScreen(payload.handOrdinal(), payload.text()));
					case MailNetworking.OpenScreenPayload.KIND_LETTER_VIEW ->
						mc.gui.setScreen(new LetterViewScreen(payload.text(), payload.author(), payload.address(), payload.handOrdinal()));
					case MailNetworking.OpenScreenPayload.KIND_ADDRESS_TAG ->
						mc.gui.setScreen(new AddressTagScreen(
							payload.handOrdinal(),
							payload.address(),
							payload.text(),
							"payback".equals(payload.author()),
							payload.knownAddresses()
						));
					default -> {
					}
				}
			});
		});
	}
}
