package com.felgyle.ir.ic2.recipe;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuTier;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Machine specs for Stage 1 IC2 Classic electric processing machines.
 */
public enum Ic2MachineType {
	ELECTRIC_FURNACE(
		"electric_furnace",
		EuTier.LV,
		3,
		130,
		1200,
		false,
		"textures/gui/ic2/gui_electric_furnace.png",
		Ic2Sounds.ELECTRIC_FURNACE
	),
	MACERATOR(
		"macerator",
		EuTier.LV,
		2,
		300,
		1200,
		false,
		"textures/gui/ic2/gui_macerator.png",
		Ic2Sounds.MACERATOR
	),
	EXTRACTOR(
		"extractor",
		EuTier.LV,
		2,
		300,
		1200,
		false,
		"textures/gui/ic2/gui_extractor.png",
		Ic2Sounds.EXTRACTOR
	),
	COMPRESSOR(
		"compressor",
		EuTier.LV,
		2,
		300,
		1200,
		false,
		"textures/gui/ic2/gui_compressor.png",
		Ic2Sounds.COMPRESSOR
	),
	RECYCLER(
		"recycler",
		EuTier.LV,
		1,
		45,
		1200,
		false,
		"textures/gui/ic2/gui_recycler.png",
		Ic2Sounds.RECYCLER
	),
	INDUCTION_FURNACE(
		"induction_furnace",
		EuTier.MV,
		16,
		200,
		10000,
		true,
		"textures/gui/ic2/gui_induction.png",
		Ic2Sounds.ELECTRIC_FURNACE
	);

	private final String id;
	private final EuTier baseTier;
	private final int baseEuPerTick;
	private final int baseProcessTicks;
	private final int baseCapacity;
	private final boolean dualSlotInduction;
	private final Identifier guiTexture;
	private final SoundEvent sound;

	Ic2MachineType(
		final String id,
		final EuTier baseTier,
		final int baseEuPerTick,
		final int baseProcessTicks,
		final int baseCapacity,
		final boolean dualSlotInduction,
		final String guiTexturePath,
		final SoundEvent sound
	) {
		this.id = id;
		this.baseTier = baseTier;
		this.baseEuPerTick = baseEuPerTick;
		this.baseProcessTicks = baseProcessTicks;
		this.baseCapacity = baseCapacity;
		this.dualSlotInduction = dualSlotInduction;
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
		return this.dualSlotInduction;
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
