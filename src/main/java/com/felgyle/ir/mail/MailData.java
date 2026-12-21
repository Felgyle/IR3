package com.felgyle.ir.mail;

import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModSounds;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Shared NBT/component helper for Envelope letters, packages, address tags, payback tags, and wax seals.
 */
public final class MailData {
	public static final String KEY_TEXT = "IrMailText";
	public static final String KEY_AUTHOR = "IrMailAuthor";
	public static final String KEY_ADDRESS = "IrMailAddress";
	public static final String KEY_SENDER = "IrMailSender";
	public static final String KEY_SEAL_COLOR = "IrMailSealColor";
	public static final String KEY_SOULBOUND_OWNER = "IrMailSoulboundOwner";
	public static final String KEY_PAYBACK_NOTE = "IrMailPaybackNote";

	private MailData() {
	}

	public static CompoundTag getTag(final ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	public static String getString(final ItemStack stack, final String key) {
		return getTag(stack).getStringOr(key, "");
	}

	public static void setString(final ItemStack stack, final String key, final String value) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			if (value == null || value.isEmpty()) {
				tag.remove(key);
			} else {
				tag.putString(key, value);
			}
		});
	}

	public static String getText(final ItemStack stack) {
		return getString(stack, KEY_TEXT);
	}

	public static void setText(final ItemStack stack, final String text) {
		setString(stack, KEY_TEXT, text);
	}

	public static String getAuthor(final ItemStack stack) {
		return getString(stack, KEY_AUTHOR);
	}

	public static void setAuthor(final ItemStack stack, final String author) {
		setString(stack, KEY_AUTHOR, author);
	}

	public static String getAddress(final ItemStack stack) {
		return getString(stack, KEY_ADDRESS);
	}

	public static void setAddress(final ItemStack stack, final String address) {
		setString(stack, KEY_ADDRESS, address);
	}

	public static String getSender(final ItemStack stack) {
		return getString(stack, KEY_SENDER);
	}

	public static void setSender(final ItemStack stack, final String sender) {
		setString(stack, KEY_SENDER, sender);
	}

	public static String getSealColor(final ItemStack stack) {
		return getString(stack, KEY_SEAL_COLOR);
	}

	public static void setSealColor(final ItemStack stack, final String color) {
		setString(stack, KEY_SEAL_COLOR, color);
	}

	public static String getSoulboundOwner(final ItemStack stack) {
		return getString(stack, KEY_SOULBOUND_OWNER);
	}

	public static void setSoulboundOwner(final ItemStack stack, final String owner) {
		setString(stack, KEY_SOULBOUND_OWNER, owner);
	}

	public static String getPaybackNote(final ItemStack stack) {
		return getString(stack, KEY_PAYBACK_NOTE);
	}

	public static void setPaybackNote(final ItemStack stack, final String note) {
		setString(stack, KEY_PAYBACK_NOTE, note);
	}

	public static boolean isPackage(final ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		Item item = stack.getItem();
		return item == ModItems.PACKAGE
			|| item == ModItems.SEALED_PACKAGE
			|| item == ModItems.PAYBACK_PACKAGE;
	}

	public static boolean isMailable(final ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		Item item = stack.getItem();
		return item == ModItems.LETTER
			|| item == ModItems.SEALED_LETTER
			|| item == ModItems.SERVICE_LETTER
			|| item == ModItems.SEALED_SERVICE_LETTER
			|| item == ModItems.TATTERED_LETTER
			|| item == ModItems.SEALED_TATTERED_LETTER
			|| item == ModItems.PACKAGE
			|| item == ModItems.SEALED_PACKAGE
			|| item == ModItems.PAYBACK_PACKAGE;
	}

	public static boolean isSealable(final ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		Item item = stack.getItem();
		return item == ModItems.LETTER
			|| item == ModItems.SERVICE_LETTER
			|| item == ModItems.TATTERED_LETTER
			|| item == ModItems.PACKAGE
			|| item == ModItems.PAYBACK_PACKAGE;
	}

	public static ItemStack createSealedCopy(
		final ItemStack unsealed,
		final String sealColor,
		final int sealRgb,
		final boolean soulbound,
		final Player sealer
	) {
		Item targetItem;
		Item src = unsealed.getItem();
		if (src == ModItems.LETTER || src == ModItems.SEALED_LETTER) {
			targetItem = ModItems.SEALED_LETTER;
		} else if (src == ModItems.SERVICE_LETTER || src == ModItems.SEALED_SERVICE_LETTER) {
			targetItem = ModItems.SEALED_SERVICE_LETTER;
		} else if (src == ModItems.TATTERED_LETTER || src == ModItems.SEALED_TATTERED_LETTER) {
			targetItem = ModItems.SEALED_TATTERED_LETTER;
		} else {
			targetItem = ModItems.SEALED_PACKAGE;
		}

		ItemStack sealed = new ItemStack(targetItem, 1);
		CustomData custom = unsealed.get(DataComponents.CUSTOM_DATA);
		if (custom != null) {
			sealed.set(DataComponents.CUSTOM_DATA, custom);
		}
		ItemContainerContents contents = unsealed.get(DataComponents.CONTAINER);
		if (contents != null) {
			sealed.set(DataComponents.CONTAINER, contents);
		}
		sealed.set(DataComponents.DYED_COLOR, new DyedItemColor(sealRgb & 0xFFFFFF));
		setSealColor(sealed, sealColor);
		if (soulbound) {
			sealed.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(true), List.of(), List.of()));
			if (sealer != null) {
				String addr = getAddress(sealed);
				setSoulboundOwner(sealed, addr.isEmpty() ? sealer.getName().getString() : addr);
			}
		} else {
			sealed.remove(DataComponents.CUSTOM_MODEL_DATA);
			setSoulboundOwner(sealed, "");
		}
		return sealed;
	}

	public static boolean canUnseal(final ItemStack sealed, final Player player) {
		String lockedTo = getSoulboundOwner(sealed);
		if (lockedTo.isEmpty() || player.isCreative()) {
			return true;
		}
		String playerName = player.getName().getString();
		String author = getAuthor(sealed);
		String sender = getSender(sealed);
		return playerName.equalsIgnoreCase(lockedTo)
			|| playerName.equalsIgnoreCase(author)
			|| playerName.equalsIgnoreCase(sender);
	}

	public static ItemStack createUnsealedCopy(final ItemStack sealed) {
		Item targetItem;
		Item src = sealed.getItem();
		if (src == ModItems.SEALED_LETTER) {
			targetItem = ModItems.LETTER;
		} else if (src == ModItems.SEALED_SERVICE_LETTER) {
			targetItem = ModItems.SERVICE_LETTER;
		} else if (src == ModItems.SEALED_TATTERED_LETTER) {
			targetItem = ModItems.TATTERED_LETTER;
		} else {
			targetItem = getPaybackNote(sealed).isEmpty() ? ModItems.PACKAGE : ModItems.PAYBACK_PACKAGE;
		}

		ItemStack unsealed = new ItemStack(targetItem, 1);
		CustomData custom = sealed.get(DataComponents.CUSTOM_DATA);
		if (custom != null) {
			unsealed.set(DataComponents.CUSTOM_DATA, custom);
		}
		ItemContainerContents contents = sealed.get(DataComponents.CONTAINER);
		if (contents != null) {
			unsealed.set(DataComponents.CONTAINER, contents);
		}
		setSealColor(unsealed, "");
		setSoulboundOwner(unsealed, "");
		unsealed.remove(DataComponents.DYED_COLOR);
		unsealed.remove(DataComponents.CUSTOM_MODEL_DATA);
		return unsealed;
	}

	public static boolean tryApplyAddressTag(final ItemStack mailStack, final ItemStack tagStack, final Player player) {
		if (!isMailable(mailStack)) {
			return false;
		}
		String addr = getAddress(tagStack);
		if (addr.isEmpty()) {
			return false;
		}
		setAddress(mailStack, addr);
		if (player != null) {
			setSender(mailStack, player.getName().getString());
			player.level().playSound(null, player.blockPosition(), ModSounds.ITEM_TAG_APPLY, SoundSource.PLAYERS, 0.85F, 1.0F);
		}
		String payback = getPaybackNote(tagStack);
		if (!payback.isEmpty()) {
			setPaybackNote(mailStack, payback);
		}
		if (player == null || !player.isCreative()) {
			tagStack.shrink(1);
		}
		return true;
	}

	public static List<ItemStack> getPackageContents(final ItemStack stack) {
		ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
		NonNullList<ItemStack> list = NonNullList.withSize(6, ItemStack.EMPTY);
		contents.copyInto(list);
		return list;
	}

	public static void setPackageContents(final ItemStack stack, final List<ItemStack> items) {
		stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
	}

	public static void giveOrDrop(final Player player, final ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY() + 0.3D, player.getZ(), stack));
		}
	}

	public static void appendMailTooltip(final ItemStack stack, final Consumer<Component> tooltip) {
		String address = getAddress(stack);
		if (!address.isEmpty()) {
			tooltip.accept(Component.literal("Кому: " + address).withStyle(ChatFormatting.GOLD));
		}
		String sender = getSender(stack);
		if (!sender.isEmpty()) {
			tooltip.accept(Component.literal("От: " + sender).withStyle(ChatFormatting.GRAY));
		}
		String author = getAuthor(stack);
		if (!author.isEmpty() && !author.equals(sender)) {
			tooltip.accept(Component.literal("Автор: " + author).withStyle(ChatFormatting.DARK_GRAY));
		}
		String seal = getSealColor(stack);
		if (!seal.isEmpty()) {
			int colorRgb = resolveTooltipSealColor(stack, seal);
			tooltip.accept(
				Component.literal("Печать: ").withStyle(ChatFormatting.GRAY)
					.append(Component.literal(seal).withStyle(Style.EMPTY.withColor(colorRgb)))
			);
		}
		String soulbound = getSoulboundOwner(stack);
		if (!soulbound.isEmpty()) {
			tooltip.accept(Component.literal("Душевная печать (" + soulbound + ")").withStyle(ChatFormatting.DARK_AQUA));
		}
		String payback = getPaybackNote(stack);
		if (!payback.isEmpty()) {
			tooltip.accept(Component.literal("Обмен: " + payback).withStyle(ChatFormatting.YELLOW));
		}
	}

	private static int resolveTooltipSealColor(final ItemStack stack, final String sealName) {
		return switch (sealName) {
			case "Белый" -> 0xF5F5F0;
			case "Светло-серый" -> 0xB8B8B2;
			case "Серый" -> 0x7A8087;
			case "Чёрный" -> 0x5A5A66;
			case "Коричневый" -> 0xA66E44;
			case "Красный" -> 0xE84448;
			case "Оранжевый" -> 0xF58A2E;
			case "Жёлтый" -> 0xF7D544;
			case "Лаймовый" -> 0x8CE02C;
			case "Зелёный" -> 0x5CA832;
			case "Бирюзовый" -> 0x22C4C4;
			case "Голубой" -> 0x4CC6F0;
			case "Синий" -> 0x4E72F5;
			case "Фиолетовый" -> 0xA84EE0;
			case "Пурпурный" -> 0xE062D4;
			case "Розовый" -> 0xFA9AB8;
			case "Воск" -> 0xE6B84C;
			case "Душевная" -> 0x24D8CE;
			default -> {
				DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
				yield dyed != null ? (dyed.rgb() & 0xFFFFFF) : 0xE84448;
			}
		};
	}
}
