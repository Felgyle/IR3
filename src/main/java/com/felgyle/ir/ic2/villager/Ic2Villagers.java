package com.felgyle.ir.ic2.villager;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PoiHelper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.block.Block;

/**
 * Registers all 6 authentic IC2 Classic Villager Professions & POI workstations:
 * Greg, Electrical Engineer, Nuclear Engineer, Crop Farmer, Demolition Man, and Brewing Master.
 * Trade pools are loaded from data-driven MC 26.3 {@code data/ir/trade_set/<prof>/level_<1..5>.json}.
 */
public final class Ic2Villagers {
	public static final ResourceKey<PoiType> GREG_POI_KEY = poiKey("ic2_greg");
	public static final ResourceKey<PoiType> ELECTRICAL_POI_KEY = poiKey("ic2_electrical_engineer");
	public static final ResourceKey<PoiType> NUCLEAR_POI_KEY = poiKey("ic2_nuclear_engineer");
	public static final ResourceKey<PoiType> CROP_POI_KEY = poiKey("ic2_crop_farmer");
	public static final ResourceKey<PoiType> DEMOLITION_POI_KEY = poiKey("ic2_demolition_man");
	public static final ResourceKey<PoiType> BREWING_POI_KEY = poiKey("ic2_brewing_master");

	public static final ResourceKey<VillagerProfession> GREG_KEY = profKey("greg");
	public static final ResourceKey<VillagerProfession> ELECTRICAL_KEY = profKey("electrical_engineer");
	public static final ResourceKey<VillagerProfession> NUCLEAR_KEY = profKey("nuclear_engineer");
	public static final ResourceKey<VillagerProfession> CROP_KEY = profKey("crop_farmer");
	public static final ResourceKey<VillagerProfession> DEMOLITION_KEY = profKey("demolition_man");
	public static final ResourceKey<VillagerProfession> BREWING_KEY = profKey("brewing_master");

	public static PoiType GREG_POI;
	public static PoiType ELECTRICAL_POI;
	public static PoiType NUCLEAR_POI;
	public static PoiType CROP_POI;
	public static PoiType DEMOLITION_POI;
	public static PoiType BREWING_POI;

	public static VillagerProfession GREG;
	public static VillagerProfession ELECTRICAL_ENGINEER;
	public static VillagerProfession NUCLEAR_ENGINEER;
	public static VillagerProfession CROP_FARMER;
	public static VillagerProfession DEMOLITION_MAN;
	public static VillagerProfession BREWING_MASTER;

	private Ic2Villagers() {
	}

	public static void initialize() {
		GREG_POI = registerPoi(GREG_POI_KEY, Ic2Blocks.COLOSSAL_BASE);
		ELECTRICAL_POI = registerPoi(ELECTRICAL_POI_KEY, Ic2Blocks.CHARGING_BENCH_LV);
		NUCLEAR_POI = registerPoi(NUCLEAR_POI_KEY, Ic2Blocks.REACTOR_PLANNER);
		CROP_POI = registerPoi(CROP_POI_KEY, Ic2Blocks.CROP_MATRON);
		DEMOLITION_POI = registerPoi(DEMOLITION_POI_KEY, Ic2Blocks.INDUSTRIAL_TNT);
		BREWING_POI = registerPoi(BREWING_POI_KEY, Ic2Blocks.BOOZE_BARREL);

		GREG = registerProfession(GREG_KEY, GREG_POI_KEY, "greg", Ic2Sounds.WRENCH);
		ELECTRICAL_ENGINEER = registerProfession(ELECTRICAL_KEY, ELECTRICAL_POI_KEY, "electrical_engineer", Ic2Sounds.BATTERY);
		NUCLEAR_ENGINEER = registerProfession(NUCLEAR_KEY, NUCLEAR_POI_KEY, "nuclear_engineer", Ic2Sounds.GEIGER_LOW);
		CROP_FARMER = registerProfession(CROP_KEY, CROP_POI_KEY, "crop_farmer", SoundEvents.VILLAGER_WORK_FARMER);
		DEMOLITION_MAN = registerProfession(DEMOLITION_KEY, DEMOLITION_POI_KEY, "demolition_man", SoundEvents.TNT_PRIMED);
		BREWING_MASTER = registerProfession(BREWING_KEY, BREWING_POI_KEY, "brewing_master", SoundEvents.BREWING_STAND_BREW);
	}

	private static ResourceKey<PoiType> poiKey(final String name) {
		return ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, IndustrialReNew.id(name));
	}

	private static ResourceKey<VillagerProfession> profKey(final String name) {
		return ResourceKey.create(Registries.VILLAGER_PROFESSION, IndustrialReNew.id(name));
	}

	private static PoiType registerPoi(final ResourceKey<PoiType> key, final Block workstation) {
		return PoiHelper.register(key.identifier(), 1, 1, workstation);
	}

	private static VillagerProfession registerProfession(
		final ResourceKey<VillagerProfession> key,
		final ResourceKey<PoiType> poiKey,
		final String tradeFolder,
		final SoundEvent workSound
	) {
		Int2ObjectMap<ResourceKey<TradeSet>> levels = new Int2ObjectOpenHashMap<>();
		for (int lvl = 1; lvl <= 5; lvl++) {
			levels.put(lvl, ResourceKey.create(Registries.TRADE_SET, IndustrialReNew.id(tradeFolder + "/level_" + lvl)));
		}
		VillagerProfession prof = new VillagerProfession(
			Component.translatable("entity.minecraft.villager.ir." + tradeFolder),
			holder -> holder.is(poiKey),
			holder -> holder.is(poiKey),
			ImmutableSet.of(),
			ImmutableSet.of(),
			workSound,
			levels
		);
		return Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, key, prof);
	}
}
