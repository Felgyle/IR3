package com.felgyle.ir.client.space;

import com.felgyle.ir.space.SpaceLightBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Client-only marker rendering for ir:space_light_0..15.
 * Mirrors vanilla Barrier / Light block marker particle behavior whenever the local player holds
 * ANY space_light_* item in either their main hand or off hand.
 */
public final class SpaceLightClientHelper {
	private SpaceLightClientHelper() {
	}

	public static boolean isLocalPlayerHoldingSpaceLight() {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		return player != null && SpaceLightBlock.isHoldingSpaceLight(player);
	}

	public static void onDoAnimateTick(final ClientLevel level, final BlockPos pos) {
		if (!isLocalPlayerHoldingSpaceLight()) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		if (SpaceLightBlock.isSpaceLightState(state)) {
			level.addParticle(
				new BlockParticleOption(ParticleTypes.BLOCK_MARKER, state),
				pos.getX() + 0.5D,
				pos.getY() + 0.5D,
				pos.getZ() + 0.5D,
				0.0D,
				0.0D,
				0.0D
			);
		}
	}
}
