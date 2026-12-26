package com.felgyle.ir.client.ic2;

import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.item.Ic2GuidebookItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;

/**
 * Registers ALL client GUI screens for IC2 Classic Stages 1–8 containers and the interactive IC2 Guidebook.
 */
public final class Ic2ClientIntegration {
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
		Ic2ClientInputHandler.initialize();
	}
}
