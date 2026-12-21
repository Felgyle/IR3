package com.felgyle.ir.registry;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.inventory.MailboxMenu;
import com.felgyle.ir.mail.inventory.PackageMenu;
import com.felgyle.ir.world.inventory.CrucibleMenu;
import com.felgyle.ir.world.inventory.SewingTableMenu;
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
	public static final MenuType<MailboxMenu> MAILBOX = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("mailbox"),
		new MenuType<>(MailboxMenu::new, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<PackageMenu> PACKAGE_PACKING = Registry.register(
		BuiltInRegistries.MENU,
		IndustrialReNew.id("package_packing"),
		new MenuType<>(PackageMenu::new, FeatureFlags.VANILLA_SET)
	);

	private ModMenus() {
	}

	public static void initialize() {
	}
}
