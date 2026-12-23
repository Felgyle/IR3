package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.space.SpaceLightClientHelper;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Why: Vanilla ClientLevel.getMarkerParticleTarget() only checks main-hand Items.BARRIER / Items.LIGHT in Creative
 * and returns a single Block. To render barrier-style lightbulb markers for all 16 ir:space_light_0..15 blocks
 * whenever the player holds ANY space_light_* item in main hand OR off hand, this thin client hook delegates
 * directly to SpaceLightClientHelper.
 * Fallback: If ClientLevel.doAnimateTick changes, subscribe to ClientTickEvents.END_CLIENT_TICK and sample nearby blocks.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSpaceLightMixin {
	@Inject(method = "doAnimateTick", at = @At("TAIL"))
	private void ir$spawnSpaceLightMarkerParticle(
		final int centerX,
		final int centerY,
		final int centerZ,
		final int radius,
		final RandomSource random,
		final Block markerTarget,
		final BlockPos.MutableBlockPos cursor,
		final CallbackInfo ci
	) {
		SpaceLightClientHelper.onDoAnimateTick((ClientLevel) (Object) this, cursor);
	}
}
