package com.felgyle.ir.client.ic2;

import com.mojang.blaze3d.platform.InputConstants;
import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Interactive IC2 Classic Guidebook (Wiki) screen rendered on the authentic IC2 Classic
 * double-page parchment book sprite (256x192):
 * - Left page: 10 clickable chapters with real item icons
 * - Right page: chapter title, interactive showcase strip with item tooltips, and paginated guide text
 */
public class Ic2GuidebookScreen extends Screen {
	private static final Identifier BOOK_TEXTURE = IndustrialReNew.id("textures/gui/ic2/gui_wiki_book.png");
	private static final int BOOK_W = 256;
	private static final int BOOK_H = 192;
	private static final int LEFT_PAGE_X = 12;
	private static final int LEFT_PAGE_W = 112;
	private static final int RIGHT_PAGE_X = 134;
	private static final int RIGHT_PAGE_W = 110;
	private static final int LINES_PER_PAGE = 11;
	private static final int ROW_H = 15;

	private record Chapter(String key, Item icon, Item[] showcase) {
	}

	private static final List<Chapter> CHAPTERS = List.of(
		new Chapter("intro", Ic2Items.WRENCH, new Item[]{
			ModItems.RUBBER_RESIN, Ic2Items.TREETAP, Ic2Items.WRENCH, Ic2Items.INSULATION_CUTTER, Ic2Items.EU_READER
		}),
		new Chapter("energy", Ic2Items.INSULATED_COPPER_CABLE, new Item[]{
			Ic2Items.TIN_CABLE, Ic2Items.INSULATED_COPPER_CABLE, Ic2Items.GLASS_FIBRE_CABLE, Ic2Items.SUPER_CONDUCTOR_CABLE, Ic2Items.LV_TRANSFORMER
		}),
		new Chapter("generators", Ic2Items.GENERATOR, new Item[]{
			Ic2Items.GENERATOR, Ic2Items.GEOTHERMAL_GENERATOR, Ic2Items.SOLAR_PANEL, Ic2Items.BATBOX, Ic2Items.MFSU
		}),
		new Chapter("nuclear", Ic2Items.NUCLEAR_REACTOR, new Item[]{
			Ic2Items.NUCLEAR_REACTOR, Ic2Items.URANIUM_CELL, Ic2Items.STEAM_REACTOR, Ic2Items.PLASMAFIER, Ic2Items.FUSION_REACTOR
		}),
		new Chapter("machines", Ic2Items.MACERATOR, new Item[]{
			Ic2Items.MACERATOR, Ic2Items.EXTRACTOR, Ic2Items.COMPRESSOR, Ic2Items.ROTARY_MACERATOR, Ic2Items.COLOSSAL_FURNACE
		}),
		new Chapter("automation", Ic2Items.MASS_FABRICATOR, new Item[]{
			Ic2Items.MASS_FABRICATOR, Ic2Items.MINER, Ic2Items.TELEPORTER_HUB, Ic2Items.ELECTRIC_ENCHANTER, Ic2Items.CHUNKLOADER
		}),
		new Chapter("tools", Ic2Items.MINING_LASER, new Item[]{
			Ic2Items.DIAMOND_DRILL, Ic2Items.CHAINSAW, Ic2Items.MINING_LASER, Ic2Items.NANO_SABER, Ic2Items.PAINTER
		}),
		new Chapter("armor", Ic2Items.QUANTUM_BODYARMOR, new Item[]{
			Ic2Items.SCUBA_HELMET, Ic2Items.ELECTRIC_JETPACK, Ic2Items.NANO_BODYARMOR, Ic2Items.QUANTUM_BODYARMOR, Ic2Items.ARMOR_CONFIGURATOR
		}),
		new Chapter("tubes", Ic2Items.TRANSPORT_TUBE, new Item[]{
			Ic2Items.TRANSPORT_TUBE, Ic2Items.EXTRACTION_TUBE, Ic2Items.FILTER_TUBE, Ic2Items.TELEPORT_TUBE, Ic2Items.SMALL_PIPE
		}),
		new Chapter("crops", Ic2Items.CROP_STICKS, new Item[]{
			Ic2Items.CROP_STICKS, Ic2Items.CROPNALYZER, Ic2Items.BOOZE_BARREL, Ic2Items.BEER_MUG, Ic2Items.TERRA_WART
		})
	);

	private int selectedChapter = 0;
	private int pageIndex = 0;
	private List<List<FormattedCharSequence>> currentPages = List.of();
	private Button prevBtn;
	private Button nextBtn;

	public Ic2GuidebookScreen() {
		super(Component.translatable("item.ir.ic2_guidebook"));
	}

	private int bookLeft() {
		return (this.width - BOOK_W) / 2;
	}

	private int bookTop() {
		return (this.height - BOOK_H) / 2;
	}

	@Override
	protected void init() {
		super.init();
		int bx = this.bookLeft();
		int by = this.bookTop();
		this.prevBtn = this.addRenderableWidget(
			Button.builder(Component.literal("<"), b -> this.changePage(-1))
				.bounds(bx + RIGHT_PAGE_X, by + BOOK_H - 25, 22, 16)
				.build()
		);
		this.nextBtn = this.addRenderableWidget(
			Button.builder(Component.literal(">"), b -> this.changePage(1))
				.bounds(bx + RIGHT_PAGE_X + RIGHT_PAGE_W - 22, by + BOOK_H - 25, 22, 16)
				.build()
		);
		this.rebuildPages();
	}

	private void selectChapter(final int index) {
		if (index < 0 || index >= CHAPTERS.size() || index == this.selectedChapter) {
			return;
		}
		this.selectedChapter = index;
		this.pageIndex = 0;
		this.rebuildPages();
		if (this.minecraft != null) {
			this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
		}
	}

	private void changePage(final int delta) {
		int next = this.pageIndex + delta;
		if (next >= 0 && next < this.currentPages.size()) {
			this.pageIndex = next;
			this.updatePageButtons();
			if (this.minecraft != null) {
				this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.05F));
			}
		}
	}

	private void rebuildPages() {
		Chapter ch = CHAPTERS.get(this.selectedChapter);
		Component body = Component.translatable("guide.ir.ic2." + ch.key() + ".body");
		List<FormattedCharSequence> allLines = this.font.split(body, RIGHT_PAGE_W - 4);
		List<List<FormattedCharSequence>> pages = new ArrayList<>();
		for (int i = 0; i < allLines.size(); i += LINES_PER_PAGE) {
			pages.add(allLines.subList(i, Math.min(allLines.size(), i + LINES_PER_PAGE)));
		}
		if (pages.isEmpty()) {
			pages.add(List.of());
		}
		this.currentPages = pages;
		if (this.pageIndex >= this.currentPages.size()) {
			this.pageIndex = this.currentPages.size() - 1;
		}
		this.updatePageButtons();
	}

	private void updatePageButtons() {
		if (this.prevBtn != null) {
			this.prevBtn.active = this.pageIndex > 0;
		}
		if (this.nextBtn != null) {
			this.nextBtn.active = this.pageIndex + 1 < this.currentPages.size();
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (event.button() == 0) {
			int bx = this.bookLeft();
			int by = this.bookTop();
			double mx = event.x();
			double my = event.y();
			int listTop = by + 26;
			for (int i = 0; i < CHAPTERS.size(); i++) {
				int ry = listTop + i * ROW_H;
				if (mx >= bx + LEFT_PAGE_X && mx < bx + LEFT_PAGE_X + LEFT_PAGE_W && my >= ry && my < ry + ROW_H) {
					this.selectChapter(i);
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (scrollY < 0) {
			this.changePage(1);
			return true;
		}
		if (scrollY > 0) {
			this.changePage(-1);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_PAGEDOWN) {
			this.changePage(1);
			return true;
		}
		if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_PAGEUP) {
			this.changePage(-1);
			return true;
		}
		if (key == InputConstants.KEY_DOWN && this.selectedChapter + 1 < CHAPTERS.size()) {
			this.selectChapter(this.selectedChapter + 1);
			return true;
		}
		if (key == InputConstants.KEY_UP && this.selectedChapter > 0) {
			this.selectChapter(this.selectedChapter - 1);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		int bx = this.bookLeft();
		int by = this.bookTop();

		// Authentic IC2 Classic open parchment book (256x192)
		graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, bx, by, 0.0F, 0.0F, BOOK_W, BOOK_H, 256, 256);

		// Left page header
		Component header = Component.translatable("guide.ir.ic2.toc");
		graphics.text(this.font, header, bx + LEFT_PAGE_X + 2, by + 11, 0xFF3B2A14, false);
		graphics.fill(bx + LEFT_PAGE_X + 2, by + 22, bx + LEFT_PAGE_X + LEFT_PAGE_W - 2, by + 23, 0x66806840);

		// Left page chapter list (10 rows)
		int listTop = by + 26;
		for (int i = 0; i < CHAPTERS.size(); i++) {
			Chapter ch = CHAPTERS.get(i);
			int rx = bx + LEFT_PAGE_X;
			int ry = listTop + i * ROW_H;
			boolean hovered = mouseX >= rx && mouseX < rx + LEFT_PAGE_W && mouseY >= ry && mouseY < ry + ROW_H;
			boolean active = i == this.selectedChapter;
			if (active) {
				graphics.fill(rx, ry, rx + LEFT_PAGE_W, ry + ROW_H - 1, 0x55C09038);
				graphics.fill(rx, ry, rx + 2, ry + ROW_H - 1, 0xFF8B4513);
			} else if (hovered) {
				graphics.fill(rx, ry, rx + LEFT_PAGE_W, ry + ROW_H - 1, 0x33A08040);
			}
			// Tiny 16x16 item icon drawn neatly on left of chapter name
			ItemStack iconStack = new ItemStack(ch.icon());
			graphics.fakeItem(iconStack, rx + 2, ry - 1);
			Component title = Component.translatable("guide.ir.ic2." + ch.key() + ".title");
			int textColor = active ? 0xFF1F1206 : (hovered ? 0xFF4A2B0E : 0xFF3F3020);
			String label = this.font.plainSubstrByWidth(title.getString(), LEFT_PAGE_W - 24);
			graphics.text(this.font, label, rx + 20, ry + 3, textColor, false);
		}

		// Right page: active chapter title, showcase icons, and paginated text
		Chapter cur = CHAPTERS.get(this.selectedChapter);
		Component chTitle = Component.translatable("guide.ir.ic2." + cur.key() + ".title");
		String clippedTitle = this.font.plainSubstrByWidth(chTitle.getString(), RIGHT_PAGE_W - 4);
		graphics.text(this.font, clippedTitle, bx + RIGHT_PAGE_X + 2, by + 11, 0xFF2A1A0A, false);
		graphics.fill(bx + RIGHT_PAGE_X + 2, by + 22, bx + RIGHT_PAGE_X + RIGHT_PAGE_W - 2, by + 23, 0x66806840);

		// Showcase item strip (5 live icons with real item tooltips on hover!)
		ItemStack hoveredShowcase = ItemStack.EMPTY;
		int stripY = by + 26;
		graphics.fill(bx + RIGHT_PAGE_X + 1, stripY - 1, bx + RIGHT_PAGE_X + RIGHT_PAGE_W - 1, stripY + 19, 0x268A7348);
		for (int i = 0; i < cur.showcase().length; i++) {
			int ix = bx + RIGHT_PAGE_X + 6 + i * 20;
			int iy = stripY + 1;
			ItemStack st = new ItemStack(cur.showcase()[i]);
			graphics.fakeItem(st, ix, iy);
			if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
				graphics.fill(ix, iy, ix + 16, iy + 16, 0x44FFFFFF);
				hoveredShowcase = st;
			}
		}

		// Paginated wrapped guide text
		if (this.pageIndex >= 0 && this.pageIndex < this.currentPages.size()) {
			List<FormattedCharSequence> lines = this.currentPages.get(this.pageIndex);
			int textY = by + 50;
			for (FormattedCharSequence line : lines) {
				graphics.text(this.font, line, bx + RIGHT_PAGE_X + 2, textY, 0xFF282018, false);
				textY += 10;
			}
		}

		// Page counter centered between < and >
		String pageStr = (this.pageIndex + 1) + " / " + Math.max(1, this.currentPages.size());
		int pw = this.font.width(pageStr);
		graphics.text(this.font, pageStr, bx + RIGHT_PAGE_X + (RIGHT_PAGE_W - pw) / 2, by + BOOK_H - 21, 0xFF4A3A24, false);

		// Widgets (< / > buttons)
		super.extractRenderState(graphics, mouseX, mouseY, a);

		// Real Minecraft item tooltip for hovered showcase icon
		if (!hoveredShowcase.isEmpty()) {
			graphics.setTooltipForNextFrame(this.font, hoveredShowcase, mouseX, mouseY);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
