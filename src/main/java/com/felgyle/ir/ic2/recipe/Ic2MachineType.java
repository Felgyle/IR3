package com.felgyle.ir.ic2.recipe;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuTier;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Machine specs for all IC2 Classic electric processing machines (Stage 1 Core + Stage 5 Advanced MV/HV/EV & Colossal).
 */
public enum Ic2MachineType {
	// ================= STAGE 1: CORE MACHINES =================
	ELECTRIC_FURNACE("electric_furnace", EuTier.LV, 3, 130, 1200, false, false, false, "textures/gui/ic2/gui_electric_furnace.png", Ic2Sounds.ELECTRIC_FURNACE),
	MACERATOR("macerator", EuTier.LV, 2, 300, 1200, false, false, false, "textures/gui/ic2/gui_macerator.png", Ic2Sounds.MACERATOR),
	EXTRACTOR("extractor", EuTier.LV, 2, 300, 1200, false, false, false, "textures/gui/ic2/gui_extractor.png", Ic2Sounds.EXTRACTOR),
	COMPRESSOR("compressor", EuTier.LV, 2, 300, 1200, false, false, false, "textures/gui/ic2/gui_compressor.png", Ic2Sounds.COMPRESSOR),
	RECYCLER("recycler", EuTier.LV, 1, 45, 1200, false, false, false, "textures/gui/ic2/gui_recycler.png", Ic2Sounds.RECYCLER),
	INDUCTION_FURNACE("induction_furnace", EuTier.MV, 16, 200, 10000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.ELECTRIC_FURNACE),

	// ================= STAGE 5: ROTARY / HIGH-SPEED MV MACHINES =================
	ROTARY_MACERATOR("rotary_macerator", EuTier.MV, 16, 240, 16000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.MACERATOR),
	SINGULARITY_COMPRESSOR("singularity_compressor", EuTier.MV, 16, 240, 16000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.COMPRESSOR),
	CENTRIFUGAL_EXTRACTOR("centrifugal_extractor", EuTier.MV, 16, 240, 16000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.EXTRACTOR),
	COMPACTING_RECYCLER("compacting_recycler", EuTier.MV, 12, 40, 16000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.RECYCLER),

	// ================= STAGE 5: SPECIALIZED LV / MV PROCESSING MACHINES =================
	SAWMILL("sawmill", EuTier.LV, 4, 140, 2400, false, false, false, "textures/gui/ic2/gui_macerator.png", Ic2Sounds.MACERATOR),
	ALLOY_SMELTER("alloy_smelter", EuTier.LV, 8, 200, 4000, true, false, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.ELECTRIC_FURNACE),
	CANNER("canner", EuTier.LV, 4, 160, 2400, true, false, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.COMPRESSOR),
	VACUUM_CANNER("vacuum_canner", EuTier.MV, 16, 60, 12000, true, false, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.COMPRESSOR),
	ELECTRIC_BLAST_FURNACE("electric_blast_furnace", EuTier.LV, 6, 70, 4000, false, false, false, "textures/gui/ic2/gui_electric_furnace.png", Ic2Sounds.ELECTRIC_FURNACE),
	ELECTRIC_SMOKER("electric_smoker", EuTier.LV, 6, 70, 4000, false, false, false, "textures/gui/ic2/gui_electric_furnace.png", Ic2Sounds.ELECTRIC_FURNACE),
	RARE_EARTH_EXTRACTOR("rare_earth_extractor", EuTier.LV, 6, 220, 4000, false, false, false, "textures/gui/ic2/gui_extractor.png", Ic2Sounds.EXTRACTOR),
	ORE_WASHER("ore_washer", EuTier.MV, 16, 200, 12000, true, false, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.PUMP),
	REFINERY("refinery", EuTier.MV, 24, 240, 16000, true, false, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.EXTRACTOR),
	WOOD_GASIFICATOR("wood_gasificator", EuTier.LV, 6, 180, 4000, true, false, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.GENERATOR),

	// ================= STAGE 5: COLOSSAL HV 3x3 MULTIBLOCK MACHINES =================
	COLOSSAL_FURNACE("colossal_furnace", EuTier.HV, 64, 120, 120000, true, false, true, "textures/gui/ic2/gui_induction.png", Ic2Sounds.ELECTRIC_FURNACE),
	COLOSSAL_MACERATOR("colossal_macerator", EuTier.HV, 64, 140, 120000, true, false, true, "textures/gui/ic2/gui_induction.png", Ic2Sounds.MACERATOR),
	COLOSSAL_COMPRESSOR("colossal_compressor", EuTier.HV, 64, 140, 120000, true, false, true, "textures/gui/ic2/gui_induction.png", Ic2Sounds.COMPRESSOR),
	COLOSSAL_EXTRACTOR("colossal_extractor", EuTier.HV, 64, 140, 120000, true, false, true, "textures/gui/ic2/gui_induction.png", Ic2Sounds.EXTRACTOR),
	COLOSSAL_RECYCLER("colossal_recycler", EuTier.HV, 48, 30, 120000, true, false, true, "textures/gui/ic2/gui_induction.png", Ic2Sounds.RECYCLER),

	// ================= STAGE 10-11: STONE, INDUCTION, PRESSURE & SPECIALTY MACHINES =================
	STONE_MACERATOR("stone_macerator", EuTier.LV, 1, 450, 1200, false, false, false, "textures/gui/ic2/gui_macerator.png", Ic2Sounds.MACERATOR),
	STONE_CANNER("stone_canner", EuTier.LV, 1, 300, 1200, true, false, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.COMPRESSOR),
	STONE_WOOD_GASIFICATOR("stone_wood_gasificator", EuTier.LV, 1, 320, 1200, true, false, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.GENERATOR),
	INDUCTION_BLAST_FURNACE("induction_blast_furnace", EuTier.MV, 24, 90, 16000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.ELECTRIC_FURNACE),
	INDUCTION_SMOKER("induction_smoker", EuTier.MV, 24, 90, 16000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.ELECTRIC_FURNACE),
	CENTRIFUGAL_RARE_EARTH_EXTRACTOR("centrifugal_rare_earth_extractor", EuTier.MV, 24, 120, 16000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.EXTRACTOR),
	SLOW_GRINDER("slow_grinder", EuTier.MV, 8, 500, 8000, false, false, false, "textures/gui/ic2/gui_macerator.png", Ic2Sounds.MACERATOR),
	PRESSURE_ALLOY_FURNACE("pressure_alloy_furnace", EuTier.HV, 48, 80, 64000, true, true, false, "textures/gui/ic2/gui_induction.png", Ic2Sounds.ELECTRIC_FURNACE);

	private final String id;
	private final EuTier baseTier;
	private final int baseEuPerTick;
	private final int baseProcessTicks;
	private final int baseCapacity;
	private final boolean dualSlots;
	private final boolean heatSpeedup;
	private final boolean colossal;
	private final Identifier guiTexture;
	private final SoundEvent sound;

	Ic2MachineType(
		final String id,
		final EuTier baseTier,
		final int baseEuPerTick,
		final int baseProcessTicks,
		final int baseCapacity,
		final boolean dualSlots,
		final boolean heatSpeedup,
		final boolean colossal,
		final String guiTexturePath,
		final SoundEvent sound
	) {
		this.id = id;
		this.baseTier = baseTier;
		this.baseEuPerTick = baseEuPerTick;
		this.baseProcessTicks = baseProcessTicks;
		this.baseCapacity = baseCapacity;
		this.dualSlots = dualSlots;
		this.heatSpeedup = heatSpeedup;
		this.colossal = colossal;
		this.guiTexture = IndustrialReNew.id(guiTexturePath);
		this.sound = sound;
	}

	public String id() {
		return this.id;
	}

	public EuTier baseTier() {
		return this.baseTier;
	}

	public int baseEuPerTick() {
		return this.baseEuPerTick;
	}

	public int baseProcessTicks() {
		return this.baseProcessTicks;
	}

	public int baseCapacity() {
		return this.baseCapacity;
	}

	public boolean isInduction() {
		return this.dualSlots;
	}

	public boolean isDualSlots() {
		return this.dualSlots;
	}

	public boolean usesHeatSpeedup() {
		return this.heatSpeedup;
	}

	public boolean isColossal() {
		return this.colossal;
	}

	public boolean isDualRecipeCombiner() {
		return this == ALLOY_SMELTER
			|| this == PRESSURE_ALLOY_FURNACE
			|| this == CANNER
			|| this == STONE_CANNER
			|| this == VACUUM_CANNER
			|| this == ORE_WASHER
			|| this == REFINERY
			|| this == WOOD_GASIFICATOR
			|| this == STONE_WOOD_GASIFICATOR;
	}

	public boolean isFurnaceLike() {
		return this == ELECTRIC_FURNACE
			|| this == INDUCTION_FURNACE
			|| this == ELECTRIC_BLAST_FURNACE
			|| this == INDUCTION_BLAST_FURNACE
			|| this == ELECTRIC_SMOKER
			|| this == INDUCTION_SMOKER
			|| this == COLOSSAL_FURNACE;
	}

	public boolean isRecyclerLike() {
		return this == RECYCLER
			|| this == COMPACTING_RECYCLER
			|| this == COLOSSAL_RECYCLER;
	}

	public Ic2MachineType baseRecipeCategory() {
		return switch (this) {
			case ROTARY_MACERATOR, COLOSSAL_MACERATOR, STONE_MACERATOR, SLOW_GRINDER -> MACERATOR;
			case SINGULARITY_COMPRESSOR, COLOSSAL_COMPRESSOR -> COMPRESSOR;
			case CENTRIFUGAL_EXTRACTOR, COLOSSAL_EXTRACTOR -> EXTRACTOR;
			case VACUUM_CANNER, STONE_CANNER -> CANNER;
			case STONE_WOOD_GASIFICATOR -> WOOD_GASIFICATOR;
			case CENTRIFUGAL_RARE_EARTH_EXTRACTOR -> RARE_EARTH_EXTRACTOR;
			case PRESSURE_ALLOY_FURNACE -> ALLOY_SMELTER;
			default -> this;
		};
	}

	public Identifier guiTexture() {
		return this.guiTexture;
	}

	public SoundEvent sound() {
		return this.sound;
	}

	public static Ic2MachineType byOrdinal(final int ordinal) {
		Ic2MachineType[] vals = values();
		return vals[Math.max(0, Math.min(vals.length - 1, ordinal))];
	}
}
