package com.felgyle.ir.ic2;

import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import com.felgyle.ir.ic2.recipe.Ic2Recipes;
import com.felgyle.ir.ic2.transport.Ic2TransportTubeBlockEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * Entry point for Industrial Craft 2 Classic integration inside Industrial ReNew.
 */
public final class Ic2ClassicIntegration {
	private Ic2ClassicIntegration() {
	}

	public static void initialize() {
		Ic2Sounds.initialize();
		Ic2Blocks.initialize();
		Ic2BlockEntities.initialize();
		Ic2Menus.initialize();
		Ic2Items.initialize();
		Ic2Recipes.initialize();
		Ic2Networking.initialize();
		Ic2ArmorHandler.initialize();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Ic2TransportTubeBlockEntity.clearAllChannels();
			Ic2ArmorHandler.clearAll();
		});
	}
}
