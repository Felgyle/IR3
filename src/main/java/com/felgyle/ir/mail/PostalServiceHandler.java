package com.felgyle.ir.mail;

import com.felgyle.ir.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Implements all 4 authentic Envelope Service Addresses:
 * 1. Mail Service ("Почтовая служба" / "Mail Service") — lost mail, oxidized copper, paper boxes, payback tags,
 *    engraved seal stamps, and letter broadcasting to every mailbox in the world!
 * 2. Automated Supply Service ("Служба снабжения" / "Automated Supply Service") — mail-order crafting of calcite,
 *    dripstone, tuff, glow ink sac, leather, name tag, saddle, writable book, letter & quill!
 * 3. Cloud Depository ("Облачное хранилище" / "Cloud Depository") — store packages in the cloud and retrieve them!
 * 4. Equine Assurance Bureau ("Бюро конного страхования" / "Equine Assurance Bureau") — golden horse armor!
 */
public final class PostalServiceHandler {
	private static final Map<String, List<ItemStack>> CLOUD_STORAGE = new HashMap<>();

	private PostalServiceHandler() {
	}

	public static void clearCloudStorage() {
		CLOUD_STORAGE.clear();
	}

	public static boolean isServiceAddress(final String address) {
		String norm = normalize(address);
		return isMailService(norm) || isSupplyService(norm) || isCloudDepository(norm) || isEquineBureau(norm);
	}

	private static String normalize(final String s) {
		return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
	}

	private static boolean isMailService(final String n) {
		return n.equals("почтовая служба") || n.equals("mail service") || n.equals("почта");
	}

	private static boolean isSupplyService(final String n) {
		return n.equals("служба снабжения") || n.equals("automated supply service") || n.equals("снабжение");
	}

	private static boolean isCloudDepository(final String n) {
		return n.equals("облачное хранилище") || n.equals("cloud depository") || n.equals("облако");
	}

	private static boolean isEquineBureau(final String n) {
		return n.equals("бюро конного страхования") || n.equals("equine assurance bureau");
	}

	/**
	 * Processes an incoming mail item sent to a Service Address and returns response mail(s) to deliver back!
	 */
	public static List<ItemStack> processServiceMail(
		final ServerLevel level,
		final String targetAddress,
		final ItemStack mail,
		final String returnAddress
	) {
		String norm = normalize(targetAddress);
		List<ItemStack> responses = new ArrayList<>();

		// 1. Cloud Depository: store package or retrieve all stored packages when sent a letter
		if (isCloudDepository(norm)) {
			String key = normalize(returnAddress);
			if (mail.getItem() == ModItems.PACKAGE || mail.getItem() == ModItems.SEALED_PACKAGE || mail.getItem() == ModItems.PAYBACK_PACKAGE) {
				CLOUD_STORAGE.computeIfAbsent(key, k -> new ArrayList<>()).add(mail.copy());
				ItemStack receipt = makeServiceLetter(
					"Облачное хранилище",
					returnAddress,
					"Ваша посылка принята на хранение в Облачном хранилище!\n"
						+ "Всего хранится посылок: " + CLOUD_STORAGE.get(key).size() + ".\n"
						+ "Отправьте любое письмо в «Облачное хранилище», чтобы вернуть их обратно."
				);
				responses.add(receipt);
			} else {
				List<ItemStack> stored = CLOUD_STORAGE.remove(key);
				if (stored == null || stored.isEmpty()) {
					responses.add(makeServiceLetter(
						"Облачное хранилище",
						returnAddress,
						"В вашем Облачном хранилище пока нет сохранённых посылок."
					));
				} else {
					for (ItemStack pkg : stored) {
						MailData.setAddress(pkg, returnAddress);
						MailData.setSender(pkg, "Облачное хранилище");
						responses.add(pkg);
					}
				}
			}
			return responses;
		}

		// Extract items from a package (or treat letter itself as the item)
		List<ItemStack> items = new ArrayList<>();
		if (mail.getItem() == ModItems.PACKAGE || mail.getItem() == ModItems.SEALED_PACKAGE || mail.getItem() == ModItems.PAYBACK_PACKAGE) {
			for (ItemStack s : MailData.getPackageContents(mail)) {
				if (!s.isEmpty()) {
					items.add(s.copy());
				}
			}
		} else {
			items.add(mail.copy());
		}

		// 2. Mail Service
		if (isMailService(norm)) {
			// Letter Broadcasting: Letter + Diamond -> deliver copy of the letter to EVERY mailbox in the world!
			ItemStack broadcastLetter = findItem(items, ModItems.LETTER);
			if (broadcastLetter == null) {
				broadcastLetter = findItem(items, ModItems.SEALED_LETTER);
			}
			if (broadcastLetter != null && hasItem(items, Items.DIAMOND, 1)) {
				int sentCount = 0;
				for (String addr : MailDeliveryManager.getKnownAddresses()) {
					if (!normalize(addr).equals(normalize(returnAddress))) {
						ItemStack copy = broadcastLetter.copy();
						MailData.setAddress(copy, addr);
						MailDeliveryManager.queueDirectDelivery(addr, copy, 40L);
						sentCount++;
					}
				}
				responses.add(makeServiceLetter(
					"Почтовая служба",
					returnAddress,
					"Ваше письмо разослано всем почтовым ящикам мира! Доставлено адресов: " + sentCount + "."
				));
				return responses;
			}

			// Seal stamp engraving recipes
			ItemStack engraved = tryEngraveSealStamp(items);
			if (!engraved.isEmpty()) {
				responses.add(wrapReturnPackage("Почтовая служба", returnAddress, engraved));
				return responses;
			}

			if (hasItem(items, Items.DIAMOND, 1)) {
				responses.add(wrapReturnPackage("Почтовая служба", returnAddress, new ItemStack(ModItems.LOST_MAIL, 1)));
				return responses;
			}
			if (hasItem(items, Items.COPPER_BLOCK.weathering().unaffected(), 2)) {
				responses.add(wrapReturnPackage("Почтовая служба", returnAddress, new ItemStack(Items.COPPER_BLOCK.weathering().oxidized(), 2)));
				return responses;
			}
			if (hasItem(items, Items.WOOL.red(), 3)) {
				responses.add(wrapReturnPackage("Почтовая служба", returnAddress, new ItemStack(ModItems.PAPER_BOX, 4)));
				return responses;
			}
			if (hasItem(items, ModItems.ADDRESS_TAG, 1) && hasItem(items, Items.DYE.red(), 1)) {
				responses.add(wrapReturnPackage("Почтовая служба", returnAddress, new ItemStack(ModItems.PAYBACK_TAG, 1)));
				return responses;
			}
			if (hasItem(items, Items.SPIDER_EYE, 1)) {
				responses.add(wrapReturnPackage("Почтовая служба", returnAddress, new ItemStack(Items.PUMPKIN_SEEDS, 1)));
				return responses;
			}

			responses.add(makeServiceLetter(
				"Почтовая служба",
				returnAddress,
				"Каталог Почтовой службы:\n"
					+ "• Алмаз -> Утерянная почта\n"
					+ "• Письмо + Алмаз -> Рассылка всем\n"
					+ "• 2 Блока меди -> Окисленная медь\n"
					+ "• 3 Красной шерсти -> 4 Карт. коробки\n"
					+ "• Адресная метка + Красный краситель -> Метка обмена\n"
					+ "• Штамп + меч/кирка/книга/яблоко/череп -> Гравировка"
			));
			return responses;
		}

		// 3. Automated Supply Service
		if (isSupplyService(norm)) {
			ItemStack reward = matchSupplyRecipe(items);
			if (!reward.isEmpty()) {
				responses.add(wrapReturnPackage("Служба снабжения", returnAddress, reward));
			} else {
				responses.add(makeServiceLetter(
					"Служба снабжения",
					returnAddress,
					"Каталог Службы снабжения:\n"
						+ "• Диорит + Костная мука -> Кальцит x2\n"
						+ "• Гранит + Глина -> Натёчник x2\n"
						+ "• Андезит + Кремень -> Туф x2\n"
						+ "• Чернила + Светопыль -> Свет. мешок x2\n"
						+ "• 2 Гнилой плоти + Сахар -> Кожа x2\n"
						+ "• Железный самородок + Мембрана -> Бирка\n"
						+ "• Железный слиток + 2 Кожи -> Седло"
				));
			}
			return responses;
		}

		// 4. Equine Assurance Bureau (Easter egg from Envelope!)
		if (isEquineBureau(norm)) {
			if (hasItem(items, Items.GOLD_BLOCK, 1)) {
				responses.add(wrapReturnPackage("Бюро конного страхования", returnAddress, new ItemStack(Items.GOLDEN_HORSE_ARMOR, 1)));
			} else {
				responses.add(makeServiceLetter(
					"Бюро конного страхования",
					returnAddress,
					"Пришлите 1 Золотой блок, чтобы получить Золотую конскую броню!"
				));
			}
			return responses;
		}

		return responses;
	}

	private static ItemStack matchSupplyRecipe(final List<ItemStack> items) {
		if (hasItem(items, Items.DIORITE, 1) && hasItem(items, Items.BONE_MEAL, 1)) {
			return new ItemStack(Items.CALCITE, 2);
		}
		if (hasItem(items, Items.GRANITE, 1) && hasItem(items, Items.CLAY_BALL, 1)) {
			return new ItemStack(Items.DRIPSTONE_BLOCK, 2);
		}
		if (hasItem(items, Items.ANDESITE, 1) && hasItem(items, Items.FLINT, 1)) {
			return new ItemStack(Items.TUFF, 2);
		}
		if (hasItem(items, Items.INK_SAC, 1) && hasItem(items, Items.GLOWSTONE_DUST, 1)) {
			return new ItemStack(Items.GLOW_INK_SAC, 2);
		}
		if (hasItem(items, Items.ROTTEN_FLESH, 2)) {
			return new ItemStack(Items.LEATHER, 2);
		}
		if (hasItem(items, Items.IRON_NUGGET, 1) && hasItem(items, Items.PHANTOM_MEMBRANE, 1)) {
			return new ItemStack(Items.NAME_TAG, 1);
		}
		if (hasItem(items, Items.IRON_INGOT, 1) && hasItem(items, Items.LEATHER, 2)) {
			return new ItemStack(Items.SADDLE, 1);
		}
		if (hasItem(items, Items.PAPER, 1) && hasItem(items, Items.DYE.black(), 1) && hasItem(items, Items.FEATHER, 1)) {
			return new ItemStack(ModItems.LETTER_AND_QUILL, 1);
		}
		if (hasItem(items, Items.BOOK, 1) && hasItem(items, Items.DYE.black(), 1) && hasItem(items, Items.FEATHER, 1)) {
			return new ItemStack(Items.WRITABLE_BOOK, 1);
		}
		return ItemStack.EMPTY;
	}

	private static ItemStack tryEngraveSealStamp(final List<ItemStack> items) {
		ItemStack stamp = findItem(items, ModItems.SEAL_STAMP);
		if (stamp == null) {
			return ItemStack.EMPTY;
		}
		String symbol = "";
		if (hasItem(items, Items.GOLDEN_APPLE, 1)) symbol = "Яблоко";
		else if (hasTag(items, ItemTags.AXES)) symbol = "Топор";
		else if (hasItem(items, Items.BOOK, 1)) symbol = "Книга";
		else if (hasItem(items, Items.GRASS_BLOCK, 1)) symbol = "Куб";
		else if (hasTag(items, ItemTags.HOES)) symbol = "Мотыга";
		else if (hasItem(items, ModItems.LETTER_AND_QUILL, 1)) symbol = "Перо";
		else if (hasTag(items, ItemTags.PICKAXES)) symbol = "Кирка";
		else if (hasTag(items, ItemTags.SHOVELS)) symbol = "Лопата";
		else if (hasItem(items, Items.SKELETON_SKULL, 1)) symbol = "Череп и кости";
		else if (hasTag(items, ItemTags.SWORDS)) symbol = "Меч";

		if (symbol.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack out = stamp.copyWithCount(1);
		MailData.setSealColor(out, "Гравировка: " + symbol);
		return out;
	}

	private static ItemStack makeServiceLetter(final String serviceName, final String to, final String text) {
		ItemStack letter = new ItemStack(ModItems.SERVICE_LETTER, 1);
		MailData.setSender(letter, serviceName);
		MailData.setAuthor(letter, serviceName);
		MailData.setAddress(letter, to);
		MailData.setText(letter, text);
		return letter;
	}

	private static ItemStack wrapReturnPackage(final String serviceName, final String to, final ItemStack item) {
		ItemStack pkg = new ItemStack(ModItems.PACKAGE, 1);
		MailData.setSender(pkg, serviceName);
		MailData.setAddress(pkg, to);
		MailData.setPackageContents(pkg, List.of(item));
		return pkg;
	}

	private static boolean hasItem(final List<ItemStack> items, final Item item, final int minCount) {
		int total = 0;
		for (ItemStack s : items) {
			if (s.is(item)) {
				total += s.getCount();
			}
		}
		return total >= minCount;
	}

	private static boolean hasTag(final List<ItemStack> items, final net.minecraft.tags.TagKey<Item> tag) {
		for (ItemStack s : items) {
			if (s.is(tag)) {
				return true;
			}
		}
		return false;
	}

	private static ItemStack findItem(final List<ItemStack> items, final Item item) {
		for (ItemStack s : items) {
			if (s.is(item)) {
				return s;
			}
		}
		return null;
	}
}
