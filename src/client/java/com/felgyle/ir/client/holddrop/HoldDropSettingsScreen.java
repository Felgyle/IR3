package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.Rules;
import com.felgyle.ir.holddrop.Settings;
import com.felgyle.ir.holddrop.View;
import com.felgyle.ir.holddrop.mc.Loader;
import com.felgyle.ir.holddrop.mc.Net;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Wide, scrollable in-game settings screen for Hold Drop to Throw KKP (client choices + world/server rules),
 * reachable via the rebindable hotkey under Controls -> "IR в кубе" (IR³).
 */
public final class HoldDropSettingsScreen extends Screen {
	private static final int HEADER_HEIGHT = 28;
	private static final int FOOTER_HEIGHT = 34;
	private static final int BTN_HEIGHT = 20;
	private static final int ROW_SPACING = 24;
	private static final int SECTION_HEIGHT = 18;
	private static final int SCROLLBAR_WIDTH = 6;
	private static final int SCROLL_STEP = 24;

	private final @Nullable Screen parent;
	private final List<ScrollWidgetEntry> scrollWidgets = new ArrayList<>();
	private final List<SectionHeader> sectionHeaders = new ArrayList<>();
	private Button doneButton;

	private int listTop;
	private int listBottom;
	private int listLeft;
	private int listWidth;
	private int contentHeight;
	private double scrollAmount;
	private boolean draggingScrollbar;

	public HoldDropSettingsScreen(final @Nullable Screen parent) {
		super(Component.translatable("holddrop.page.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.scrollWidgets.clear();
		this.sectionHeaders.clear();

		Settings s = Loader.clientSettings();
		this.listTop = HEADER_HEIGHT;
		this.listBottom = Math.max(this.listTop + 40, this.height - FOOTER_HEIGHT);
		this.listWidth = Math.max(200, Math.min(this.width - 36, 360));
		this.listLeft = (this.width - this.listWidth) / 2;

		int y = 6;
		if (s != null) {
			y = addSectionHeader(y, Component.translatable("holddrop.settings.client_section"));
			y = addScrollWidget(
				y,
				CycleButton.onOffBuilder(s.enabled)
					.create(this.listLeft, 0, this.listWidth, BTN_HEIGHT, Component.translatable("holddrop.sec.throw"), (btn, val) -> {
						s.enabled = val;
						s.save();
					}),
				"holddrop.card.description"
			);
			y = addScrollWidget(
				y,
				CycleButton.<Integer>builder(
						v -> Component.translatable(v == 0 ? "holddrop.meter.off" : (v == 1 ? "holddrop.meter.arc" : "holddrop.meter.circle")),
						s.meter
					)
					.withValues(0, 1, 2)
					.create(this.listLeft, 0, this.listWidth, BTN_HEIGHT, Component.translatable("holddrop.row.meter"), (btn, val) -> {
						s.meter = val;
						s.save();
					}),
				"holddrop.row.meter.desc"
			);
			y = addScrollWidget(
				y,
				CycleButton.onOffBuilder(s.rightClick)
					.create(this.listLeft, 0, this.listWidth, BTN_HEIGHT, Component.translatable("holddrop.row.rightclick"), (btn, val) -> {
						s.rightClick = val;
						s.save();
					}),
				"holddrop.row.rightclick.desc"
			);
			y = addScrollWidget(
				y,
				CycleButton.onOffBuilder(s.rightClickWeapons)
					.create(this.listLeft, 0, this.listWidth, BTN_HEIGHT, Component.translatable("holddrop.row.rightweapons"), (btn, val) -> {
						s.rightClickWeapons = val;
						s.save();
					}),
				"holddrop.row.rightweapons.desc"
			);
			y = addScrollWidget(
				y,
				CycleButton.onOffBuilder(s.animation)
					.create(this.listLeft, 0, this.listWidth, BTN_HEIGHT, Component.translatable("holddrop.row.animation"), (btn, val) -> {
						s.animation = val;
						s.save();
					}),
				"holddrop.row.animation.desc"
			);
			y = addScrollWidget(
				y,
				CycleButton.<Integer>builder(
						v -> Component.translatable(v == 0 ? "holddrop.fp.auto" : (v == 1 ? "holddrop.fp.on" : "holddrop.fp.off")),
						s.fpHands
					)
					.withValues(0, 1, 2)
					.create(this.listLeft, 0, this.listWidth, BTN_HEIGHT, Component.translatable("holddrop.row.fphands"), (btn, val) -> {
						s.fpHands = val;
						s.save();
					}),
				"holddrop.row.fphands.desc"
			);
			y = addScrollWidget(
				y,
				CycleButton.onOffBuilder(s.tridentUse)
					.create(this.listLeft, 0, this.listWidth, BTN_HEIGHT, Component.translatable("holddrop.row.tridentuse"), (btn, val) -> {
						s.tridentUse = val;
						s.save();
					}),
				"holddrop.row.tridentuse.desc"
			);

			y += 8;
			y = addSectionHeader(y, Component.translatable("holddrop.settings.server_section"));
			boolean canEdit = View.serverHasIt && View.mayChange;
			y = addRuleToggle(y, "creativeKeepThrown", "holddrop.row.creativekeep", "holddrop.row.creativekeep.desc", canEdit);
			y = addRuleToggle(y, "aimGuide", "holddrop.row.guide", "holddrop.row.guide.desc", canEdit);
			y = addRuleToggle(y, "placeBlocks", "holddrop.row.blocks", "holddrop.row.blocks.desc", canEdit);
			y = addRuleToggle(y, "hatchEggs", "holddrop.row.eggs", "holddrop.row.eggs.desc", canEdit);
			y = addRuleToggle(y, "pourWater", "holddrop.row.water", "holddrop.row.water.desc", canEdit);
			y = addRuleToggle(y, "pourLava", "holddrop.row.lava", "holddrop.row.lava.desc", canEdit);
			y = addRuleToggle(y, "litTnt", "holddrop.row.littnt", "holddrop.row.littnt.desc", canEdit);
			y = addRuleToggle(y, "tntBreaksBlocks", "holddrop.row.tntbreak", "holddrop.row.tntbreak.desc", canEdit);
			y = addRuleToggle(y, "tntBlastInHand", "holddrop.row.tnthand", "holddrop.row.tnthand.desc", canEdit);
			y = addRuleToggle(y, "enchantEffects", "holddrop.row.enchant", "holddrop.row.enchant.desc", canEdit);
			y = addRuleToggle(y, "anvilThrowEnchants", "holddrop.row.anvil", "holddrop.row.anvil.desc", canEdit);
			y = addRuleToggle(y, "longWeaponFlight", "holddrop.row.long", "holddrop.row.long.desc", canEdit);
			y = addRuleToggle(y, "twoHandHeavy", "holddrop.gate.heavy.rule", "holddrop.gate.heavy.rule.desc", canEdit);
			y = addRuleToggle(y, "headHits", "holddrop.row.headhits", "holddrop.row.headhits.desc", canEdit);
			y = addRuleToggle(y, "lasso", "holddrop.row.lasso", "holddrop.row.lasso.desc", canEdit);
			y = addRuleToggle(y, "feedAnimals", "holddrop.row.feed", "holddrop.row.feed.desc", canEdit);
			y = addRuleToggle(y, "catchThrows", "holddrop.row.catch", "holddrop.row.catch.desc", canEdit);
			y = addRuleToggle(y, "giveToPlayers", "holddrop.row.give", "holddrop.row.give.desc", canEdit);
			y = addRuleToggle(y, "hurtPlayers", "holddrop.row.pvp", "holddrop.row.pvp.desc", canEdit);
			y = addRuleToggle(y, "ownerOnly", "holddrop.row.owner", "holddrop.row.owner.desc", canEdit);
			y = addRuleToggle(y, "slowCharge", "holddrop.row.slow", "holddrop.row.slow.desc", canEdit);
			y = addRuleToggle(y, "drinkBreak", "holddrop.row.drink", "holddrop.row.drink.desc", canEdit);
			y = addRuleToggle(y, "fireCharge", "holddrop.row.fire", "holddrop.row.fire.desc", canEdit);
			y = addRuleToggle(y, "brickBreak", "holddrop.row.brickbreak", "holddrop.row.brickbreak.desc", canEdit);
			y = addRuleToggle(y, "endless", "holddrop.row.endless", "holddrop.row.endless.desc", canEdit);
		}

		this.contentHeight = y + 4;
		this.scrollAmount = clampScroll(this.scrollAmount);
		this.updateWidgetPositions();

		this.doneButton = this.addRenderableWidget(
			Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
				.bounds(this.width / 2 - 100, this.height - 27, 200, 20)
				.build()
		);
	}

	private int addSectionHeader(final int y, final Component title) {
		this.sectionHeaders.add(new SectionHeader(y, title));
		return y + SECTION_HEIGHT;
	}

	private int addScrollWidget(final int y, final AbstractWidget widget, final @Nullable String tooltipKey) {
		if (tooltipKey != null) {
			widget.setTooltip(Tooltip.create(Component.translatable(tooltipKey)));
		}
		this.scrollWidgets.add(new ScrollWidgetEntry(y, widget));
		return y + ROW_SPACING;
	}

	private int addRuleToggle(
		final int y,
		final String ruleKey,
		final String labelKey,
		final String descKey,
		final boolean active
	) {
		CycleButton<Boolean> btn = CycleButton.onOffBuilder(View.rule(ruleKey) != 0)
			.create(this.listLeft, 0, this.listWidth, BTN_HEIGHT, Component.translatable(labelKey), (button, val) -> {
				int intVal = val ? 1 : 0;
				int at = Rules.KEYS.indexOf(ruleKey);
				int[] now = View.rules;
				if (now != null && at >= 0 && at < now.length) {
					int[] copy = now.clone();
					copy[at] = intVal;
					View.rules = copy;
				}
				Net.setRule(ruleKey, intVal);
			});
		btn.active = active;
		return addScrollWidget(y, btn, descKey);
	}

	private int maxScroll() {
		return Math.max(0, this.contentHeight - (this.listBottom - this.listTop));
	}

	private double clampScroll(final double value) {
		return Mth.clamp(value, 0.0, this.maxScroll());
	}

	private void setScrollAmount(final double value) {
		this.scrollAmount = clampScroll(value);
		this.updateWidgetPositions();
	}

	private void updateWidgetPositions() {
		int offset = (int) Math.round(this.scrollAmount);
		for (ScrollWidgetEntry entry : this.scrollWidgets) {
			entry.widget.setY(this.listTop + entry.baseY - offset);
		}
	}

	private int scrollbarX() {
		return Math.min(this.width - SCROLLBAR_WIDTH - 4, this.listLeft + this.listWidth + 8);
	}

	private int thumbHeight() {
		int viewH = this.listBottom - this.listTop;
		if (this.contentHeight <= viewH) {
			return viewH;
		}
		return Mth.clamp((int) ((long) viewH * viewH / this.contentHeight), 24, viewH);
	}

	private int thumbTop() {
		int max = this.maxScroll();
		if (max <= 0) {
			return this.listTop;
		}
		int viewH = this.listBottom - this.listTop;
		int thumbH = thumbHeight();
		return this.listTop + (int) Math.round((this.scrollAmount / max) * (viewH - thumbH));
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		// Subtle scroll container backdrop + separators
		graphics.fill(0, this.listTop, this.width, this.listBottom, 0x55000000);
		graphics.fill(0, this.listTop, this.width, this.listTop + 1, 0x99FFFFFF);
		graphics.fill(0, this.listBottom - 1, this.width, this.listBottom, 0x99FFFFFF);

		graphics.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);

		int offset = (int) Math.round(this.scrollAmount);
		boolean inList = mouseY >= this.listTop && mouseY < this.listBottom;
		int clippedMouseX = inList ? mouseX : -1000;
		int clippedMouseY = inList ? mouseY : -1000;

		graphics.enableScissor(0, this.listTop + 1, this.width, this.listBottom - 1);
		for (SectionHeader header : this.sectionHeaders) {
			int hy = this.listTop + header.baseY - offset + 4;
			if (hy + 12 >= this.listTop && hy <= this.listBottom) {
				graphics.centeredText(this.font, header.title, this.width / 2, hy, 0xFFFFD866);
			}
		}
		for (ScrollWidgetEntry entry : this.scrollWidgets) {
			AbstractWidget w = entry.widget;
			if (w.getY() + w.getHeight() >= this.listTop && w.getY() <= this.listBottom) {
				w.extractRenderState(graphics, clippedMouseX, clippedMouseY, partialTick);
			}
		}
		graphics.disableScissor();

		if (this.maxScroll() > 0) {
			int sbX = scrollbarX();
			int tTop = thumbTop();
			int tH = thumbHeight();
			graphics.fill(sbX, this.listTop + 2, sbX + SCROLLBAR_WIDTH, this.listBottom - 2, 0x80000000);
			graphics.fill(sbX, tTop, sbX + SCROLLBAR_WIDTH, tTop + tH, 0xFF808080);
			graphics.fill(sbX, tTop, sbX + SCROLLBAR_WIDTH - 1, tTop + tH - 1, 0xFFC0C0C0);
		}
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (this.maxScroll() > 0) {
			this.setScrollAmount(this.scrollAmount - scrollY * SCROLL_STEP);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.maxScroll() > 0) {
			int sbX = scrollbarX();
			if (event.x() >= sbX - 2 && event.x() <= sbX + SCROLLBAR_WIDTH + 2
				&& event.y() >= this.listTop && event.y() <= this.listBottom) {
				this.draggingScrollbar = true;
				updateScrollFromMouse(event.y());
				return true;
			}
		}
		if (event.y() >= this.listTop && event.y() < this.listBottom) {
			for (ScrollWidgetEntry entry : this.scrollWidgets) {
				AbstractWidget w = entry.widget;
				if (w.getY() + w.getHeight() > this.listTop && w.getY() < this.listBottom && w.mouseClicked(event, doubleClick)) {
					this.setFocused(w);
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dragX, final double dragY) {
		if (this.draggingScrollbar && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			updateScrollFromMouse(event.y());
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		if (this.draggingScrollbar && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			this.draggingScrollbar = false;
			return true;
		}
		return super.mouseReleased(event);
	}

	private void updateScrollFromMouse(final double mouseY) {
		int viewH = this.listBottom - this.listTop;
		int thumbH = thumbHeight();
		int track = Math.max(1, viewH - thumbH);
		double fraction = Mth.clamp((mouseY - this.listTop - thumbH / 2.0) / track, 0.0, 1.0);
		this.setScrollAmount(fraction * this.maxScroll());
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.key() == InputConstants.KEY_DOWN) {
			this.setScrollAmount(this.scrollAmount + SCROLL_STEP);
			return true;
		}
		if (event.key() == InputConstants.KEY_UP) {
			this.setScrollAmount(this.scrollAmount - SCROLL_STEP);
			return true;
		}
		if (event.key() == InputConstants.KEY_PAGEDOWN) {
			this.setScrollAmount(this.scrollAmount + Math.max(SCROLL_STEP, (this.listBottom - this.listTop) - SCROLL_STEP));
			return true;
		}
		if (event.key() == InputConstants.KEY_PAGEUP) {
			this.setScrollAmount(this.scrollAmount - Math.max(SCROLL_STEP, (this.listBottom - this.listTop) - SCROLL_STEP));
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}

	private record ScrollWidgetEntry(int baseY, AbstractWidget widget) {
	}

	private record SectionHeader(int baseY, Component title) {
	}
}
