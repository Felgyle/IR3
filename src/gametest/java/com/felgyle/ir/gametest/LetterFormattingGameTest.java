package com.felgyle.ir.gametest;

import com.felgyle.ir.mail.LetterFormatting;
import com.felgyle.ir.mail.LetterFormatting.CharStyle;
import com.felgyle.ir.mail.LetterFormatting.StyledDocument;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * Verifies canonical §-code parsing, minimal encoding, style transitions, Component generation,
 * and visible-length clamping for formatted Envelope letters.
 */
public final class LetterFormattingGameTest {
	@GameTest(maxTicks = 10)
	public void letterFormattingRoundTripAndClamping(final GameTestHelper helper) {
		// 1. Plain unformatted text emits zero § codes
		StyledDocument plainDoc = LetterFormatting.parse("Привет, мир!\r\nСтрока 2");
		if (!plainDoc.plainText().equals("Привет, мир!\nСтрока 2")) {
			helper.fail("Expected CRLF normalized to LF, got: " + plainDoc.plainText());
			return;
		}
		String plainEncoded = LetterFormatting.encode(plainDoc.plainText(), plainDoc.styles());
		if (plainEncoded.indexOf(LetterFormatting.SECTION) >= 0 || !plainEncoded.equals(plainDoc.plainText())) {
			helper.fail("Expected zero § codes for plain text, got: " + plainEncoded);
			return;
		}

		// 2. Mixed styles (all 5 flags + color) round-trip cleanly and minimally
		String richRaw = "\u00a7c\u00a7l\u00a7oA\u00a7nB\u00a7mC\u00a7kD\u00a7rE\u00a79F";
		StyledDocument richDoc = LetterFormatting.parse(richRaw);
		if (!richDoc.plainText().equals("ABCDEF")) {
			helper.fail("Expected plain ABCDEF, got: " + richDoc.plainText());
			return;
		}
		if (!richDoc.styles().get(0).equals(new CharStyle(12, true, true, false, false, false))) {
			helper.fail("Expected char A to be red+bold+italic, got: " + richDoc.styles().get(0));
			return;
		}
		if (!richDoc.styles().get(3).equals(new CharStyle(12, true, true, true, true, true))) {
			helper.fail("Expected char D to have all 5 flags in red, got: " + richDoc.styles().get(3));
			return;
		}
		if (!richDoc.styles().get(4).isDefault()) {
			helper.fail("Expected char E after §r to be default style");
			return;
		}
		if (!richDoc.styles().get(5).equals(new CharStyle(9, false, false, false, false, false))) {
			helper.fail("Expected char F to be blue with flags reset, got: " + richDoc.styles().get(5));
			return;
		}
		String reencoded = LetterFormatting.encode(richDoc.plainText(), richDoc.styles());
		StyledDocument reparsed = LetterFormatting.parse(reencoded);
		if (!reparsed.equals(richDoc)) {
			helper.fail("Expected round-trip equality after re-encoding: " + reencoded);
			return;
		}

		// 3. Dropping bold while keeping color emits color code cleanly
		List<CharStyle> dropStyles = new ArrayList<>();
		dropStyles.add(new CharStyle(6, true, false, false, false, false)); // gold bold
		dropStyles.add(new CharStyle(6, false, false, false, false, false)); // gold plain
		String dropEnc = LetterFormatting.encode("XY", dropStyles);
		StyledDocument dropParsed = LetterFormatting.parse(dropEnc);
		if (dropParsed.styles().get(1).colorIndex() != 6 || dropParsed.styles().get(1).bold()) {
			helper.fail("Expected gold non-bold after dropping bold, got: " + dropEnc);
			return;
		}

		// 4. Component preserves color & flags on sibling runs
		Component comp = LetterFormatting.toComponent(richRaw, 0xFF2B2118);
		if (comp.getSiblings().size() != 6) {
			helper.fail("Expected 6 styled sibling runs for ABCDEF, got: " + comp.getSiblings().size());
			return;
		}
		Style styleA = comp.getSiblings().get(0).getStyle();
		if (!styleA.isBold() || !styleA.isItalic() || styleA.getColor() == null || styleA.getColor().getValue() != 0xFF5555) {
			helper.fail("Expected red bold italic style on run A, got: " + styleA);
			return;
		}

		// 5. Empty text encodes to empty string even with non-empty stray styles
		if (!LetterFormatting.encode("", List.of(new CharStyle(1, true, false, false, false, false))).isEmpty()) {
			helper.fail("Expected empty plain text to encode to empty string");
			return;
		}

		// 6. Clamp never splits § pair and enforces visible/raw budgets cleanly
		StringBuilder big = new StringBuilder();
		for (int i = 0; i < 600; i++) {
			big.append(i % 2 == 0 ? "\u00a7c\u00a7l" : "\u00a79").append('a');
		}
		String clamped = LetterFormatting.clampLetterText(big.toString(), 100, 120);
		if (clamped.length() > 120 || clamped.endsWith(String.valueOf(LetterFormatting.SECTION))) {
			helper.fail("Expected safe clamp <= 120 without trailing §, got len=" + clamped.length());
			return;
		}
		if (LetterFormatting.parse(clamped).plainText().length() > 100) {
			helper.fail("Expected visible length <= 100 after clamping");
			return;
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void courierLiveRouteChunkRangeAndIdleState(final GameTestHelper helper) {
		net.minecraft.core.BlockPos origin = new net.minecraft.core.BlockPos(0, 64, 0);
		if (!com.felgyle.ir.mail.MailDeliveryManager.isWithinLiveRouteRange(origin, new net.minecraft.core.BlockPos(64, 64, 0))) {
			helper.fail("Expected 4 chunks (dx=4) to be within live route range");
			return;
		}
		if (!com.felgyle.ir.mail.MailDeliveryManager.isWithinLiveRouteRange(origin, new net.minecraft.core.BlockPos(0, 64, -64))) {
			helper.fail("Expected 4 chunks (dz=-4) to be within live route range");
			return;
		}
		if (com.felgyle.ir.mail.MailDeliveryManager.isWithinLiveRouteRange(origin, new net.minecraft.core.BlockPos(80, 64, 0))) {
			helper.fail("Expected 5 chunks (dx=5) to use fast animation instead of live route");
			return;
		}
		if (com.felgyle.ir.mail.MailDeliveryManager.isWithinLiveRouteRange(origin, new net.minecraft.core.BlockPos(0, 64, 80))) {
			helper.fail("Expected 5 chunks (dz=5) to use fast animation instead of live route");
			return;
		}
		com.felgyle.ir.world.entity.CourierBatEntity bat = com.felgyle.ir.registry.ModEntities.COURIER_BAT.create(
			helper.getLevel(),
			net.minecraft.world.entity.EntitySpawnReason.EVENT
		);
		if (bat == null || bat.isInCourierMission()) {
			helper.fail("Expected newly created CourierBatEntity to start idle (not in mission)");
			return;
		}
		helper.succeed();
	}
}
