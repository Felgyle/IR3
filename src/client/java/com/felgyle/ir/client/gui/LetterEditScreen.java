package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.MailNetworking;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Authentic Envelope parchment letter writing screen using letter_and_quill.png (176x192)
 * with a clean closed parchment-and-brass scrollbar supporting drag, click-to-jump,
 * mouse-wheel scrolling anywhere on the page, and Up/Down arrow keys.
 */
public class LetterEditScreen extends Screen {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/letter_and_quill.png");
	private static final int BG_W = 176;
	private static final int BG_H = 192;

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
	private MultiLineEditBox editor;
	private boolean draggingScrollbar = false;
	private double dragOffsetY = 0.0D;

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
			.build(this.font, BG_W - 30, BG_H - 40, Component.literal("Текст письма"));
		((CustomScrollbarControl) this.editor).ir$setHideDefaultScrollbar(true);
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

	private int getTrackX() {
		return (this.width - BG_W) / 2 + TRACK_X_OFF;
	}

	private int getTrackTop() {
		return (this.height - BG_H) / 2 - 12 + TRACK_Y_TOP_OFF;
	}

	private int getTrackBottom() {
		return (this.height - BG_H) / 2 - 12 + TRACK_Y_BOT_OFF;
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
		int left = (this.width - BG_W) / 2;
		int top = (this.height - BG_H) / 2 - 12;
		return mouseX >= left && mouseX <= left + BG_W && mouseY >= top && mouseY <= top + BG_H;
	}

	private void setScrollFromThumbY(final double desiredThumbY, final int thumbH) {
		int top = getTrackTop() + 1;
		int travel = Math.max(1, (getTrackBottom() - getTrackTop() - 2) - thumbH);
		double frac = Mth.clamp((desiredThumbY - top) / travel, 0.0D, 1.0D);
		this.editor.setScrollAmount(frac * this.editor.maxScrollAmount());
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.editor != null && this.editor.maxScrollAmount() > 0 && isOverTrack(event.x(), event.y())) {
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
			double next = Mth.clamp(this.editor.scrollAmount() - scrollY * 9.0D, 0.0D, this.editor.maxScrollAmount());
			this.editor.setScrollAmount(next);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.editor != null && this.editor.isFocused() && (event.key() == 265 || event.key() == 264)) {
			double before = this.editor.scrollAmount();
			boolean handled = this.editor.keyPressed(event);
			if (this.editor.maxScrollAmount() > 0 && this.editor.scrollAmount() == before) {
				double delta = event.key() == 265 ? -9.0D : 9.0D;
				this.editor.setScrollAmount(Mth.clamp(before + delta, 0.0D, this.editor.maxScrollAmount()));
				return true;
			}
			return handled;
		}
		return super.keyPressed(event);
	}

	private void drawParchmentScrollbar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		if (this.editor == null || this.editor.maxScrollAmount() <= 0) {
			return;
		}
		int trackX = getTrackX();
		int yTop = getTrackTop();
		int yBot = getTrackBottom();

		// Clean closed recessed parchment track groove (no floating end-cap nubs!)
		graphics.fill(trackX, yTop, trackX + TRACK_W, yBot + 1, TRACK_FILL);
		graphics.fill(trackX, yTop, trackX + TRACK_W, yTop + 1, TRACK_EDGE_DARK);
		graphics.fill(trackX, yTop, trackX + 1, yBot + 1, TRACK_EDGE_DARK);
		graphics.fill(trackX + TRACK_W - 1, yTop + 1, trackX + TRACK_W, yBot + 1, TRACK_EDGE_RIGHT);
		graphics.fill(trackX + 1, yBot, trackX + TRACK_W, yBot + 1, TRACK_EDGE_RIGHT);

		int th = getThumbHeight();
		int ty = getThumbY(th);
		int tx = trackX - 1;
		int twThumb = TRACK_W + 2; // 7px wide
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

		// Symmetrical soft drop shadow strictly inside the 5px track width
		if (y1 + 1 < yBot) {
			graphics.fill(trackX, y1 + 1, trackX + TRACK_W, y1 + 2, THUMB_SHADOW);
		}

		// Symmetrical 1px chamfered outline on all 4 corners
		graphics.fill(x0 + 1, y0, x1, y0 + 1, outline);
		graphics.fill(x0 + 1, y1, x1, y1 + 1, outline);
		graphics.fill(x0, y0 + 1, x0 + 1, y1, outline);
		graphics.fill(x1, y0 + 1, x1 + 1, y1, outline);

		// Body fill
		graphics.fill(x0 + 1, y0 + 1, x1, y1, body);
		// Beveled highlight (top & left)
		graphics.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, hi);
		graphics.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, hi);
		// Beveled shadow (bottom & right)
		graphics.fill(x0 + 2, y1 - 1, x1, y1, sh);
		graphics.fill(x1 - 1, y0 + 2, x1, y1, sh);

		// Symmetrical engraved grip notches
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
		int left = (this.width - BG_W) / 2;
		int top = (this.height - BG_H) / 2 - 12;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left, top, 0.0F, 0.0F, BG_W, BG_H, 256, 256);
		super.extractRenderState(graphics, mouseX, mouseY, a);
		drawParchmentScrollbar(graphics, mouseX, mouseY);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
