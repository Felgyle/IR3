package com.felgyle.ir.ic2.menu;

import java.util.List;

/**
 * Data-driven slot & widget layouts for all IC2 Classic Stage 5–8 specialized machines, utilities, and bags.
 * Rendered pixel-perfectly by {@code Ic2GenericMachineScreen} with auto-recessed slots, EU gauge,
 * progress arrow, optional action buttons, and status text.
 */
public enum Ic2PanelLayout {
	AUTO_CRAFTER(
		buildAutoCrafterSlots(),
		true, false, 152, 17, -1, -1,
		null, null
	),
	ENCHANTER(
		List.of(
			new SlotSpec(0, 44, 22, SlotRole.INPUT),
			new SlotSpec(1, 44, 48, SlotRole.INPUT),
			new SlotSpec(2, 116, 35, SlotRole.OUTPUT),
			new SlotSpec(3, 148, 53, SlotRole.BATTERY)
		),
		true, true, 148, 17, 76, 35,
		"gui.ir.ic2.btn.enchant", null
	),
	FISHER(
		buildGridWithBattery(3, 3, 62, 17, 148, 53, SlotRole.OUTPUT),
		true, true, 148, 17, 26, 35,
		null, null
	),
	VILLAGER_O_MAT(
		List.of(
			new SlotSpec(0, 36, 33, SlotRole.INPUT),
			new SlotSpec(1, 108, 33, SlotRole.OUTPUT),
			new SlotSpec(2, 148, 52, SlotRole.BATTERY)
		),
		true, true, 148, 17, 68, 33,
		"gui.ir.ic2.btn.next_trade", null
	),
	URANIUM_ENRICHER(
		List.of(
			new SlotSpec(0, 44, 22, SlotRole.INPUT),
			new SlotSpec(1, 44, 48, SlotRole.INPUT),
			new SlotSpec(2, 116, 35, SlotRole.OUTPUT),
			new SlotSpec(3, 148, 53, SlotRole.BATTERY)
		),
		true, true, 148, 17, 76, 35,
		null, null
	),
	ROCKET_MINER(
		buildGridWithBattery(6, 3, 12, 17, 148, 53, SlotRole.OUTPUT),
		true, false, 148, 17, -1, -1,
		null, null
	),
	CROP_HARVESTER(
		buildGridWithBattery(5, 3, 16, 17, 148, 53, SlotRole.OUTPUT),
		true, false, 148, 17, -1, -1,
		null, null
	),
	CROP_LIBRARY(
		buildCropLibrarySlots(),
		true, false, 148, 17, -1, -1,
		"gui.ir.ic2.btn.clone_seed", null
	),
	CHARGING_BENCH(
		buildGridOnly(5, 3, 16, 17, SlotRole.BATTERY),
		true, false, 148, 17, -1, -1,
		null, null
	),
	BATTERY_STATION(
		buildGridOnly(5, 3, 16, 17, SlotRole.BATTERY),
		true, false, 148, 17, -1, -1,
		null, null
	),
	STEAM_REACTOR(
		List.of(
			new SlotSpec(0, 44, 22, SlotRole.INPUT),
			new SlotSpec(1, 44, 48, SlotRole.INPUT),
			new SlotSpec(2, 116, 35, SlotRole.OUTPUT),
			new SlotSpec(3, 148, 53, SlotRole.BATTERY)
		),
		true, true, 148, 17, 76, 35,
		null, null
	),
	STEAM_TURBINE(
		List.of(
			new SlotSpec(0, 56, 35, SlotRole.INPUT),
			new SlotSpec(1, 116, 35, SlotRole.BATTERY)
		),
		true, true, 148, 17, 82, 35,
		null, null
	),
	PLASMAFIER(
		List.of(
			new SlotSpec(0, 44, 22, SlotRole.INPUT),
			new SlotSpec(1, 44, 48, SlotRole.INPUT),
			new SlotSpec(2, 116, 35, SlotRole.OUTPUT),
			new SlotSpec(3, 148, 53, SlotRole.BATTERY)
		),
		true, true, 148, 17, 76, 35,
		null, null
	),
	FUSION_REACTOR(
		List.of(
			new SlotSpec(0, 44, 22, SlotRole.INPUT),
			new SlotSpec(1, 44, 48, SlotRole.INPUT),
			new SlotSpec(2, 116, 35, SlotRole.OUTPUT),
			new SlotSpec(3, 148, 53, SlotRole.BATTERY)
		),
		true, true, 148, 17, 76, 35,
		null, null
	),
	ENERGY_O_MAT(
		List.of(
			new SlotSpec(0, 44, 35, SlotRole.INPUT),
			new SlotSpec(1, 116, 35, SlotRole.OUTPUT),
			new SlotSpec(2, 148, 53, SlotRole.BATTERY)
		),
		true, false, 148, 17, -1, -1,
		"gui.ir.ic2.btn.cycle_price", null
	),
	FLUID_O_MAT(
		List.of(
			new SlotSpec(0, 40, 22, SlotRole.INPUT),
			new SlotSpec(1, 40, 46, SlotRole.INPUT),
			new SlotSpec(2, 108, 22, SlotRole.OUTPUT),
			new SlotSpec(3, 108, 46, SlotRole.OUTPUT)
		),
		false, false, -1, -1, -1, -1,
		"gui.ir.ic2.btn.cycle_fluid", null
	),
	PERSONAL_TANK(
		List.of(
			new SlotSpec(0, 44, 22, SlotRole.INPUT),
			new SlotSpec(1, 44, 48, SlotRole.OUTPUT),
			new SlotSpec(2, 116, 35, SlotRole.INPUT)
		),
		false, true, -1, -1, 76, 35,
		null, null
	),
	TELEPORTER_HUB(
		buildGridWithBattery(3, 3, 16, 17, 148, 53, SlotRole.INPUT),
		true, false, 148, 17, -1, -1,
		"gui.ir.ic2.btn.next_target", "gui.ir.ic2.btn.teleport"
	),
	ARMOR_CONFIGURATOR(
		buildArmorConfiguratorSlots(),
		false, false, -1, -1, -1, -1,
		null, null
	),
	INDUSTRIAL_WORKTABLE(
		buildWorktableSlots(),
		false, false, -1, -1, -1, -1,
		"gui.ir.ic2.btn.craft_once", null
	),
	TOOLBOX(
		buildRowSlots(9, 8, 35, SlotRole.INPUT),
		false, false, -1, -1, -1, -1,
		null, null
	),
	TUBE_FILTER(
		buildRowSlots(9, 8, 35, SlotRole.INPUT),
		false, false, -1, -1, -1, -1,
		"gui.ir.ic2.btn.cycle_mode", null
	);

	public enum SlotRole {
		INPUT,
		OUTPUT,
		BATTERY,
		ARMOR,
		MODULE
	}

	public record SlotSpec(int index, int x, int y, SlotRole role) {
	}

	private final List<SlotSpec> slots;
	private final boolean hasEnergyBar;
	private final boolean hasProgressBar;
	private final int energyX;
	private final int energyY;
	private final int progressX;
	private final int progressY;
	private final String button1Key;
	private final String button2Key;

	Ic2PanelLayout(
		final List<SlotSpec> slots,
		final boolean hasEnergyBar,
		final boolean hasProgressBar,
		final int energyX,
		final int energyY,
		final int progressX,
		final int progressY,
		final String button1Key,
		final String button2Key
	) {
		this.slots = slots;
		this.hasEnergyBar = hasEnergyBar;
		this.hasProgressBar = hasProgressBar;
		this.energyX = energyX;
		this.energyY = energyY;
		this.progressX = progressX;
		this.progressY = progressY;
		this.button1Key = button1Key;
		this.button2Key = button2Key;
	}

	public List<SlotSpec> slots() {
		return this.slots;
	}

	public int containerSize() {
		return this.slots.size();
	}

	public boolean hasEnergyBar() {
		return this.hasEnergyBar;
	}

	public boolean hasProgressBar() {
		return this.hasProgressBar;
	}

	public int energyX() {
		return this.energyX;
	}

	public int energyY() {
		return this.energyY;
	}

	public int progressX() {
		return this.progressX;
	}

	public int progressY() {
		return this.progressY;
	}

	public String button1Key() {
		return this.button1Key;
	}

	public String button2Key() {
		return this.button2Key;
	}

	private static List<SlotSpec> buildAutoCrafterSlots() {
		java.util.ArrayList<SlotSpec> list = new java.util.ArrayList<>();
		// 0..8: 3x3 crafting pattern
		int idx = 0;
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 3; c++) {
				list.add(new SlotSpec(idx++, 8 + c * 18, 17 + r * 18, SlotRole.INPUT));
			}
		}
		// 9..17: 3x3 ingredient supply buffer
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 3; c++) {
				list.add(new SlotSpec(idx++, 70 + c * 18, 17 + r * 18, SlotRole.INPUT));
			}
		}
		// 18: crafted output (clear of buffer & EU bar!)
		list.add(new SlotSpec(idx++, 131, 35, SlotRole.OUTPUT));
		// 19: battery slot (directly below EU bar at 152,17..49)
		list.add(new SlotSpec(idx, 152, 53, SlotRole.BATTERY));
		return List.copyOf(list);
	}

	private static List<SlotSpec> buildGridWithBattery(
		final int cols, final int rows, final int x0, final int y0, final int bx, final int by, final SlotRole role
	) {
		java.util.ArrayList<SlotSpec> list = new java.util.ArrayList<>();
		int idx = 0;
		for (int r = 0; r < rows; r++) {
			for (int c = 0; c < cols; c++) {
				list.add(new SlotSpec(idx++, x0 + c * 18, y0 + r * 18, role));
			}
		}
		list.add(new SlotSpec(idx, bx, by, SlotRole.BATTERY));
		return List.copyOf(list);
	}

	private static List<SlotSpec> buildGridOnly(final int cols, final int rows, final int x0, final int y0, final SlotRole role) {
		java.util.ArrayList<SlotSpec> list = new java.util.ArrayList<>();
		int idx = 0;
		for (int r = 0; r < rows; r++) {
			for (int c = 0; c < cols; c++) {
				list.add(new SlotSpec(idx++, x0 + c * 18, y0 + r * 18, role));
			}
		}
		return List.copyOf(list);
	}

	private static List<SlotSpec> buildRowSlots(final int cols, final int x0, final int y0, final SlotRole role) {
		java.util.ArrayList<SlotSpec> list = new java.util.ArrayList<>();
		for (int c = 0; c < cols; c++) {
			list.add(new SlotSpec(c, x0 + c * 18, y0, role));
		}
		return List.copyOf(list);
	}

	private static List<SlotSpec> buildCropLibrarySlots() {
		java.util.ArrayList<SlotSpec> list = new java.util.ArrayList<>();
		// 0: input seed bag to deposit
		list.add(new SlotSpec(0, 12, 20, SlotRole.INPUT));
		// 1: cloned best seed bag output
		list.add(new SlotSpec(1, 12, 50, SlotRole.OUTPUT));
		// 2..16: 15 stored vault slots (5x3)
		int idx = 2;
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 5; c++) {
				list.add(new SlotSpec(idx++, 44 + c * 18, 17 + r * 18, SlotRole.INPUT));
			}
		}
		// 17: battery
		list.add(new SlotSpec(idx, 148, 53, SlotRole.BATTERY));
		return List.copyOf(list);
	}

	private static List<SlotSpec> buildArmorConfiguratorSlots() {
		java.util.ArrayList<SlotSpec> list = new java.util.ArrayList<>();
		// 0: Electric Armor piece
		list.add(new SlotSpec(0, 32, 35, SlotRole.ARMOR));
		// 1..6: 6 Removable Armor Module slots (3x2)
		int idx = 1;
		for (int r = 0; r < 2; r++) {
			for (int c = 0; c < 3; c++) {
				list.add(new SlotSpec(idx++, 80 + c * 18, 26 + r * 18, SlotRole.MODULE));
			}
		}
		return List.copyOf(list);
	}

	private static List<SlotSpec> buildWorktableSlots() {
		java.util.ArrayList<SlotSpec> list = new java.util.ArrayList<>();
		int idx = 0;
		// 0..8: 3x3 persistent crafting grid
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 3; c++) {
				list.add(new SlotSpec(idx++, 8 + c * 18, 17 + r * 18, SlotRole.INPUT));
			}
		}
		// 9: output
		list.add(new SlotSpec(idx++, 70, 35, SlotRole.OUTPUT));
		// 10..18: 9 storage buffer slots (3x3)
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 3; c++) {
				list.add(new SlotSpec(idx++, 108 + c * 18, 17 + r * 18, SlotRole.INPUT));
			}
		}
		return List.copyOf(list);
	}
}
