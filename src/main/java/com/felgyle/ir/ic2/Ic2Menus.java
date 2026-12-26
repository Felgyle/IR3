package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.menu.Ic2CropMatronMenu;
import com.felgyle.ir.ic2.menu.Ic2ElectrolyzerMenu;
import com.felgyle.ir.ic2.menu.Ic2GeneratorMenu;
import com.felgyle.ir.ic2.menu.Ic2IronFurnaceMenu;
import com.felgyle.ir.ic2.menu.Ic2MachineMenu;
import com.felgyle.ir.ic2.menu.Ic2MassFabricatorMenu;
import com.felgyle.ir.ic2.menu.Ic2MinerMenu;
import com.felgyle.ir.ic2.menu.Ic2PersonalSafeMenu;
import com.felgyle.ir.ic2.menu.Ic2PumpMenu;
import com.felgyle.ir.ic2.menu.Ic2ReactorMenu;
import com.felgyle.ir.ic2.menu.Ic2StorageMenu;
import com.felgyle.ir.ic2.menu.Ic2TradeOMatMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

/**
 * Registers all Stage 1 IC2 Classic container menu types.
 */
public final class Ic2Menus {
	public static final MenuType<Ic2GeneratorMenu> GENERATOR = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_generator"),
		new MenuType<>(Ic2GeneratorMenu::clientStandard, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2GeneratorMenu> GEOTHERMAL = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_geothermal"),
		new MenuType<>(Ic2GeneratorMenu::clientGeothermal, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2GeneratorMenu> SOLAR = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_solar"),
		new MenuType<>(Ic2GeneratorMenu::clientSolar, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2GeneratorMenu> WATER_MILL = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_water_mill"),
		new MenuType<>(Ic2GeneratorMenu::clientWaterMill, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2StorageMenu> STORAGE = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_storage"),
		new MenuType<>(Ic2StorageMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2IronFurnaceMenu> IRON_FURNACE = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_iron_furnace"),
		new MenuType<>(Ic2IronFurnaceMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2MachineMenu> MACHINE = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_machine"),
		new MenuType<>(Ic2MachineMenu::clientStandard, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2MachineMenu> INDUCTION_FURNACE = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_induction_furnace"),
		new MenuType<>(Ic2MachineMenu::clientInduction, FeatureFlags.VANILLA_SET)
	);
	// Stage 3 Menus
	public static final MenuType<Ic2ReactorMenu> NUCLEAR_REACTOR = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_nuclear_reactor"),
		new MenuType<>(Ic2ReactorMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2MassFabricatorMenu> MASS_FABRICATOR = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_mass_fabricator"),
		new MenuType<>(Ic2MassFabricatorMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2MinerMenu> MINER = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_miner"),
		new MenuType<>(Ic2MinerMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2PumpMenu> PUMP = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_pump"),
		new MenuType<>(Ic2PumpMenu::new, FeatureFlags.VANILLA_SET)
	);
	// Stage 4 Menus
	public static final MenuType<Ic2PersonalSafeMenu> PERSONAL_SAFE = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_personal_safe"),
		new MenuType<>(Ic2PersonalSafeMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2TradeOMatMenu> TRADE_O_MAT = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_trade_o_mat"),
		new MenuType<>(Ic2TradeOMatMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2ElectrolyzerMenu> ELECTROLYZER = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_electrolyzer"),
		new MenuType<>(Ic2ElectrolyzerMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2CropMatronMenu> CROP_MATRON = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("ic2_crop_matron"),
		new MenuType<>(Ic2CropMatronMenu::new, FeatureFlags.VANILLA_SET)
	);

	private Ic2Menus() {
	}

	public static void initialize() {
	}
}
