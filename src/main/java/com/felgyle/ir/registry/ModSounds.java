package com.felgyle.ir.registry;

import com.felgyle.ir.IndustrialReNew;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Registers custom sound events for Industrial ReNew machines, critters, and Envelope mail system.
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

	// Envelope mail & pigeon sounds
	public static final SoundEvent MAILBOX_OPEN = register("block.mailbox.open");
	public static final SoundEvent MAILBOX_HATCH_OPEN = register("block.mailbox.hatch_open");
	public static final SoundEvent MAILBOX_HATCH_CLOSE = register("block.mailbox.hatch_close");
	public static final SoundEvent MAILBOX_MAIL_RECEIVE = register("block.mailbox.mail_receive");
	public static final SoundEvent MAILBOX_CONNECT = register("block.mailbox.connect");
	public static final SoundEvent PAPER_BREAK = register("block.paper.break");
	public static final SoundEvent PAPER_FALL = register("block.paper.fall");
	public static final SoundEvent PAPER_HIT = register("block.paper.hit");
	public static final SoundEvent PAPER_PLACE = register("block.paper.place");
	public static final SoundEvent PAPER_STEP = register("block.paper.step");
	public static final SoundEvent PAPER_USE = register("block.paper.use");
	public static final SoundEvent PIGEONHOLE_ENTER = register("block.pigeonhole.enter");
	public static final SoundEvent PIGEONHOLE_EXIT = register("block.pigeonhole.exit");
	public static final SoundEvent PIGEONHOLE_SCOOP = register("block.pigeonhole.scoop");
	public static final SoundEvent ITEM_PACKAGE_PACK = register("item.package.pack");
	public static final SoundEvent ITEM_PAPER_CRACKLE = register("item.paper.crackle");
	public static final SoundEvent ITEM_PAPER_TEAR = register("item.paper.tear");
	public static final SoundEvent ITEM_SEAL_STAMP_APPLY = register("item.seal_stamp.apply");
	public static final SoundEvent ITEM_SOULBOUND_LOCK = register("item.soulbound_seal_stamp.lock");
	public static final SoundEvent ITEM_TAG_APPLY = register("item.tag.apply");
	public static final SoundEvent PIGEON_AMBIENT = register("entity.pigeon.ambient");
	public static final SoundEvent PIGEON_DEATH = register("entity.pigeon.death");
	public static final SoundEvent PIGEON_EAT = register("entity.pigeon.eat");
	public static final SoundEvent PIGEON_FLY = register("entity.pigeon.fly");
	public static final SoundEvent PIGEON_HURT = register("entity.pigeon.hurt");
	public static final SoundEvent PIGEON_STEP = register("entity.pigeon.step");
	public static final SoundEvent CHARRED_PIGEON_AMBIENT = register("entity.charred_pigeon.ambient");
	public static final SoundEvent CHARRED_PIGEON_DEATH = register("entity.charred_pigeon.death");
	public static final SoundEvent CHARRED_PIGEON_FLY = register("entity.charred_pigeon.fly");
	public static final SoundEvent CHARRED_PIGEON_HURT = register("entity.charred_pigeon.hurt");
	public static final SoundEvent CHARRED_PIGEON_STEP = register("entity.charred_pigeon.step");
	public static final SoundEvent COURIER_MAIL_PICKUP = register("entity.courier.mail_pickup");
	public static final SoundEvent UI_WRITE = register("ui.write");
	public static final SoundEvent PLUSHIE_TAP = register("block.plushie.tap");
	public static final SoundEvent MACE_ONESHOT = register("item.mace.oneshot");
	public static final SoundEvent TELEPORT = register("misc.teleport");
	public static final SoundEvent DOOR_KNOCK = register("block.door.knock");
	public static final SoundEvent PLAYER_DIE = register("entity.player.die");
	public static final SoundEvent AFTER_AFK = register("entity.player.after_afk");

	private ModSounds() {
	}

	private static SoundEvent register(final String path) {
		Identifier id = IndustrialReNew.id(path);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void initialize() {
	}
}
