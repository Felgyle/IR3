package com.felgyle.ir.mail;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Canonical Minecraft §-code formatter/parser for Envelope letters.
 * Stores formatting cleanly inside IrMailText while letting editors operate on parallel
 * plain-text + per-character CharStyle arrays with zero raw § codes exposed to the player.
 */
public final class LetterFormatting {
	public static final int MAX_VISIBLE_CHARS = 1024;
	public static final int MAX_RAW_CHARS = 4096;
	public static final char SECTION = '\u00a7';

	public static final ChatFormatting[] COLORS = {
		ChatFormatting.BLACK,
		ChatFormatting.DARK_BLUE,
		ChatFormatting.DARK_GREEN,
		ChatFormatting.DARK_AQUA,
		ChatFormatting.DARK_RED,
		ChatFormatting.DARK_PURPLE,
		ChatFormatting.GOLD,
		ChatFormatting.GRAY,
		ChatFormatting.DARK_GRAY,
		ChatFormatting.BLUE,
		ChatFormatting.GREEN,
		ChatFormatting.AQUA,
		ChatFormatting.RED,
		ChatFormatting.LIGHT_PURPLE,
		ChatFormatting.YELLOW,
		ChatFormatting.WHITE
	};

	private static final int[] COLOR_RGB = {
		0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
		0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
		0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
		0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
	};

	private static final char[] COLOR_CODES = {
		'0', '1', '2', '3', '4', '5', '6', '7',
		'8', '9', 'a', 'b', 'c', 'd', 'e', 'f'
	};

	public static final String[] COLOR_NAMES_RU = {
		"Чёрный", "Тёмно-синий", "Тёмно-зелёный", "Бирюзовый",
		"Тёмно-красный", "Фиолетовый", "Золотой", "Серый",
		"Тёмно-серый", "Синий", "Зелёный", "Голубой",
		"Красный", "Розовый", "Жёлтый", "Белый"
	};

	private LetterFormatting() {
	}

	/**
	 * Immutable per-character visual style.
	 * colorIndex == -1 means default parchment ink; 0..15 maps to COLORS[colorIndex].
	 */
	public record CharStyle(
		int colorIndex,
		boolean bold,
		boolean italic,
		boolean underline,
		boolean strikethrough,
		boolean obfuscated
	) {
		public static final CharStyle DEFAULT = new CharStyle(-1, false, false, false, false, false);

		public boolean isDefault() {
			return this.colorIndex == -1
				&& !this.bold
				&& !this.italic
				&& !this.underline
				&& !this.strikethrough
				&& !this.obfuscated;
		}

		public CharStyle withColor(final int colorIndex) {
			int normalized = (colorIndex >= 0 && colorIndex < COLORS.length) ? colorIndex : -1;
			return new CharStyle(normalized, this.bold, this.italic, this.underline, this.strikethrough, this.obfuscated);
		}

		public CharStyle withBold(final boolean bold) {
			return new CharStyle(this.colorIndex, bold, this.italic, this.underline, this.strikethrough, this.obfuscated);
		}

		public CharStyle withItalic(final boolean italic) {
			return new CharStyle(this.colorIndex, this.bold, italic, this.underline, this.strikethrough, this.obfuscated);
		}

		public CharStyle withUnderline(final boolean underline) {
			return new CharStyle(this.colorIndex, this.bold, this.italic, underline, this.strikethrough, this.obfuscated);
		}

		public CharStyle withStrikethrough(final boolean strikethrough) {
			return new CharStyle(this.colorIndex, this.bold, this.italic, this.underline, strikethrough, this.obfuscated);
		}

		public CharStyle withObfuscated(final boolean obfuscated) {
			return new CharStyle(this.colorIndex, this.bold, this.italic, this.underline, this.strikethrough, obfuscated);
		}

		public Style toMcStyle(final int defaultColorRgb) {
			int rgb = (this.colorIndex >= 0 && this.colorIndex < COLOR_RGB.length)
				? COLOR_RGB[this.colorIndex]
				: defaultColorRgb;
			Style s = Style.EMPTY.withColor(rgb & 0xFFFFFF);
			if (this.bold) {
				s = s.withBold(true);
			}
			if (this.italic) {
				s = s.withItalic(true);
			}
			if (this.underline) {
				s = s.withUnderlined(true);
			}
			if (this.strikethrough) {
				s = s.withStrikethrough(true);
			}
			if (this.obfuscated) {
				s = s.withObfuscated(true);
			}
			return s;
		}
	}

	public record StyledDocument(String plainText, List<CharStyle> styles) {
		public StyledDocument {
			if (plainText == null) {
				plainText = "";
			}
			if (styles == null) {
				styles = List.of();
			}
			if (plainText.length() != styles.size()) {
				throw new IllegalArgumentException("plainText length must match styles length");
			}
		}
	}

	public static int colorIndexFromCode(final char code) {
		char lower = Character.toLowerCase(code);
		if (lower >= '0' && lower <= '9') {
			return lower - '0';
		}
		if (lower >= 'a' && lower <= 'f') {
			return 10 + (lower - 'a');
		}
		return -1;
	}

	public static int getColorRgb(final int colorIndex, final int defaultRgb) {
		if (colorIndex >= 0 && colorIndex < COLOR_RGB.length) {
			return 0xFF000000 | COLOR_RGB[colorIndex];
		}
		return 0xFF000000 | (defaultRgb & 0xFFFFFF);
	}

	/**
	 * Parses a §-formatted string into plain text and a parallel per-character CharStyle list.
	 * Normalizes CRLF/CR to LF and ignores unsupported/dangling § markers.
	 */
	public static StyledDocument parse(final String raw) {
		if (raw == null || raw.isEmpty()) {
			return new StyledDocument("", List.of());
		}
		StringBuilder plain = new StringBuilder(raw.length());
		List<CharStyle> styles = new ArrayList<>(raw.length());
		CharStyle current = CharStyle.DEFAULT;
		int len = raw.length();
		for (int i = 0; i < len; i++) {
			char ch = raw.charAt(i);
			if (ch == '\r') {
				if (i + 1 < len && raw.charAt(i + 1) == '\n') {
					i++;
				}
				plain.append('\n');
				styles.add(current);
				continue;
			}
			if (ch == SECTION && i + 1 < len) {
				char code = Character.toLowerCase(raw.charAt(i + 1));
				int colorIdx = colorIndexFromCode(code);
				if (colorIdx >= 0) {
					// Minecraft color codes reset formatting flags by spec
					current = new CharStyle(colorIdx, false, false, false, false, false);
					i++;
					continue;
				}
				switch (code) {
					case 'k' -> {
						current = current.withObfuscated(true);
						i++;
						continue;
					}
					case 'l' -> {
						current = current.withBold(true);
						i++;
						continue;
					}
					case 'm' -> {
						current = current.withStrikethrough(true);
						i++;
						continue;
					}
					case 'n' -> {
						current = current.withUnderline(true);
						i++;
						continue;
					}
					case 'o' -> {
						current = current.withItalic(true);
						i++;
						continue;
					}
					case 'r' -> {
						current = CharStyle.DEFAULT;
						i++;
						continue;
					}
					default -> {
						// Drop unrecognized § pair cleanly
						i++;
						continue;
					}
				}
			}
			if (ch == SECTION) {
				continue;
			}
			plain.append(ch);
			styles.add(current);
		}
		return new StyledDocument(plain.toString(), styles);
	}

	/**
	 * Encodes plain text + parallel per-character styles into a minimal canonical §-formatted string.
	 * Plain unformatted text emits zero § codes. Returns empty string when plainText is empty.
	 */
	public static String encode(final String plainText, final List<CharStyle> styles) {
		if (plainText == null || plainText.isEmpty()) {
			return "";
		}
		StringBuilder out = new StringBuilder(plainText.length() + 16);
		CharStyle active = CharStyle.DEFAULT;
		int len = plainText.length();
		for (int i = 0; i < len; i++) {
			char ch = plainText.charAt(i);
			CharStyle next = (styles != null && i < styles.size() && styles.get(i) != null)
				? styles.get(i)
				: CharStyle.DEFAULT;
			// Newlines do not consume visual formatting codes, so skip emitting style changes solely for '\n'
			if (ch != '\n' && !next.equals(active)) {
				appendStyleTransition(out, active, next);
				active = next;
			}
			out.append(ch);
		}
		return out.toString();
	}

	private static void appendStyleTransition(final StringBuilder out, final CharStyle from, final CharStyle to) {
		boolean colorChanged = from.colorIndex() != to.colorIndex();
		boolean lostFlag = (from.bold() && !to.bold())
			|| (from.italic() && !to.italic())
			|| (from.underline() && !to.underline())
			|| (from.strikethrough() && !to.strikethrough())
			|| (from.obfuscated() && !to.obfuscated());

		if (to.isDefault()) {
			out.append(SECTION).append('r');
			return;
		}
		boolean flagsReset = false;
		if (colorChanged) {
			if (to.colorIndex() >= 0) {
				out.append(SECTION).append(COLOR_CODES[to.colorIndex()]);
			} else {
				out.append(SECTION).append('r');
			}
			flagsReset = true;
		} else if (lostFlag) {
			if (to.colorIndex() >= 0) {
				out.append(SECTION).append(COLOR_CODES[to.colorIndex()]);
			} else {
				out.append(SECTION).append('r');
			}
			flagsReset = true;
		}
		if (to.bold() && (flagsReset || !from.bold())) {
			out.append(SECTION).append('l');
		}
		if (to.italic() && (flagsReset || !from.italic())) {
			out.append(SECTION).append('o');
		}
		if (to.underline() && (flagsReset || !from.underline())) {
			out.append(SECTION).append('n');
		}
		if (to.strikethrough() && (flagsReset || !from.strikethrough())) {
			out.append(SECTION).append('m');
		}
		if (to.obfuscated() && (flagsReset || !from.obfuscated())) {
			out.append(SECTION).append('k');
		}
	}

	/**
	 * Converts a §-formatted letter string into a styled Component with contiguous runs
	 * for word-wrapped rendering in LetterViewScreen and tooltips.
	 */
	public static MutableComponent toComponent(final String raw, final int defaultColorRgb) {
		StyledDocument doc = parse(raw);
		return toComponent(doc.plainText(), doc.styles(), 0, doc.plainText().length(), defaultColorRgb);
	}

	public static MutableComponent toComponent(
		final String plain,
		final List<CharStyle> styles,
		final int start,
		final int end,
		final int defaultColorRgb
	) {
		MutableComponent root = Component.empty();
		if (plain == null || end <= start) {
			return root;
		}
		int clampedStart = Math.max(0, start);
		int clampedEnd = Math.min(plain.length(), end);
		int runStart = clampedStart;
		CharStyle runStyle = (styles != null && clampedStart < styles.size()) ? styles.get(clampedStart) : CharStyle.DEFAULT;
		for (int i = clampedStart + 1; i <= clampedEnd; i++) {
			CharStyle next = (i < clampedEnd && styles != null && i < styles.size()) ? styles.get(i) : null;
			if (i == clampedEnd || !runStyle.equals(next)) {
				String segment = plain.substring(runStart, i);
				root.append(Component.literal(segment).setStyle(runStyle.toMcStyle(defaultColorRgb)));
				runStart = i;
				if (next != null) {
					runStyle = next;
				}
			}
		}
		return root;
	}

	/**
	 * Clamps a §-formatted letter string on both visible characters and raw wire size
	 * without ever splitting a § code pair.
	 */
	public static String clampLetterText(final String raw, final int maxVisible, final int maxRaw) {
		if (raw == null || raw.isEmpty()) {
			return "";
		}
		StyledDocument doc = parse(raw);
		int visLimit = Math.min(maxVisible, doc.plainText().length());
		String clampedPlain = doc.plainText().substring(0, visLimit);
		List<CharStyle> clampedStyles = doc.styles().subList(0, visLimit);
		String encoded = encode(clampedPlain, clampedStyles);
		if (encoded.length() <= maxRaw) {
			return encoded;
		}
		// Fallback: shrink visible character count so we never split a § code pair
		int lo = 0;
		int hi = visLimit;
		String best = "";
		while (lo <= hi) {
			int mid = (lo + hi) >>> 1;
			String candidate = encode(doc.plainText().substring(0, mid), doc.styles().subList(0, mid));
			if (candidate.length() <= maxRaw) {
				best = candidate;
				lo = mid + 1;
			} else {
				hi = mid - 1;
			}
		}
		return best;
	}
}
