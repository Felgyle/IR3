package com.felgyle.ir.client.ic2;

import com.felgyle.ir.client.ModKeyBindings;
import com.felgyle.ir.ic2.Ic2Networking;
import com.felgyle.ir.ic2.armor.FuelJetpackItem;
import com.felgyle.ir.ic2.armor.Ic2ElectricArmorItem;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side IC2 Classic keybind handler & smooth local jetpack flight prediction.
 */
public final class Ic2ClientInputHandler {
	private static boolean lastJump = false;
	private static boolean lastBoost = false;
	private static boolean lastForward = false;
	private static int syncTicker = 0;

	private Ic2ClientInputHandler() {
	}

	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(Ic2ClientInputHandler::onClientTick);
	}

	private static void onClientTick(final Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			lastJump = false;
			lastBoost = false;
			lastForward = false;
			return;
		}

		// Handle discrete toggle keys when no screen is open
		if (client.gui.screen() == null) {
			while (ModKeyBindings.IC2_MODE_SWITCH.consumeClick()) {
				ClientPlayNetworking.send(new Ic2Networking.Ic2ActionKeyPayload(Ic2Networking.ACTION_MODE_SWITCH));
			}
			while (ModKeyBindings.IC2_NIGHTVISION.consumeClick()) {
				ClientPlayNetworking.send(new Ic2Networking.Ic2ActionKeyPayload(Ic2Networking.ACTION_NIGHTVISION_TOGGLE));
			}
		}

		boolean inGame = client.gui.screen() == null;
		boolean jump = inGame && client.options.keyJump.isDown();
		boolean boost = inGame && (ModKeyBindings.IC2_BOOST.isDown() || client.options.keySprint.isDown());
		boolean forward = inGame && client.options.keyUp.isDown();

		syncTicker++;
		if (jump != lastJump || boost != lastBoost || forward != lastForward || ((jump || boost) && syncTicker % 5 == 0)) {
			lastJump = jump;
			lastBoost = boost;
			lastForward = forward;
			ClientPlayNetworking.send(new Ic2Networking.Ic2InputStatePayload(jump, boost, forward));
		}

		// Mirror jetpack thrust on the client for silky-smooth zero-jitter flight!
		applyClientJetpackPrediction(player, jump, boost, forward);
	}

	private static void applyClientJetpackPrediction(
		final LocalPlayer player,
		final boolean jump,
		final boolean boost,
		final boolean forward
	) {
		if (player.getAbilities().flying || player.isPassenger() || player.isSpectator()) {
			return;
		}
		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		boolean isFuel = chest.getItem() instanceof FuelJetpackItem;
		boolean isElec = chest.getItem() instanceof Ic2ElectricArmorItem arm && arm.getKind().hasJetpack();
		if (!isFuel && !isElec) {
			return;
		}
		boolean creative = player.getAbilities().instabuild;
		boolean isQuantum = isElec && ((Ic2ElectricArmorItem) chest.getItem()).getKind() == Ic2ElectricArmorItem.Kind.QUANTUM_JETPLATE;
		boolean hover = Ic2ElectricArmorItem.isHoverMode(chest);
		boolean thrusting = jump;
		boolean hovering = hover && !player.onGround() && !thrusting;
		if (!thrusting && !hovering) {
			return;
		}
		if (!creative) {
			if (isFuel && FuelJetpackItem.getFuel(chest) < (thrusting ? 8 : 4)) {
				return;
			}
			if (isElec && EuItemHelper.getEu(chest) < (isQuantum ? (thrusting ? 60 : 25) : (thrusting ? 8 : 4))) {
				return;
			}
		}

		Vec3 vel = player.getDeltaMovement();
		double maxRise = isQuantum ? 0.68D : 0.48D;
		double thrustAccel = isQuantum ? 0.165D : 0.135D;
		double newVy = thrusting
			? (hover ? Math.min(vel.y + thrustAccel * 0.65D, maxRise * 0.55D) : Math.min(vel.y + thrustAccel, maxRise))
			: Math.max(vel.y, -0.075D);

		double newVx = vel.x;
		double newVz = vel.z;
		if (forward || boost) {
			Vec3 look = player.getLookAngle();
			Vec3 horiz = new Vec3(look.x, 0.0D, look.z);
			if (horiz.lengthSqr() > 1.0E-4) {
				horiz = horiz.normalize();
				double horizPush = (isQuantum ? 0.095D : 0.045D) * (boost ? 1.6D : 1.0D);
				newVx += horiz.x * horizPush;
				newVz += horiz.z * horizPush;
				double maxHoriz = isQuantum ? 0.95D : 0.55D;
				double speedSq = newVx * newVx + newVz * newVz;
				if (speedSq > maxHoriz * maxHoriz) {
					double scale = maxHoriz / Math.sqrt(speedSq);
					newVx *= scale;
					newVz *= scale;
				}
			}
		}
		player.setDeltaMovement(newVx, newVy, newVz);
	}
}
