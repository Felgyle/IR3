package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.energy.EuTier;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 cable specifications: max EU packet, loss per block, visual thickness (pixels),
 * insulation state, and special detector/splitter behavior.
 */
public enum CableType {
	TIN("tin_cable", EuTier.ULV.maxPacket(), 0.025D, 4, true, Special.NONE),
	COPPER_UNINSULATED("copper_cable", EuTier.LV.maxPacket(), 0.3D, 4, false, Special.NONE),
	COPPER_INSULATED("insulated_copper_cable", EuTier.LV.maxPacket(), 0.2D, 6, true, Special.NONE),
	GOLD_UNINSULATED("gold_cable", EuTier.MV.maxPacket(), 0.5D, 4, false, Special.NONE),
	GOLD_INSULATED_1X("insulated_gold_cable", EuTier.MV.maxPacket(), 0.45D, 6, false, Special.NONE),
	GOLD_INSULATED_2X("double_insulated_gold_cable", EuTier.MV.maxPacket(), 0.4D, 8, true, Special.NONE),
	HV_UNINSULATED("hv_cable", EuTier.HV.maxPacket(), 1.0D, 6, false, Special.NONE),
	HV_INSULATED_1X("insulated_hv_cable", EuTier.HV.maxPacket(), 0.9D, 8, false, Special.NONE),
	HV_INSULATED_3X("triple_insulated_hv_cable", EuTier.HV.maxPacket(), 0.8D, 10, true, Special.NONE),
	GLASS_FIBRE("glass_fibre_cable", EuTier.EV.maxPacket(), 0.025D, 6, true, Special.NONE),
	DETECTOR("detector_cable", EuTier.HV.maxPacket(), 0.5D, 8, true, Special.DETECTOR),
	SPLITTER("splitter_cable", EuTier.HV.maxPacket(), 0.5D, 8, true, Special.SPLITTER),
	SUPER_CONDUCTOR("super_conductor_cable", EuTier.LUV.maxPacket(), 0.0D, 8, true, Special.NONE),
	PLASMA_CABLE("plasma_cable", EuTier.LUV.maxPacket(), 0.0D, 10, true, Special.NONE),
	// Stage 11: Bronze, Iron, Aluminium & Comparing Cables
	BRONZE_UNINSULATED("bronze_cable", EuTier.MV.maxPacket(), 0.35D, 4, false, Special.NONE),
	BRONZE_INSULATED_1X("insulated_bronze_cable", EuTier.MV.maxPacket(), 0.3D, 6, false, Special.NONE),
	BRONZE_INSULATED_2X("double_insulated_bronze_cable", EuTier.MV.maxPacket(), 0.25D, 8, true, Special.NONE),
	IRON_UNINSULATED("iron_cable", EuTier.HV.maxPacket(), 0.8D, 6, false, Special.NONE),
	IRON_INSULATED_1X("insulated_iron_cable", EuTier.HV.maxPacket(), 0.7D, 8, false, Special.NONE),
	IRON_INSULATED_2X("double_insulated_iron_cable", EuTier.HV.maxPacket(), 0.65D, 9, false, Special.NONE),
	IRON_INSULATED_4X("quad_insulated_iron_cable", EuTier.HV.maxPacket(), 0.6D, 10, true, Special.NONE),
	ALUMINIUM_UNINSULATED("aluminium_cable", EuTier.EV.maxPacket(), 0.4D, 6, false, Special.NONE),
	ALUMINIUM_INSULATED_1X("insulated_aluminium_cable", EuTier.EV.maxPacket(), 0.35D, 8, true, Special.NONE),
	COMPARING("comparing_cable", EuTier.HV.maxPacket(), 0.5D, 8, true, Special.DETECTOR);

	public enum Special {
		NONE,
		DETECTOR,
		SPLITTER
	}

	private final String id;
	private final int maxPacket;
	private final double lossPerBlock;
	private final int thicknessPx;
	private final boolean fullyInsulated;
	private final Special special;

	CableType(
		final String id,
		final int maxPacket,
		final double lossPerBlock,
		final int thicknessPx,
		final boolean fullyInsulated,
		final Special special
	) {
		this.id = id;
		this.maxPacket = maxPacket;
		this.lossPerBlock = lossPerBlock;
		this.thicknessPx = thicknessPx;
		this.fullyInsulated = fullyInsulated;
		this.special = special;
	}

	public String id() {
		return this.id;
	}

	public int maxPacket() {
		return this.maxPacket;
	}

	public double lossPerBlock() {
		return this.lossPerBlock;
	}

	public int thicknessPx() {
		return this.thicknessPx;
	}

	public boolean isFullyInsulated() {
		return this.fullyInsulated;
	}

	public Special special() {
		return this.special;
	}

	public @Nullable Block insulatedVariant() {
		return switch (this) {
			case COPPER_UNINSULATED -> Ic2Blocks.INSULATED_COPPER_CABLE;
			case GOLD_UNINSULATED -> Ic2Blocks.INSULATED_GOLD_CABLE;
			case GOLD_INSULATED_1X -> Ic2Blocks.DOUBLE_INSULATED_GOLD_CABLE;
			case HV_UNINSULATED -> Ic2Blocks.INSULATED_HV_CABLE;
			case HV_INSULATED_1X -> Ic2Blocks.TRIPLE_INSULATED_HV_CABLE;
			default -> null;
		};
	}

	public @Nullable Block strippedVariant() {
		return switch (this) {
			case COPPER_INSULATED -> Ic2Blocks.COPPER_CABLE;
			case GOLD_INSULATED_1X -> Ic2Blocks.GOLD_CABLE;
			case GOLD_INSULATED_2X -> Ic2Blocks.INSULATED_GOLD_CABLE;
			case HV_INSULATED_1X -> Ic2Blocks.HV_CABLE;
			case HV_INSULATED_3X -> Ic2Blocks.INSULATED_HV_CABLE;
			default -> null;
		};
	}
}
