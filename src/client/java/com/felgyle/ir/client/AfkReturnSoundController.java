package com.felgyle.ir.client;

import com.felgyle.ir.network.ExtraMechanicsNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Tracks player keyboard/mouse inactivity; after 5 minutes of AFK, notifies the server as soon as
 * the player returns and turns/moves/interacts so a random {@code after_afk} sound plays.
 */
public final class AfkReturnSoundController {
	private static final long AFK_THRESHOLD_MS = 5L * 60L * 1000L;

	private static @Nullable LocalPlayer trackedPlayer;
	private static long lastActivityMs = 0L;
	private static boolean wasAfk = false;
	private static boolean hasPrev = false;
	private static float prevYaw;
	private static float prevPitch;
	private static double prevMouseX;
	private static double prevMouseY;

	private AfkReturnSoundController() {
	}

	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(AfkReturnSoundController::onClientTick);
	}

	public static void onKeyOrButtonInput() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		long now = System.currentTimeMillis();
		if (wasAfk || now - lastActivityMs >= AFK_THRESHOLD_MS) {
			wasAfk = true;
			// Defer sound trigger until actively in-world (cursor grabbed) so returning from pause triggers on look/move
			if (mc.mouseHandler.isMouseGrabbed()) {
				triggerReturn(now);
				return;
			}
		}
		lastActivityMs = now;
	}

	private static void onClientTick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			trackedPlayer = null;
			hasPrev = false;
			wasAfk = false;
			lastActivityMs = System.currentTimeMillis();
			return;
		}

		long now = System.currentTimeMillis();
		if (player != trackedPlayer) {
			trackedPlayer = player;
			hasPrev = false;
			wasAfk = false;
			lastActivityMs = now;
		}

		float yaw = player.getYRot();
		float pitch = player.getXRot();
		double mx = mc.mouseHandler.xpos();
		double my = mc.mouseHandler.ypos();

		boolean movedCamera = hasPrev && (Math.abs(Mth.wrapDegrees(yaw - prevYaw)) > 0.35F || Math.abs(pitch - prevPitch) > 0.35F);
		boolean movedMouse = hasPrev && (Math.abs(mx - prevMouseX) > 3.0D || Math.abs(my - prevMouseY) > 3.0D);
		boolean clickedMouse = mc.mouseHandler.isLeftPressed() || mc.mouseHandler.isRightPressed() || mc.mouseHandler.isMiddlePressed();
		boolean pressedMoveKey = mc.options.keyUp.isDown()
			|| mc.options.keyDown.isDown()
			|| mc.options.keyLeft.isDown()
			|| mc.options.keyRight.isDown()
			|| mc.options.keyJump.isDown()
			|| mc.options.keyShift.isDown();

		prevYaw = yaw;
		prevPitch = pitch;
		prevMouseX = mx;
		prevMouseY = my;
		hasPrev = true;

		if (now - lastActivityMs >= AFK_THRESHOLD_MS) {
			wasAfk = true;
		}

		if (movedCamera || movedMouse || clickedMouse || pressedMoveKey) {
			if (wasAfk) {
				triggerReturn(now);
			} else {
				lastActivityMs = now;
			}
		}
	}

	private static void triggerReturn(final long now) {
		wasAfk = false;
		lastActivityMs = now;
		ClientPlayNetworking.send(new ExtraMechanicsNetworking.AfterAfkReturnPayload());
	}
}
