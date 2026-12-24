package com.felgyle.ir.mixin;

import com.felgyle.ir.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Plays a random meme death sound whenever a player dies.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerDieMixin {
	@Inject(method = "die", at = @At("HEAD"))
	private void ir$playPlayerDeathSound(final DamageSource source, final CallbackInfo ci) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (self.level() instanceof ServerLevel level) {
			float pitch = 0.97F + level.getRandom().nextFloat() * 0.06F;
			level.playSound(null, self.getX(), self.getY(), self.getZ(), ModSounds.PLAYER_DIE, SoundSource.PLAYERS, 1.0F, pitch);
		}
	}
}
