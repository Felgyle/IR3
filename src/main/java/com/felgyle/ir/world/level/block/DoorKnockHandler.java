package com.felgyle.ir.world.level.block;

import com.felgyle.ir.registry.ModSounds;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.DoorBlock;

/**
 * Plays one of 3 random knocking sounds whenever a player left-clicks (knocks on) any DoorBlock.
 */
public final class DoorKnockHandler {
	private static final long KNOCK_COOLDOWN_MS = 180L;
	private static final Map<UUID, Long> LAST_KNOCK_MS = new ConcurrentHashMap<>();

	private DoorKnockHandler() {
	}

	public static void initialize() {
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			if (!level.isClientSide() && level.getBlockState(pos).getBlock() instanceof DoorBlock) {
				long now = System.currentTimeMillis();
				Long prev = LAST_KNOCK_MS.put(player.getUUID(), now);
				if (prev == null || now - prev >= KNOCK_COOLDOWN_MS) {
					float pitch = 0.94F + level.getRandom().nextFloat() * 0.12F;
					level.playSound(null, pos, ModSounds.DOOR_KNOCK, SoundSource.BLOCKS, 1.0F, pitch);
				}
			}
			return InteractionResult.PASS;
		});
	}
}
