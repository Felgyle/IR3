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

	// Stage 2: Tools, Weapons, Jetpacks, Scanners, Rubber Boots
	public static final SoundEvent DRILL_HARD = register("ic2.drill_hard");
	public static final SoundEvent DRILL_SOFT = register("ic2.drill_soft");
	public static final SoundEvent CHAINSAW_USE_1 = register("ic2.chainsaw_use_1");
	public static final SoundEvent CHAINSAW_USE_2 = register("ic2.chainsaw_use_2");
	public static final SoundEvent LASER_NORMAL = register("ic2.laser_normal");
	public static final SoundEvent LASER_LOW_FOCUS = register("ic2.laser_low_focus");
	public static final SoundEvent LASER_LONG_RANGE = register("ic2.laser_long_range");
	public static final SoundEvent LASER_SCATTER = register("ic2.laser_scatter");
	public static final SoundEvent LASER_EXPLOSIVE = register("ic2.laser_explosive");
	public static final SoundEvent NANOSABER_POWERUP = register("ic2.nanosaber_powerup");
	public static final SoundEvent NANOSABER_IDLE = register("ic2.nanosaber_idle");
	public static final SoundEvent NANOSABER_SWING_1 = register("ic2.nanosaber_swing_1");
	public static final SoundEvent NANOSABER_SWING_2 = register("ic2.nanosaber_swing_2");
	public static final SoundEvent NANOSABER_SWING_3 = register("ic2.nanosaber_swing_3");
	public static final SoundEvent JETPACK_FIRE = register("ic2.jetpack_fire");
	public static final SoundEvent JETPACK_LOOP = register("ic2.jetpack_loop");
	public static final SoundEvent SCANNER = register("ic2.scanner");
	public static final SoundEvent TRAMPOLINE = register("ic2.trampoline");

	// Stage 3: Nuclear Reactor, Mass Fabricator, Miner, Pump, Teleporter, Nuke, Geiger
	public static final SoundEvent REACTOR_OPERATING = register("ic2.reactor_operating");
	public static final SoundEvent GEIGER_LOW = register("ic2.geiger_low");
	public static final SoundEvent GEIGER_MED = register("ic2.geiger_med");
	public static final SoundEvent GEIGER_HIGH = register("ic2.geiger_high");
	public static final SoundEvent MASSFAB = register("ic2.massfab");
	public static final SoundEvent MINER = register("ic2.miner");
	public static final SoundEvent PUMP = register("ic2.pump");
	public static final SoundEvent TELEPORT = register("ic2.teleport");
	public static final SoundEvent NUKE = register("ic2.nuke");

	// Stage 4: Trade-O-Mat, Magnetizer, Electrolyzer, Terraformer
	public static final SoundEvent TRADED = register("ic2.traded");
	public static final SoundEvent MAGNETIZER = register("ic2.magnetizer");
	public static final SoundEvent ELECTROLYZER = register("ic2.electrolyzer");
	public static final SoundEvent TERRAFORMER = register("ic2.terraformer");

	// Stage 8: Painter
	public static final SoundEvent PAINTER = register("ic2.painter");

	private Ic2Sounds() {
	}

	private static SoundEvent register(final String path) {
		Identifier id = IndustrialReNew.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void initialize() {
	}
}
