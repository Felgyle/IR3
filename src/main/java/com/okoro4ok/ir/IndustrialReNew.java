package com.okoro4ok.ir;

import com.okoro4ok.ir.registry.ModAttachments;
import com.okoro4ok.ir.registry.ModBlockEntities;
import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.registry.ModEntities;
import com.okoro4ok.ir.registry.ModItems;
import com.okoro4ok.ir.registry.ModMenus;
import com.okoro4ok.ir.registry.ModParticles;
import com.okoro4ok.ir.registry.ModSounds;
import com.okoro4ok.ir.registry.ModWorldgen;
import com.okoro4ok.ir.world.level.block.BridgerBlockManager;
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
		ModBlockEntities.initialize();
		ModMenus.initialize();
		ModEntities.initialize();
		ModWorldgen.initialize();
		ModItems.initialize();
		LOGGER.info("Initializing Industrial ReNew ({})", MOD_ID);
	}

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
