package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.Rules;
import com.felgyle.ir.holddrop.Settings;
import com.felgyle.ir.holddrop.View;
import com.felgyle.ir.holddrop.mc.Loader;
import com.felgyle.ir.holddrop.mc.Net;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Clean in-game settings screen for Hold Drop to Throw KKP (client preferences + quick server rules),
 * reachable via the rebindable hotkey under Controls -> "IR в кубе" (IR³).
 */
public final class HoldDropSettingsScreen extends Screen {
	private final @Nullable Screen parent;

	public HoldDropSettingsScreen(final @Nullable Screen parent) {
		super(Component.translatable("holddrop.page.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		Settings s = Loader.clientSettings();
		if (s == null) {
			return;
		}
		int colW = 152;
		int gap = 8;
		int leftX = this.width / 2 - colW - gap / 2;
		int rightX = this.width / 2 + gap / 2;
		int y = 32;
		int rowH = 24;

		// Left column: Client choices
		this.addRenderableWidget(CycleButton.onOffBuilder(s.enabled)
			.create(leftX, y, colW, 20, Component.translatable("holddrop.sec.throw"), (btn, val) -> {
				s.enabled = val;
				s.save();
			}));
		this.addRenderableWidget(CycleButton.<Integer>builder(
				v -> Component.translatable(v == 0 ? "holddrop.meter.off" : (v == 1 ? "holddrop.meter.arc" : "holddrop.meter.circle")),
				s.meter
			)
			.withValues(0, 1, 2)
			.create(leftX, y + rowH, colW, 20, Component.translatable("holddrop.row.meter"), (btn, val) -> {
				s.meter = val;
				s.save();
			}));
		this.addRenderableWidget(CycleButton.onOffBuilder(s.rightClick)
			.create(leftX, y + rowH * 2, colW, 20, Component.translatable("holddrop.row.rightclick"), (btn, val) -> {
				s.rightClick = val;
				s.save();
			}));
		this.addRenderableWidget(CycleButton.onOffBuilder(s.rightClickWeapons)
			.create(leftX, y + rowH * 3, colW, 20, Component.translatable("holddrop.row.rightweapons"), (btn, val) -> {
				s.rightClickWeapons = val;
				s.save();
			}));
		this.addRenderableWidget(CycleButton.onOffBuilder(s.animation)
			.create(leftX, y + rowH * 4, colW, 20, Component.translatable("holddrop.row.animation"), (btn, val) -> {
				s.animation = val;
				s.save();
			}));
		this.addRenderableWidget(CycleButton.<Integer>builder(
				v -> Component.translatable(v == 0 ? "holddrop.fp.auto" : (v == 1 ? "holddrop.fp.on" : "holddrop.fp.off")),
				s.fpHands
			)
			.withValues(0, 1, 2)
			.create(leftX, y + rowH * 5, colW, 20, Component.translatable("holddrop.row.fphands"), (btn, val) -> {
				s.fpHands = val;
				s.save();
			}));
		this.addRenderableWidget(CycleButton.onOffBuilder(s.tridentUse)
			.create(leftX, y + rowH * 6, colW, 20, Component.translatable("holddrop.row.tridentuse"), (btn, val) -> {
				s.tridentUse = val;
				s.save();
			}));

		// Right column: Key World/Server rules (editable by singleplayer owner / operators)
		boolean canEdit = View.serverHasIt && View.mayChange;
		addRuleToggle(rightX, y, colW, "aimGuide", "holddrop.row.guide", canEdit);
		addRuleToggle(rightX, y + rowH, colW, "placeBlocks", "holddrop.row.blocks", canEdit);
		addRuleToggle(rightX, y + rowH * 2, colW, "pourWater", "holddrop.row.water", canEdit);
		addRuleToggle(rightX, y + rowH * 3, colW, "pourLava", "holddrop.row.lava", canEdit);
		addRuleToggle(rightX, y + rowH * 4, colW, "litTnt", "holddrop.row.littnt", canEdit);
		addRuleToggle(rightX, y + rowH * 5, colW, "anvilThrowEnchants", "holddrop.row.anvil", canEdit);
		addRuleToggle(rightX, y + rowH * 6, colW, "twoHandHeavy", "holddrop.gate.heavy.rule", canEdit);

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
			.bounds(this.width / 2 - 100, this.height - 28, 200, 20)
			.build());
	}

	private void addRuleToggle(final int x, final int y, final int width, final String ruleKey, final String labelKey, final boolean active) {
		CycleButton<Boolean> btn = CycleButton.onOffBuilder(View.rule(ruleKey) != 0)
			.create(x, y, width, 20, Component.translatable(labelKey), (button, val) -> {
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
		this.addRenderableWidget(btn);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}
}
