package com.felgyle.ir.client;

import com.felgyle.ir.IndustrialReNew;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Registers the "IR в кубе" (IR³) keybinding category in Minecraft Controls so players can rebind mod keys.
 */
public final class ModKeyBindings {
	public static final KeyMapping.Category IR_CATEGORY = KeyMapping.Category.register(IndustrialReNew.id("main"));

	/**
	 * Active in-game without flagging a conflict when sharing a key (e.g. Q with vanilla Drop).
	 */
	private static final KeyMappingContext IN_GAME_NON_CONFLICTING = new KeyMappingContext() {
		@Override
		public boolean isActive(final Minecraft client) {
			return client.gui.screen() == null;
		}

		@Override
		public boolean conflicts(final KeyMappingContext other) {
			return false;
		}
	};

	/**
	 * Active both in-game and in screens without flagging a conflict (e.g. Middle-Click shared with Pick Block).
	 */
	private static final KeyMappingContext ALL_NON_CONFLICTING = new KeyMappingContext() {
		@Override
		public boolean isActive(final Minecraft client) {
			return true;
		}

		@Override
		public boolean conflicts(final KeyMappingContext other) {
			return false;
		}
	};

	public static KeyMapping HOLD_DROP_THROW;
	public static KeyMapping HOLD_DROP_SETTINGS;
	public static KeyMapping PLUSHIE_CAPE_TOGGLE;
	public static KeyMapping TOGGLE_EXPANDED_INVENTORY;
	public static KeyMapping IC2_MODE_SWITCH;
	public static KeyMapping IC2_BOOST;
	public static KeyMapping IC2_NIGHTVISION;

	private ModKeyBindings() {
	}

	public static void initialize() {
		HOLD_DROP_THROW = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(
				"key.ir.hold_drop_throw",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_Q,
				IR_CATEGORY
			),
			IN_GAME_NON_CONFLICTING
		);

		HOLD_DROP_SETTINGS = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(
				"key.ir.hold_drop_settings",
				InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(),
				IR_CATEGORY
			),
			KeyMappingContext.IN_GAME
		);

		PLUSHIE_CAPE_TOGGLE = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(
				"key.ir.plushie_cape_toggle",
				InputConstants.Type.MOUSE,
				InputConstants.MOUSE_BUTTON_MIDDLE,
				IR_CATEGORY
			),
			ALL_NON_CONFLICTING
		);

		TOGGLE_EXPANDED_INVENTORY = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(
				"key.ir.toggle_expanded_inventory",
				InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(),
				IR_CATEGORY
			),
			KeyMappingContext.IN_SCREEN
		);

		IC2_MODE_SWITCH = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(
				"key.ir.ic2_mode_switch",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_M,
				IR_CATEGORY
			),
			KeyMappingContext.IN_GAME
		);

		IC2_BOOST = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(
				"key.ir.ic2_boost",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_LCONTROL,
				IR_CATEGORY
			),
			IN_GAME_NON_CONFLICTING
		);

		IC2_NIGHTVISION = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(
				"key.ir.ic2_nightvision",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_N,
				IR_CATEGORY
			),
			KeyMappingContext.IN_GAME
		);
	}
}
