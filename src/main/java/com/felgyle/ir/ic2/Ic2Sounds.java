package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Registers authentic IC2 Classic machine, generator, cable, and tool sound events.
 */
public final class Ic2Sounds {
	public static final SoundEvent GENERATOR = register("ic2.generator");
	public static final SoundEvent GEOTHERMAL = register("ic2.geothermal");
	public static final SoundEvent WATERMILL = register("ic2.watermill");
	public static final SoundEvent WINDMILL = register("ic2.windmill");
	public static final SoundEvent IRON_FURNACE = register("ic2.iron_furnace");
	public static final SoundEvent ELECTRIC_FURNACE = register("ic2.electric_furnace");
	public static final SoundEvent MACERATOR = register("ic2.macerator");
	public static final SoundEvent EXTRACTOR = register("ic2.extractor");
	public static final SoundEvent COMPRESSOR = register("ic2.compressor");
	public static final SoundEvent RECYCLER = register("ic2.recycler");
	public static final SoundEvent INTERRUPTION = register("ic2.interruption");
	public static final SoundEvent OVERLOAD = register("ic2.overload");
	public static final SoundEvent WRENCH = register("ic2.wrench");
	public static final SoundEvent TREETAP = register("ic2.treetap");
	public static final SoundEvent CUTTER = register("ic2.cutter");
	public static final SoundEvent BATTERY = register("ic2.battery");

	private Ic2Sounds() {
	}

	private static SoundEvent register(final String path) {
		Identifier id = IndustrialReNew.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void initialize() {
	}
}
