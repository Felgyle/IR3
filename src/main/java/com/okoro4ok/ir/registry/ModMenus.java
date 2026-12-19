package com.okoro4ok.ir.registry;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.world.inventory.CrucibleMenu;
import com.okoro4ok.ir.world.inventory.SewingTableMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

/**
 * Registers custom container menu types for Industrial ReNew.
 */
public final class ModMenus {
	public static final MenuType<CrucibleMenu> CRUCIBLE = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("crucible"),
		new MenuType<>(CrucibleMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<SewingTableMenu> SEWING_TABLE = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("sewing_table"),
		new MenuType<>(SewingTableMenu::new, FeatureFlags.VANILLA_SET)
	);

	private ModMenus() {
	}

	public static void initialize() {
	}
}
