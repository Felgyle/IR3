package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.LetterFormatting;
import com.felgyle.ir.mail.LetterFormatting.CharStyle;
import com.felgyle.ir.mail.MailNetworking;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Envelope parchment letter writing screen (letter_and_quill.png, 176x192) wired with
 * formatting_toolbar.png (B / I / U / S / Obfuscated buttons, 16-color ink palette, and inkwell toggle)
 * for live WYSIWYG text formatting plus a custom parchment-and-brass scrollbar.
 */
public class LetterEditScreen extends Screen {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/letter_and_quill.png");
	private static final Identifier TOOLBAR_TEX = IndustrialReNew.id("textures/gui/formatting_toolbar.png");
	private static final int BG_W = 176;
	private static final int BG_H = 192;

	// Toolbar sprite atlas dimensions & layout (formatting_toolbar.png 256x256)
	private static final int STYLE_BTN_COUNT = 5;
	private static final int STYLE_BTN_STEP = 11;
	private static final int STYLE_BTN_W = 12;
	private static final int STYLE_BTN_H = 15;
	private static final int STYLE_BTN_HOVER_H = 14;
	private static final int STYLE_ROW_W = 56;

	private static final int PALETTE_GAP = 6;
	private static final int PALETTE_W = 49;
	private static final int PALETTE_H = 15; // 7 + 9 with 1px shared horizontal border = exact 15px match with style buttons
	private static final int SWATCH_STEP = 6;
	private static final int SWATCH_W = 7;
	private static final int SWATCH_TOP_U = 75;
	private static final int SWATCH_TOP_H = 7;
	private static final int SWATCH_BOT_U = 124;
	private static final int SWATCH_BOT_H = 9;
	private static final int SWATCH_BOT_Y_OFF = 6;

	private static final int INKWELL_U = 56;
	private static final int INKWELL_W = 19;
	private static final int INKWELL_H = 28;

	private static final String[] STYLE_TOOLTIPS = {
		"Жирный (Ctrl+B)",
		"Курсив (Ctrl+I)",
		"Подчёркнутый (Ctrl+U)",
		"Зачёркнутый (Ctrl+S)",
		"Искажённый (Ctrl+K)"
	};

	// Custom scrollbar layout (stops cleanly above the folded corner)
	private static final int TRACK_X_OFF = 162;
	private static final int TRACK_W = 5;
	private static final int TRACK_Y_TOP_OFF = 18;
	private static final int TRACK_Y_BOT_OFF = 164;
	private static final int THUMB_MIN_H = 16;

	// Track colors (crisp symmetrical closed recessed groove)
	private static final int TRACK_FILL = 0xFFD6B686;
	private static final int TRACK_EDGE_DARK = 0xFFA0794C;
	private static final int TRACK_EDGE_RIGHT = 0xFFB08A5C;
	private static final int THUMB_SHADOW = 0xFFB69466;

	private final int handOrdinal;
	private final String initialText;
	private FormattedLetterEditBox editor;
	private boolean paletteOpen = true;
	private boolean draggingScrollbar = false;
	private double dragOffsetY = 0.0D;

	public LetterEditScreen(final int handOrdinal, final String initialText) {
		super(Component.literal("Написать письмо"));
		this.handOrdinal = handOrdinal;
		this.initialText = initialText == null ? "" : initialText;
	}

	private int getBgLeft() {
		return (this.width - BG_W) / 2;
	}

	private int getBgTop() {
		return (this.height - BG_H) / 2 - 4;
	}

	private int getToolbarX() {
		int totalW = this.paletteOpen ? (STYLE_ROW_W + PALETTE_GAP + PALETTE_W) : STYLE_ROW_W;
		return getBgLeft() + (BG_W - totalW) / 2;
	}

	private int getToolbarY() {
		return getBgTop() - 17;
	}

	private int getPaletteX() {
		return getToolbarX() + STYLE_ROW_W + PALETTE_GAP;
	}

	private int getPaletteY() {
		return getToolbarY();
	}

	private int getInkwellX() {
		return getBgLeft() + BG_W + 3;
	}

	private int getInkwellY() {
		return getBgTop() + 4;
	}

	@Override
	protected void init() {
		int left = getBgLeft();
		int top = getBgTop();

		this.editor = new FormattedLetterEditBox(
			this.font,
			left + 14,
			top + 18,
			BG_W - 30,
			BG_H - 40,
			Component.literal("Введите текст письма..."),
			Component.literal("Текст письма")
		);
		this.editor.setCharacterLimit(LetterFormatting.MAX_VISIBLE_CHARS);
		this.editor.setValue(this.initialText);
		this.addRenderableWidget(this.editor);
		this.setInitialFocus(this.editor);
		if (this.minecraft != null) {
			this.minecraft.onTextInputFocusChange(this.editor, true);
		}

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

	private int hitStyleButton(final double mouseX, final double mouseY) {
		int bx = getToolbarX();
		int by = getToolbarY();
		if (mouseY < by || mouseY >= by + STYLE_BTN_H || mouseX < bx || mouseX >= bx + STYLE_ROW_W) {
			return -1;
		}
		int idx = (int) ((mouseX - bx) / STYLE_BTN_STEP);
		return Mth.clamp(idx, 0, STYLE_BTN_COUNT - 1);
	}

	private int hitColorSwatch(final double mouseX, final double mouseY) {
		if (!this.paletteOpen) {
			return -1;
		}
		int px = getPaletteX();
		int py = getPaletteY();
		if (mouseX < px || mouseX >= px + PALETTE_W || mouseY < py || mouseY >= py + PALETTE_H) {
			return -1;
		}
		int col = Mth.clamp((int) ((mouseX - px) / SWATCH_STEP), 0, 7);
		int row = (mouseY < py + SWATCH_BOT_Y_OFF) ? 0 : 1;
		return row * 8 + col;
	}

	private boolean hitInkwell(final double mouseX, final double mouseY) {
		int ix = getInkwellX();
		int iy = getInkwellY();
		return mouseX >= ix && mouseX < ix + INKWELL_W + 1 && mouseY >= iy && mouseY < iy + INKWELL_H;
	}

	private int getTrackX() {
		return getBgLeft() + TRACK_X_OFF;
	}

	private int getTrackTop() {
		return getBgTop() + TRACK_Y_TOP_OFF;
	}

	private int getTrackBottom() {
		return getBgTop() + TRACK_Y_BOT_OFF;
	}

	private int getThumbHeight() {
		int avail = getTrackBottom() - getTrackTop() - 2;
		int maxScroll = this.editor.maxScrollAmount();
		int viewH = this.editor.getHeight();
		int contentH = viewH + maxScroll;
		return Mth.clamp(Math.round((float) avail * viewH / Math.max(1, contentH)), THUMB_MIN_H, avail);
	}

	private int getThumbY(final int thumbH) {
		int top = getTrackTop() + 1;
		int avail = Math.max(1, (getTrackBottom() - getTrackTop() - 2) - thumbH);
		int maxScroll = this.editor.maxScrollAmount();
		double frac = maxScroll <= 0 ? 0.0D : Mth.clamp(this.editor.scrollAmount() / maxScroll, 0.0D, 1.0D);
		return top + (int) Math.round(avail * frac);
	}

	private boolean isOverTrack(final double mouseX, final double mouseY) {
		int tx = getTrackX() - 3;
		return mouseX >= tx && mouseX <= tx + TRACK_W + 6
			&& mouseY >= getTrackTop() - 2 && mouseY <= getTrackBottom() + 2;
	}

	private boolean isOverPage(final double mouseX, final double mouseY) {
		int left = getBgLeft();
		int top = getBgTop();
		return mouseX >= left && mouseX <= left + BG_W && mouseY >= top && mouseY <= top + BG_H;
	}

	private void setScrollFromThumbY(final double desiredThumbY, final int thumbH) {
		int top = getTrackTop() + 1;
		int travel = Math.max(1, (getTrackBottom() - getTrackTop() - 2) - thumbH);
		double frac = Mth.clamp((desiredThumbY - top) / travel, 0.0D, 1.0D);
		this.editor.setScrollAmount(frac * this.editor.maxScrollAmount());
	}

	private boolean isStyleActive(final CharStyle st, final int index) {
		return switch (index) {
			case 0 -> st.bold();
			case 1 -> st.italic();
			case 2 -> st.underline();
			case 3 -> st.strikethrough();
			case 4 -> st.obfuscated();
			default -> false;
		};
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (this.editor != null) {
			if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
				int styleBtn = hitStyleButton(event.x(), event.y());
				if (styleBtn >= 0) {
					switch (styleBtn) {
						case 0 -> this.editor.toggleBold();
						case 1 -> this.editor.toggleItalic();
						case 2 -> this.editor.toggleUnderline();
						case 3 -> this.editor.toggleStrikethrough();
						case 4 -> this.editor.toggleObfuscated();
						default -> {
						}
					}
					this.setFocused(this.editor);
					return true;
				}
				int swatch = hitColorSwatch(event.x(), event.y());
				if (swatch >= 0) {
					this.editor.applyColor(swatch);
					this.setFocused(this.editor);
					return true;
				}
				if (hitInkwell(event.x(), event.y())) {
					this.paletteOpen = !this.paletteOpen;
					this.setFocused(this.editor);
					return true;
				}
				if (this.editor.maxScrollAmount() > 0 && isOverTrack(event.x(), event.y())) {
					int thumbH = getThumbHeight();
					int thumbY = getThumbY(thumbH);
					if (event.y() >= thumbY && event.y() <= thumbY + thumbH) {
						this.dragOffsetY = event.y() - thumbY;
					} else {
						setScrollFromThumbY(event.y() - thumbH / 2.0D, thumbH);
						this.dragOffsetY = thumbH / 2.0D;
					}
					this.draggingScrollbar = true;
					this.setDragging(true);
					return true;
				}
			} else if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && hitInkwell(event.x(), event.y())) {
				this.editor.resetFormatting();
				this.setFocused(this.editor);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dragX, final double dragY) {
		if (this.draggingScrollbar && this.editor != null && this.editor.maxScrollAmount() > 0) {
			int thumbH = getThumbHeight();
			setScrollFromThumbY(event.y() - this.dragOffsetY, thumbH);
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		if (this.draggingScrollbar) {
			this.draggingScrollbar = false;
			this.setDragging(false);
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (this.editor != null && this.editor.maxScrollAmount() > 0 && isOverPage(mouseX, mouseY)) {
			double next = Mth.clamp(this.editor.scrollAmount() - scrollY * FormattedLetterEditBox.LINE_HEIGHT, 0.0D, this.editor.maxScrollAmount());
			this.editor.setScrollAmount(next);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.editor != null && this.editor.isFocused() && event.key() != 256) {
			if (this.editor.keyPressed(event)) {
				return true;
			}
		}
		return super.keyPressed(event);
	}

	private void drawFormattingToolbar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		if (this.editor == null) {
			return;
		}
		CharStyle activeStyle = this.editor.getToolbarStyle();
		int bx = getToolbarX();
		int by = getToolbarY();
		int hoveredStyle = hitStyleButton(mouseX, mouseY);
		int hoveredSwatch = hitColorSwatch(mouseX, mouseY);
		boolean hoveredInk = hitInkwell(mouseX, mouseY);

		// 1. Style buttons (normal first, then active, then hovered so highlight borders stay crisp)
		for (int pass = 0; pass < 3; pass++) {
			for (int i = 0; i < STYLE_BTN_COUNT; i++) {
				boolean active = isStyleActive(activeStyle, i);
				boolean hover = (i == hoveredStyle);
				int bucket = hover ? 2 : (active ? 1 : 0);
				if (bucket != pass) {
					continue;
				}
				int dx = bx + i * STYLE_BTN_STEP;
				int u = i * STYLE_BTN_STEP;
				if (active) {
					graphics.blit(RenderPipelines.GUI_TEXTURED, TOOLBAR_TEX, dx, by, (float) u, 30.0F, STYLE_BTN_W, STYLE_BTN_H, 256, 256);
					if (hover) {
						graphics.fill(dx + 1, by + 1, dx + STYLE_BTN_W - 1, by + 2, 0xFFF8E5B8);
					}
				} else if (hover) {
					graphics.fill(dx, by, dx + STYLE_BTN_W, by + 1, 0xFF7A593B);
					graphics.blit(RenderPipelines.GUI_TEXTURED, TOOLBAR_TEX, dx, by + 1, (float) u, 16.0F, STYLE_BTN_W, STYLE_BTN_HOVER_H, 256, 256);
				} else {
					graphics.blit(RenderPipelines.GUI_TEXTURED, TOOLBAR_TEX, dx, by, (float) u, 0.0F, STYLE_BTN_W, STYLE_BTN_H, 256, 256);
				}
			}
		}

		// 2. 16-color palette (2x8 stacked: dark row 0..7 on top, bright row 8..15 with wooden lip below)
		if (this.paletteOpen) {
			int px = getPaletteX();
			int py = getPaletteY();
			for (int pass = 0; pass < 3; pass++) {
				for (int idx = 0; idx < LetterFormatting.COLORS.length; idx++) {
					boolean active = (activeStyle.colorIndex() == idx);
					boolean hover = (idx == hoveredSwatch);
					int bucket = hover ? 2 : (active ? 1 : 0);
					if (bucket != pass) {
						continue;
					}
					int row = idx / 8;
					int col = idx % 8;
					int sx = px + col * SWATCH_STEP;
					int sy = py + (row == 0 ? 0 : SWATCH_BOT_Y_OFF);
					int u = (row == 0 ? SWATCH_TOP_U : SWATCH_BOT_U) + col * SWATCH_STEP;
					int h = row == 0 ? SWATCH_TOP_H : SWATCH_BOT_H;
					int stateRow = hover ? 1 : (active ? 2 : 0);
					int v = stateRow * h;
					graphics.blit(RenderPipelines.GUI_TEXTURED, TOOLBAR_TEX, sx, sy, (float) u, (float) v, SWATCH_W, h, 256, 256);
				}
			}
		}

		// 3. Inkwell + feather beside the parchment (LMB toggles palette, RMB resets formatting)
		int ix = getInkwellX();
		int iy = getInkwellY();
		int inkV = hoveredInk ? INKWELL_H : (this.paletteOpen ? INKWELL_H * 2 : 0);
		graphics.blit(RenderPipelines.GUI_TEXTURED, TOOLBAR_TEX, ix, iy, (float) INKWELL_U, (float) inkV, INKWELL_W, INKWELL_H, 256, 256);
		// Crisp 1px brown wooden walls framing both sides of the inkwell shelf (matches style/palette outlines)
		graphics.fill(ix + 7, iy + 17, ix + 8, iy + 27, 0xFF7A593B);
		graphics.fill(ix + 7, iy + 27, ix + 8, iy + 28, 0xFF613C1E);
		graphics.fill(ix + 19, iy + 17, ix + 20, iy + 27, 0xFF7A593B);
		graphics.fill(ix + 19, iy + 27, ix + 20, iy + 28, 0xFF613C1E);
		// Tint only the 2 ink-opening pixels inside the bottle collar with the active ink color
		if (activeStyle.colorIndex() >= 0) {
			int swatchRgb = LetterFormatting.getColorRgb(activeStyle.colorIndex(), 0xFF3E2D1E);
			graphics.fill(ix + 12, iy + 16, ix + 13, iy + 17, swatchRgb);
			graphics.fill(ix + 14, iy + 16, ix + 15, iy + 17, swatchRgb);
		}

		// 4. Contextual Russian tooltips
		if (hoveredStyle >= 0) {
			graphics.setTooltipForNextFrame(this.font, Component.literal(STYLE_TOOLTIPS[hoveredStyle]), mouseX, mouseY);
		} else if (hoveredSwatch >= 0) {
			String name = LetterFormatting.COLOR_NAMES_RU[hoveredSwatch];
			if (activeStyle.colorIndex() == hoveredSwatch) {
				name += " (нажмите, чтобы сбросить)";
			}
			graphics.setTooltipForNextFrame(this.font, Component.literal(name), mouseX, mouseY);
		} else if (hoveredInk) {
			graphics.setTooltipForNextFrame(
				this.font,
				Component.literal("Палитра цветов (ЛКМ) • Сбросить формат (ПКМ)"),
				mouseX,
				mouseY
			);
		}
	}

	private void drawParchmentScrollbar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		if (this.editor == null || this.editor.maxScrollAmount() <= 0) {
			return;
		}
		int trackX = getTrackX();
		int yTop = getTrackTop();
		int yBot = getTrackBottom();

		// Clean closed recessed parchment track groove
		graphics.fill(trackX, yTop, trackX + TRACK_W, yBot + 1, TRACK_FILL);
		graphics.fill(trackX, yTop, trackX + TRACK_W, yTop + 1, TRACK_EDGE_DARK);
		graphics.fill(trackX, yTop, trackX + 1, yBot + 1, TRACK_EDGE_DARK);
		graphics.fill(trackX + TRACK_W - 1, yTop + 1, trackX + TRACK_W, yBot + 1, TRACK_EDGE_RIGHT);
		graphics.fill(trackX + 1, yBot, trackX + TRACK_W, yBot + 1, TRACK_EDGE_RIGHT);

		int th = getThumbHeight();
		int ty = getThumbY(th);
		int tx = trackX - 1;
		int twThumb = TRACK_W + 2;
		int x0 = tx;
		int y0 = ty;
		int x1 = tx + twThumb - 1;
		int y1 = ty + th - 1;

		boolean hovered = isOverTrack(mouseX, mouseY) && mouseY >= y0 && mouseY <= y1;
		int outline, body, hi, sh, grip, gripHi;
		if (this.draggingScrollbar) {
			outline = 0xFF4E3018;
			body = 0xFF946030;
			hi = 0xFFBA864E;
			sh = 0xFF6C421E;
			grip = 0xFF3E2410;
			gripHi = 0xFFE0B47C;
		} else if (hovered) {
			outline = 0xFF5C3C20;
			body = 0xFFC28E4A;
			hi = 0xFFE8BD76;
			sh = 0xFF966630;
			grip = 0xFF4E3118;
			gripHi = 0xFFF8D9A2;
		} else {
			outline = 0xFF6F4F2E;
			body = 0xFFA67E50;
			hi = 0xFFCCA672;
			sh = 0xFF845F37;
			grip = 0xFF5C3F24;
			gripHi = 0xFFE0C090;
		}

		if (y1 + 1 < yBot) {
			graphics.fill(trackX, y1 + 1, trackX + TRACK_W, y1 + 2, THUMB_SHADOW);
		}

		graphics.fill(x0 + 1, y0, x1, y0 + 1, outline);
		graphics.fill(x0 + 1, y1, x1, y1 + 1, outline);
		graphics.fill(x0, y0 + 1, x0 + 1, y1, outline);
		graphics.fill(x1, y0 + 1, x1 + 1, y1, outline);

		graphics.fill(x0 + 1, y0 + 1, x1, y1, body);
		graphics.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, hi);
		graphics.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, hi);
		graphics.fill(x0 + 2, y1 - 1, x1, y1, sh);
		graphics.fill(x1 - 1, y0 + 2, x1, y1, sh);

		int mid = y0 + th / 2;
		for (int off = -3; off <= 3; off += 3) {
			int gy = mid + off;
			if (gy >= y0 + 3 && gy <= y1 - 4) {
				graphics.fill(x0 + 2, gy, x1 - 1, gy + 1, grip);
				graphics.fill(x0 + 2, gy + 1, x1 - 1, gy + 2, gripHi);
			}
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		int left = getBgLeft();
		int top = getBgTop();
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left, top, 0.0F, 0.0F, BG_W, BG_H, 256, 256);
		super.extractRenderState(graphics, mouseX, mouseY, a);
		drawParchmentScrollbar(graphics, mouseX, mouseY);
		drawFormattingToolbar(graphics, mouseX, mouseY);
	}

	@Override
	public void removed() {
		if (this.minecraft != null && this.editor != null) {
			this.minecraft.onTextInputFocusChange(this.editor, false);
		}
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
