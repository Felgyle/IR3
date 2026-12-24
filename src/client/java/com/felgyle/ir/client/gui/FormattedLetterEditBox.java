package com.felgyle.ir.client.gui;

import com.felgyle.ir.mail.LetterFormatting;
import com.felgyle.ir.mail.LetterFormatting.CharStyle;
import com.felgyle.ir.mail.LetterFormatting.StyledDocument;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * Rich WYSIWYG multiline letter editor backed by parallel plain-text and per-character CharStyle arrays.
 * Renders real Minecraft bold, italic, underline, strikethrough, obfuscated, and 16-color text live
 * without exposing raw § codes, while measuring wrap/cursor/selection widths identically to the renderer.
 */
public class FormattedLetterEditBox extends AbstractWidget {
	public static final int LINE_HEIGHT = 9;
	private static final int DEFAULT_TEXT_COLOR = 0xFF3E2D1E;
	private static final int PLACEHOLDER_COLOR = 0x996B5238;
	private static final int SELECTION_COLOR = 0x664A72A8;
	private static final int CURSOR_COLOR = 0xFF3E2D1E;

	private record VisualLine(int start, int end) {
	}

	private final Font font;
	private final Component placeholder;
	private final StringBuilder plain = new StringBuilder();
	private final List<CharStyle> styles = new ArrayList<>();
	private final List<VisualLine> lines = new ArrayList<>();

	private CharStyle typingStyle = CharStyle.DEFAULT;
	private int cursor = 0;
	private int selectAnchor = 0;
	private boolean selectingWithMouse = false;
	private int maxVisibleChars = LetterFormatting.MAX_VISIBLE_CHARS;
	private double scrollAmount = 0.0D;
	private long focusedTime = Util.getMillis();
	private int preferredCursorX = -1;

	public FormattedLetterEditBox(
		final Font font,
		final int x,
		final int y,
		final int width,
		final int height,
		final Component placeholder,
		final Component narrationTitle
	) {
		super(x, y, width, height, narrationTitle);
		this.font = font;
		this.placeholder = placeholder;
		rebuildLines();
	}

	public void setCharacterLimit(final int limit) {
		this.maxVisibleChars = Math.max(1, limit);
	}

	public int getCharacterLimit() {
		return this.maxVisibleChars;
	}

	public int getVisibleLength() {
		return this.plain.length();
	}

	public void setValue(final String raw) {
		StyledDocument doc = LetterFormatting.parse(raw);
		this.plain.setLength(0);
		this.styles.clear();
		int len = Math.min(this.maxVisibleChars, doc.plainText().length());
		this.plain.append(doc.plainText(), 0, len);
		for (int i = 0; i < len; i++) {
			this.styles.add(doc.styles().get(i));
		}
		this.cursor = len;
		this.selectAnchor = len;
		this.typingStyle = len > 0 ? this.styles.get(len - 1) : CharStyle.DEFAULT;
		this.preferredCursorX = -1;
		rebuildLines();
		this.scrollAmount = Mth.clamp(this.scrollAmount, 0.0D, maxScrollAmount());
	}

	public String getValue() {
		return LetterFormatting.encode(this.plain.toString(), this.styles);
	}

	public double scrollAmount() {
		return this.scrollAmount;
	}

	public void setScrollAmount(final double amount) {
		this.scrollAmount = Mth.clamp(amount, 0.0D, maxScrollAmount());
	}

	public int maxScrollAmount() {
		int contentHeight = Math.max(1, this.lines.size()) * LINE_HEIGHT + 2;
		return Math.max(0, contentHeight - this.height);
	}

	public boolean hasSelection() {
		return this.cursor != this.selectAnchor;
	}

	private int selStart() {
		return Math.min(this.cursor, this.selectAnchor);
	}

	private int selEnd() {
		return Math.max(this.cursor, this.selectAnchor);
	}

	/**
	 * Style shown as active on toolbar buttons: if text is selected, reflects whether the whole selection
	 * carries each flag/color; otherwise returns the active typing style at the cursor.
	 */
	public CharStyle getToolbarStyle() {
		if (!hasSelection()) {
			return this.typingStyle;
		}
		int a = selStart();
		int b = selEnd();
		boolean allBold = true;
		boolean allItalic = true;
		boolean allUnderline = true;
		boolean allStrike = true;
		boolean allObf = true;
		int commonColor = this.styles.get(a).colorIndex();
		for (int i = a; i < b; i++) {
			CharStyle s = this.styles.get(i);
			allBold &= s.bold();
			allItalic &= s.italic();
			allUnderline &= s.underline();
			allStrike &= s.strikethrough();
			allObf &= s.obfuscated();
			if (s.colorIndex() != commonColor) {
				commonColor = -1;
			}
		}
		return new CharStyle(commonColor, allBold, allItalic, allUnderline, allStrike, allObf);
	}

	public void toggleBold() {
		applyFlagToggle(FlagKind.BOLD);
	}

	public void toggleItalic() {
		applyFlagToggle(FlagKind.ITALIC);
	}

	public void toggleUnderline() {
		applyFlagToggle(FlagKind.UNDERLINE);
	}

	public void toggleStrikethrough() {
		applyFlagToggle(FlagKind.STRIKETHROUGH);
	}

	public void toggleObfuscated() {
		applyFlagToggle(FlagKind.OBFUSCATED);
	}

	public void applyColor(final int colorIndex) {
		if (hasSelection()) {
			int a = selStart();
			int b = selEnd();
			boolean allHave = true;
			for (int i = a; i < b; i++) {
				if (this.styles.get(i).colorIndex() != colorIndex) {
					allHave = false;
					break;
				}
			}
			int nextColor = allHave ? -1 : colorIndex;
			for (int i = a; i < b; i++) {
				this.styles.set(i, this.styles.get(i).withColor(nextColor));
			}
			this.typingStyle = this.typingStyle.withColor(nextColor);
			rebuildLines();
			scrollToCursor();
		} else {
			int nextColor = this.typingStyle.colorIndex() == colorIndex ? -1 : colorIndex;
			this.typingStyle = this.typingStyle.withColor(nextColor);
		}
	}

	public void resetFormatting() {
		if (hasSelection()) {
			int a = selStart();
			int b = selEnd();
			for (int i = a; i < b; i++) {
				this.styles.set(i, CharStyle.DEFAULT);
			}
			this.typingStyle = CharStyle.DEFAULT;
			rebuildLines();
			scrollToCursor();
		} else {
			this.typingStyle = CharStyle.DEFAULT;
		}
	}

	private enum FlagKind {
		BOLD, ITALIC, UNDERLINE, STRIKETHROUGH, OBFUSCATED
	}

	private static boolean getFlag(final CharStyle s, final FlagKind kind) {
		return switch (kind) {
			case BOLD -> s.bold();
			case ITALIC -> s.italic();
			case UNDERLINE -> s.underline();
			case STRIKETHROUGH -> s.strikethrough();
			case OBFUSCATED -> s.obfuscated();
		};
	}

	private static CharStyle setFlag(final CharStyle s, final FlagKind kind, final boolean value) {
		return switch (kind) {
			case BOLD -> s.withBold(value);
			case ITALIC -> s.withItalic(value);
			case UNDERLINE -> s.withUnderline(value);
			case STRIKETHROUGH -> s.withStrikethrough(value);
			case OBFUSCATED -> s.withObfuscated(value);
		};
	}

	private void applyFlagToggle(final FlagKind kind) {
		if (hasSelection()) {
			int a = selStart();
			int b = selEnd();
			boolean allHave = true;
			for (int i = a; i < b; i++) {
				if (!getFlag(this.styles.get(i), kind)) {
					allHave = false;
					break;
				}
			}
			boolean nextVal = !allHave;
			for (int i = a; i < b; i++) {
				this.styles.set(i, setFlag(this.styles.get(i), kind, nextVal));
			}
			this.typingStyle = setFlag(this.typingStyle, kind, nextVal);
			rebuildLines();
			scrollToCursor();
		} else {
			this.typingStyle = setFlag(this.typingStyle, kind, !getFlag(this.typingStyle, kind));
		}
	}

	private void syncTypingStyleToCursor() {
		if (this.cursor > 0 && this.cursor <= this.styles.size()) {
			this.typingStyle = this.styles.get(this.cursor - 1);
		} else if (!this.styles.isEmpty()) {
			this.typingStyle = this.styles.get(0);
		}
	}

	private void rebuildLines() {
		this.lines.clear();
		int len = this.plain.length();
		if (len == 0) {
			this.lines.add(new VisualLine(0, 0));
			return;
		}
		int maxW = Math.max(16, this.width - 2);
		int lineStart = 0;
		int lineW = 0;
		int lastSpace = -1;
		int i = 0;
		while (i < len) {
			char ch = this.plain.charAt(i);
			if (ch == '\n') {
				this.lines.add(new VisualLine(lineStart, i));
				lineStart = i + 1;
				lineW = 0;
				lastSpace = -1;
				i++;
				continue;
			}
			int cw = charAdvance(i);
			if (ch == ' ') {
				lastSpace = i;
			}
			if (lineW + cw > maxW && i > lineStart) {
				if (lastSpace >= lineStart) {
					this.lines.add(new VisualLine(lineStart, lastSpace));
					lineStart = lastSpace + 1;
					i = lineStart;
				} else {
					this.lines.add(new VisualLine(lineStart, i));
					lineStart = i;
				}
				lineW = 0;
				lastSpace = -1;
				continue;
			}
			lineW += cw;
			i++;
		}
		this.lines.add(new VisualLine(lineStart, len));
	}

	private int charAdvance(final int index) {
		char ch = this.plain.charAt(index);
		if (ch == '\n') {
			return 0;
		}
		CharStyle s = this.styles.get(index);
		return this.font.width(Component.literal(String.valueOf(ch)).setStyle(s.toMcStyle(DEFAULT_TEXT_COLOR)));
	}

	private int measureRange(final int start, final int end) {
		if (end <= start) {
			return 0;
		}
		MutableComponent comp = LetterFormatting.toComponent(this.plain.toString(), this.styles, start, end, DEFAULT_TEXT_COLOR);
		return this.font.width(comp);
	}

	private int findLineIndexForCursor(final int pos) {
		for (int i = 0; i < this.lines.size(); i++) {
			VisualLine line = this.lines.get(i);
			if (pos >= line.start() && pos <= line.end()) {
				// If a soft-wrapped boundary matches next line's start, prefer the earlier line unless newline
				if (pos == line.end() && i + 1 < this.lines.size() && this.lines.get(i + 1).start() == pos) {
					return i + 1;
				}
				return i;
			}
		}
		return Math.max(0, this.lines.size() - 1);
	}

	private void scrollToCursor() {
		int lineIdx = findLineIndexForCursor(this.cursor);
		int topPx = lineIdx * LINE_HEIGHT;
		int botPx = topPx + LINE_HEIGHT;
		if (topPx < this.scrollAmount) {
			this.scrollAmount = topPx;
		} else if (botPx > this.scrollAmount + this.height) {
			this.scrollAmount = botPx - this.height;
		}
		this.scrollAmount = Mth.clamp(this.scrollAmount, 0.0D, maxScrollAmount());
	}

	private void deleteSelectionInternal() {
		if (!hasSelection()) {
			return;
		}
		int a = selStart();
		int b = selEnd();
		this.plain.delete(a, b);
		this.styles.subList(a, b).clear();
		this.cursor = a;
		this.selectAnchor = a;
	}

	private void insertStyledText(final String text, final List<CharStyle> charStyles) {
		if (hasSelection()) {
			deleteSelectionInternal();
		}
		int room = this.maxVisibleChars - this.plain.length();
		if (room <= 0 || text.isEmpty()) {
			rebuildLines();
			scrollToCursor();
			return;
		}
		int addLen = Math.min(room, text.length());
		this.plain.insert(this.cursor, text, 0, addLen);
		for (int i = 0; i < addLen; i++) {
			CharStyle st = (charStyles != null && i < charStyles.size()) ? charStyles.get(i) : this.typingStyle;
			this.styles.add(this.cursor + i, st);
		}
		this.cursor += addLen;
		this.selectAnchor = this.cursor;
		this.preferredCursorX = -1;
		this.focusedTime = Util.getMillis();
		rebuildLines();
		scrollToCursor();
	}

	private int pointToIndex(final double mouseX, final double mouseY) {
		double relY = mouseY - this.getY() + this.scrollAmount;
		int lineIdx = Mth.clamp((int) Math.floor(relY / LINE_HEIGHT), 0, Math.max(0, this.lines.size() - 1));
		VisualLine line = this.lines.get(lineIdx);
		double targetX = mouseX - this.getX();
		if (targetX <= 0.0D) {
			return line.start();
		}
		int acc = 0;
		for (int i = line.start(); i < line.end(); i++) {
			int cw = charAdvance(i);
			if (targetX < acc + cw * 0.5D) {
				return i;
			}
			acc += cw;
		}
		return line.end();
	}

	private void selectWordAt(final int idx) {
		int len = this.plain.length();
		if (len == 0) {
			return;
		}
		int p = Mth.clamp(idx, 0, len - 1);
		if (Character.isWhitespace(this.plain.charAt(p))) {
			this.selectAnchor = p;
			this.cursor = p + 1;
			return;
		}
		int start = p;
		while (start > 0 && !Character.isWhitespace(this.plain.charAt(start - 1))) {
			start--;
		}
		int end = p + 1;
		while (end < len && !Character.isWhitespace(this.plain.charAt(end))) {
			end++;
		}
		this.selectAnchor = start;
		this.cursor = end;
	}

	private int findWordLeft(final int from) {
		int i = from;
		while (i > 0 && Character.isWhitespace(this.plain.charAt(i - 1))) {
			i--;
		}
		while (i > 0 && !Character.isWhitespace(this.plain.charAt(i - 1))) {
			i--;
		}
		return i;
	}

	private int findWordRight(final int from) {
		int len = this.plain.length();
		int i = from;
		while (i < len && !Character.isWhitespace(this.plain.charAt(i))) {
			i++;
		}
		while (i < len && Character.isWhitespace(this.plain.charAt(i))) {
			i++;
		}
		return i;
	}

	private void moveCursor(final int next, final boolean keepSelection) {
		this.cursor = Mth.clamp(next, 0, this.plain.length());
		if (!keepSelection) {
			this.selectAnchor = this.cursor;
			syncTypingStyleToCursor();
		}
		this.focusedTime = Util.getMillis();
		scrollToCursor();
	}

	private void moveVertical(final int deltaLines, final boolean keepSelection) {
		int lineIdx = findLineIndexForCursor(this.cursor);
		VisualLine curLine = this.lines.get(lineIdx);
		if (this.preferredCursorX < 0) {
			this.preferredCursorX = measureRange(curLine.start(), this.cursor);
		}
		int targetLineIdx = lineIdx + deltaLines;
		if (targetLineIdx < 0) {
			moveCursor(0, keepSelection);
			return;
		}
		if (targetLineIdx >= this.lines.size()) {
			moveCursor(this.plain.length(), keepSelection);
			return;
		}
		VisualLine targetLine = this.lines.get(targetLineIdx);
		int acc = 0;
		int best = targetLine.end();
		for (int i = targetLine.start(); i < targetLine.end(); i++) {
			int cw = charAdvance(i);
			if (this.preferredCursorX < acc + cw * 0.5D) {
				best = i;
				break;
			}
			acc += cw;
		}
		moveCursor(best, keepSelection);
	}

	@Override
	public void setFocused(final boolean focused) {
		super.setFocused(focused);
		if (focused) {
			this.focusedTime = Util.getMillis();
		}
		Minecraft.getInstance().onTextInputFocusChange(this, focused);
	}

	@Override
	public boolean capturesInput() {
		return this.visible && this.active && this.isFocused();
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (!this.visible || !this.active || event.button() != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(event.x(), event.y())) {
			return false;
		}
		this.setFocused(true);
		int idx = pointToIndex(event.x(), event.y());
		this.preferredCursorX = -1;
		if (doubleClick) {
			selectWordAt(idx);
			this.selectingWithMouse = false;
		} else {
			this.cursor = idx;
			if (!event.hasShiftDown()) {
				this.selectAnchor = idx;
				syncTypingStyleToCursor();
			}
			this.selectingWithMouse = true;
		}
		this.focusedTime = Util.getMillis();
		return true;
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dragX, final double dragY) {
		if (this.selectingWithMouse && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			this.cursor = pointToIndex(event.x(), event.y());
			this.preferredCursorX = -1;
			scrollToCursor();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		if (this.selectingWithMouse && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			this.selectingWithMouse = false;
			return true;
		}
		return false;
	}

	@Override
	public boolean charTyped(final CharacterEvent event) {
		if (!this.visible || !this.active || !this.isFocused()) {
			return false;
		}
		int cp = event.codepoint();
		if (cp < 32 || cp == 127 || cp == LetterFormatting.SECTION) {
			return false;
		}
		String s = event.codepointAsString();
		List<CharStyle> chStyles = new ArrayList<>(s.length());
		for (int i = 0; i < s.length(); i++) {
			chStyles.add(this.typingStyle);
		}
		insertStyledText(s, chStyles);
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (!this.visible || !this.active || !this.isFocused()) {
			return false;
		}
		boolean shift = event.hasShiftDown();
		boolean ctrl = event.hasControlDownWithQuirk() || event.hasControlDown();
		boolean alt = event.hasAltDown();
		int key = event.key();

		if (event.isSelectAll() || (ctrl && !alt && key == InputConstants.KEY_A)) {
			this.selectAnchor = 0;
			this.cursor = this.plain.length();
			this.preferredCursorX = -1;
			return true;
		}
		if (event.isCopy() || (ctrl && !alt && key == InputConstants.KEY_C)) {
			if (hasSelection()) {
				int a = selStart();
				int b = selEnd();
				String encoded = LetterFormatting.encode(this.plain.substring(a, b), this.styles.subList(a, b));
				Minecraft.getInstance().keyboardHandler.setClipboard(encoded);
			}
			return true;
		}
		if (event.isCut() || (ctrl && !alt && key == InputConstants.KEY_X)) {
			if (hasSelection()) {
				int a = selStart();
				int b = selEnd();
				String encoded = LetterFormatting.encode(this.plain.substring(a, b), this.styles.subList(a, b));
				Minecraft.getInstance().keyboardHandler.setClipboard(encoded);
				deleteSelectionInternal();
				rebuildLines();
				scrollToCursor();
			}
			return true;
		}
		if (event.isPaste() || (ctrl && !alt && key == InputConstants.KEY_V)) {
			String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
			if (clip != null && !clip.isEmpty()) {
				if (clip.indexOf(LetterFormatting.SECTION) >= 0) {
					StyledDocument doc = LetterFormatting.parse(clip);
					insertStyledText(sanitizePlain(doc.plainText()), doc.styles());
				} else {
					String clean = sanitizePlain(clip);
					List<CharStyle> st = new ArrayList<>(clean.length());
					for (int i = 0; i < clean.length(); i++) {
						st.add(this.typingStyle);
					}
					insertStyledText(clean, st);
				}
			}
			return true;
		}

		if (ctrl && !alt) {
			switch (key) {
				case InputConstants.KEY_B -> { // Ctrl+B (works on both EN and RU layouts via SDL scancode)
					toggleBold();
					return true;
				}
				case InputConstants.KEY_I -> { // Ctrl+I
					toggleItalic();
					return true;
				}
				case InputConstants.KEY_U -> { // Ctrl+U
					toggleUnderline();
					return true;
				}
				case InputConstants.KEY_S -> { // Ctrl+S
					toggleStrikethrough();
					return true;
				}
				case InputConstants.KEY_K -> { // Ctrl+K
					toggleObfuscated();
					return true;
				}
				case InputConstants.KEY_SPACE -> { // Ctrl+Space -> reset formatting
					resetFormatting();
					return true;
				}
				default -> {
				}
			}
		}

		switch (key) {
			case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
				insertStyledText("\n", List.of(this.typingStyle));
				return true;
			}
			case InputConstants.KEY_BACKSPACE -> {
				if (hasSelection()) {
					deleteSelectionInternal();
				} else if (this.cursor > 0) {
					int target = (ctrl && !alt) ? findWordLeft(this.cursor) : this.cursor - 1;
					this.plain.delete(target, this.cursor);
					this.styles.subList(target, this.cursor).clear();
					this.cursor = target;
					this.selectAnchor = target;
				}
				this.preferredCursorX = -1;
				rebuildLines();
				scrollToCursor();
				return true;
			}
			case InputConstants.KEY_DELETE -> {
				if (hasSelection()) {
					deleteSelectionInternal();
				} else if (this.cursor < this.plain.length()) {
					int target = (ctrl && !alt) ? findWordRight(this.cursor) : this.cursor + 1;
					this.plain.delete(this.cursor, target);
					this.styles.subList(this.cursor, target).clear();
				}
				this.preferredCursorX = -1;
				rebuildLines();
				scrollToCursor();
				return true;
			}
			case InputConstants.KEY_LEFT -> {
				this.preferredCursorX = -1;
				moveCursor((ctrl && !alt) ? findWordLeft(this.cursor) : this.cursor - 1, shift);
				return true;
			}
			case InputConstants.KEY_RIGHT -> {
				this.preferredCursorX = -1;
				moveCursor((ctrl && !alt) ? findWordRight(this.cursor) : this.cursor + 1, shift);
				return true;
			}
			case InputConstants.KEY_UP -> {
				moveVertical(-1, shift);
				return true;
			}
			case InputConstants.KEY_DOWN -> {
				moveVertical(1, shift);
				return true;
			}
			case InputConstants.KEY_HOME -> {
				this.preferredCursorX = -1;
				if (ctrl && !alt) {
					moveCursor(0, shift);
				} else {
					moveCursor(this.lines.get(findLineIndexForCursor(this.cursor)).start(), shift);
				}
				return true;
			}
			case InputConstants.KEY_END -> {
				this.preferredCursorX = -1;
				if (ctrl && !alt) {
					moveCursor(this.plain.length(), shift);
				} else {
					moveCursor(this.lines.get(findLineIndexForCursor(this.cursor)).end(), shift);
				}
				return true;
			}
			case InputConstants.KEY_PAGEUP -> {
				moveVertical(-Math.max(1, this.height / LINE_HEIGHT - 1), shift);
				return true;
			}
			case InputConstants.KEY_PAGEDOWN -> {
				moveVertical(Math.max(1, this.height / LINE_HEIGHT - 1), shift);
				return true;
			}
			default -> {
				return false;
			}
		}
	}

	private static String sanitizePlain(final String input) {
		StringBuilder sb = new StringBuilder(input.length());
		for (int i = 0; i < input.length(); i++) {
			char ch = input.charAt(i);
			if (ch == '\r') {
				if (i + 1 < input.length() && input.charAt(i + 1) == '\n') {
					i++;
				}
				sb.append('\n');
			} else if (ch == '\n' || (ch >= 32 && ch != 127 && ch != LetterFormatting.SECTION)) {
				sb.append(ch);
			}
		}
		return sb.toString();
	}

	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		int x0 = this.getX();
		int y0 = this.getY();
		graphics.enableScissor(x0, y0, x0 + this.width, y0 + this.height);

		if (this.plain.isEmpty() && !this.isFocused()) {
			graphics.textWithWordWrap(this.font, this.placeholder, x0, y0, this.width, PLACEHOLDER_COLOR, false);
			graphics.disableScissor();
			return;
		}

		int selA = selStart();
		int selB = selEnd();
		boolean drawSelection = this.isFocused() && selB > selA;
		int cursorLineIdx = findLineIndexForCursor(this.cursor);
		String plainStr = this.plain.toString();

		for (int i = 0; i < this.lines.size(); i++) {
			VisualLine line = this.lines.get(i);
			int ly = (int) Math.round(y0 + i * LINE_HEIGHT - this.scrollAmount);
			if (ly + LINE_HEIGHT < y0 || ly > y0 + this.height) {
				continue;
			}
			if (drawSelection && selA < line.end() && selB > line.start()) {
				int hs = Math.max(selA, line.start());
				int he = Math.min(selB, line.end());
				int sx0 = x0 + measureRange(line.start(), hs);
				int sx1 = x0 + measureRange(line.start(), he);
				if (sx1 <= sx0) {
					sx1 = sx0 + 2;
				}
				graphics.fill(sx0, ly - 1, sx1, ly + LINE_HEIGHT - 1, SELECTION_COLOR);
			}
			if (line.end() > line.start()) {
				MutableComponent comp = LetterFormatting.toComponent(plainStr, this.styles, line.start(), line.end(), DEFAULT_TEXT_COLOR);
				graphics.text(this.font, comp, x0, ly, DEFAULT_TEXT_COLOR, false);
			}
			if (this.isFocused() && i == cursorLineIdx) {
				int cx = x0 + measureRange(line.start(), this.cursor);
				if (this.capturesInput()) {
					Minecraft.getInstance().textInputManager().setTextInputArea(cx, ly, cx + 1, ly + LINE_HEIGHT + 1);
				}
				if (((Util.getMillis() - this.focusedTime) / 350L) % 2L == 0L) {
					int cColor = LetterFormatting.getColorRgb(this.typingStyle.colorIndex(), CURSOR_COLOR);
					graphics.fill(cx, ly - 1, cx + 1, ly + LINE_HEIGHT - 1, cColor);
				}
			}
		}

		graphics.disableScissor();
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, this.createNarrationMessage());
	}
}
