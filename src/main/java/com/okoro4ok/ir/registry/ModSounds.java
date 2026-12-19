package com.okoro4ok.ir.registry;

import com.okoro4ok.ir.IndustrialReNew;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Registers custom sound events for Industrial ReNew machines and workstations.
 */
public final class ModSounds {
	public static final SoundEvent CRUCIBLE_INGOT_CASTING = register("block.crucible.ingot_casting");
	public static final SoundEvent CRUCIBLE_BOILING = register("block.crucible.boiling");
	public static final SoundEvent SEWING_TABLE_WORKING = register("block.sewing_table.working");
	public static final SoundEvent SEWING_TABLE_STOP_WORKING = register("block.sewing_table.stop_working");
	public static final SoundEvent OTTER_AMBIENT = register("entity.otter.ambient");
	public static final SoundEvent OTTER_DEATH = register("entity.otter.death");
	public static final SoundEvent OTTER_EAT = register("entity.otter.eat");
	public static final SoundEvent OTTER_HURT = register("entity.otter.hurt");
	public static final SoundEvent OTTER_SWIM = register("entity.otter.swim");

	private ModSounds() {
	}

	private static SoundEvent register(final String path) {
		Identifier id = IndustrialReNew.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void initialize() {
	}
}
