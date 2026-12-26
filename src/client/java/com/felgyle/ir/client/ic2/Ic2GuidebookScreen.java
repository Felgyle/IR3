package com.felgyle.ir.client.ic2;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.felgyle.ir.IndustrialReNew;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Authentic built-in IC2 Classic Wiki reader powered directly by the original mod's
 * {@code wiki_ru_ru.json} (686 keys), {@code wiki_en_us.json} (717 keys),
 * {@code index.json} (18 categories, 156 pages, 412 item previews), and all 40 illustrated
 * diagram PNGs from {@code assets/ir/textures/wiki/}.
 */
public class Ic2GuidebookScreen extends Screen {
	private static final Identifier INDEX_RES = IndustrialReNew.id("ic2_wiki/index.json");
	private static final Identifier WIKI_RU_RES = IndustrialReNew.id("ic2_wiki/wiki_ru_ru.json");
	private static final Identifier WIKI_EN_RES = IndustrialReNew.id("ic2_wiki/wiki_en_us.json");
	private static final Pattern TAG_PATTERN = Pattern.compile("§<([^>]*)>");

	private static final int MAX_BOOK_W = 368;
	private static final int MAX_BOOK_H = 228;
	private static final int ROW_H = 14;

	private record PreviewEntry(String slug, String titleKey, String bodyKey) {
	}

	private record WikiPageDef(
		String titleKey,
		String titleLiteral,
		List<String> bodyKeys,
		List<String> images,
		List<PreviewEntry> entries
	) {
	}

	private record WikiCategory(String id, String titleKey, String iconId, List<WikiPageDef> pages) {
	}

	private record ListRow(boolean isCategory, int catIdx, int pageIdx, String label, ItemStack icon) {
	}

	private record ImageSize(int w, int h) {
	}

	private static final Map<String, String> EN_TEXT = new HashMap<>();
	private static final Map<String, String> RU_TEXT = new HashMap<>();
	private static final List<WikiCategory> CATEGORIES = new ArrayList<>();
	private static final Map<Identifier, ImageSize> IMAGE_DIMS = new HashMap<>();
	private static boolean loaded = false;

	private EditBox searchBox;
	private Button backBtn;
	private Button prevBtn;
	private Button nextBtn;

	private int openCategory = -1; // -1 = showing top-level categories
	private int selectedCategory = 0;
	private int selectedPage = 0;
	private int leftScroll = 0;
	private int subPageIndex = 0;
	private List<ListRow> visibleRows = List.of();
	private List<List<FormattedCharSequence>> wrappedPages = List.of();
	private List<Identifier> activeImages = List.of();
	private String activeTitle = "";
	private String lastQuery = "";

	public Ic2GuidebookScreen() {
		super(Component.translatable("item.ir.ic2_guidebook"));
		ensureLoaded();
	}

	private static void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		ResourceManager rm = Minecraft.getInstance().getResourceManager();
		loadLangMap(rm, WIKI_EN_RES, EN_TEXT);
		loadLangMap(rm, WIKI_RU_RES, RU_TEXT);
		try {
			var resOpt = rm.getResource(INDEX_RES);
			if (resOpt.isEmpty()) {
				return;
			}
			try (var reader = new InputStreamReader(resOpt.get().open(), StandardCharsets.UTF_8)) {
				JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
				JsonArray cats = root.getAsJsonArray("categories");
				for (JsonElement ce : cats) {
					JsonObject co = ce.getAsJsonObject();
					List<WikiPageDef> pages = new ArrayList<>();
					for (JsonElement pe : co.getAsJsonArray("pages")) {
						JsonObject po = pe.getAsJsonObject();
						List<String> bkeys = new ArrayList<>();
						if (po.has("bodyKeys")) {
							for (JsonElement be : po.getAsJsonArray("bodyKeys")) {
								bkeys.add(be.getAsString());
							}
						}
						List<String> imgs = new ArrayList<>();
						if (po.has("images")) {
							for (JsonElement ie : po.getAsJsonArray("images")) {
								imgs.add(ie.getAsString());
							}
						}
						List<PreviewEntry> entries = new ArrayList<>();
						if (po.has("entries")) {
							for (JsonElement ee : po.getAsJsonArray("entries")) {
								JsonObject eo = ee.getAsJsonObject();
								entries.add(new PreviewEntry(
									eo.get("slug").getAsString(),
									eo.get("titleKey").getAsString(),
									eo.get("bodyKey").getAsString()
								));
							}
						}
						pages.add(new WikiPageDef(
							po.has("titleKey") ? po.get("titleKey").getAsString() : "",
							po.has("titleLiteral") ? po.get("titleLiteral").getAsString() : "",
							bkeys, imgs, entries
						));
					}
					CATEGORIES.add(new WikiCategory(
						co.get("id").getAsString(),
						co.get("titleKey").getAsString(),
						co.get("icon").getAsString(),
						pages
					));
				}
			}
		} catch (Exception ignored) {
		}
	}

	private static void loadLangMap(final ResourceManager rm, final Identifier id, final Map<String, String> out) {
		try {
			var resOpt = rm.getResource(id);
			if (resOpt.isEmpty()) return;
			try (var reader = new InputStreamReader(resOpt.get().open(), StandardCharsets.UTF_8)) {
				JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
				for (var entry : obj.entrySet()) {
					out.put(entry.getKey(), entry.getValue().getAsString());
				}
			}
		} catch (Exception ignored) {
		}
	}

	private static boolean isRussian() {
		String code = Minecraft.getInstance().options.languageCode;
		return code != null && code.toLowerCase(Locale.ROOT).startsWith("ru");
	}

	private static String tr(final String key) {
		if (key == null || key.isEmpty()) return "";
		String val = isRussian() ? RU_TEXT.get(key) : EN_TEXT.get(key);
		if (val == null || val.isEmpty()) val = EN_TEXT.get(key);
		if (val == null || val.isEmpty()) val = RU_TEXT.get(key);
		return val != null ? val : key;
	}

	private static String cleanWikiMarkup(final String raw) {
		if (raw == null || raw.isEmpty()) return "";
		Matcher m = TAG_PATTERN.matcher(raw);
		StringBuilder sb = new StringBuilder();
		while (m.find()) {
			String body = m.group(1);
			String[] parts = body.split(";");
			String tag = parts[0];
			String rep = switch (tag) {
				case "redirect" -> parts.length >= 3 ? ("§9[" + parts[2] + "]§r") : "";
				case "header" -> parts.length >= 2 ? ("\n§l" + parts[1] + "§r\n") : "";
				case "key" -> parts.length >= 2 ? ("§6[" + parts[1] + "]§r") : "";
				case "newPage" -> "\n\n";
				case "image", "padding", "reset_header" -> "";
				default -> "";
			};
			m.appendReplacement(sb, Matcher.quoteReplacement(rep));
		}
		m.appendTail(sb);
		return sb.toString().replace("\r", "").trim();
	}

	private static String firstLine(final String s) {
		int nl = s.indexOf('\n');
		String line = nl >= 0 ? s.substring(0, nl) : s;
		return line.replaceAll("§.", "").trim();
	}

	private static ItemStack resolveItemIcon(final String slug) {
		String clean = slug.replace("_item", "").replace("_block", "");
		Identifier id = slug.contains(":") ? Identifier.parse(slug) : IndustrialReNew.id(clean);
		var itemOpt = BuiltInRegistries.ITEM.getOptional(id);
		if (itemOpt.isPresent() && itemOpt.get() != Items.AIR) {
			return new ItemStack(itemOpt.get());
		}
		var altOpt = BuiltInRegistries.ITEM.getOptional(IndustrialReNew.id(slug));
		if (altOpt.isPresent() && altOpt.get() != Items.AIR) {
			return new ItemStack(altOpt.get());
		}
		return new ItemStack(Items.BOOK);
	}

	private static String prettySlug(final String slug) {
		// Prefer real game translation if an item/block matches
		String clean = slug.replace("_item", "");
		Identifier id = IndustrialReNew.id(clean);
		var itemOpt = BuiltInRegistries.ITEM.getOptional(id);
		if (itemOpt.isPresent() && itemOpt.get() != Items.AIR) {
			return new ItemStack(itemOpt.get()).getHoverName().getString();
		}
		String[] parts = slug.replace(".", " ").replace("_", " ").split("\\s+");
		StringBuilder sb = new StringBuilder();
		for (String p : parts) {
			if (p.isEmpty()) continue;
			if (!sb.isEmpty()) sb.append(' ');
			sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
		}
		return sb.toString();
	}

	private static ImageSize getImageSize(final Identifier texId) {
		return IMAGE_DIMS.computeIfAbsent(texId, id -> {
			try {
				var res = Minecraft.getInstance().getResourceManager().getResource(id);
				if (res.isPresent()) {
					try (var in = res.get().open(); NativeImage ni = NativeImage.read(in)) {
						return new ImageSize(ni.getWidth(), ni.getHeight());
					}
				}
			} catch (Exception ignored) {
			}
			return new ImageSize(128, 128);
		});
	}

	private int bookW() {
		return Math.min(MAX_BOOK_W, this.width - 16);
	}

	private int bookH() {
		return Math.min(MAX_BOOK_H, this.height - 16);
	}

	private int bookX() {
		return (this.width - this.bookW()) / 2;
	}

	private int bookY() {
		return (this.height - this.bookH()) / 2;
	}

	private int leftPageX() {
		return this.bookX() + 10;
	}

	private int leftPageW() {
		return (this.bookW() / 2) - 16;
	}

	private int rightPageX() {
		return this.bookX() + (this.bookW() / 2) + 8;
	}

	private int rightPageW() {
		return (this.bookW() / 2) - 18;
	}

	private int maxLeftRows() {
		return Math.max(4, (this.bookH() - 56) / ROW_H);
	}

	@Override
	protected void init() {
		super.init();
		int lx = this.leftPageX();
		int lw = this.leftPageW();
		int by = this.bookY();
		int bh = this.bookH();

		this.searchBox = new EditBox(this.font, lx, by + 22, lw - 24, 14, Component.literal("Search"));
		this.searchBox.setValue(this.lastQuery);
		this.searchBox.setHint(Component.literal(isRussian() ? "Поиск..." : "Search..."));
		this.searchBox.setResponder(q -> {
			this.lastQuery = q;
			this.leftScroll = 0;
			this.rebuildRowList();
		});
		this.addRenderableWidget(this.searchBox);

		this.backBtn = this.addRenderableWidget(
			Button.builder(Component.literal("↩"), b -> {
				this.openCategory = -1;
				this.leftScroll = 0;
				this.rebuildRowList();
			}).bounds(lx + lw - 21, by + 21, 21, 16).build()
		);

		int rx = this.rightPageX();
		int rw = this.rightPageW();
		this.prevBtn = this.addRenderableWidget(
			Button.builder(Component.literal("<"), b -> this.turnPage(-1))
				.bounds(rx, by + bh - 23, 22, 16).build()
		);
		this.nextBtn = this.addRenderableWidget(
			Button.builder(Component.literal(">"), b -> this.turnPage(1))
				.bounds(rx + rw - 22, by + bh - 23, 22, 16).build()
		);

		this.rebuildRowList();
		this.rebuildActivePage();
	}

	private void rebuildRowList() {
		List<ListRow> rows = new ArrayList<>();
		String q = this.lastQuery.trim().toLowerCase(Locale.ROOT);
		if (!q.isEmpty()) {
			for (int ci = 0; ci < CATEGORIES.size(); ci++) {
				WikiCategory cat = CATEGORIES.get(ci);
				for (int pi = 0; pi < cat.pages().size(); pi++) {
					WikiPageDef pg = cat.pages().get(pi);
					String title = resolvePageTitle(pg);
					boolean match = title.toLowerCase(Locale.ROOT).contains(q);
					if (!match) {
						for (String bk : pg.bodyKeys()) {
							if (tr(bk).toLowerCase(Locale.ROOT).contains(q)) {
								match = true;
								break;
							}
						}
					}
					if (!match) {
						for (PreviewEntry pe : pg.entries()) {
							if (pe.slug().toLowerCase(Locale.ROOT).contains(q)
								|| prettySlug(pe.slug()).toLowerCase(Locale.ROOT).contains(q)
								|| tr(pe.bodyKey()).toLowerCase(Locale.ROOT).contains(q)) {
								match = true;
								break;
							}
						}
					}
					if (match) {
						rows.add(new ListRow(false, ci, pi, title, resolveItemIcon(cat.iconId())));
						if (rows.size() >= 60) break;
					}
				}
			}
		} else if (this.openCategory < 0 || this.openCategory >= CATEGORIES.size()) {
			for (int ci = 0; ci < CATEGORIES.size(); ci++) {
				WikiCategory cat = CATEGORIES.get(ci);
				String label = firstLine(tr(cat.titleKey()));
				rows.add(new ListRow(true, ci, 0, label, resolveItemIcon(cat.iconId())));
			}
		} else {
			WikiCategory cat = CATEGORIES.get(this.openCategory);
			for (int pi = 0; pi < cat.pages().size(); pi++) {
				WikiPageDef pg = cat.pages().get(pi);
				ItemStack icon = !pg.entries().isEmpty()
					? resolveItemIcon(pg.entries().get(0).slug())
					: resolveItemIcon(cat.iconId());
				rows.add(new ListRow(false, this.openCategory, pi, resolvePageTitle(pg), icon));
			}
		}
		this.visibleRows = rows;
		if (this.backBtn != null) {
			this.backBtn.active = this.openCategory >= 0 || !q.isEmpty();
		}
	}

	private static String resolvePageTitle(final WikiPageDef pg) {
		if (!pg.titleLiteral().isEmpty()) {
			return pg.titleLiteral();
		}
		if (!pg.titleKey().isEmpty()) {
			return firstLine(cleanWikiMarkup(tr(pg.titleKey())));
		}
		return "Page";
	}

	private void rebuildActivePage() {
		if (CATEGORIES.isEmpty()) {
			this.activeTitle = "IC2 Classic Wiki";
			this.wrappedPages = List.of(List.of());
			this.activeImages = List.of();
			return;
		}
		this.selectedCategory = Math.max(0, Math.min(CATEGORIES.size() - 1, this.selectedCategory));
		WikiCategory cat = CATEGORIES.get(this.selectedCategory);
		this.selectedPage = Math.max(0, Math.min(cat.pages().size() - 1, this.selectedPage));
		WikiPageDef pg = cat.pages().get(this.selectedPage);
		this.activeTitle = resolvePageTitle(pg);

		StringBuilder full = new StringBuilder();
		if (!pg.entries().isEmpty()) {
			for (PreviewEntry pe : pg.entries()) {
				String heading = !pe.titleKey().isEmpty() ? firstLine(tr(pe.titleKey())) : prettySlug(pe.slug());
				String body = cleanWikiMarkup(tr(pe.bodyKey()));
				full.append("§l").append(heading).append("§r\n").append(body).append("\n\n");
			}
		} else {
			for (String bk : pg.bodyKeys()) {
				String cleaned = cleanWikiMarkup(tr(bk));
				if (!cleaned.isEmpty()) {
					full.append(cleaned).append("\n\n");
				}
			}
		}

		List<Identifier> imgs = new ArrayList<>();
		for (String rel : pg.images()) {
			imgs.add(IndustrialReNew.id("textures/" + rel));
		}
		this.activeImages = imgs;

		int rw = this.rightPageW() - 4;
		int imgSpace = imgs.isEmpty() ? 0 : 78;
		int linesPerPage = Math.max(5, (this.bookH() - 56 - imgSpace) / 10);
		List<FormattedCharSequence> allLines = new ArrayList<>();
		String text = full.toString().trim();
		if (!text.isEmpty()) {
			for (String para : text.split("\n")) {
				if (para.isBlank()) {
					allLines.add(FormattedCharSequence.EMPTY);
				} else {
					allLines.addAll(this.font.split(Component.literal(para), rw));
				}
			}
		}

		List<List<FormattedCharSequence>> pages = new ArrayList<>();
		if (allLines.isEmpty()) {
			pages.add(List.of());
		} else {
			for (int i = 0; i < allLines.size(); i += linesPerPage) {
				pages.add(allLines.subList(i, Math.min(allLines.size(), i + linesPerPage)));
			}
		}
		this.wrappedPages = pages;
		this.subPageIndex = Math.max(0, Math.min(this.wrappedPages.size() - 1, this.subPageIndex));
		this.updateNavButtons();
	}

	private void turnPage(final int delta) {
		int next = this.subPageIndex + delta;
		if (next >= 0 && next < this.wrappedPages.size()) {
			this.subPageIndex = next;
			this.playFlip();
			this.updateNavButtons();
		} else if (delta > 0 && this.selectedPage + 1 < CATEGORIES.get(this.selectedCategory).pages().size()) {
			this.selectedPage++;
			this.subPageIndex = 0;
			this.playFlip();
			this.rebuildActivePage();
		} else if (delta < 0 && this.selectedPage > 0) {
			this.selectedPage--;
			this.subPageIndex = 0;
			this.playFlip();
			this.rebuildActivePage();
		}
	}

	private void playFlip() {
		if (this.minecraft != null) {
			this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
		}
	}

	private void updateNavButtons() {
		if (CATEGORIES.isEmpty()) return;
		int maxP = CATEGORIES.get(this.selectedCategory).pages().size();
		if (this.prevBtn != null) {
			this.prevBtn.active = this.subPageIndex > 0 || this.selectedPage > 0;
		}
		if (this.nextBtn != null) {
			this.nextBtn.active = this.subPageIndex + 1 < this.wrappedPages.size() || this.selectedPage + 1 < maxP;
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (event.button() == 0) {
			int lx = this.leftPageX();
			int lw = this.leftPageW();
			int listTop = this.bookY() + 40;
			int maxRows = this.maxLeftRows();
			double mx = event.x();
			double my = event.y();
			for (int i = 0; i < maxRows; i++) {
				int idx = this.leftScroll + i;
				if (idx >= this.visibleRows.size()) break;
				int ry = listTop + i * ROW_H;
				if (mx >= lx && mx < lx + lw && my >= ry && my < ry + ROW_H) {
					ListRow row = this.visibleRows.get(idx);
					if (row.isCategory()) {
						this.openCategory = row.catIdx();
						this.selectedCategory = row.catIdx();
						this.selectedPage = 0;
						this.subPageIndex = 0;
						this.leftScroll = 0;
						this.rebuildRowList();
					} else {
						this.selectedCategory = row.catIdx();
						this.selectedPage = row.pageIdx();
						this.subPageIndex = 0;
					}
					this.playFlip();
					this.rebuildActivePage();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		int midX = this.bookX() + this.bookW() / 2;
		if (mouseX < midX) {
			int maxScroll = Math.max(0, this.visibleRows.size() - this.maxLeftRows());
			this.leftScroll = Math.max(0, Math.min(maxScroll, this.leftScroll + (scrollY < 0 ? 1 : -1)));
			return true;
		}
		this.turnPage(scrollY < 0 ? 1 : -1);
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.searchBox != null && this.searchBox.isFocused()) {
			return super.keyPressed(event);
		}
		int key = event.key();
		if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_PAGEDOWN) {
			this.turnPage(1);
			return true;
		}
		if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_PAGEUP) {
			this.turnPage(-1);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		int bx = this.bookX();
		int by = this.bookY();
		int bw = this.bookW();
		int bh = this.bookH();

		// Classic leather-bound double-page IC2 Classic Wiki parchment frame
		graphics.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, 0xFF1F160E);
		graphics.fill(bx, by, bx + bw, by + bh, 0xFF3E2C1B);
		graphics.fill(bx + 5, by + 5, bx + (bw / 2) - 1, by + bh - 5, 0xFFF3EBC8);
		graphics.fill(bx + (bw / 2) + 1, by + 5, bx + bw - 5, by + bh - 5, 0xFFF1E7C0);
		graphics.fill(bx + (bw / 2) - 1, by + 5, bx + (bw / 2) + 1, by + bh - 5, 0xFFBBA97A);

		// Left page header
		int lx = this.leftPageX();
		int lw = this.leftPageW();
		String leftHdr = !this.lastQuery.isBlank()
			? (isRussian() ? "Результаты поиска" : "Search Results")
			: (this.openCategory >= 0 ? firstLine(tr(CATEGORIES.get(this.openCategory).titleKey())) : "IC2 Classic Wiki");
		graphics.text(this.font, this.font.plainSubstrByWidth(leftHdr, lw - 2), lx, by + 9, 0xFF3B2A14, false);

		// Left page clickable rows with icons
		int listTop = by + 40;
		int maxRows = this.maxLeftRows();
		for (int i = 0; i < maxRows; i++) {
			int idx = this.leftScroll + i;
			if (idx >= this.visibleRows.size()) break;
			ListRow row = this.visibleRows.get(idx);
			int ry = listTop + i * ROW_H;
			boolean hovered = mouseX >= lx && mouseX < lx + lw && mouseY >= ry && mouseY < ry + ROW_H;
			boolean active = !row.isCategory() && row.catIdx() == this.selectedCategory && row.pageIdx() == this.selectedPage;
			if (active) {
				graphics.fill(lx, ry, lx + lw, ry + ROW_H - 1, 0x55C09038);
				graphics.fill(lx, ry, lx + 2, ry + ROW_H - 1, 0xFF8B4513);
			} else if (hovered) {
				graphics.fill(lx, ry, lx + lw, ry + ROW_H - 1, 0x33A08040);
			}
			graphics.fakeItem(row.icon(), lx + 1, ry - 1);
			int col = active ? 0xFF1F1206 : (hovered ? 0xFF4A2B0E : 0xFF3A2D1F);
			String clipped = this.font.plainSubstrByWidth(row.label(), lw - 22);
			graphics.text(this.font, clipped, lx + 19, ry + 3, col, false);
		}

		// Right page: title, divider, optional diagram image, and wrapped body text
		int rx = this.rightPageX();
		int rw = this.rightPageW();
		graphics.text(this.font, this.font.plainSubstrByWidth(this.activeTitle, rw - 4), rx + 2, by + 9, 0xFF2A1A0A, false);
		graphics.fill(rx + 2, by + 20, rx + rw - 2, by + 21, 0x66806840);

		int contentY = by + 25;
		if (!this.activeImages.isEmpty() && this.subPageIndex == 0) {
			Identifier img = this.activeImages.get(0);
			ImageSize sz = getImageSize(img);
			int maxW = rw - 8;
			int maxH = this.wrappedPages.get(0).isEmpty() ? (bh - 58) : 72;
			float scale = Math.min((float) maxW / Math.max(1, sz.w()), (float) maxH / Math.max(1, sz.h()));
			int dw = Math.max(16, Math.round(sz.w() * scale));
			int dh = Math.max(16, Math.round(sz.h() * scale));
			int ix = rx + (rw - dw) / 2;
			graphics.blit(RenderPipelines.GUI_TEXTURED, img, ix, contentY, 0.0F, 0.0F, dw, dh, sz.w(), sz.h(), sz.w(), sz.h());
			contentY += dh + 6;
		}

		if (this.subPageIndex >= 0 && this.subPageIndex < this.wrappedPages.size()) {
			for (FormattedCharSequence line : this.wrappedPages.get(this.subPageIndex)) {
				if (contentY + 9 > by + bh - 26) break;
				graphics.text(this.font, line, rx + 2, contentY, 0xFF282018, false);
				contentY += 10;
			}
		}

		// Footer page counter
		int catPageCount = CATEGORIES.isEmpty() ? 1 : CATEGORIES.get(this.selectedCategory).pages().size();
		String foot = (this.selectedPage + 1) + "/" + catPageCount
			+ (this.wrappedPages.size() > 1 ? (" · p" + (this.subPageIndex + 1) + "/" + this.wrappedPages.size()) : "");
		int fw = this.font.width(foot);
		graphics.text(this.font, foot, rx + (rw - fw) / 2, by + bh - 19, 0xFF4A3A24, false);

		super.extractRenderState(graphics, mouseX, mouseY, a);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
