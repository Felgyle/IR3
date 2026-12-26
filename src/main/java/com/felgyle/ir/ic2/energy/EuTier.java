package com.felgyle.ir.ic2.energy;

import net.minecraft.ChatFormatting;

/**
 * Classic IC2 voltage tiers (packet EU/t ceilings).
 */
public enum EuTier {
	ULV(0, 5, "ULV", ChatFormatting.GRAY),
	LV(1, 32, "LV", ChatFormatting.GREEN),
	MV(2, 128, "MV", ChatFormatting.YELLOW),
	HV(3, 512, "HV", ChatFormatting.GOLD),
	EV(4, 2048, "EV", ChatFormatting.RED),
	IV(5, 8192, "IV", ChatFormatting.LIGHT_PURPLE),
	LUV(6, 32768, "LuV", ChatFormatting.AQUA);

	private final int level;
	private final int maxPacket;
	private final String shortName;
	private final ChatFormatting color;

	EuTier(final int level, final int maxPacket, final String shortName, final ChatFormatting color) {
		this.level = level;
		this.maxPacket = maxPacket;
		this.shortName = shortName;
		this.color = color;
	}

	public int level() {
		return this.level;
	}

	public int maxPacket() {
		return this.maxPacket;
	}

	public String shortName() {
		return this.shortName;
	}

	public ChatFormatting color() {
		return this.color;
	}

	public EuTier upgraded(final int extraTiers) {
		return byLevel(this.level + extraTiers);
	}

	public static EuTier byLevel(final int level) {
		EuTier[] all = values();
		int idx = Math.max(0, Math.min(all.length - 1, level));
		return all[idx];
	}

	public static EuTier forPacket(final int packet) {
		for (EuTier tier : values()) {
			if (packet <= tier.maxPacket) {
				return tier;
			}
		}
		return LUV;
	}
}
