package com.felgyle.ir;

import com.felgyle.ir.holddrop.mc.HoldDropCommon;
import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.mail.MailNetworking;
import com.felgyle.ir.registry.ModAttachments;
import com.felgyle.ir.registry.ModBlockEntities;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModMenus;
import com.felgyle.ir.registry.ModParticles;
import com.felgyle.ir.registry.ModPotions;
import com.felgyle.ir.registry.ModSounds;
import com.felgyle.ir.registry.ModWorldgen;
import com.felgyle.ir.space.SpaceCommands;
import com.felgyle.ir.space.SpaceManager;
import com.felgyle.ir.trident.BetterTridentsIntegration;
import com.felgyle.ir.world.level.block.BridgerBlockManager;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IndustrialReNew implements ModInitializer {
	public static final String MOD_ID = "ir";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModParticles.initialize();
		ModSounds.initialize();
		ModAttachments.initialize();
		ModBlocks.initialize();
		BridgerBlockManager.initialize();
		com.felgyle.ir.world.level.block.DoorKnockHandler.initialize();
		ModBlockEntities.initialize();
		ModMenus.initialize();
		ModEntities.initialize();
		ModWorldgen.initialize();
		ModItems.initialize();
		ModPotions.initialize();
		MailNetworking.initialize();
		com.felgyle.ir.network.ExtraMechanicsNetworking.initialize();
		MailDeliveryManager.initialize();
		SpaceManager.initialize();
		SpaceCommands.initialize();
		BetterTridentsIntegration.initialize();
		HoldDropCommon.initialize();
		LOGGER.info("Initializing Industrial ReNew ({})", MOD_ID);
	}

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
