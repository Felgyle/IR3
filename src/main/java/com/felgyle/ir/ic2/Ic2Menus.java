package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.menu.Ic2CropMatronMenu;
import com.felgyle.ir.ic2.menu.Ic2ElectrolyzerMenu;
import com.felgyle.ir.ic2.menu.Ic2GeneratorMenu;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2IronFurnaceMenu;
import com.felgyle.ir.ic2.menu.Ic2MachineMenu;
import com.felgyle.ir.ic2.menu.Ic2MassFabricatorMenu;
import com.felgyle.ir.ic2.menu.Ic2MinerMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import com.felgyle.ir.ic2.menu.Ic2PersonalSafeMenu;
import com.felgyle.ir.ic2.menu.Ic2PumpMenu;
import com.felgyle.ir.ic2.menu.Ic2ReactorMenu;
import com.felgyle.ir.ic2.menu.Ic2StorageMenu;
import com.felgyle.ir.ic2.menu.Ic2TradeOMatMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

/**
 * Registers ALL IC2 Classic container menu types (Stages 1–8).
 */
public final class Ic2Menus {
	public static final MenuType<Ic2GeneratorMenu> GENERATOR = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_generator"),
		new MenuType<>(Ic2GeneratorMenu::clientStandard, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2GeneratorMenu> GEOTHERMAL = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_geothermal"),
		new MenuType<>(Ic2GeneratorMenu::clientGeothermal, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2GeneratorMenu> SOLAR = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_solar"),
		new MenuType<>(Ic2GeneratorMenu::clientSolar, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2GeneratorMenu> WATER_MILL = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_water_mill"),
		new MenuType<>(Ic2GeneratorMenu::clientWaterMill, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2StorageMenu> STORAGE = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_storage"),
		new MenuType<>(Ic2StorageMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2IronFurnaceMenu> IRON_FURNACE = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_iron_furnace"),
		new MenuType<>(Ic2IronFurnaceMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2MachineMenu> MACHINE = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_machine"),
		new MenuType<>(Ic2MachineMenu::clientStandard, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2MachineMenu> INDUCTION_FURNACE = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_induction_furnace"),
		new MenuType<>(Ic2MachineMenu::clientInduction, FeatureFlags.VANILLA_SET)
	);
	// Stage 3 Menus
	public static final MenuType<Ic2ReactorMenu> NUCLEAR_REACTOR = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_nuclear_reactor"),
		new MenuType<>(Ic2ReactorMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2MassFabricatorMenu> MASS_FABRICATOR = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_mass_fabricator"),
		new MenuType<>(Ic2MassFabricatorMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2MinerMenu> MINER = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_miner"),
		new MenuType<>(Ic2MinerMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2PumpMenu> PUMP = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_pump"),
		new MenuType<>(Ic2PumpMenu::new, FeatureFlags.VANILLA_SET)
	);
	// Stage 4 Menus
	public static final MenuType<Ic2PersonalSafeMenu> PERSONAL_SAFE = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_personal_safe"),
		new MenuType<>(Ic2PersonalSafeMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2TradeOMatMenu> TRADE_O_MAT = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_trade_o_mat"),
		new MenuType<>(Ic2TradeOMatMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2ElectrolyzerMenu> ELECTROLYZER = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_electrolyzer"),
		new MenuType<>(Ic2ElectrolyzerMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<Ic2CropMatronMenu> CROP_MATRON = Registry.register(
		BuiltInRegistries.MENU, IndustrialReNew.id("ic2_crop_matron"),
		new MenuType<>(Ic2CropMatronMenu::new, FeatureFlags.VANILLA_SET)
	);

	// Stages 5–8 Generic Panel Menus
	public static final List<MenuType<Ic2GenericMachineMenu>> ALL_GENERIC_MENUS = new ArrayList<>();

	public static final MenuType<Ic2GenericMachineMenu> AUTO_CRAFTER = registerGeneric("ic2_auto_crafter", Ic2PanelLayout.AUTO_CRAFTER);
	public static final MenuType<Ic2GenericMachineMenu> ENCHANTER = registerGeneric("ic2_electric_enchanter", Ic2PanelLayout.ENCHANTER);
	public static final MenuType<Ic2GenericMachineMenu> FISHER = registerGeneric("ic2_electric_fisher", Ic2PanelLayout.FISHER);
	public static final MenuType<Ic2GenericMachineMenu> VILLAGER_O_MAT = registerGeneric("ic2_villager_o_mat", Ic2PanelLayout.VILLAGER_O_MAT);
	public static final MenuType<Ic2GenericMachineMenu> URANIUM_ENRICHER = registerGeneric("ic2_uranium_enricher", Ic2PanelLayout.URANIUM_ENRICHER);
	public static final MenuType<Ic2GenericMachineMenu> ROCKET_MINER = registerGeneric("ic2_rocket_miner", Ic2PanelLayout.ROCKET_MINER);
	public static final MenuType<Ic2GenericMachineMenu> CROP_HARVESTER = registerGeneric("ic2_crop_harvester", Ic2PanelLayout.CROP_HARVESTER);
	public static final MenuType<Ic2GenericMachineMenu> CROP_LIBRARY = registerGeneric("ic2_crop_library", Ic2PanelLayout.CROP_LIBRARY);
	public static final MenuType<Ic2GenericMachineMenu> CHARGING_BENCH = registerGeneric("ic2_charging_bench", Ic2PanelLayout.CHARGING_BENCH);
	public static final MenuType<Ic2GenericMachineMenu> BATTERY_STATION = registerGeneric("ic2_battery_station", Ic2PanelLayout.BATTERY_STATION);
	public static final MenuType<Ic2GenericMachineMenu> STEAM_REACTOR = registerGeneric("ic2_steam_reactor", Ic2PanelLayout.STEAM_REACTOR);
	public static final MenuType<Ic2GenericMachineMenu> STEAM_TURBINE = registerGeneric("ic2_steam_turbine", Ic2PanelLayout.STEAM_TURBINE);
	public static final MenuType<Ic2GenericMachineMenu> PLASMAFIER = registerGeneric("ic2_plasmafier", Ic2PanelLayout.PLASMAFIER);
	public static final MenuType<Ic2GenericMachineMenu> FUSION_REACTOR = registerGeneric("ic2_fusion_reactor", Ic2PanelLayout.FUSION_REACTOR);
	public static final MenuType<Ic2GenericMachineMenu> ENERGY_O_MAT = registerGeneric("ic2_energy_o_mat", Ic2PanelLayout.ENERGY_O_MAT);
	public static final MenuType<Ic2GenericMachineMenu> FLUID_O_MAT = registerGeneric("ic2_fluid_o_mat", Ic2PanelLayout.FLUID_O_MAT);
	public static final MenuType<Ic2GenericMachineMenu> PERSONAL_TANK = registerGeneric("ic2_personal_tank", Ic2PanelLayout.PERSONAL_TANK);
	public static final MenuType<Ic2GenericMachineMenu> TELEPORTER_HUB = registerGeneric("ic2_teleporter_hub", Ic2PanelLayout.TELEPORTER_HUB);
	public static final MenuType<Ic2GenericMachineMenu> ARMOR_CONFIGURATOR = registerGeneric("ic2_armor_configurator", Ic2PanelLayout.ARMOR_CONFIGURATOR);
	public static final MenuType<Ic2GenericMachineMenu> INDUSTRIAL_WORKTABLE = registerGeneric("ic2_industrial_worktable", Ic2PanelLayout.INDUSTRIAL_WORKTABLE);
	public static final MenuType<Ic2GenericMachineMenu> TOOLBOX = registerGeneric("ic2_toolbox", Ic2PanelLayout.TOOLBOX);
	public static final MenuType<Ic2GenericMachineMenu> TUBE_FILTER = registerGeneric("ic2_tube_filter", Ic2PanelLayout.TUBE_FILTER);

	private static MenuType<Ic2GenericMachineMenu> registerGeneric(final String id, final Ic2PanelLayout layout) {
		final MenuType<Ic2GenericMachineMenu>[] holder = new MenuType[1];
		MenuType<Ic2GenericMachineMenu> type = Registry.register(
			BuiltInRegistries.MENU,
			IndustrialReNew.id(id),
			new MenuType<>((cid, inv) -> Ic2GenericMachineMenu.client(holder[0], layout, cid, inv), FeatureFlags.VANILLA_SET)
		);
		holder[0] = type;
		ALL_GENERIC_MENUS.add(type);
		return type;
	}

	private Ic2Menus() {
	}

	public static void initialize() {
	}
}
