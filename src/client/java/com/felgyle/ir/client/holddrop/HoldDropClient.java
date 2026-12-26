package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.ModKeyBindings;
import com.felgyle.ir.holddrop.Settings;
import com.felgyle.ir.holddrop.mc.Loader;
import com.felgyle.ir.holddrop.mc.Net;
import com.felgyle.ir.network.ExtraMechanicsNetworking;
import com.felgyle.ir.world.level.block.PlushieBlock;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Fabric client bootstrap for Hold Drop to Throw KKP integrated into IR³.
 */
public final class HoldDropClient {
	private static volatile boolean blockingAttack;

	private HoldDropClient() {
	}

	public static boolean isBlockingAttack() {
		return blockingAttack;
	}

	static void setBlockingAttack(final boolean blocking) {
		blockingAttack = blocking;
	}

	public static void initialize() {
		Loader.State.clientSettings = new Settings(FabricLoader.getInstance().getConfigDir());
		Loader.State.client = new Loader.Client() {
			@Override
			public boolean serverHasMod() {
				return ClientPlayNetworking.canSend(Net.Payload.TYPE);
			}

			@Override
			public void toServer(final Object message) {
				if (ClientPlayNetworking.canSend(Net.Payload.TYPE)) {
					ClientPlayNetworking.send(Net.Payload.of(message));
				}
			}

			@Override
			public boolean sharedKeyFeedsBoth() {
				return true;
			}
		};

		ClientThrow.start();

		ClientPlayNetworking.registerGlobalReceiver(Net.Payload.TYPE, (payload, context) -> {
			Object message = payload.message();
			if (message != null) {
				context.client().execute(() -> ClientThrow.fromServer(message));
			}
		});

		// Must run on START_CLIENT_TICK (before Minecraft.handleKeybinds) so holding Q consumes keyDrop before vanilla drops!
		ClientTickEvents.START_CLIENT_TICK.register(mc -> ClientThrow.tick());

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (ModKeyBindings.HOLD_DROP_SETTINGS != null && ModKeyBindings.HOLD_DROP_SETTINGS.consumeClick()) {
				if (mc.gui.screen() == null) {
					mc.gui.setScreen(new HoldDropSettingsScreen(null));
				}
			}
			// If the user rebound Plushie Cape Toggle away from vanilla Pick Block, handle in-world presses here too.
			if (ModKeyBindings.PLUSHIE_CAPE_TOGGLE != null && !ModKeyBindings.PLUSHIE_CAPE_TOGGLE.same(mc.options.keyPickItem)) {
				while (ModKeyBindings.PLUSHIE_CAPE_TOGGLE.consumeClick()) {
					if (mc.gui.screen() == null
						&& mc.level != null
						&& mc.player != null
						&& mc.hitResult instanceof BlockHitResult bhr
						&& !mc.hasControlDown()
						&& !mc.player.isShiftKeyDown()) {
						BlockPos pos = bhr.getBlockPos();
						if (mc.level.getBlockState(pos).getBlock() instanceof PlushieBlock) {
							ClientPlayNetworking.send(new ExtraMechanicsNetworking.TogglePlushieCapePayload(pos));
						}
					}
				}
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientThrow.loggedOut());

		HudElementRegistry.attachElementAfter(
			VanillaHudElements.CROSSHAIR,
			IndustrialReNew.id("holddrop_hud"),
			HoldDropHud::render
		);

		HudElementRegistry.replaceElement(
			VanillaHudElements.HELD_ITEM_TOOLTIP,
			original -> (graphics, deltaTracker) -> {
				if (!ClientThrow.hidesItemName()) {
					original.extractRenderState(graphics, deltaTracker);
				}
			}
		);
	}
}
