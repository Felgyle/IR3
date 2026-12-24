package com.felgyle.ir.mail;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.inventory.MailboxMenu;
import com.felgyle.ir.mail.inventory.PackageMenu;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModSounds;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Custom Fabric C2S and S2C packets for Envelope letters, address tags, mailbox dispatch, and package packing.
 */
public final class MailNetworking {
	private MailNetworking() {
	}

	public record OpenScreenPayload(int screenKind, int handOrdinal, String text, String author, String address, List<String> knownAddresses)
		implements CustomPacketPayload {
		public static final int KIND_LETTER_EDIT = 0;
		public static final int KIND_LETTER_VIEW = 1;
		public static final int KIND_ADDRESS_TAG = 2;

		public static final Type<OpenScreenPayload> TYPE = new Type<>(IndustrialReNew.id("mail_open_screen"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenScreenPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, OpenScreenPayload::screenKind,
			ByteBufCodecs.VAR_INT, OpenScreenPayload::handOrdinal,
			ByteBufCodecs.STRING_UTF8, OpenScreenPayload::text,
			ByteBufCodecs.STRING_UTF8, OpenScreenPayload::author,
			ByteBufCodecs.STRING_UTF8, OpenScreenPayload::address,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenScreenPayload::knownAddresses,
			OpenScreenPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record SaveLetterPayload(int handOrdinal, String text, boolean finish) implements CustomPacketPayload {
		public static final Type<SaveLetterPayload> TYPE = new Type<>(IndustrialReNew.id("mail_save_letter"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SaveLetterPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SaveLetterPayload::handOrdinal,
			ByteBufCodecs.STRING_UTF8, SaveLetterPayload::text,
			ByteBufCodecs.BOOL, SaveLetterPayload::finish,
			SaveLetterPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record SaveAddressTagPayload(int handOrdinal, String address, String paybackNote) implements CustomPacketPayload {
		public static final Type<SaveAddressTagPayload> TYPE = new Type<>(IndustrialReNew.id("mail_save_address_tag"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SaveAddressTagPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SaveAddressTagPayload::handOrdinal,
			ByteBufCodecs.STRING_UTF8, SaveAddressTagPayload::address,
			ByteBufCodecs.STRING_UTF8, SaveAddressTagPayload::paybackNote,
			SaveAddressTagPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record MailboxActionPayload(int action, String newAddress) implements CustomPacketPayload {
		public static final int ACTION_RENAME = 0;
		public static final int ACTION_SEND = 1;

		public static final Type<MailboxActionPayload> TYPE = new Type<>(IndustrialReNew.id("mail_mailbox_action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, MailboxActionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, MailboxActionPayload::action,
			ByteBufCodecs.STRING_UTF8, MailboxActionPayload::newAddress,
			MailboxActionPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record PackBoxPayload(String label) implements CustomPacketPayload {
		public static final Type<PackBoxPayload> TYPE = new Type<>(IndustrialReNew.id("mail_pack_box"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PackBoxPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, PackBoxPayload::label,
			PackBoxPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(OpenScreenPayload.TYPE, OpenScreenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SaveLetterPayload.TYPE, SaveLetterPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SaveAddressTagPayload.TYPE, SaveAddressTagPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(MailboxActionPayload.TYPE, MailboxActionPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PackBoxPayload.TYPE, PackBoxPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(SaveLetterPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			InteractionHand hand = payload.handOrdinal() == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
			ItemStack held = player.getItemInHand(hand);
			if (held.getItem() != ModItems.LETTER_AND_QUILL) {
				return;
			}
			String cleanText = LetterFormatting.clampLetterText(
				payload.text(),
				LetterFormatting.MAX_VISIBLE_CHARS,
				LetterFormatting.MAX_RAW_CHARS
			);
			if (payload.finish()) {
				ItemStack finished = new ItemStack(ModItems.LETTER, 1);
				MailData.setText(finished, cleanText);
				MailData.setAuthor(finished, player.getName().getString());
				MailData.setSender(finished, player.getName().getString());
				if (held.getCount() == 1) {
					player.setItemInHand(hand, finished);
				} else {
					held.shrink(1);
					MailData.giveOrDrop(player, finished);
				}
				player.level().playSound(null, player.blockPosition(), ModSounds.ITEM_PAPER_CRACKLE, SoundSource.PLAYERS, 0.9F, 1.0F);
			} else {
				MailData.setText(held, cleanText);
				MailData.setAuthor(held, player.getName().getString());
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(SaveAddressTagPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			InteractionHand hand = payload.handOrdinal() == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
			ItemStack held = player.getItemInHand(hand);
			if (held.getItem() != ModItems.ADDRESS_TAG && held.getItem() != ModItems.PAYBACK_TAG) {
				return;
			}
			String addr = payload.address().trim();
			if (addr.length() > 40) {
				addr = addr.substring(0, 40);
			}
			MailData.setAddress(held, addr);
			if (held.getItem() == ModItems.PAYBACK_TAG) {
				String note = payload.paybackNote().trim();
				if (note.length() > 64) {
					note = note.substring(0, 64);
				}
				MailData.setPaybackNote(held, note);
			}
			player.level().playSound(null, player.blockPosition(), ModSounds.UI_WRITE, SoundSource.PLAYERS, 0.8F, 1.05F);
		});

		ServerPlayNetworking.registerGlobalReceiver(MailboxActionPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (!(player.containerMenu instanceof MailboxMenu menu)) {
				return;
			}
			MailboxBlockEntity mailbox = menu.getMailbox();
			if (mailbox == null || !(player.level() instanceof ServerLevel serverLevel)) {
				return;
			}
			if (payload.action() == MailboxActionPayload.ACTION_RENAME) {
				String clean = payload.newAddress().trim();
				if (!clean.isEmpty()) {
					if (clean.length() > 32) {
						clean = clean.substring(0, 32);
					}
					mailbox.setAddress(serverLevel, clean);
					player.sendOverlayMessage(Component.literal("Адрес почтового ящика: " + clean).withStyle(ChatFormatting.GREEN));
				}
			} else if (payload.action() == MailboxActionPayload.ACTION_SEND) {
				ItemStack outgoing = mailbox.getItem(MailboxBlockEntity.OUTGOING_SLOT);
				if (outgoing.isEmpty() || !MailData.isMailable(outgoing)) {
					player.sendOverlayMessage(Component.literal("Положите письмо или посылку в слот отправки!").withStyle(ChatFormatting.RED));
					return;
				}
				String dest = MailData.getAddress(outgoing);
				if (dest.isEmpty()) {
					player.sendOverlayMessage(Component.literal("Укажите адрес с помощью адресной метки!").withStyle(ChatFormatting.RED));
					return;
				}
				ItemStack toSend = outgoing.split(1);
				if (MailData.getSender(toSend).isEmpty()) {
					MailData.setSender(toSend, mailbox.getAddress());
				}
				MailDeliveryManager.DispatchStatus status = MailDeliveryManager.dispatchMailWithStatus(serverLevel, mailbox.getBlockPos(), toSend);
				if (status.isSent()) {
					mailbox.setChanged();
					if (status == MailDeliveryManager.DispatchStatus.SENT) {
						player.sendOverlayMessage(Component.literal("Почта отправлена по адресу: " + dest).withStyle(ChatFormatting.AQUA));
					} else {
						String kindText = switch (status) {
							case SENT_BARRICADED_TRADE -> "обмен доставлен без анимации";
							case SENT_BARRICADED_PACKAGE -> "посылка доставлена без анимации";
							default -> "письмо доставлено без анимации";
						};
						Component warn = Component.literal("Ящик адресата забарикодирован — " + kindText).withStyle(ChatFormatting.RED);
						player.sendOverlayMessage(warn);
						player.sendSystemMessage(warn);
					}
				} else {
					// Put mail back cleanly when send fails
					if (outgoing.isEmpty()) {
						mailbox.setItem(MailboxBlockEntity.OUTGOING_SLOT, toSend);
					} else {
						outgoing.grow(1);
					}
					String err = switch (status) {
						case MAILBOX_FULL -> "Ящик адресата переполнен!";
						case NO_FOOD_NETHER -> "Нет корма для курьеров! Положите корм в слот голубя, мыши или улитки!";
						case NO_FOOD_NIGHT -> "Нет корма для курьеров! Положите корм для мыши, голубя или улитки!";
						case NO_FOOD_DAY -> "Нет корма для курьеров! Положите корм для голубя, мыши или улитки!";
						case NO_ADDRESS -> "Укажите адрес с помощью адресной метки!";
						default -> "Почтовый ящик «" + dest + "» не найден в мире!";
					};
					player.sendOverlayMessage(Component.literal(err).withStyle(ChatFormatting.RED));
				}
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(PackBoxPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (player.containerMenu instanceof PackageMenu menu) {
				menu.packBox(player, payload.label());
			}
		});
	}

	public static void sendOpenLetterView(
		final ServerPlayer player,
		final int letterStyle,
		final String text,
		final String author,
		final String address
	) {
		ServerPlayNetworking.send(
			player,
			new OpenScreenPayload(
				OpenScreenPayload.KIND_LETTER_VIEW,
				letterStyle,
				text == null ? "" : text,
				author == null ? "" : author,
				address == null ? "" : address,
				List.of()
			)
		);
	}

	public static void sendOpenScreen(
		final ServerPlayer player,
		final int kind,
		final InteractionHand hand,
		final String text,
		final String author,
		final String address
	) {
		ServerPlayNetworking.send(
			player,
			new OpenScreenPayload(
				kind,
				hand == InteractionHand.OFF_HAND ? 1 : 0,
				text == null ? "" : text,
				author == null ? "" : author,
				address == null ? "" : address,
				MailDeliveryManager.getKnownAddresses()
			)
		);
	}
}
