package com.felgyle.ir.mixin;

import com.felgyle.ir.registry.ModSounds;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.LookAt;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Plays {@link ModSounds#TELEPORT} whenever any entity (including players) is teleported via /tp or /teleport.
 */
@Mixin(TeleportCommand.class)
public abstract class TeleportCommandMixin {
	@Unique
	private static final ThreadLocal<Origin> IR$TP_ORIGIN = new ThreadLocal<>();

	@Unique
	private record Origin(ServerLevel level, Vec3 pos) {
	}

	@Inject(method = "performTeleport", at = @At("HEAD"))
	private static void ir$captureTeleportOrigin(
		final CommandSourceStack source,
		final Entity victim,
		final ServerLevel destination,
		final double x,
		final double y,
		final double z,
		final Set<Relative> relatives,
		final float yRot,
		final float xRot,
		final LookAt lookAt,
		final CallbackInfo ci
	) {
		if (victim.level() instanceof ServerLevel originLevel) {
			IR$TP_ORIGIN.set(new Origin(originLevel, victim.position()));
		} else {
			IR$TP_ORIGIN.remove();
		}
	}

	@Inject(method = "performTeleport", at = @At("RETURN"))
	private static void ir$playTeleportSound(
		final CommandSourceStack source,
		final Entity victim,
		final ServerLevel destination,
		final double x,
		final double y,
		final double z,
		final Set<Relative> relatives,
		final float yRot,
		final float xRot,
		final LookAt lookAt,
		final CallbackInfo ci
	) {
		Origin origin = IR$TP_ORIGIN.get();
		IR$TP_ORIGIN.remove();
		float pitch = 0.96F + destination.getRandom().nextFloat() * 0.08F;
		destination.playSound(null, victim.getX(), victim.getY(), victim.getZ(), ModSounds.TELEPORT, SoundSource.PLAYERS, 1.0F, pitch);
		if (origin != null && (origin.level() != destination || origin.pos().distanceToSqr(victim.position()) > 64.0D)) {
			origin.level().playSound(null, origin.pos().x(), origin.pos().y(), origin.pos().z(), ModSounds.TELEPORT, SoundSource.PLAYERS, 1.0F, pitch);
		}
	}
}
