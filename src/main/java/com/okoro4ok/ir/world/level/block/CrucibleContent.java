package com.okoro4ok.ir.world.level.block;

import net.minecraft.util.StringRepresentable;

/**
 * Liquid / slag state of the Crucible.
 * Transitions from fresh vanilla lava through 5 progressively darker slag stages as ingots are smelted,
 * locking further smelting at 32+ smelted ingots until dumped and refilled with fresh lava.
 */
public enum CrucibleContent implements StringRepresentable {
	EMPTY("empty", 0, 0xFFFFFFFF, false, false),
	LAVA("lava", 15, 0xFFFFFFFF, true, false),
	SLAG_1("slag_1", 14, 0xFFFFFFFF, true, true),
	SLAG_2("slag_2", 12, 0xFFCCCCCC, true, true),
	SLAG_3("slag_3", 9, 0xFF9C9690, true, true),
	SLAG_4("slag_4", 6, 0xFF6E6864, true, true),
	SLAG_5("slag_5", 2, 0xFF423D3A, false, true);

	public static final int MAX_SMELTED_INGOTS = 32;

	private final String serializedName;
	private final int lightLevel;
	private final int tintColor;
	private final boolean canSmelt;
	private final boolean isSlag;

	CrucibleContent(
		final String serializedName,
		final int lightLevel,
		final int tintColor,
		final boolean canSmelt,
		final boolean isSlag
	) {
		this.serializedName = serializedName;
		this.lightLevel = lightLevel;
		this.tintColor = tintColor;
		this.canSmelt = canSmelt;
		this.isSlag = isSlag;
	}

	@Override
	public String getSerializedName() {
		return this.serializedName;
	}

	public int lightLevel() {
		return this.lightLevel;
	}

	public int tintColor() {
		return this.tintColor;
	}

	public boolean canSmelt() {
		return this.canSmelt;
	}

	public boolean isSlag() {
		return this.isSlag;
	}

	public boolean hasLiquid() {
		return this != EMPTY;
	}

	/**
	 * True after 4+ smelted ingots (SLAG_2..SLAG_5): touching the liquid inflicts Nausea.
	 */
	public boolean appliesNausea() {
		return this == SLAG_2 || this == SLAG_3 || this == SLAG_4 || this == SLAG_5;
	}

	/**
	 * True after 16+ smelted ingots (SLAG_4..SLAG_5): touching the liquid also inflicts Poison.
	 */
	public boolean appliesPoison() {
		return this == SLAG_4 || this == SLAG_5;
	}

	public static CrucibleContent forSmeltedCount(final int smeltedIngots) {
		if (smeltedIngots <= 0) {
			return LAVA;
		}
		if (smeltedIngots < 4) {
			return SLAG_1;
		}
		if (smeltedIngots < 8) {
			return SLAG_2;
		}
		if (smeltedIngots < 16) {
			return SLAG_3;
		}
		if (smeltedIngots < MAX_SMELTED_INGOTS) {
			return SLAG_4;
		}
		return SLAG_5;
	}
}
