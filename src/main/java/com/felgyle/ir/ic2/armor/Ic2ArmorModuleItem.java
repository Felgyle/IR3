package com.felgyle.ir.ic2.armor;

import com.felgyle.ir.ic2.energy.EuItemHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/**
 * All 18 authentic IC2 Classic removable Armor Modules installable via the Armor Configurator
 * into any IC2 Electric Armor / Jetpack / Power Pack!
 */
public class Ic2ArmorModuleItem extends Item {
	public static final String TAG_MODULES = "ic2_armor_modules";

	public enum ModuleType {
		BASE("module_base", "Base housing for crafting Armor Modules"),
		AIR_REFILL("module_air_refill", "Infinite underwater oxygen supply"),
		AUTO_FEED("module_auto_feed", "Automatically restores hunger using EU"),
		CHARGER("module_charger", "Charges electric tools in inventory (+256 EU/t)"),
		ENERGY_HUD("module_energy_hud", "Displays live EU bar while wearing armor"),
		ENERGY_SHIELD("module_energy_shield", "+15% EU-powered damage absorption"),
		EXTINGUISH("module_extinguish", "Instantly extinguishes fire on wearer"),
		FOOD_STORAGE("module_food_storage", "Bonus nutrition & saturation reserve"),
		GOLDEN("module_golden", "Pacifies Piglins & grants golden luck"),
		JUMP_BOOST("module_jump_boost", "Grants Jump Boost II when boosting/sprinting"),
		LAVA_PROTECTION("module_lava_protection", "Negates Fire & Lava damage using EU"),
		LIGHT("module_light", "Continuous Night Vision illumination"),
		PARACHUTE("module_parachute", "Slow Falling parachute when falling"),
		POTION_PROTECTION("module_potion_protection", "Cures Poison, Wither, Blindness & Fatigue"),
		SONAR("module_sonar", "Highlights nearby mobs with Glowing sonar"),
		SPEED("module_speed", "Grants Speed II while sprinting"),
		STEP_ASSIST("module_step_assist", "Smooth 1-block automatic step assist"),
		WATER_WALKER("module_water_walker", "Swift swimming & water traversal boost");

		private final String id;
		private final String desc;

		ModuleType(final String id, final String desc) {
			this.id = id;
			this.desc = desc;
		}

		public String id() {
			return this.id;
		}

		public String desc() {
			return this.desc;
		}

		public static @Nullable ModuleType byId(final String id) {
			for (ModuleType m : values()) {
				if (m.id.equals(id)) {
					return m;
				}
			}
			return null;
		}
	}

	private final ModuleType moduleType;

	public Ic2ArmorModuleItem(final Properties properties, final ModuleType moduleType) {
		super(properties);
		this.moduleType = moduleType;
	}

	public ModuleType getModuleType() {
		return this.moduleType;
	}

	public static List<ModuleType> getInstalledModules(final ItemStack armorStack) {
		List<ModuleType> result = new ArrayList<>();
		if (armorStack.isEmpty()) return result;
		CustomData data = armorStack.get(DataComponents.CUSTOM_DATA);
		if (data == null) return result;
		String raw = data.copyTag().getStringOr(TAG_MODULES, "");
		if (raw.isEmpty()) return result;
		for (String part : raw.split(",")) {
			ModuleType mt = ModuleType.byId(part.trim());
			if (mt != null && mt != ModuleType.BASE) {
				result.add(mt);
			}
		}
		return result;
	}

	public static boolean hasModule(final ItemStack armorStack, final ModuleType type) {
		return getInstalledModules(armorStack).contains(type);
	}

	public static void setInstalledModules(final ItemStack armorStack, final List<ModuleType> modules) {
		StringBuilder sb = new StringBuilder();
		for (ModuleType m : modules) {
			if (m != null && m != ModuleType.BASE) {
				if (!sb.isEmpty()) sb.append(',');
				sb.append(m.id());
			}
		}
		String encoded = sb.toString();
		CustomData.update(DataComponents.CUSTOM_DATA, armorStack, tag -> {
			if (encoded.isEmpty()) {
				tag.remove(TAG_MODULES);
			} else {
				tag.putString(TAG_MODULES, encoded);
			}
		});
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		tooltipAdder.accept(Component.literal(this.moduleType.desc()).withStyle(ChatFormatting.AQUA));
		if (this.moduleType != ModuleType.BASE) {
			tooltipAdder.accept(Component.translatable("tooltip.ir.ic2.install_in_configurator").withStyle(ChatFormatting.GRAY));
		}
	}
}
