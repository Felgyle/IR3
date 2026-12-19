package com.okoro4ok.ir.client.sound;

import com.okoro4ok.ir.world.level.block.entity.SewingTableBlockEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * Tracks active looping Sewing Table working sounds by block position and stops them immediately when inactive.
 */
public final class SewingTableSoundController {
	private static final Map<BlockPos, SewingTableWorkingSoundInstance> ACTIVE_SOUNDS = new HashMap<>();

	private SewingTableSoundController() {
	}

	public static void onClientTick(final SewingTableBlockEntity table) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return;
		}
		BlockPos pos = table.getBlockPos();
		SewingTableWorkingSoundInstance existing = ACTIVE_SOUNDS.get(pos);

		if (table.shouldPlayWorkingSound()) {
			if (existing == null || existing.isStopped()) {
				SewingTableWorkingSoundInstance fresh = new SewingTableWorkingSoundInstance(pos);
				ACTIVE_SOUNDS.put(pos.immutable(), fresh);
				mc.getSoundManager().play(fresh);
			}
		} else if (existing != null) {
			ACTIVE_SOUNDS.remove(pos);
			mc.getSoundManager().stop(existing);
		}
	}
}
