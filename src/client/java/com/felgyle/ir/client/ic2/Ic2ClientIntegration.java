package com.felgyle.ir.client.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.entity.Ic2Entities;
import com.felgyle.ir.ic2.item.Ic2GuidebookItem;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MinecartRenderer;

/**
 * Registers ALL client GUI screens for IC2 Classic Stages 1–8 containers and the interactive IC2 Guidebook.
 */
public final class Ic2ClientIntegration {
	public static final ModelLayerLocation IC2_RUBBER_BOAT_LAYER = new ModelLayerLocation(
		IndustrialReNew.id("boat/ic2_rubber"), "main"
	);
	public static final ModelLayerLocation CARBON_BOAT_LAYER = new ModelLayerLocation(
		IndustrialReNew.id("boat/carbon"), "main"
	);

	private Ic2ClientIntegration() {
	}

	public static void initialize() {
		MenuScreens.register(Ic2Menus.GENERATOR, Ic2GeneratorScreen::new);
		MenuScreens.register(Ic2Menus.GEOTHERMAL, Ic2GeneratorScreen::new);
		MenuScreens.register(Ic2Menus.SOLAR, Ic2GeneratorScreen::new);
		MenuScreens.register(Ic2Menus.WATER_MILL, Ic2GeneratorScreen::new);
		MenuScreens.register(Ic2Menus.STORAGE, Ic2StorageScreen::new);
		MenuScreens.register(Ic2Menus.IRON_FURNACE, Ic2IronFurnaceScreen::new);
		MenuScreens.register(Ic2Menus.MACHINE, Ic2MachineScreen::new);
		MenuScreens.register(Ic2Menus.INDUCTION_FURNACE, Ic2MachineScreen::new);
		MenuScreens.register(Ic2Menus.NUCLEAR_REACTOR, Ic2ReactorScreen::new);
		MenuScreens.register(Ic2Menus.MASS_FABRICATOR, Ic2MassFabricatorScreen::new);
		MenuScreens.register(Ic2Menus.MINER, Ic2MinerScreen::new);
		MenuScreens.register(Ic2Menus.PUMP, Ic2PumpScreen::new);
		MenuScreens.register(Ic2Menus.PERSONAL_SAFE, Ic2PersonalSafeScreen::new);
		MenuScreens.register(Ic2Menus.TRADE_O_MAT, Ic2TradeOMatScreen::new);
		MenuScreens.register(Ic2Menus.ELECTROLYZER, Ic2ElectrolyzerScreen::new);
		MenuScreens.register(Ic2Menus.CROP_MATRON, Ic2CropMatronScreen::new);

		for (var menuType : Ic2Menus.ALL_GENERIC_MENUS) {
			MenuScreens.register(menuType, Ic2GenericMachineScreen::new);
		}
		Ic2GuidebookItem.setClientOpenHook(() -> Minecraft.getInstance().gui.setScreen(new Ic2GuidebookScreen()));
		ModelLayerRegistry.registerModelLayer(IC2_RUBBER_BOAT_LAYER, BoatModel::createBoatModel);
		ModelLayerRegistry.registerModelLayer(CARBON_BOAT_LAYER, BoatModel::createBoatModel);
		EntityRenderers.register(Ic2Entities.BATBOX_MINECART, ctx -> new MinecartRenderer(ctx, ModelLayers.MINECART));
		EntityRenderers.register(Ic2Entities.MFE_MINECART, ctx -> new MinecartRenderer(ctx, ModelLayers.MINECART));
		EntityRenderers.register(Ic2Entities.MFSU_MINECART, ctx -> new MinecartRenderer(ctx, ModelLayers.MINECART));
		EntityRenderers.register(Ic2Entities.PESU_MINECART, ctx -> new MinecartRenderer(ctx, ModelLayers.MINECART));
		EntityRenderers.register(Ic2Entities.ESU_MINECART, ctx -> new MinecartRenderer(ctx, ModelLayers.MINECART));
		EntityRenderers.register(Ic2Entities.ISU_MINECART, ctx -> new MinecartRenderer(ctx, ModelLayers.MINECART));
		EntityRenderers.register(Ic2Entities.IC2_RUBBER_BOAT, ctx -> new BoatRenderer(ctx, IC2_RUBBER_BOAT_LAYER));
		EntityRenderers.register(Ic2Entities.CARBON_BOAT, ctx -> new BoatRenderer(ctx, CARBON_BOAT_LAYER));
		Ic2ClientInputHandler.initialize();
	}
}
