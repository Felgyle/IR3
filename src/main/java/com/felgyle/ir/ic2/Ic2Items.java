package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.armor.FuelJetpackItem;
import com.felgyle.ir.ic2.armor.Ic2ArmorAssets;
import com.felgyle.ir.ic2.armor.Ic2ArmorModuleItem;
import com.felgyle.ir.ic2.armor.Ic2ElectricArmorItem;
import com.felgyle.ir.ic2.crop.CropSeedBagItem;
import com.felgyle.ir.ic2.crop.CropnalyzerItem;
import com.felgyle.ir.ic2.crop.Ic2CropSpecies;
import com.felgyle.ir.ic2.crop.Ic2DrinkItem;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.entity.Ic2EnergyMinecartEntity;
import com.felgyle.ir.ic2.entity.Ic2EnergyMinecartItem;
import com.felgyle.ir.ic2.entity.Ic2Entities;
import com.felgyle.ir.ic2.item.BatteryItem;
import com.felgyle.ir.ic2.item.CfSprayerItem;
import com.felgyle.ir.ic2.item.ChainsawItem;
import com.felgyle.ir.ic2.item.DynamiteItem;
import com.felgyle.ir.ic2.item.ElectricHoeItem;
import com.felgyle.ir.ic2.item.ElectricTreetapItem;
import com.felgyle.ir.ic2.item.ElectricWrenchItem;
import com.felgyle.ir.ic2.item.EuReaderItem;
import com.felgyle.ir.ic2.item.FluidCellItem;
import com.felgyle.ir.ic2.item.FrequencyTransmitterItem;
import com.felgyle.ir.ic2.item.Ic2GuidebookItem;
import com.felgyle.ir.ic2.item.InsulationCutterItem;
import com.felgyle.ir.ic2.item.MiningDrillItem;
import com.felgyle.ir.ic2.item.MiningLaserItem;
import com.felgyle.ir.ic2.item.NanoSaberItem;
import com.felgyle.ir.ic2.item.OreScannerItem;
import com.felgyle.ir.ic2.item.ScrapBoxItem;
import com.felgyle.ir.ic2.item.TfbpItem;
import com.felgyle.ir.ic2.item.TreetapItem;
import com.felgyle.ir.ic2.item.UpgradeItem;
import com.felgyle.ir.ic2.item.WrenchItem;
import com.felgyle.ir.ic2.reactor.ReactorComponentItem;
import com.felgyle.ir.ic2.transport.TubeConfiguratorItem;
import com.felgyle.ir.ic2.util.Ic2ExtraGadgetItems;
import com.felgyle.ir.ic2.util.Ic2MonitorCardItem;
import com.felgyle.ir.ic2.util.Ic2ShieldItem;
import com.felgyle.ir.ic2.util.JackhammerItem;
import com.felgyle.ir.ic2.util.PainterItem;
import com.felgyle.ir.ic2.util.PrecisionWrenchItem;
import com.felgyle.ir.ic2.util.ToolboxItem;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Registers ALL IC2 Classic items, block items, tools, batteries, armor, modules, crops, drinks,
 * transport tubes/pipes, and the IC2 Classic Creative Tab (Stages 1–8).
 */
public final class Ic2Items {
	// ================= BLOCK ITEMS: CABLES (14) =================
	public static final Item TIN_CABLE = registerBlock("tin_cable", Ic2Blocks.TIN_CABLE);
	public static final Item COPPER_CABLE = registerBlock("copper_cable", Ic2Blocks.COPPER_CABLE);
	public static final Item INSULATED_COPPER_CABLE = registerBlock("insulated_copper_cable", Ic2Blocks.INSULATED_COPPER_CABLE);
	public static final Item GOLD_CABLE = registerBlock("gold_cable", Ic2Blocks.GOLD_CABLE);
	public static final Item INSULATED_GOLD_CABLE = registerBlock("insulated_gold_cable", Ic2Blocks.INSULATED_GOLD_CABLE);
	public static final Item DOUBLE_INSULATED_GOLD_CABLE = registerBlock("double_insulated_gold_cable", Ic2Blocks.DOUBLE_INSULATED_GOLD_CABLE);
	public static final Item HV_CABLE = registerBlock("hv_cable", Ic2Blocks.HV_CABLE);
	public static final Item INSULATED_HV_CABLE = registerBlock("insulated_hv_cable", Ic2Blocks.INSULATED_HV_CABLE);
	public static final Item TRIPLE_INSULATED_HV_CABLE = registerBlock("triple_insulated_hv_cable", Ic2Blocks.TRIPLE_INSULATED_HV_CABLE);
	public static final Item GLASS_FIBRE_CABLE = registerBlock("glass_fibre_cable", Ic2Blocks.GLASS_FIBRE_CABLE);
	public static final Item DETECTOR_CABLE = registerBlock("detector_cable", Ic2Blocks.DETECTOR_CABLE);
	public static final Item SPLITTER_CABLE = registerBlock("splitter_cable", Ic2Blocks.SPLITTER_CABLE);
	public static final Item SUPER_CONDUCTOR_CABLE = registerBlock("super_conductor_cable", Ic2Blocks.SUPER_CONDUCTOR_CABLE);
	public static final Item PLASMA_CABLE = registerBlock("plasma_cable", Ic2Blocks.PLASMA_CABLE);

	// ================= BLOCK ITEMS: CASINGS (3) =================
	public static final Item MACHINE_BLOCK = registerBlock("machine_block", Ic2Blocks.MACHINE_BLOCK);
	public static final Item ADVANCED_MACHINE_BLOCK = registerBlock("advanced_machine_block", Ic2Blocks.ADVANCED_MACHINE_BLOCK);
	public static final Item COLOSSAL_BASE = registerBlock("colossal_base", Ic2Blocks.COLOSSAL_BASE);

	// ================= BLOCK ITEMS: GENERATORS (17) =================
	public static final Item GENERATOR = registerBlock("generator", Ic2Blocks.GENERATOR);
	public static final Item GEOTHERMAL_GENERATOR = registerBlock("geothermal_generator", Ic2Blocks.GEOTHERMAL_GENERATOR);
	public static final Item SOLAR_PANEL = registerBlock("solar_panel", Ic2Blocks.SOLAR_PANEL);
	public static final Item LV_SOLAR_PANEL = registerBlock("lv_solar_panel", Ic2Blocks.LV_SOLAR_PANEL);
	public static final Item MV_SOLAR_PANEL = registerBlock("mv_solar_panel", Ic2Blocks.MV_SOLAR_PANEL);
	public static final Item HV_SOLAR_PANEL = registerBlock("hv_solar_panel", Ic2Blocks.HV_SOLAR_PANEL);
	public static final Item WATER_MILL = registerBlock("water_mill", Ic2Blocks.WATER_MILL);
	public static final Item WIND_MILL = registerBlock("wind_mill", Ic2Blocks.WIND_MILL);
	public static final Item LV_WATER_MILL = registerBlock("lv_water_mill", Ic2Blocks.LV_WATER_MILL);
	public static final Item MV_WATER_MILL = registerBlock("mv_water_mill", Ic2Blocks.MV_WATER_MILL);
	public static final Item HV_WATER_MILL = registerBlock("hv_water_mill", Ic2Blocks.HV_WATER_MILL);
	public static final Item OCEAN_GENERATOR = registerBlock("ocean_generator", Ic2Blocks.OCEAN_GENERATOR);
	public static final Item WAVE_GENERATOR = registerBlock("wave_generator", Ic2Blocks.WAVE_GENERATOR);
	public static final Item THERMAL_GENERATOR = registerBlock("thermal_generator", Ic2Blocks.THERMAL_GENERATOR);
	public static final Item SLAG_GENERATOR = registerBlock("slag_generator", Ic2Blocks.SLAG_GENERATOR);
	public static final Item LIQUID_FUEL_GENERATOR = registerBlock("liquid_fuel_generator", Ic2Blocks.LIQUID_FUEL_GENERATOR);
	public static final Item WIND_TURBINE = registerBlock("wind_turbine", Ic2Blocks.WIND_TURBINE);

	// ================= BLOCK ITEMS: STORAGES (9) & TRANSFORMERS (6) =================
	public static final Item BATBOX = registerBlock("batbox", Ic2Blocks.BATBOX);
	public static final Item MFE = registerBlock("mfe", Ic2Blocks.MFE);
	public static final Item MFSU = registerBlock("mfsu", Ic2Blocks.MFSU);
	public static final Item PESU = registerBlock("pesu", Ic2Blocks.PESU);
	public static final Item ESU = registerBlock("esu", Ic2Blocks.ESU);
	public static final Item ISU = registerBlock("isu", Ic2Blocks.ISU);
	public static final Item PERSONAL_BATBOX = registerBlock("personal_batbox", Ic2Blocks.PERSONAL_BATBOX);
	public static final Item PERSONAL_MFE = registerBlock("personal_mfe", Ic2Blocks.PERSONAL_MFE);
	public static final Item PERSONAL_MFSU = registerBlock("personal_mfsu", Ic2Blocks.PERSONAL_MFSU);
	public static final Item LV_TRANSFORMER = registerBlock("lv_transformer", Ic2Blocks.LV_TRANSFORMER);
	public static final Item MV_TRANSFORMER = registerBlock("mv_transformer", Ic2Blocks.MV_TRANSFORMER);
	public static final Item HV_TRANSFORMER = registerBlock("hv_transformer", Ic2Blocks.HV_TRANSFORMER);
	public static final Item EV_TRANSFORMER = registerBlock("ev_transformer", Ic2Blocks.EV_TRANSFORMER);
	public static final Item IV_TRANSFORMER = registerBlock("iv_transformer", Ic2Blocks.IV_TRANSFORMER);
	public static final Item ADJUSTABLE_TRANSFORMER = registerBlock("adjustable_transformer", Ic2Blocks.ADJUSTABLE_TRANSFORMER);

	// ================= BLOCK ITEMS: MACHINES (26) =================
	public static final Item IRON_FURNACE = registerBlock("iron_furnace", Ic2Blocks.IRON_FURNACE);
	public static final Item ELECTRIC_FURNACE = registerBlock("electric_furnace", Ic2Blocks.ELECTRIC_FURNACE);
	public static final Item MACERATOR = registerBlock("macerator", Ic2Blocks.MACERATOR);
	public static final Item EXTRACTOR = registerBlock("extractor", Ic2Blocks.EXTRACTOR);
	public static final Item COMPRESSOR = registerBlock("compressor", Ic2Blocks.COMPRESSOR);
	public static final Item RECYCLER = registerBlock("recycler", Ic2Blocks.RECYCLER);
	public static final Item INDUCTION_FURNACE = registerBlock("induction_furnace", Ic2Blocks.INDUCTION_FURNACE);
	public static final Item ROTARY_MACERATOR = registerBlock("rotary_macerator", Ic2Blocks.ROTARY_MACERATOR);
	public static final Item SINGULARITY_COMPRESSOR = registerBlock("singularity_compressor", Ic2Blocks.SINGULARITY_COMPRESSOR);
	public static final Item CENTRIFUGAL_EXTRACTOR = registerBlock("centrifugal_extractor", Ic2Blocks.CENTRIFUGAL_EXTRACTOR);
	public static final Item COMPACTING_RECYCLER = registerBlock("compacting_recycler", Ic2Blocks.COMPACTING_RECYCLER);
	public static final Item SAWMILL = registerBlock("sawmill", Ic2Blocks.SAWMILL);
	public static final Item ALLOY_SMELTER = registerBlock("alloy_smelter", Ic2Blocks.ALLOY_SMELTER);
	public static final Item CANNER = registerBlock("canner", Ic2Blocks.CANNER);
	public static final Item VACUUM_CANNER = registerBlock("vacuum_canner", Ic2Blocks.VACUUM_CANNER);
	public static final Item ELECTRIC_BLAST_FURNACE = registerBlock("electric_blast_furnace", Ic2Blocks.ELECTRIC_BLAST_FURNACE);
	public static final Item ELECTRIC_SMOKER = registerBlock("electric_smoker", Ic2Blocks.ELECTRIC_SMOKER);
	public static final Item RARE_EARTH_EXTRACTOR = registerBlock("rare_earth_extractor", Ic2Blocks.RARE_EARTH_EXTRACTOR);
	public static final Item ORE_WASHER = registerBlock("ore_washer", Ic2Blocks.ORE_WASHER);
	public static final Item REFINERY = registerBlock("refinery", Ic2Blocks.REFINERY);
	public static final Item WOOD_GASIFICATOR = registerBlock("wood_gasificator", Ic2Blocks.WOOD_GASIFICATOR);
	public static final Item COLOSSAL_FURNACE = registerBlock("colossal_furnace", Ic2Blocks.COLOSSAL_FURNACE);
	public static final Item COLOSSAL_MACERATOR = registerBlock("colossal_macerator", Ic2Blocks.COLOSSAL_MACERATOR);
	public static final Item COLOSSAL_COMPRESSOR = registerBlock("colossal_compressor", Ic2Blocks.COLOSSAL_COMPRESSOR);
	public static final Item COLOSSAL_EXTRACTOR = registerBlock("colossal_extractor", Ic2Blocks.COLOSSAL_EXTRACTOR);
	public static final Item COLOSSAL_RECYCLER = registerBlock("colossal_recycler", Ic2Blocks.COLOSSAL_RECYCLER);

	// Core IC2 Tools & Guidebook
	public static final Item IC2_GUIDEBOOK = register("ic2_guidebook", Ic2GuidebookItem::new,
		new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON));
	public static final Item TREETAP = register("treetap", TreetapItem::new, new Item.Properties().durability(32));
	public static final Item WRENCH = register("wrench", WrenchItem::new, new Item.Properties().durability(128));
	public static final Item INSULATION_CUTTER = register("insulation_cutter", InsulationCutterItem::new, new Item.Properties().durability(64));
	public static final Item EU_READER = register("eu_reader", EuReaderItem::new, new Item.Properties().stacksTo(1));

	// Batteries & Energy Crystals
	public static final BatteryItem SINGLE_USE_BATTERY = register("single_use_battery",
		props -> new BatteryItem(props, 1000, EuTier.LV, 32, true), new Item.Properties().stacksTo(16));
	public static final BatteryItem RE_BATTERY = register("re_battery",
		props -> new BatteryItem(props, 10_000, EuTier.LV, 100, false), new Item.Properties().stacksTo(1));
	public static final BatteryItem ENERGY_CRYSTAL = register("energy_crystal",
		props -> new BatteryItem(props, 100_000, EuTier.MV, 250, false), new Item.Properties().stacksTo(1));
	public static final BatteryItem GLOWTRONIC_CRYSTAL = register("glowtronic_crystal",
		props -> new BatteryItem(props, 250_000, EuTier.MV, 512, false), new Item.Properties().stacksTo(1));
	public static final BatteryItem LAPOTRON_CRYSTAL = register("lapotron_crystal",
		props -> new BatteryItem(props, 1_000_000, EuTier.HV, 1000, false), new Item.Properties().stacksTo(1));
	public static final BatteryItem PESD = register("pesd",
		props -> new BatteryItem(props, 2_000_000, EuTier.EV, 4096, false), new Item.Properties().stacksTo(1));
	public static final BatteryItem UESC = register("uesc",
		props -> new BatteryItem(props, 10_000_000, EuTier.IV, 16384, false), new Item.Properties().stacksTo(1));

	// Core Materials & Components
	public static final Item RUBBER = register("rubber", Item::new, new Item.Properties());
	public static final Item REFINED_IRON_INGOT = register("refined_iron_ingot", Item::new, new Item.Properties());
	public static final Item ELECTRONIC_CIRCUIT = register("electronic_circuit", Item::new, new Item.Properties());
	public static final Item ADVANCED_CIRCUIT = register("advanced_circuit", Item::new, new Item.Properties());
	public static final Item MIXED_METAL_INGOT = register("mixed_metal_ingot", Item::new, new Item.Properties());
	public static final Item ADVANCED_ALLOY = register("advanced_alloy", Item::new, new Item.Properties());
	public static final Item CARBON_FIBER = register("carbon_fiber", Item::new, new Item.Properties());
	public static final Item CARBON_MESH = register("carbon_mesh", Item::new, new Item.Properties());
	public static final Item CARBON_PLATE = register("carbon_plate", Item::new, new Item.Properties());
	public static final Item COAL_DUST = register("coal_dust", Item::new, new Item.Properties());
	public static final Item IRON_DUST = register("iron_dust", Item::new, new Item.Properties());
	public static final Item GOLD_DUST = register("gold_dust", Item::new, new Item.Properties());
	public static final Item COPPER_DUST = register("copper_dust", Item::new, new Item.Properties());
	public static final Item OBSIDIAN_DUST = register("obsidian_dust", Item::new, new Item.Properties());
	public static final Item COAL_BALL = register("coal_ball", Item::new, new Item.Properties());
	public static final Item COMPRESSED_COAL_BALL = register("compressed_coal_ball", Item::new, new Item.Properties());
	public static final Item COAL_CHUNK = register("coal_chunk", Item::new, new Item.Properties());
	public static final Item INDUSTRIAL_DIAMOND = register("industrial_diamond", Item::new, new Item.Properties());
	public static final Item SCRAP = register("scrap", Item::new, new Item.Properties());
	public static final Item SCRAP_BOX = register("scrap_box", ScrapBoxItem::new, new Item.Properties());
	public static final Item RARE_EARTH_CHUNK = register("rare_earth_chunk", Item::new, new Item.Properties());
	public static final Item TURBINE_BLADE = register("turbine_blade", Item::new, new Item.Properties());
	public static final Item PLASMA_CORE = register("plasma_core", Item::new, new Item.Properties());

	// Fluid Cells
	public static final Item EMPTY_CELL = register("empty_cell", props -> new FluidCellItem(props, FluidCellItem.Content.EMPTY), new Item.Properties());
	public static final Item WATER_CELL = register("water_cell", props -> new FluidCellItem(props, FluidCellItem.Content.WATER), new Item.Properties());
	public static final Item LAVA_CELL = register("lava_cell", props -> new FluidCellItem(props, FluidCellItem.Content.LAVA), new Item.Properties());
	public static final Item COALFUEL_CELL = register("coalfuel_cell", Item::new, new Item.Properties());
	public static final Item FUEL_CELL = register("fuel_cell", Item::new, new Item.Properties());
	public static final Item BIO_FUEL_CELL = register("bio_fuel_cell", Item::new, new Item.Properties());
	public static final Item WOODGAS_CELL = register("woodgas_cell", Item::new, new Item.Properties());
	public static final Item PLASMA_CELL = register("plasma_cell", Item::new, new Item.Properties());

	// Machine Upgrades
	public static final Item OVERCLOCKER_UPGRADE = register("overclocker_upgrade",
		props -> new UpgradeItem(props, UpgradeItem.Type.OVERCLOCKER), new Item.Properties().stacksTo(16));
	public static final Item TRANSFORMER_UPGRADE = register("transformer_upgrade",
		props -> new UpgradeItem(props, UpgradeItem.Type.TRANSFORMER), new Item.Properties().stacksTo(4));
	public static final Item ENERGY_STORAGE_UPGRADE = register("energy_storage_upgrade",
		props -> new UpgradeItem(props, UpgradeItem.Type.ENERGY_STORAGE), new Item.Properties().stacksTo(16));
	public static final Item EJECTOR_UPGRADE = register("ejector_upgrade",
		props -> new UpgradeItem(props, UpgradeItem.Type.EJECTOR), new Item.Properties().stacksTo(1));

	// ================= STAGE 2: MATERIALS, ELECTRIC TOOLS & ARMOR =================
	public static final Item IRIDIUM_ORE = register("iridium_ore", Item::new, new Item.Properties());
	public static final Item IRIDIUM_PLATE = register("iridium_plate", Item::new, new Item.Properties());

	public static final MiningDrillItem MINING_DRILL = register("mining_drill",
		props -> new MiningDrillItem(props, MiningDrillItem.DrillTier.MINING), new Item.Properties().stacksTo(1));
	public static final MiningDrillItem DIAMOND_DRILL = register("diamond_drill",
		props -> new MiningDrillItem(props, MiningDrillItem.DrillTier.DIAMOND), new Item.Properties().stacksTo(1));
	public static final MiningDrillItem IRIDIUM_DRILL = register("iridium_drill",
		props -> new MiningDrillItem(props, MiningDrillItem.DrillTier.IRIDIUM), new Item.Properties().stacksTo(1));
	public static final ChainsawItem CHAINSAW = register("chainsaw", ChainsawItem::new, new Item.Properties().stacksTo(1));
	public static final ElectricWrenchItem ELECTRIC_WRENCH = register("electric_wrench", ElectricWrenchItem::new, new Item.Properties().stacksTo(1));
	public static final ElectricTreetapItem ELECTRIC_TREETAP = register("electric_treetap", ElectricTreetapItem::new, new Item.Properties().stacksTo(1));
	public static final ElectricHoeItem ELECTRIC_HOE = register("electric_hoe", ElectricHoeItem::new, new Item.Properties().stacksTo(1));
	public static final MiningLaserItem MINING_LASER = register("mining_laser", MiningLaserItem::new, new Item.Properties().stacksTo(1));
	public static final NanoSaberItem NANO_SABER = register("nano_saber", NanoSaberItem::new, new Item.Properties().stacksTo(1));
	public static final OreScannerItem OD_SCANNER = register("od_scanner", props -> new OreScannerItem(props, false), new Item.Properties().stacksTo(1));
	public static final OreScannerItem OV_SCANNER = register("ov_scanner", props -> new OreScannerItem(props, true), new Item.Properties().stacksTo(1));

	public static final Item RUBBER_BOOTS = register("rubber_boots", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.RUBBER_MATERIAL, ArmorType.BOOTS));
	public static final Item SCUBA_HELMET = register("scuba_helmet", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.HAZMAT_MATERIAL, ArmorType.HELMET));
	public static final Item HAZMAT_SUIT = register("hazmat_suit", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.HAZMAT_MATERIAL, ArmorType.CHESTPLATE));
	public static final Item HAZMAT_LEGGINGS = register("hazmat_leggings", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.HAZMAT_MATERIAL, ArmorType.LEGGINGS));

	public static final Item COMPOSITE_HELMET = register("composite_helmet", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.COMPOSITE_MATERIAL, ArmorType.HELMET));
	public static final Item COMPOSITE_VEST = register("composite_vest", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.COMPOSITE_MATERIAL, ArmorType.CHESTPLATE));
	public static final Item COMPOSITE_PANTS = register("composite_pants", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.COMPOSITE_MATERIAL, ArmorType.LEGGINGS));
	public static final Item COMPOSITE_BOOTS = register("composite_boots", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.COMPOSITE_MATERIAL, ArmorType.BOOTS));

	public static final Item SOLAR_HELMET = register("solar_helmet", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.SOLAR_MATERIAL, ArmorType.HELMET));
	public static final Item ADVANCED_SOLAR_HELMET = register("advanced_solar_helmet", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.SOLAR_MATERIAL, ArmorType.HELMET));
	public static final Item STATIC_BOOTS = register("static_boots", Item::new,
		new Item.Properties().humanoidArmor(Ic2ArmorAssets.RUBBER_MATERIAL, ArmorType.BOOTS));

	public static final FuelJetpackItem JETPACK = register("jetpack", FuelJetpackItem::new,
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.JETPACK_FUEL, SoundEvents.ARMOR_EQUIP_IRON, 2, 0.0F, 0.0F, "jetpack"));
	public static final Ic2ElectricArmorItem ELECTRIC_JETPACK = register("electric_jetpack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.ELECTRIC_JETPACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.JETPACK_ELECTRIC, SoundEvents.ARMOR_EQUIP_IRON, 2, 0.0F, 0.0F, "electric_jetpack"));
	public static final Ic2ElectricArmorItem NUCLEAR_JETPACK = register("nuclear_jetpack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.NUCLEAR_JETPACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.JETPACK_NUCLEAR, SoundEvents.ARMOR_EQUIP_DIAMOND, 4, 1.0F, 0.0F, "nuclear_jetpack"));
	public static final Ic2ElectricArmorItem COMPACTED_JETPACK = register("compacted_jetpack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.COMPACTED_JETPACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.JETPACK_COMPACTED, SoundEvents.ARMOR_EQUIP_IRON, 3, 0.0F, 0.0F, "compacted_jetpack"));
	public static final Ic2ElectricArmorItem COMPACTED_ELECTRIC_JETPACK = register("compacted_electric_jetpack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.COMPACTED_ELECTRIC_JETPACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.JETPACK_COMPACTED_ELECTRIC, SoundEvents.ARMOR_EQUIP_IRON, 4, 0.5F, 0.0F, "compacted_electric_jetpack"));
	public static final Ic2ElectricArmorItem COMPACTED_NUCLEAR_JETPACK = register("compacted_nuclear_jetpack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.COMPACTED_NUCLEAR_JETPACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.JETPACK_COMPACTED_NUCLEAR, SoundEvents.ARMOR_EQUIP_NETHERITE, 6, 1.5F, 0.05F, "compacted_nuclear_jetpack"));

	public static final Ic2ElectricArmorItem BATPACK = register("batpack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.BATPACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.BATPACK, SoundEvents.ARMOR_EQUIP_IRON, 3, 0.0F, 0.0F, "batpack"));
	public static final Ic2ElectricArmorItem LAPPACK = register("lappack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.LAPPACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.LAPPACK, SoundEvents.ARMOR_EQUIP_DIAMOND, 4, 0.0F, 0.0F, "lappack"));
	public static final Ic2ElectricArmorItem QUANTUM_PACK = register("quantum_pack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.QUANTUM_PACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.QUANTUM_PACK, SoundEvents.ARMOR_EQUIP_NETHERITE, 6, 1.0F, 0.0F, "quantum_pack"));

	public static final Ic2ElectricArmorItem NIGHTVISION_GOGGLES = register("nightvision_goggles",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.NIGHTVISION_GOGGLES),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.HEAD, Ic2ArmorAssets.NIGHTVISION, SoundEvents.ARMOR_EQUIP_IRON, 1, 0.0F, 0.0F, "nightvision"));

	public static final Ic2ElectricArmorItem NANO_HELMET = register("nano_helmet",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.NANO_HELMET),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.HEAD, Ic2ArmorAssets.NANO, SoundEvents.ARMOR_EQUIP_DIAMOND, 3, 2.0F, 0.05F, "nano_helmet"));
	public static final Ic2ElectricArmorItem NANO_BODYARMOR = register("nano_bodyarmor",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.NANO_BODYARMOR),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.NANO, SoundEvents.ARMOR_EQUIP_DIAMOND, 8, 2.0F, 0.05F, "nano_bodyarmor"));
	public static final Ic2ElectricArmorItem NANO_LEGGINGS = register("nano_leggings",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.NANO_LEGGINGS),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.LEGS, Ic2ArmorAssets.NANO, SoundEvents.ARMOR_EQUIP_DIAMOND, 6, 2.0F, 0.05F, "nano_leggings"));
	public static final Ic2ElectricArmorItem NANO_BOOTS = register("nano_boots",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.NANO_BOOTS),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.FEET, Ic2ArmorAssets.NANO, SoundEvents.ARMOR_EQUIP_DIAMOND, 3, 2.0F, 0.05F, "nano_boots"));

	public static final Ic2ElectricArmorItem QUANTUM_HELMET = register("quantum_helmet",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.QUANTUM_HELMET),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.HEAD, Ic2ArmorAssets.QUANTUM, SoundEvents.ARMOR_EQUIP_NETHERITE, 4, 3.0F, 0.1F, "quantum_helmet"));
	public static final Ic2ElectricArmorItem QUANTUM_BODYARMOR = register("quantum_bodyarmor",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.QUANTUM_BODYARMOR),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.QUANTUM, SoundEvents.ARMOR_EQUIP_NETHERITE, 9, 3.0F, 0.1F, "quantum_bodyarmor"));
	public static final Ic2ElectricArmorItem QUANTUM_JETPLATE = register("quantum_jetplate",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.QUANTUM_JETPLATE),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.QUANTUM, SoundEvents.ARMOR_EQUIP_NETHERITE, 9, 3.0F, 0.1F, "quantum_jetplate"));
	public static final Ic2ElectricArmorItem QUANTUM_LEGGINGS = register("quantum_leggings",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.QUANTUM_LEGGINGS),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.LEGS, Ic2ArmorAssets.QUANTUM, SoundEvents.ARMOR_EQUIP_NETHERITE, 7, 3.0F, 0.1F, "quantum_leggings"));
	public static final Ic2ElectricArmorItem QUANTUM_BOOTS = register("quantum_boots",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.QUANTUM_BOOTS),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.FEET, Ic2ArmorAssets.QUANTUM, SoundEvents.ARMOR_EQUIP_NETHERITE, 4, 3.0F, 0.1F, "quantum_boots"));

	// ================= STAGE 3: BLOCK ITEMS & REACTOR COMPONENTS =================
	public static final Item URANIUM_ORE = registerBlock("uranium_ore", Ic2Blocks.URANIUM_ORE);
	public static final Item DEEPSLATE_URANIUM_ORE = registerBlock("deepslate_uranium_ore", Ic2Blocks.DEEPSLATE_URANIUM_ORE);
	public static final Item URANIUM_BLOCK = registerBlock("uranium_block", Ic2Blocks.URANIUM_BLOCK);
	public static final Item REINFORCED_STONE = registerBlock("reinforced_stone", Ic2Blocks.REINFORCED_STONE);
	public static final Item REINFORCED_GLASS = registerBlock("reinforced_glass", Ic2Blocks.REINFORCED_GLASS);
	public static final Item REINFORCED_DOOR = registerBlock("reinforced_door", Ic2Blocks.REINFORCED_DOOR);
	public static final Item CONSTRUCTION_FOAM = registerBlock("construction_foam", Ic2Blocks.CONSTRUCTION_FOAM);
	public static final Item CF_WALL = registerBlock("cf_wall", Ic2Blocks.CF_WALL);
	public static final Item INDUSTRIAL_TNT = registerBlock("industrial_tnt", Ic2Blocks.INDUSTRIAL_TNT);
	public static final Item NUKE = registerBlock("nuke", Ic2Blocks.NUKE);
	public static final Item NUCLEAR_REACTOR = registerBlock("nuclear_reactor", Ic2Blocks.NUCLEAR_REACTOR);
	public static final Item REACTOR_CHAMBER = registerBlock("reactor_chamber", Ic2Blocks.REACTOR_CHAMBER);
	public static final Item MASS_FABRICATOR = registerBlock("mass_fabricator", Ic2Blocks.MASS_FABRICATOR);
	public static final Item MINER = registerBlock("miner", Ic2Blocks.MINER);
	public static final Item MINING_PIPE = registerBlock("mining_pipe", Ic2Blocks.MINING_PIPE);
	public static final Item PUMP = registerBlock("pump", Ic2Blocks.PUMP);
	public static final Item TELEPORTER = registerBlock("teleporter", Ic2Blocks.TELEPORTER);

	public static final Item RAW_URANIUM = register("raw_uranium", Item::new, new Item.Properties());
	public static final Item URANIUM_INGOT = register("uranium_ingot", Item::new, new Item.Properties());
	public static final Item UU_MATTER = register("uu_matter", Item::new, new Item.Properties());
	public static final Item CF_PELLET = register("cf_pellet", Item::new, new Item.Properties());
	public static final Item CF_SPRAYER = register("cf_sprayer", CfSprayerItem::new, new Item.Properties().stacksTo(1));
	public static final Item DYNAMITE = register("dynamite", props -> new DynamiteItem(props, false), new Item.Properties().stacksTo(16));
	public static final Item STICKY_DYNAMITE = register("sticky_dynamite", props -> new DynamiteItem(props, true), new Item.Properties().stacksTo(16));
	public static final Item FREQUENCY_TRANSMITTER = register("frequency_transmitter", FrequencyTransmitterItem::new, new Item.Properties().stacksTo(1));

	public static final Item URANIUM_CELL = registerReactor("uranium_cell", ReactorComponentItem.ComponentType.URANIUM_CELL);
	public static final Item DUAL_URANIUM_CELL = registerReactor("dual_uranium_cell", ReactorComponentItem.ComponentType.DUAL_URANIUM_CELL);
	public static final Item QUAD_URANIUM_CELL = registerReactor("quad_uranium_cell", ReactorComponentItem.ComponentType.QUAD_URANIUM_CELL);
	public static final Item URANIUM_ROD_REDSTONE = registerReactor("uranium_rod_redstone", ReactorComponentItem.ComponentType.URANIUM_ROD_REDSTONE);
	public static final Item URANIUM_ROD_BLAZE = registerReactor("uranium_rod_blaze", ReactorComponentItem.ComponentType.URANIUM_ROD_BLAZE);
	public static final Item URANIUM_ROD_CHARCOAL = registerReactor("uranium_rod_charcoal", ReactorComponentItem.ComponentType.URANIUM_ROD_CHARCOAL);
	public static final Item URANIUM_ROD_ENDER = registerReactor("uranium_rod_ender", ReactorComponentItem.ComponentType.URANIUM_ROD_ENDER);
	public static final Item URANIUM_ROD_NETHER_STAR = registerReactor("uranium_rod_nether_star", ReactorComponentItem.ComponentType.URANIUM_ROD_NETHER_STAR);
	public static final Item COOLANT_CELL_10K = registerReactor("coolant_cell_10k", ReactorComponentItem.ComponentType.COOLANT_10K);
	public static final Item COOLANT_CELL_30K = registerReactor("coolant_cell_30k", ReactorComponentItem.ComponentType.COOLANT_30K);
	public static final Item COOLANT_CELL_60K = registerReactor("coolant_cell_60k", ReactorComponentItem.ComponentType.COOLANT_60K);
	public static final Item HEAT_VENT = registerReactor("heat_vent", ReactorComponentItem.ComponentType.HEAT_VENT);
	public static final Item REACTOR_HEAT_VENT = registerReactor("reactor_heat_vent", ReactorComponentItem.ComponentType.REACTOR_HEAT_VENT);
	public static final Item OVERCLOCKED_HEAT_VENT = registerReactor("overclocked_heat_vent", ReactorComponentItem.ComponentType.OVERCLOCKED_HEAT_VENT);
	public static final Item COMPONENT_HEAT_VENT = registerReactor("component_heat_vent", ReactorComponentItem.ComponentType.COMPONENT_HEAT_VENT);
	public static final Item HEAT_EXCHANGER = registerReactor("heat_exchanger", ReactorComponentItem.ComponentType.HEAT_EXCHANGER);
	public static final Item ADVANCED_HEAT_EXCHANGER = registerReactor("advanced_heat_exchanger", ReactorComponentItem.ComponentType.ADVANCED_HEAT_EXCHANGER);
	public static final Item REACTOR_PLATING = registerReactor("reactor_plating", ReactorComponentItem.ComponentType.REACTOR_PLATING);
	public static final Item CONTAINMENT_PLATING = registerReactor("containment_plating", ReactorComponentItem.ComponentType.CONTAINMENT_PLATING);
	public static final Item NEUTRON_REFLECTOR = registerReactor("neutron_reflector", ReactorComponentItem.ComponentType.NEUTRON_REFLECTOR);
	public static final Item THICK_NEUTRON_REFLECTOR = registerReactor("thick_neutron_reflector", ReactorComponentItem.ComponentType.THICK_NEUTRON_REFLECTOR);

	// ================= STAGE 4: BLOCK ITEMS, CROPS, BREWING, TFBPS =================
	public static final Item CROP_STICKS = registerBlock("crop_sticks", Ic2Blocks.CROP_STICKS);
	public static final Item BOOZE_BARREL = registerBlock("booze_barrel", Ic2Blocks.BOOZE_BARREL);
	public static final Item PERSONAL_SAFE = registerBlock("personal_safe", Ic2Blocks.PERSONAL_SAFE);
	public static final Item TRADE_O_MAT = registerBlock("trade_o_mat", Ic2Blocks.TRADE_O_MAT);
	public static final Item SCAFFOLD = registerBlock("scaffold", Ic2Blocks.SCAFFOLD);
	public static final Item IRON_SCAFFOLD = registerBlock("iron_scaffold", Ic2Blocks.IRON_SCAFFOLD);
	public static final Item IRON_FENCE = registerBlock("iron_fence", Ic2Blocks.IRON_FENCE);
	public static final Item RUBBER_SHEET = registerBlock("rubber_sheet", Ic2Blocks.RUBBER_SHEET);
	public static final Item MAGNETIZER = registerBlock("magnetizer", Ic2Blocks.MAGNETIZER);
	public static final Item LUMINATOR = registerBlock("luminator", Ic2Blocks.LUMINATOR);
	public static final Item TESLA_COIL = registerBlock("tesla_coil", Ic2Blocks.TESLA_COIL);
	public static final Item ELECTROLYZER = registerBlock("electrolyzer", Ic2Blocks.ELECTROLYZER);
	public static final Item TERRAFORMER = registerBlock("terraformer", Ic2Blocks.TERRAFORMER);
	public static final Item CROP_MATRON = registerBlock("crop_matron", Ic2Blocks.CROP_MATRON);

	public static final CropnalyzerItem CROPNALYZER = register("cropnalyzer", CropnalyzerItem::new, new Item.Properties().stacksTo(1));
	public static final CropSeedBagItem SEED_BAG = register("seed_bag", CropSeedBagItem::new, new Item.Properties().stacksTo(1));
	public static final Item FERTILIZER = register("fertilizer", Item::new, new Item.Properties());
	public static final Item OVERGROWTH_FERTILIZER = register("overgrowth_fertilizer", Item::new, new Item.Properties());
	public static final Item RESTORING_FERTILIZER = register("restoring_fertilizer", Item::new, new Item.Properties());
	public static final Item HYDRATION_CELL = register("hydration_cell", Item::new, new Item.Properties());
	public static final Item WEED_EX = register("weed_ex", Item::new, new Item.Properties());
	public static final Item HOPS = register("hops", Item::new, new Item.Properties());
	public static final Item COFFEE_BEANS = register("coffee_beans", Item::new, new Item.Properties());
	public static final Item COFFEE_POWDER = register("coffee_powder", Item::new, new Item.Properties());
	public static final Item TEA_LEAF = register("tea_leaf", Item::new, new Item.Properties());
	public static final Item HEMP = register("hemp", Item::new, new Item.Properties());
	public static final Item GRIN_POWDER = register("grin_powder", Item::new, new Item.Properties());
	public static final Item TERRA_WART = register("terra_wart", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.TERRA_WART), new Item.Properties());
	public static final Item MUG = register("mug", Item::new, new Item.Properties().stacksTo(16));
	public static final Item BEER_MUG = register("beer_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.BEER), new Item.Properties().stacksTo(1));
	public static final Item WHISKY_MUG = register("whisky_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.WHISKY), new Item.Properties().stacksTo(1));
	public static final Item WHISKY_50Y_MUG = register("whisky_50y_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.WHISKY_50Y), new Item.Properties().stacksTo(1));
	public static final Item RUM_MUG = register("rum_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.RUM), new Item.Properties().stacksTo(1));
	public static final Item COLD_COFFEE_MUG = register("cold_coffee_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.COLD_COFFEE), new Item.Properties().stacksTo(1));
	public static final Item DARK_COFFEE_MUG = register("dark_coffee_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.DARK_COFFEE), new Item.Properties().stacksTo(1));
	public static final Item COFFEE_MUG = register("coffee_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.COFFEE), new Item.Properties().stacksTo(1));
	public static final Item TEA_MUG = register("tea_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.TEA), new Item.Properties().stacksTo(1));
	public static final Item GREEN_TEA_MUG = register("green_tea_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.GREEN_TEA), new Item.Properties().stacksTo(1));
	public static final Item FRUIT_TEA_MUG = register("fruit_tea_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.FRUIT_TEA), new Item.Properties().stacksTo(1));
	public static final Item ICED_TEA_MUG = register("iced_tea_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.ICED_TEA), new Item.Properties().stacksTo(1));
	public static final Item HOT_COCOA_MUG = register("hot_cocoa_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.HOT_COCOA), new Item.Properties().stacksTo(1));
	public static final Item DRAGONBLOOD_MUG = register("dragonblood_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.DRAGONBLOOD), new Item.Properties().stacksTo(1));
	public static final Item CHOCOLATE_CAKE = register("chocolate_cake", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.CHOCOLATE_CAKE), new Item.Properties().stacksTo(16));
	public static final Item COFFEE_CAKE = register("coffee_cake", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.COFFEE_CAKE), new Item.Properties().stacksTo(16));
	public static final Item HONEY_CAKE = register("honey_cake", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.HONEY_CAKE), new Item.Properties().stacksTo(16));
	public static final Item LEMON_CAKE = register("lemon_cake", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.LEMON_CAKE), new Item.Properties().stacksTo(16));
	public static final Item TIN_CAN = register("tin_can", Item::new, new Item.Properties());
	public static final Item FILLED_TIN_CAN = register("filled_tin_can", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.FILLED_TIN_CAN), new Item.Properties());

	public static final Item INDUSTRIAL_COIN = register("industrial_coin", Item::new, new Item.Properties());
	public static final Item ELECTROLYZED_WATER_CELL = register("electrolyzed_water_cell", Item::new, new Item.Properties());

	public static final Item TFBP_BLANK = register("tfbp_blank", props -> new TfbpItem(props, TfbpItem.Mode.BLANK), new Item.Properties().stacksTo(1));
	public static final Item TFBP_CULTIVATION = register("tfbp_cultivation", props -> new TfbpItem(props, TfbpItem.Mode.CULTIVATION), new Item.Properties().stacksTo(1));
	public static final Item TFBP_IRRIGATION = register("tfbp_irrigation", props -> new TfbpItem(props, TfbpItem.Mode.IRRIGATION), new Item.Properties().stacksTo(1));
	public static final Item TFBP_CHILLING = register("tfbp_chilling", props -> new TfbpItem(props, TfbpItem.Mode.CHILLING), new Item.Properties().stacksTo(1));
	public static final Item TFBP_DESERTIFICATION = register("tfbp_desertification", props -> new TfbpItem(props, TfbpItem.Mode.DESERTIFICATION), new Item.Properties().stacksTo(1));
	public static final Item TFBP_FLATIFICATION = register("tfbp_flatification", props -> new TfbpItem(props, TfbpItem.Mode.FLATIFICATION), new Item.Properties().stacksTo(1));
	public static final Item TFBP_MUSHROOM = register("tfbp_mushroom", props -> new TfbpItem(props, TfbpItem.Mode.MUSHROOM), new Item.Properties().stacksTo(1));

	// ================= STAGE 5: SPECIALIZED MACHINE BLOCK ITEMS (9) =================
	public static final Item AUTO_CRAFTER = registerBlock("auto_crafter", Ic2Blocks.AUTO_CRAFTER);
	public static final Item ELECTRIC_ENCHANTER = registerBlock("electric_enchanter", Ic2Blocks.ELECTRIC_ENCHANTER);
	public static final Item ELECTRIC_FISHER = registerBlock("electric_fisher", Ic2Blocks.ELECTRIC_FISHER);
	public static final Item VILLAGER_O_MAT = registerBlock("villager_o_mat", Ic2Blocks.VILLAGER_O_MAT);
	public static final Item URANIUM_ENRICHER = registerBlock("uranium_enricher", Ic2Blocks.URANIUM_ENRICHER);
	public static final Item CHUNKLOADER = registerBlock("chunkloader", Ic2Blocks.CHUNKLOADER);
	public static final Item ROCKET_MINER = registerBlock("rocket_miner", Ic2Blocks.ROCKET_MINER);
	public static final Item CROP_HARVESTER = registerBlock("crop_harvester", Ic2Blocks.CROP_HARVESTER);
	public static final Item CROP_LIBRARY = registerBlock("crop_library", Ic2Blocks.CROP_LIBRARY);

	// ================= STAGE 6: STEAM, FUSION, CHARGE PADS, BENCHES, STATIONS & PERSONAL (21) =================
	public static final Item STEAM_REACTOR = registerBlock("steam_reactor", Ic2Blocks.STEAM_REACTOR);
	public static final Item STEAM_TURBINE = registerBlock("steam_turbine", Ic2Blocks.STEAM_TURBINE);
	public static final Item PLASMAFIER = registerBlock("plasmafier", Ic2Blocks.PLASMAFIER);
	public static final Item FUSION_REACTOR = registerBlock("fusion_reactor", Ic2Blocks.FUSION_REACTOR);
	public static final Item CHARGE_PAD_STATIC = registerBlock("charge_pad_static", Ic2Blocks.CHARGE_PAD_STATIC);
	public static final Item CHARGE_PAD_CRYSTALIZOR = registerBlock("charge_pad_crystalizor", Ic2Blocks.CHARGE_PAD_CRYSTALIZOR);
	public static final Item CHARGE_PAD_LAPOTRONIC = registerBlock("charge_pad_lapotronic", Ic2Blocks.CHARGE_PAD_LAPOTRONIC);
	public static final Item CHARGE_PAD_FISSION = registerBlock("charge_pad_fission", Ic2Blocks.CHARGE_PAD_FISSION);
	public static final Item CHARGING_BENCH_LV = registerBlock("charging_bench_lv", Ic2Blocks.CHARGING_BENCH_LV);
	public static final Item CHARGING_BENCH_MV = registerBlock("charging_bench_mv", Ic2Blocks.CHARGING_BENCH_MV);
	public static final Item CHARGING_BENCH_HV = registerBlock("charging_bench_hv", Ic2Blocks.CHARGING_BENCH_HV);
	public static final Item CHARGING_BENCH_EV = registerBlock("charging_bench_ev", Ic2Blocks.CHARGING_BENCH_EV);
	public static final Item BATTERY_STATION_LV = registerBlock("battery_station_lv", Ic2Blocks.BATTERY_STATION_LV);
	public static final Item BATTERY_STATION_MV = registerBlock("battery_station_mv", Ic2Blocks.BATTERY_STATION_MV);
	public static final Item BATTERY_STATION_HV = registerBlock("battery_station_hv", Ic2Blocks.BATTERY_STATION_HV);
	public static final Item BATTERY_STATION_EV = registerBlock("battery_station_ev", Ic2Blocks.BATTERY_STATION_EV);
	public static final Item ENERGY_O_MAT = registerBlock("energy_o_mat", Ic2Blocks.ENERGY_O_MAT);
	public static final Item FLUID_O_MAT = registerBlock("fluid_o_mat", Ic2Blocks.FLUID_O_MAT);
	public static final Item PERSONAL_TANK = registerBlock("personal_tank", Ic2Blocks.PERSONAL_TANK);
	public static final Item REACTOR_PLANNER = registerBlock("reactor_planner", Ic2Blocks.REACTOR_PLANNER);
	public static final Item TELEPORTER_HUB = registerBlock("teleporter_hub", Ic2Blocks.TELEPORTER_HUB);

	// ================= STAGE 7: TRANSPORT TUBES (16), FLUID PIPES (8) & CONFIGURATOR =================
	public static final Item TRANSPORT_TUBE = registerBlock("transport_tube", Ic2Blocks.TRANSPORT_TUBE);
	public static final Item EXTRACTION_TUBE = registerBlock("extraction_tube", Ic2Blocks.EXTRACTION_TUBE);
	public static final Item FILTERED_EXTRACTION_TUBE = registerBlock("filtered_extraction_tube", Ic2Blocks.FILTERED_EXTRACTION_TUBE);
	public static final Item INSERTION_TUBE = registerBlock("insertion_tube", Ic2Blocks.INSERTION_TUBE);
	public static final Item FILTER_TUBE = registerBlock("filter_tube", Ic2Blocks.FILTER_TUBE);
	public static final Item ROUND_ROBIN_TUBE = registerBlock("round_robin_tube", Ic2Blocks.ROUND_ROBIN_TUBE);
	public static final Item REQUEST_TUBE = registerBlock("request_tube", Ic2Blocks.REQUEST_TUBE);
	public static final Item PROVIDER_TUBE = registerBlock("provider_tube", Ic2Blocks.PROVIDER_TUBE);
	public static final Item STACKING_TUBE = registerBlock("stacking_tube", Ic2Blocks.STACKING_TUBE);
	public static final Item TELEPORT_TUBE = registerBlock("teleport_tube", Ic2Blocks.TELEPORT_TUBE);
	public static final Item VOID_TUBE = registerBlock("void_tube", Ic2Blocks.VOID_TUBE);
	public static final Item PICKUP_TUBE = registerBlock("pickup_tube", Ic2Blocks.PICKUP_TUBE);
	public static final Item DIRECTIONAL_TUBE = registerBlock("directional_tube", Ic2Blocks.DIRECTIONAL_TUBE);
	public static final Item LIMITER_TUBE = registerBlock("limiter_tube", Ic2Blocks.LIMITER_TUBE);
	public static final Item REDSTONE_TUBE = registerBlock("redstone_tube", Ic2Blocks.REDSTONE_TUBE);
	public static final Item SPEED_TUBE = registerBlock("speed_tube", Ic2Blocks.SPEED_TUBE);

	public static final Item SMALL_PIPE = registerBlock("small_pipe", Ic2Blocks.SMALL_PIPE);
	public static final Item CAPACITY_PIPE = registerBlock("capacity_pipe", Ic2Blocks.CAPACITY_PIPE);
	public static final Item PRESSURE_PIPE = registerBlock("pressure_pipe", Ic2Blocks.PRESSURE_PIPE);
	public static final Item DETECTOR_PIPE = registerBlock("detector_pipe", Ic2Blocks.DETECTOR_PIPE);
	public static final Item SPLITTER_PIPE = registerBlock("splitter_pipe", Ic2Blocks.SPLITTER_PIPE);
	public static final Item VOID_PIPE = registerBlock("void_pipe", Ic2Blocks.VOID_PIPE);
	public static final Item SIMPLE_FLUID_PUMP = registerBlock("simple_fluid_pump", Ic2Blocks.SIMPLE_FLUID_PUMP);
	public static final Item ELECTRIC_FLUID_PUMP = registerBlock("electric_fluid_pump", Ic2Blocks.ELECTRIC_FLUID_PUMP);
	public static final Item TUBE_CONFIGURATOR = register("tube_configurator", TubeConfiguratorItem::new, new Item.Properties().stacksTo(1));

	// ================= STAGE 8: ARMOR CONFIGURATOR + 18 MODULES, TOOLS, SHIELDS & FOAM =================
	public static final Item ARMOR_CONFIGURATOR = registerBlock("armor_configurator", Ic2Blocks.ARMOR_CONFIGURATOR);
	public static final Item INDUSTRIAL_WORKTABLE = registerBlock("industrial_worktable", Ic2Blocks.INDUSTRIAL_WORKTABLE);
	public static final Item PLAYER_DETECTOR = registerBlock("player_detector", Ic2Blocks.PLAYER_DETECTOR);
	public static final Item PIXEL_FOAM = registerBlock("pixel_foam", Ic2Blocks.PIXEL_FOAM);
	public static final Map<DyeColor, Item> COLORED_CF_WALL_ITEMS = registerColoredCfWallItems();

	public static final Map<Ic2ArmorModuleItem.ModuleType, Item> ARMOR_MODULES = registerArmorModules();

	public static final JackhammerItem JACKHAMMER = register("jackhammer", JackhammerItem::new, new Item.Properties().stacksTo(1));
	public static final PrecisionWrenchItem PRECISION_WRENCH = register("precision_wrench", PrecisionWrenchItem::new, new Item.Properties().stacksTo(1));
	public static final ToolboxItem TOOLBOX = register("toolbox", ToolboxItem::new, new Item.Properties().stacksTo(1));
	public static final PainterItem PAINTER = register("painter", PainterItem::new, new Item.Properties().stacksTo(1));
	public static final Ic2ShieldItem BRONZE_SHIELD = register("bronze_shield",
		p -> new Ic2ShieldItem(p, Ic2ShieldItem.ShieldKind.BRONZE), new Item.Properties().durability(672));
	public static final Ic2ShieldItem ALLOY_SHIELD = register("alloy_shield",
		p -> new Ic2ShieldItem(p, Ic2ShieldItem.ShieldKind.ALLOY), new Item.Properties().durability(1344));
	public static final Ic2ShieldItem NANO_SHIELD = register("nano_shield",
		p -> new Ic2ShieldItem(p, Ic2ShieldItem.ShieldKind.NANO), new Item.Properties().stacksTo(1));

	// ================= STAGES 9-12: COMPLETE IC2 CLASSIC PARITY BLOCK ITEMS & ITEMS =================
	// Extra Cables (10)
	public static final Item BRONZE_CABLE = registerBlock("bronze_cable", Ic2Blocks.BRONZE_CABLE);
	public static final Item INSULATED_BRONZE_CABLE = registerBlock("insulated_bronze_cable", Ic2Blocks.INSULATED_BRONZE_CABLE);
	public static final Item DOUBLE_INSULATED_BRONZE_CABLE = registerBlock("double_insulated_bronze_cable", Ic2Blocks.DOUBLE_INSULATED_BRONZE_CABLE);
	public static final Item IRON_CABLE = registerBlock("iron_cable", Ic2Blocks.IRON_CABLE);
	public static final Item INSULATED_IRON_CABLE = registerBlock("insulated_iron_cable", Ic2Blocks.INSULATED_IRON_CABLE);
	public static final Item DOUBLE_INSULATED_IRON_CABLE = registerBlock("double_insulated_iron_cable", Ic2Blocks.DOUBLE_INSULATED_IRON_CABLE);
	public static final Item QUAD_INSULATED_IRON_CABLE = registerBlock("quad_insulated_iron_cable", Ic2Blocks.QUAD_INSULATED_IRON_CABLE);
	public static final Item ALUMINIUM_CABLE = registerBlock("aluminium_cable", Ic2Blocks.ALUMINIUM_CABLE);
	public static final Item INSULATED_ALUMINIUM_CABLE = registerBlock("insulated_aluminium_cable", Ic2Blocks.INSULATED_ALUMINIUM_CABLE);
	public static final Item COMPARING_CABLE = registerBlock("comparing_cable", Ic2Blocks.COMPARING_CABLE);

	// Extra Casings (2)
	public static final Item MACHINE_BLOCK_PLATED = registerBlock("machine_block_plated", Ic2Blocks.MACHINE_BLOCK_PLATED);
	public static final Item STABILIZED_MACHINE_BLOCK = registerBlock("stabilized_machine_block", Ic2Blocks.STABILIZED_MACHINE_BLOCK);

	// Compressed Solars, Solar Turbine & Multiblock Power (7)
	public static final Item SOLAR_PANEL_COMPRESSED = registerBlock("solar_panel_compressed", Ic2Blocks.SOLAR_PANEL_COMPRESSED);
	public static final Item LV_SOLAR_PANEL_COMPRESSED = registerBlock("lv_solar_panel_compressed", Ic2Blocks.LV_SOLAR_PANEL_COMPRESSED);
	public static final Item MV_SOLAR_PANEL_COMPRESSED = registerBlock("mv_solar_panel_compressed", Ic2Blocks.MV_SOLAR_PANEL_COMPRESSED);
	public static final Item HV_SOLAR_PANEL_COMPRESSED = registerBlock("hv_solar_panel_compressed", Ic2Blocks.HV_SOLAR_PANEL_COMPRESSED);
	public static final Item SOLAR_TURBINE = registerBlock("solar_turbine", Ic2Blocks.SOLAR_TURBINE);
	public static final Item FUEL_BOILER = registerBlock("fuel_boiler", Ic2Blocks.FUEL_BOILER);
	public static final Item STEAM_TUNNEL = registerBlock("steam_tunnel", Ic2Blocks.STEAM_TUNNEL);

	// Stone, Induction & Pressure Machines (8)
	public static final Item STONE_MACERATOR = registerBlock("stone_macerator", Ic2Blocks.STONE_MACERATOR);
	public static final Item STONE_CANNER = registerBlock("stone_canner", Ic2Blocks.STONE_CANNER);
	public static final Item STONE_WOOD_GASIFICATOR = registerBlock("stone_wood_gasificator", Ic2Blocks.STONE_WOOD_GASIFICATOR);
	public static final Item INDUCTION_BLAST_FURNACE = registerBlock("induction_blast_furnace", Ic2Blocks.INDUCTION_BLAST_FURNACE);
	public static final Item INDUCTION_SMOKER = registerBlock("induction_smoker", Ic2Blocks.INDUCTION_SMOKER);
	public static final Item CENTRIFUGAL_RARE_EARTH_EXTRACTOR = registerBlock("centrifugal_rare_earth_extractor", Ic2Blocks.CENTRIFUGAL_RARE_EARTH_EXTRACTOR);
	public static final Item SLOW_GRINDER = registerBlock("slow_grinder", Ic2Blocks.SLOW_GRINDER);
	public static final Item PRESSURE_ALLOY_FURNACE = registerBlock("pressure_alloy_furnace", Ic2Blocks.PRESSURE_ALLOY_FURNACE);

	// Extra Transport Tubes (7)
	public static final Item HOVER_TUBE = registerBlock("hover_tube", Ic2Blocks.HOVER_TUBE);
	public static final Item SWITCH_TUBE = registerBlock("switch_tube", Ic2Blocks.SWITCH_TUBE);
	public static final Item DROPPING_TUBE = registerBlock("dropping_tube", Ic2Blocks.DROPPING_TUBE);
	public static final Item DYEING_TUBE = registerBlock("dyeing_tube", Ic2Blocks.DYEING_TUBE);
	public static final Item COLOR_FILTER_TUBE = registerBlock("color_filter_tube", Ic2Blocks.COLOR_FILTER_TUBE);
	public static final Item FLUID_TUBE = registerBlock("fluid_tube", Ic2Blocks.FLUID_TUBE);
	public static final Item STICKY_TUBE = registerBlock("sticky_tube", Ic2Blocks.STICKY_TUBE);

	// Ores, Storage, Reinforced, Chambers (10)
	public static final Item NETHER_ALUMINIUM_ORE = registerBlock("nether_aluminium_ore", Ic2Blocks.NETHER_ALUMINIUM_ORE);
	public static final Item ALUMINIUM_BLOCK = registerBlock("aluminium_block", Ic2Blocks.ALUMINIUM_BLOCK);
	public static final Item RAW_ALUMINIUM_BLOCK = registerBlock("raw_aluminium_block", Ic2Blocks.RAW_ALUMINIUM_BLOCK);
	public static final Item REFINED_IRON_BLOCK = registerBlock("refined_iron_block", Ic2Blocks.REFINED_IRON_BLOCK);
	public static final Item CHARCOAL_BLOCK = registerBlock("charcoal_block", Ic2Blocks.CHARCOAL_BLOCK);
	public static final Item IRIDIUM_STONE = registerBlock("iridium_stone", Ic2Blocks.IRIDIUM_STONE);
	public static final Item REINFORCED_BRICK = registerBlock("reinforced_brick", Ic2Blocks.REINFORCED_BRICK);
	public static final Item REINFORCED_CRACKED_STONE = registerBlock("reinforced_cracked_stone", Ic2Blocks.REINFORCED_CRACKED_STONE);
	public static final Item REINFORCED_CLEAR_GLASS = registerBlock("reinforced_clear_glass", Ic2Blocks.REINFORCED_CLEAR_GLASS);
	public static final Item STEAM_REACTOR_CHAMBER = registerBlock("steam_reactor_chamber", Ic2Blocks.STEAM_REACTOR_CHAMBER);

	// Cart Loaders & Unloaders (8)
	public static final Item LOADER_LV = registerBlock("loader_lv", Ic2Blocks.LOADER_LV);
	public static final Item LOADER_MV = registerBlock("loader_mv", Ic2Blocks.LOADER_MV);
	public static final Item LOADER_HV = registerBlock("loader_hv", Ic2Blocks.LOADER_HV);
	public static final Item LOADER_EV = registerBlock("loader_ev", Ic2Blocks.LOADER_EV);
	public static final Item UNLOADER_LV = registerBlock("unloader_lv", Ic2Blocks.UNLOADER_LV);
	public static final Item UNLOADER_MV = registerBlock("unloader_mv", Ic2Blocks.UNLOADER_MV);
	public static final Item UNLOADER_HV = registerBlock("unloader_hv", Ic2Blocks.UNLOADER_HV);
	public static final Item UNLOADER_EV = registerBlock("unloader_ev", Ic2Blocks.UNLOADER_EV);

	// Flux Generators, Redirectors, Monitor, IV Benches/Stations, Creative Source (9)
	public static final Item FLUX_GENERATOR_LV = registerBlock("flux_generator_lv", Ic2Blocks.FLUX_GENERATOR_LV);
	public static final Item FLUX_GENERATOR_MV = registerBlock("flux_generator_mv", Ic2Blocks.FLUX_GENERATOR_MV);
	public static final Item FLUX_GENERATOR_HV = registerBlock("flux_generator_hv", Ic2Blocks.FLUX_GENERATOR_HV);
	public static final Item REDIRECTOR_MASTER = registerBlock("redirector_master", Ic2Blocks.REDIRECTOR_MASTER);
	public static final Item REDIRECTOR_SLAVE = registerBlock("redirector_slave", Ic2Blocks.REDIRECTOR_SLAVE);
	public static final Item MONITOR = registerBlock("monitor", Ic2Blocks.MONITOR);
	public static final Item CHARGING_BENCH_IV = registerBlock("charging_bench_iv", Ic2Blocks.CHARGING_BENCH_IV);
	public static final Item BATTERY_STATION_IV = registerBlock("battery_station_iv", Ic2Blocks.BATTERY_STATION_IV);
	public static final Item CREATIVE_SOURCE = registerBlock("creative_source", Ic2Blocks.CREATIVE_SOURCE);

	// Multiblock Industrial Tank & Valves (4)
	public static final Item TANK_WALL = registerBlock("tank_wall", Ic2Blocks.TANK_WALL);
	public static final Item TANK_VALVE = registerBlock("tank_valve", Ic2Blocks.TANK_VALVE);
	public static final Item TANK_VALVE_PUSHING = registerBlock("tank_valve_pushing", Ic2Blocks.TANK_VALVE_PUSHING);
	public static final Item TANK_VALVE_TELEPORTING = registerBlock("tank_valve_teleporting", Ic2Blocks.TANK_VALVE_TELEPORTING);

	// Machine Expansions & Utility / Specialty Blocks (16)
	public static final Item STORAGE_EXPANSION = registerBlock("storage_expansion", Ic2Blocks.STORAGE_EXPANSION);
	public static final Item BUFFER_STORAGE_EXPANSION = registerBlock("buffer_storage_expansion", Ic2Blocks.BUFFER_STORAGE_EXPANSION);
	public static final Item FLUID_EXPANSION = registerBlock("fluid_expansion", Ic2Blocks.FLUID_EXPANSION);
	public static final Item UU_EXPANSION = registerBlock("uu_expansion", Ic2Blocks.UU_EXPANSION);
	public static final Item MEMORY_EXPANSION = registerBlock("memory_expansion", Ic2Blocks.MEMORY_EXPANSION);
	public static final Item SOUND_BEACON = registerBlock("sound_beacon", Ic2Blocks.SOUND_BEACON);
	public static final Item ADVANCED_COMPARATOR = registerBlock("advanced_comparator", Ic2Blocks.ADVANCED_COMPARATOR);
	public static final Item RESIN_SHEET = registerBlock("resin_sheet", Ic2Blocks.RESIN_SHEET);
	public static final Item TREETAP_AND_BUCKET = registerBlock("treetap_and_bucket", Ic2Blocks.TREETAP_AND_BUCKET);
	public static final Item PLANTER_POT = registerBlock("planter_pot", Ic2Blocks.PLANTER_POT);
	public static final Item CONSTRUCTION_LIGHT = registerBlock("construction_light", Ic2Blocks.CONSTRUCTION_LIGHT);
	public static final Item ADJUSTABLE_LUMINATOR = registerBlock("adjustable_luminator", Ic2Blocks.ADJUSTABLE_LUMINATOR);
	public static final Item CHOCOLATE_CAKE_BLOCK = registerBlock("chocolate_cake_block", Ic2Blocks.CHOCOLATE_CAKE_BLOCK);
	public static final Item COFFEE_CAKE_BLOCK = registerBlock("coffee_cake_block", Ic2Blocks.COFFEE_CAKE_BLOCK);
	public static final Item HONEY_CAKE_BLOCK = registerBlock("honey_cake_block", Ic2Blocks.HONEY_CAKE_BLOCK);
	public static final Item LEMON_CAKE_BLOCK = registerBlock("lemon_cake_block", Ic2Blocks.LEMON_CAKE_BLOCK);

	// Extra Fluid Cells (4)
	public static final Item STEAM_CELL = register("steam_cell", Item::new, new Item.Properties());
	public static final Item ALCOHOL_CELL = register("alcohol_cell", Item::new, new Item.Properties());
	public static final Item WHISKY_CELL = register("whisky_cell", Item::new, new Item.Properties());
	public static final Item BLAZING_LAVA_CELL = register("blazing_lava_cell", Item::new, new Item.Properties());

	// Extra Materials & Dusts (12)
	public static final Item RAW_ALUMINIUM = register("raw_aluminium", Item::new, new Item.Properties());
	public static final Item ALUMINIUM_INGOT = register("aluminium_ingot", Item::new, new Item.Properties());
	public static final Item ALUMINIUM_DUST = register("aluminium_dust", Item::new, new Item.Properties());
	public static final Item MIXED_METAL_PLATE = register("mixed_metal_plate", Item::new, new Item.Properties());
	public static final Item IRIDIUM_SHARD = register("iridium_shard", Item::new, new Item.Properties());
	public static final Item URANIUM_DUST = register("uranium_dust", Item::new, new Item.Properties());
	public static final Item ENRICHED_URANIUM_INGOT = register("enriched_uranium_ingot", Item::new, new Item.Properties());
	public static final Item NUCLEAR_WASTE = register("nuclear_waste", Item::new, new Item.Properties());
	public static final Item SLAG = register("slag", Item::new, new Item.Properties());

	// Extra Machine Upgrades (7)
	public static final Item REDSTONE_INVERTER_UPGRADE = register("redstone_inverter_upgrade",
		p -> new UpgradeItem(p, UpgradeItem.Type.REDSTONE_INVERTER), new Item.Properties().stacksTo(1));
	public static final Item FLUID_EJECTOR_UPGRADE = register("fluid_ejector_upgrade",
		p -> new UpgradeItem(p, UpgradeItem.Type.FLUID_EJECTOR), new Item.Properties().stacksTo(1));
	public static final Item FLUID_PULLING_UPGRADE = register("fluid_pulling_upgrade",
		p -> new UpgradeItem(p, UpgradeItem.Type.FLUID_PULLING), new Item.Properties().stacksTo(1));
	public static final Item ITEM_PULLING_UPGRADE = register("item_pulling_upgrade",
		p -> new UpgradeItem(p, UpgradeItem.Type.ITEM_PULLING), new Item.Properties().stacksTo(1));
	public static final Item MV_BATTERY_UPGRADE = register("mv_battery_upgrade",
		p -> new UpgradeItem(p, UpgradeItem.Type.MV_BATTERY), new Item.Properties().stacksTo(4));
	public static final Item HV_BATTERY_UPGRADE = register("hv_battery_upgrade",
		p -> new UpgradeItem(p, UpgradeItem.Type.HV_BATTERY), new Item.Properties().stacksTo(4));
	public static final Item EV_BATTERY_UPGRADE = register("ev_battery_upgrade",
		p -> new UpgradeItem(p, UpgradeItem.Type.EV_BATTERY), new Item.Properties().stacksTo(4));

	// Extra Reactor Components (28)
	public static final Item IRIDIUM_NEUTRON_REFLECTOR = registerReactor("iridium_neutron_reflector", ReactorComponentItem.ComponentType.IRIDIUM_NEUTRON_REFLECTOR);
	public static final Item ADVANCED_HEAT_VENT = registerReactor("advanced_heat_vent", ReactorComponentItem.ComponentType.ADVANCED_HEAT_VENT);
	public static final Item STEAM_VENT = registerReactor("steam_vent", ReactorComponentItem.ComponentType.STEAM_VENT);
	public static final Item STEAM_CORE_VENT = registerReactor("steam_core_vent", ReactorComponentItem.ComponentType.STEAM_CORE_VENT);
	public static final Item STEAM_OVERCLOCKED_VENT = registerReactor("steam_overclocked_vent", ReactorComponentItem.ComponentType.STEAM_OVERCLOCKED_VENT);
	public static final Item STEAM_ADVANCED_VENT = registerReactor("steam_advanced_vent", ReactorComponentItem.ComponentType.STEAM_ADVANCED_VENT);
	public static final Item ELECTRIC_VENT = registerReactor("electric_vent", ReactorComponentItem.ComponentType.ELECTRIC_VENT);
	public static final Item ELECTRIC_CORE_VENT = registerReactor("electric_core_vent", ReactorComponentItem.ComponentType.ELECTRIC_CORE_VENT);
	public static final Item ELECTRIC_OVERCLOCKED_VENT = registerReactor("electric_overclocked_vent", ReactorComponentItem.ComponentType.ELECTRIC_OVERCLOCKED_VENT);
	public static final Item ELECTRIC_ADVANCED_VENT = registerReactor("electric_advanced_vent", ReactorComponentItem.ComponentType.ELECTRIC_ADVANCED_VENT);
	public static final Item HEAT_EXCHANGER_CORE = registerReactor("heat_exchanger_core", ReactorComponentItem.ComponentType.HEAT_EXCHANGER_CORE);
	public static final Item HEAT_EXCHANGER_SPREAD = registerReactor("heat_exchanger_spread", ReactorComponentItem.ComponentType.HEAT_EXCHANGER_SPREAD);
	public static final Item HEAT_EXCHANGER_BIG = registerReactor("heat_exchanger_big", ReactorComponentItem.ComponentType.HEAT_EXCHANGER_BIG);
	public static final Item HEAT_BALANCER = registerReactor("heat_balancer", ReactorComponentItem.ComponentType.HEAT_BALANCER);
	public static final Item HEAT_BALANCER_CORE = registerReactor("heat_balancer_core", ReactorComponentItem.ComponentType.HEAT_BALANCER_CORE);
	public static final Item HEAT_BALANCER_SPREAD = registerReactor("heat_balancer_spread", ReactorComponentItem.ComponentType.HEAT_BALANCER_SPREAD);
	public static final Item HEAT_BALANCER_ADVANCED = registerReactor("heat_balancer_advanced", ReactorComponentItem.ComponentType.HEAT_BALANCER_ADVANCED);
	public static final Item HEAT_PUMP = registerReactor("heat_pump", ReactorComponentItem.ComponentType.HEAT_PUMP);
	public static final Item RSH_CONDENSATOR = registerReactor("rsh_condensator", ReactorComponentItem.ComponentType.RSH_CONDENSATOR);
	public static final Item LZH_CONDENSATOR = registerReactor("lzh_condensator", ReactorComponentItem.ComponentType.LZH_CONDENSATOR);
	public static final Item HEAT_PACK = registerReactor("heat_pack", ReactorComponentItem.ComponentType.HEAT_PACK);
	public static final Item HEAT_CAPACITY_PLATING = registerReactor("heat_capacity_plating", ReactorComponentItem.ComponentType.HEAT_CAPACITY_PLATING);
	public static final Item HEAT_SPREADER = registerReactor("heat_spreader", ReactorComponentItem.ComponentType.HEAT_SPREADER);
	public static final Item URANIUM_ROD_ISOTOPIC = registerReactor("uranium_rod_isotopic", ReactorComponentItem.ComponentType.URANIUM_ROD_ISOTOPIC);
	public static final Item URANIUM_ROD_NEAR_DEPLETED = registerReactor("uranium_rod_near_depleted", ReactorComponentItem.ComponentType.URANIUM_ROD_NEAR_DEPLETED);
	public static final Item URANIUM_ROD_RE_ENRICHED = registerReactor("uranium_rod_re_enriched", ReactorComponentItem.ComponentType.URANIUM_ROD_RE_ENRICHED);
	public static final Item DUAL_URANIUM_ROD_REDSTONE = registerReactor("dual_uranium_rod_redstone", ReactorComponentItem.ComponentType.DUAL_URANIUM_ROD_REDSTONE);
	public static final Item QUAD_URANIUM_ROD_NETHER_STAR = registerReactor("quad_uranium_rod_nether_star", ReactorComponentItem.ComponentType.QUAD_URANIUM_ROD_NETHER_STAR);

	// Energy Minecarts (6) & Specialty Boats (2)
	public static final Ic2EnergyMinecartItem BATBOX_MINECART = register("batbox_minecart",
		p -> new Ic2EnergyMinecartItem(p, Ic2EnergyMinecartEntity.CartTier.BATBOX, () -> Ic2Entities.BATBOX_MINECART), new Item.Properties().stacksTo(1));
	public static final Ic2EnergyMinecartItem MFE_MINECART = register("mfe_minecart",
		p -> new Ic2EnergyMinecartItem(p, Ic2EnergyMinecartEntity.CartTier.MFE, () -> Ic2Entities.MFE_MINECART), new Item.Properties().stacksTo(1));
	public static final Ic2EnergyMinecartItem MFSU_MINECART = register("mfsu_minecart",
		p -> new Ic2EnergyMinecartItem(p, Ic2EnergyMinecartEntity.CartTier.MFSU, () -> Ic2Entities.MFSU_MINECART), new Item.Properties().stacksTo(1));
	public static final Ic2EnergyMinecartItem PESU_MINECART = register("pesu_minecart",
		p -> new Ic2EnergyMinecartItem(p, Ic2EnergyMinecartEntity.CartTier.PESU, () -> Ic2Entities.PESU_MINECART), new Item.Properties().stacksTo(1));
	public static final Ic2EnergyMinecartItem ESU_MINECART = register("esu_minecart",
		p -> new Ic2EnergyMinecartItem(p, Ic2EnergyMinecartEntity.CartTier.ESU, () -> Ic2Entities.ESU_MINECART), new Item.Properties().stacksTo(1));
	public static final Ic2EnergyMinecartItem ISU_MINECART = register("isu_minecart",
		p -> new Ic2EnergyMinecartItem(p, Ic2EnergyMinecartEntity.CartTier.ISU, () -> Ic2Entities.ISU_MINECART), new Item.Properties().stacksTo(1));
	public static final Item IC2_RUBBER_BOAT = register("ic2_rubber_boat",
		p -> new Ic2ExtraGadgetItems.Ic2BoatItem(p, false), new Item.Properties().stacksTo(1));
	public static final Item CARBON_BOAT = register("carbon_boat",
		p -> new Ic2ExtraGadgetItems.Ic2BoatItem(p, true), new Item.Properties().stacksTo(1).fireResistant());

	// Extra Tools, Gadgets, Scanners, Shield (11)
	public static final Ic2ShieldItem ALUMINIUM_SHIELD = register("aluminium_shield",
		p -> new Ic2ShieldItem(p, Ic2ShieldItem.ShieldKind.ALUMINIUM), new Item.Properties().durability(480));
	public static final Item DYNAMITE_REMOTE = register("dynamite_remote", Ic2ExtraGadgetItems.DynamiteRemoteItem::new, new Item.Properties().stacksTo(1));
	public static final Item THERMOMETER = register("thermometer", Ic2ExtraGadgetItems.ThermometerItem::new, new Item.Properties().stacksTo(1));
	public static final Ic2ExtraGadgetItems.RockCutterItem ROCK_CUTTER = register("rock_cutter", Ic2ExtraGadgetItems.RockCutterItem::new, new Item.Properties().stacksTo(1));
	public static final Ic2ExtraGadgetItems.MowingToolItem MOWING_TOOL = register("mowing_tool", Ic2ExtraGadgetItems.MowingToolItem::new, new Item.Properties().stacksTo(1));
	public static final Ic2ExtraGadgetItems.ObscuratorItem OBSCURATOR = register("obscurator", Ic2ExtraGadgetItems.ObscuratorItem::new, new Item.Properties().stacksTo(1));
	public static final Ic2ExtraGadgetItems.PortableTeleporterItem PORTABLE_TELEPORTER = register("portable_teleporter", Ic2ExtraGadgetItems.PortableTeleporterItem::new, new Item.Properties().stacksTo(1));
	public static final Ic2ExtraGadgetItems.ElectricCfSprayerItem ELECTRIC_CF_SPRAYER = register("electric_cf_sprayer", Ic2ExtraGadgetItems.ElectricCfSprayerItem::new, new Item.Properties().stacksTo(1));
	public static final Ic2ExtraGadgetItems.AdvancedScannerItem RANGED_SCANNER = register("ranged_scanner",
		p -> new Ic2ExtraGadgetItems.AdvancedScannerItem(p, 12, 250_000, EuTier.HV, false), new Item.Properties().stacksTo(1));
	public static final Ic2ExtraGadgetItems.AdvancedScannerItem QUARRY_SCANNER = register("quarry_scanner",
		p -> new Ic2ExtraGadgetItems.AdvancedScannerItem(p, 16, 500_000, EuTier.EV, false), new Item.Properties().stacksTo(1));
	public static final Ic2ExtraGadgetItems.AdvancedScannerItem FLUID_SCANNER = register("fluid_scanner",
		p -> new Ic2ExtraGadgetItems.AdvancedScannerItem(p, 10, 150_000, EuTier.MV, true), new Item.Properties().stacksTo(1));

	// Monitor Info Cards (9)
	public static final Item ACTIVITY_CARD = register("activity_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.ACTIVITY), new Item.Properties().stacksTo(1));
	public static final Item ENERGY_CARD = register("energy_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.ENERGY), new Item.Properties().stacksTo(1));
	public static final Item LAG_CARD = register("lag_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.LAG), new Item.Properties().stacksTo(1));
	public static final Item PROGRESS_CARD = register("progress_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.PROGRESS), new Item.Properties().stacksTo(1));
	public static final Item REACTOR_CARD = register("reactor_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.REACTOR), new Item.Properties().stacksTo(1));
	public static final Item TEXT_CARD = register("text_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.TEXT), new Item.Properties().stacksTo(1));
	public static final Item TIME_CARD = register("time_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.TIME), new Item.Properties().stacksTo(1));
	public static final Item DETECTOR_CARD = register("detector_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.DETECTOR), new Item.Properties().stacksTo(1));
	public static final Item INV_CARD = register("inv_card", p -> new Ic2MonitorCardItem(p, Ic2MonitorCardItem.CardKind.INVENTORY), new Item.Properties().stacksTo(1));

	// Wind Turbine Rotors (6)
	public static final Item WOOD_ROTOR = register("wood_rotor", p -> new Ic2ExtraGadgetItems.WindRotorItem(p, 0.5F), new Item.Properties().stacksTo(1));
	public static final Item WOOL_ROTOR = register("wool_rotor", p -> new Ic2ExtraGadgetItems.WindRotorItem(p, 0.7F), new Item.Properties().stacksTo(1));
	public static final Item IRON_ROTOR = register("iron_rotor", p -> new Ic2ExtraGadgetItems.WindRotorItem(p, 1.0F), new Item.Properties().stacksTo(1));
	public static final Item CARBON_ROTOR = register("carbon_rotor", p -> new Ic2ExtraGadgetItems.WindRotorItem(p, 1.6F), new Item.Properties().stacksTo(1));
	public static final Item COMPOSITE_ROTOR = register("composite_rotor", p -> new Ic2ExtraGadgetItems.WindRotorItem(p, 2.2F), new Item.Properties().stacksTo(1));
	public static final Item IRIDIUM_ROTOR = register("iridium_rotor", p -> new Ic2ExtraGadgetItems.WindRotorItem(p, 3.5F), new Item.Properties().stacksTo(1));

	public static @Nullable Item armorModuleItem(final Ic2ArmorModuleItem.ModuleType type) {
		return ARMOR_MODULES.get(type);
	}

	public static final ResourceKey<CreativeModeTab> IC2_TAB_KEY = ResourceKey.create(
		Registries.CREATIVE_MODE_TAB,
		IndustrialReNew.id("ic2_classic")
	);

	public static final CreativeModeTab IC2_TAB = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		IC2_TAB_KEY,
		FabricCreativeModeTab.builder()
			.icon(() -> new ItemStack(MACERATOR))
			.title(Component.translatable("itemGroup.ir.ic2_classic"))
			.displayItems((params, output) -> {
				// IC2 Classic Guidebook (Wiki)
				output.accept(IC2_GUIDEBOOK);
				// Generators (17)
				output.accept(GENERATOR); output.accept(GEOTHERMAL_GENERATOR); output.accept(THERMAL_GENERATOR);
				output.accept(SLAG_GENERATOR); output.accept(LIQUID_FUEL_GENERATOR);
				output.accept(SOLAR_PANEL); output.accept(LV_SOLAR_PANEL); output.accept(MV_SOLAR_PANEL); output.accept(HV_SOLAR_PANEL);
				output.accept(WATER_MILL); output.accept(LV_WATER_MILL); output.accept(MV_WATER_MILL); output.accept(HV_WATER_MILL);
				output.accept(OCEAN_GENERATOR); output.accept(WAVE_GENERATOR);
				output.accept(WIND_MILL); output.accept(WIND_TURBINE);
				// Reactors, Steam & Fusion
				output.accept(NUCLEAR_REACTOR); output.accept(REACTOR_CHAMBER); output.accept(REACTOR_PLANNER);
				output.accept(STEAM_REACTOR); output.accept(STEAM_TURBINE);
				output.accept(PLASMAFIER); output.accept(FUSION_REACTOR); output.accept(PLASMA_CORE); output.accept(PLASMA_CELL);
				output.accept(TURBINE_BLADE);
				// Storages, Charge Pads, Benches, Stations, Transformers
				output.accept(BATBOX); output.accept(MFE); output.accept(MFSU);
				output.accept(PESU); output.accept(ESU); output.accept(ISU);
				output.accept(PERSONAL_BATBOX); output.accept(PERSONAL_MFE); output.accept(PERSONAL_MFSU);
				output.accept(CHARGE_PAD_STATIC); output.accept(CHARGE_PAD_CRYSTALIZOR); output.accept(CHARGE_PAD_LAPOTRONIC); output.accept(CHARGE_PAD_FISSION);
				output.accept(CHARGING_BENCH_LV); output.accept(CHARGING_BENCH_MV); output.accept(CHARGING_BENCH_HV); output.accept(CHARGING_BENCH_EV);
				output.accept(BATTERY_STATION_LV); output.accept(BATTERY_STATION_MV); output.accept(BATTERY_STATION_HV); output.accept(BATTERY_STATION_EV);
				output.accept(LV_TRANSFORMER); output.accept(MV_TRANSFORMER); output.accept(HV_TRANSFORMER);
				output.accept(EV_TRANSFORMER); output.accept(IV_TRANSFORMER); output.accept(ADJUSTABLE_TRANSFORMER);
				// Machines & Casings
				output.accept(MACHINE_BLOCK); output.accept(ADVANCED_MACHINE_BLOCK); output.accept(COLOSSAL_BASE);
				output.accept(IRON_FURNACE); output.accept(ELECTRIC_FURNACE); output.accept(ELECTRIC_BLAST_FURNACE); output.accept(ELECTRIC_SMOKER);
				output.accept(MACERATOR); output.accept(EXTRACTOR); output.accept(COMPRESSOR); output.accept(RECYCLER); output.accept(INDUCTION_FURNACE);
				output.accept(ROTARY_MACERATOR); output.accept(SINGULARITY_COMPRESSOR); output.accept(CENTRIFUGAL_EXTRACTOR); output.accept(COMPACTING_RECYCLER);
				output.accept(SAWMILL); output.accept(ALLOY_SMELTER); output.accept(CANNER); output.accept(VACUUM_CANNER);
				output.accept(RARE_EARTH_EXTRACTOR); output.accept(ORE_WASHER); output.accept(REFINERY); output.accept(WOOD_GASIFICATOR);
				output.accept(COLOSSAL_FURNACE); output.accept(COLOSSAL_MACERATOR); output.accept(COLOSSAL_COMPRESSOR); output.accept(COLOSSAL_EXTRACTOR); output.accept(COLOSSAL_RECYCLER);
				output.accept(MASS_FABRICATOR); output.accept(MINER); output.accept(MINING_PIPE); output.accept(ROCKET_MINER);
				output.accept(PUMP); output.accept(TELEPORTER); output.accept(TELEPORTER_HUB); output.accept(FREQUENCY_TRANSMITTER);
				output.accept(AUTO_CRAFTER); output.accept(ELECTRIC_ENCHANTER); output.accept(ELECTRIC_FISHER);
				output.accept(VILLAGER_O_MAT); output.accept(URANIUM_ENRICHER); output.accept(CHUNKLOADER);
				output.accept(CROP_MATRON); output.accept(CROP_HARVESTER); output.accept(CROP_LIBRARY);
				output.accept(ARMOR_CONFIGURATOR); output.accept(INDUSTRIAL_WORKTABLE); output.accept(PLAYER_DETECTOR);
				// Cables (14)
				output.accept(TIN_CABLE); output.accept(COPPER_CABLE); output.accept(INSULATED_COPPER_CABLE);
				output.accept(GOLD_CABLE); output.accept(INSULATED_GOLD_CABLE); output.accept(DOUBLE_INSULATED_GOLD_CABLE);
				output.accept(HV_CABLE); output.accept(INSULATED_HV_CABLE); output.accept(TRIPLE_INSULATED_HV_CABLE);
				output.accept(GLASS_FIBRE_CABLE); output.accept(DETECTOR_CABLE); output.accept(SPLITTER_CABLE);
				output.accept(SUPER_CONDUCTOR_CABLE); output.accept(PLASMA_CABLE);
				// Transport Tubes (16) & Fluid Pipes (8)
				output.accept(TUBE_CONFIGURATOR);
				output.accept(TRANSPORT_TUBE); output.accept(EXTRACTION_TUBE); output.accept(FILTERED_EXTRACTION_TUBE); output.accept(INSERTION_TUBE);
				output.accept(FILTER_TUBE); output.accept(ROUND_ROBIN_TUBE); output.accept(REQUEST_TUBE); output.accept(PROVIDER_TUBE);
				output.accept(STACKING_TUBE); output.accept(TELEPORT_TUBE); output.accept(VOID_TUBE); output.accept(PICKUP_TUBE);
				output.accept(DIRECTIONAL_TUBE); output.accept(LIMITER_TUBE); output.accept(REDSTONE_TUBE); output.accept(SPEED_TUBE);
				output.accept(SMALL_PIPE); output.accept(CAPACITY_PIPE); output.accept(PRESSURE_PIPE); output.accept(DETECTOR_PIPE);
				output.accept(SPLITTER_PIPE); output.accept(VOID_PIPE); output.accept(SIMPLE_FLUID_PUMP); output.accept(ELECTRIC_FLUID_PUMP);
				// Tools, Batteries & Upgrades
				output.accept(TREETAP); output.accept(WRENCH); output.accept(INSULATION_CUTTER); output.accept(EU_READER);
				output.accept(TOOLBOX); output.accept(PAINTER);
				output.accept(SINGLE_USE_BATTERY);
				output.accept(RE_BATTERY); output.accept(RE_BATTERY.createChargedStack());
				output.accept(ENERGY_CRYSTAL); output.accept(ENERGY_CRYSTAL.createChargedStack());
				output.accept(GLOWTRONIC_CRYSTAL); output.accept(GLOWTRONIC_CRYSTAL.createChargedStack());
				output.accept(LAPOTRON_CRYSTAL); output.accept(LAPOTRON_CRYSTAL.createChargedStack());
				output.accept(PESD); output.accept(PESD.createChargedStack());
				output.accept(UESC); output.accept(UESC.createChargedStack());
				output.accept(OVERCLOCKER_UPGRADE); output.accept(TRANSFORMER_UPGRADE); output.accept(ENERGY_STORAGE_UPGRADE); output.accept(EJECTOR_UPGRADE);
				// Electric Tools, Weapons & Shields
				output.accept(EuItemHelper.createCharged(MINING_DRILL)); output.accept(EuItemHelper.createCharged(DIAMOND_DRILL)); output.accept(EuItemHelper.createCharged(IRIDIUM_DRILL));
				output.accept(EuItemHelper.createCharged(JACKHAMMER)); output.accept(EuItemHelper.createCharged(CHAINSAW));
				output.accept(EuItemHelper.createCharged(ELECTRIC_WRENCH)); output.accept(EuItemHelper.createCharged(PRECISION_WRENCH));
				output.accept(EuItemHelper.createCharged(ELECTRIC_TREETAP)); output.accept(EuItemHelper.createCharged(ELECTRIC_HOE));
				output.accept(EuItemHelper.createCharged(MINING_LASER)); output.accept(EuItemHelper.createCharged(NANO_SABER));
				output.accept(EuItemHelper.createCharged(OD_SCANNER)); output.accept(EuItemHelper.createCharged(OV_SCANNER));
				output.accept(BRONZE_SHIELD); output.accept(ALLOY_SHIELD); output.accept(EuItemHelper.createCharged(NANO_SHIELD));
				// Jetpacks, Power Packs, Armor & 18 Armor Modules
				output.accept(FuelJetpackItem.createFueledStack());
				output.accept(EuItemHelper.createCharged(ELECTRIC_JETPACK));
				output.accept(EuItemHelper.createCharged(NUCLEAR_JETPACK));
				output.accept(EuItemHelper.createCharged(COMPACTED_JETPACK));
				output.accept(EuItemHelper.createCharged(COMPACTED_ELECTRIC_JETPACK));
				output.accept(EuItemHelper.createCharged(COMPACTED_NUCLEAR_JETPACK));
				output.accept(EuItemHelper.createCharged(BATPACK)); output.accept(EuItemHelper.createCharged(LAPPACK)); output.accept(EuItemHelper.createCharged(QUANTUM_PACK));
				output.accept(SOLAR_HELMET); output.accept(ADVANCED_SOLAR_HELMET); output.accept(EuItemHelper.createCharged(NIGHTVISION_GOGGLES));
				output.accept(STATIC_BOOTS); output.accept(RUBBER_BOOTS);
				output.accept(SCUBA_HELMET); output.accept(HAZMAT_SUIT); output.accept(HAZMAT_LEGGINGS);
				output.accept(COMPOSITE_HELMET); output.accept(COMPOSITE_VEST); output.accept(COMPOSITE_PANTS); output.accept(COMPOSITE_BOOTS);
				output.accept(EuItemHelper.createCharged(NANO_HELMET)); output.accept(EuItemHelper.createCharged(NANO_BODYARMOR));
				output.accept(EuItemHelper.createCharged(NANO_LEGGINGS)); output.accept(EuItemHelper.createCharged(NANO_BOOTS));
				output.accept(EuItemHelper.createCharged(QUANTUM_HELMET)); output.accept(EuItemHelper.createCharged(QUANTUM_BODYARMOR));
				output.accept(EuItemHelper.createCharged(QUANTUM_JETPLATE)); output.accept(EuItemHelper.createCharged(QUANTUM_LEGGINGS)); output.accept(EuItemHelper.createCharged(QUANTUM_BOOTS));
				for (Item modItem : ARMOR_MODULES.values()) {
					output.accept(modItem);
				}
				// Materials, Cells & Reactor Components
				output.accept(RUBBER); output.accept(REFINED_IRON_INGOT); output.accept(ELECTRONIC_CIRCUIT); output.accept(ADVANCED_CIRCUIT);
				output.accept(MIXED_METAL_INGOT); output.accept(ADVANCED_ALLOY);
				output.accept(CARBON_FIBER); output.accept(CARBON_MESH); output.accept(CARBON_PLATE);
				output.accept(COAL_DUST); output.accept(IRON_DUST); output.accept(GOLD_DUST); output.accept(COPPER_DUST); output.accept(OBSIDIAN_DUST);
				output.accept(COAL_BALL); output.accept(COMPRESSED_COAL_BALL); output.accept(COAL_CHUNK); output.accept(INDUSTRIAL_DIAMOND);
				output.accept(SCRAP); output.accept(SCRAP_BOX); output.accept(RARE_EARTH_CHUNK);
				output.accept(EMPTY_CELL); output.accept(WATER_CELL); output.accept(LAVA_CELL); output.accept(COALFUEL_CELL);
				output.accept(FUEL_CELL); output.accept(BIO_FUEL_CELL); output.accept(WOODGAS_CELL); output.accept(ELECTROLYZED_WATER_CELL);
				output.accept(IRIDIUM_ORE); output.accept(IRIDIUM_PLATE); output.accept(UU_MATTER);
				output.accept(URANIUM_ORE); output.accept(DEEPSLATE_URANIUM_ORE); output.accept(RAW_URANIUM); output.accept(URANIUM_INGOT); output.accept(URANIUM_BLOCK);
				output.accept(URANIUM_CELL); output.accept(DUAL_URANIUM_CELL); output.accept(QUAD_URANIUM_CELL);
				output.accept(URANIUM_ROD_REDSTONE); output.accept(URANIUM_ROD_BLAZE); output.accept(URANIUM_ROD_CHARCOAL);
				output.accept(URANIUM_ROD_ENDER); output.accept(URANIUM_ROD_NETHER_STAR);
				output.accept(COOLANT_CELL_10K); output.accept(COOLANT_CELL_30K); output.accept(COOLANT_CELL_60K);
				output.accept(HEAT_VENT); output.accept(REACTOR_HEAT_VENT); output.accept(OVERCLOCKED_HEAT_VENT); output.accept(COMPONENT_HEAT_VENT);
				output.accept(HEAT_EXCHANGER); output.accept(ADVANCED_HEAT_EXCHANGER);
				output.accept(REACTOR_PLATING); output.accept(CONTAINMENT_PLATING);
				output.accept(NEUTRON_REFLECTOR); output.accept(THICK_NEUTRON_REFLECTOR);
				// Reinforced, Foam, Explosives, Personal, Utility
				output.accept(REINFORCED_STONE); output.accept(REINFORCED_GLASS); output.accept(REINFORCED_DOOR);
				output.accept(CF_SPRAYER); output.accept(CF_PELLET); output.accept(CONSTRUCTION_FOAM); output.accept(CF_WALL); output.accept(PIXEL_FOAM);
				for (Item cf : COLORED_CF_WALL_ITEMS.values()) {
					output.accept(cf);
				}
				output.accept(INDUSTRIAL_TNT); output.accept(NUKE); output.accept(DYNAMITE); output.accept(STICKY_DYNAMITE);
				output.accept(PERSONAL_SAFE); output.accept(PERSONAL_TANK); output.accept(TRADE_O_MAT); output.accept(ENERGY_O_MAT); output.accept(FLUID_O_MAT);
				output.accept(INDUSTRIAL_COIN);
				output.accept(SCAFFOLD); output.accept(IRON_SCAFFOLD); output.accept(IRON_FENCE); output.accept(RUBBER_SHEET);
				output.accept(MAGNETIZER); output.accept(LUMINATOR); output.accept(TESLA_COIL); output.accept(ELECTROLYZER);
				output.accept(TERRAFORMER); output.accept(TFBP_BLANK); output.accept(TFBP_CULTIVATION); output.accept(TFBP_IRRIGATION);
				output.accept(TFBP_CHILLING); output.accept(TFBP_DESERTIFICATION); output.accept(TFBP_FLATIFICATION); output.accept(TFBP_MUSHROOM);
				// Crops, Brewing, Teas, Cakes & ALL 70 Seed Bags!
				output.accept(CROP_STICKS); output.accept(EuItemHelper.createCharged(CROPNALYZER));
				output.accept(FERTILIZER); output.accept(OVERGROWTH_FERTILIZER); output.accept(RESTORING_FERTILIZER);
				output.accept(HYDRATION_CELL); output.accept(WEED_EX);
				output.accept(HOPS); output.accept(COFFEE_BEANS); output.accept(COFFEE_POWDER);
				output.accept(TEA_LEAF); output.accept(HEMP); output.accept(GRIN_POWDER); output.accept(TERRA_WART);
				output.accept(BOOZE_BARREL); output.accept(MUG);
				output.accept(BEER_MUG); output.accept(WHISKY_MUG); output.accept(WHISKY_50Y_MUG); output.accept(RUM_MUG);
				output.accept(COLD_COFFEE_MUG); output.accept(DARK_COFFEE_MUG); output.accept(COFFEE_MUG);
				output.accept(TEA_MUG); output.accept(GREEN_TEA_MUG); output.accept(FRUIT_TEA_MUG); output.accept(ICED_TEA_MUG);
				output.accept(HOT_COCOA_MUG); output.accept(DRAGONBLOOD_MUG);
				output.accept(CHOCOLATE_CAKE); output.accept(COFFEE_CAKE); output.accept(HONEY_CAKE); output.accept(LEMON_CAKE);
				output.accept(TIN_CAN); output.accept(FILLED_TIN_CAN);
				// Stages 9-12 Complete IC2 Classic Parity Items
				output.accept(BRONZE_CABLE); output.accept(INSULATED_BRONZE_CABLE); output.accept(DOUBLE_INSULATED_BRONZE_CABLE);
				output.accept(IRON_CABLE); output.accept(INSULATED_IRON_CABLE); output.accept(DOUBLE_INSULATED_IRON_CABLE); output.accept(QUAD_INSULATED_IRON_CABLE);
				output.accept(ALUMINIUM_CABLE); output.accept(INSULATED_ALUMINIUM_CABLE); output.accept(COMPARING_CABLE);
				output.accept(MACHINE_BLOCK_PLATED); output.accept(STABILIZED_MACHINE_BLOCK);
				output.accept(SOLAR_PANEL_COMPRESSED); output.accept(LV_SOLAR_PANEL_COMPRESSED); output.accept(MV_SOLAR_PANEL_COMPRESSED); output.accept(HV_SOLAR_PANEL_COMPRESSED);
				output.accept(SOLAR_TURBINE); output.accept(FUEL_BOILER); output.accept(STEAM_TUNNEL);
				output.accept(STONE_MACERATOR); output.accept(STONE_CANNER); output.accept(STONE_WOOD_GASIFICATOR);
				output.accept(INDUCTION_BLAST_FURNACE); output.accept(INDUCTION_SMOKER); output.accept(CENTRIFUGAL_RARE_EARTH_EXTRACTOR);
				output.accept(SLOW_GRINDER); output.accept(PRESSURE_ALLOY_FURNACE);
				output.accept(HOVER_TUBE); output.accept(SWITCH_TUBE); output.accept(DROPPING_TUBE); output.accept(DYEING_TUBE);
				output.accept(COLOR_FILTER_TUBE); output.accept(FLUID_TUBE); output.accept(STICKY_TUBE);
				output.accept(NETHER_ALUMINIUM_ORE); output.accept(ALUMINIUM_BLOCK); output.accept(RAW_ALUMINIUM_BLOCK);
				output.accept(REFINED_IRON_BLOCK); output.accept(CHARCOAL_BLOCK); output.accept(IRIDIUM_STONE);
				output.accept(REINFORCED_BRICK); output.accept(REINFORCED_CRACKED_STONE); output.accept(REINFORCED_CLEAR_GLASS);
				output.accept(STEAM_REACTOR_CHAMBER);
				output.accept(LOADER_LV); output.accept(LOADER_MV); output.accept(LOADER_HV); output.accept(LOADER_EV);
				output.accept(UNLOADER_LV); output.accept(UNLOADER_MV); output.accept(UNLOADER_HV); output.accept(UNLOADER_EV);
				output.accept(FLUX_GENERATOR_LV); output.accept(FLUX_GENERATOR_MV); output.accept(FLUX_GENERATOR_HV);
				output.accept(REDIRECTOR_MASTER); output.accept(REDIRECTOR_SLAVE); output.accept(MONITOR);
				output.accept(CHARGING_BENCH_IV); output.accept(BATTERY_STATION_IV); output.accept(CREATIVE_SOURCE);
				output.accept(TANK_WALL); output.accept(TANK_VALVE); output.accept(TANK_VALVE_PUSHING); output.accept(TANK_VALVE_TELEPORTING);
				output.accept(STORAGE_EXPANSION); output.accept(BUFFER_STORAGE_EXPANSION); output.accept(FLUID_EXPANSION);
				output.accept(UU_EXPANSION); output.accept(MEMORY_EXPANSION);
				output.accept(SOUND_BEACON); output.accept(ADVANCED_COMPARATOR); output.accept(RESIN_SHEET);
				output.accept(TREETAP_AND_BUCKET); output.accept(PLANTER_POT);
				output.accept(CONSTRUCTION_LIGHT); output.accept(ADJUSTABLE_LUMINATOR);
				output.accept(CHOCOLATE_CAKE_BLOCK); output.accept(COFFEE_CAKE_BLOCK); output.accept(HONEY_CAKE_BLOCK); output.accept(LEMON_CAKE_BLOCK);
				output.accept(STEAM_CELL); output.accept(ALCOHOL_CELL); output.accept(WHISKY_CELL); output.accept(BLAZING_LAVA_CELL);
				output.accept(RAW_ALUMINIUM); output.accept(ALUMINIUM_INGOT); output.accept(ALUMINIUM_DUST);
				output.accept(MIXED_METAL_PLATE); output.accept(IRIDIUM_SHARD); output.accept(URANIUM_DUST);
				output.accept(ENRICHED_URANIUM_INGOT); output.accept(NUCLEAR_WASTE); output.accept(SLAG);
				output.accept(REDSTONE_INVERTER_UPGRADE); output.accept(FLUID_EJECTOR_UPGRADE); output.accept(FLUID_PULLING_UPGRADE);
				output.accept(ITEM_PULLING_UPGRADE); output.accept(MV_BATTERY_UPGRADE); output.accept(HV_BATTERY_UPGRADE); output.accept(EV_BATTERY_UPGRADE);
				output.accept(IRIDIUM_NEUTRON_REFLECTOR); output.accept(ADVANCED_HEAT_VENT);
				output.accept(STEAM_VENT); output.accept(STEAM_CORE_VENT); output.accept(STEAM_OVERCLOCKED_VENT); output.accept(STEAM_ADVANCED_VENT);
				output.accept(ELECTRIC_VENT); output.accept(ELECTRIC_CORE_VENT); output.accept(ELECTRIC_OVERCLOCKED_VENT); output.accept(ELECTRIC_ADVANCED_VENT);
				output.accept(HEAT_EXCHANGER_CORE); output.accept(HEAT_EXCHANGER_SPREAD); output.accept(HEAT_EXCHANGER_BIG);
				output.accept(HEAT_BALANCER); output.accept(HEAT_BALANCER_CORE); output.accept(HEAT_BALANCER_SPREAD); output.accept(HEAT_BALANCER_ADVANCED);
				output.accept(HEAT_PUMP); output.accept(RSH_CONDENSATOR); output.accept(LZH_CONDENSATOR);
				output.accept(HEAT_PACK); output.accept(HEAT_CAPACITY_PLATING); output.accept(HEAT_SPREADER);
				output.accept(URANIUM_ROD_ISOTOPIC); output.accept(URANIUM_ROD_NEAR_DEPLETED); output.accept(URANIUM_ROD_RE_ENRICHED);
				output.accept(DUAL_URANIUM_ROD_REDSTONE); output.accept(QUAD_URANIUM_ROD_NETHER_STAR);
				output.accept(BATBOX_MINECART); output.accept(EuItemHelper.createCharged(BATBOX_MINECART));
				output.accept(MFE_MINECART); output.accept(EuItemHelper.createCharged(MFE_MINECART));
				output.accept(MFSU_MINECART); output.accept(EuItemHelper.createCharged(MFSU_MINECART));
				output.accept(PESU_MINECART); output.accept(EuItemHelper.createCharged(PESU_MINECART));
				output.accept(ESU_MINECART); output.accept(EuItemHelper.createCharged(ESU_MINECART));
				output.accept(ISU_MINECART); output.accept(EuItemHelper.createCharged(ISU_MINECART));
				output.accept(IC2_RUBBER_BOAT); output.accept(CARBON_BOAT);
				output.accept(ALUMINIUM_SHIELD); output.accept(DYNAMITE_REMOTE); output.accept(THERMOMETER);
				output.accept(EuItemHelper.createCharged(ROCK_CUTTER)); output.accept(EuItemHelper.createCharged(MOWING_TOOL));
				output.accept(EuItemHelper.createCharged(OBSCURATOR)); output.accept(EuItemHelper.createCharged(PORTABLE_TELEPORTER));
				output.accept(EuItemHelper.createCharged(ELECTRIC_CF_SPRAYER));
				output.accept(EuItemHelper.createCharged(RANGED_SCANNER)); output.accept(EuItemHelper.createCharged(QUARRY_SCANNER));
				output.accept(EuItemHelper.createCharged(FLUID_SCANNER));
				output.accept(ACTIVITY_CARD); output.accept(ENERGY_CARD); output.accept(LAG_CARD);
				output.accept(PROGRESS_CARD); output.accept(REACTOR_CARD); output.accept(TEXT_CARD);
				output.accept(TIME_CARD); output.accept(DETECTOR_CARD); output.accept(INV_CARD);
				output.accept(WOOD_ROTOR); output.accept(WOOL_ROTOR); output.accept(IRON_ROTOR);
				output.accept(CARBON_ROTOR); output.accept(COMPOSITE_ROTOR); output.accept(IRIDIUM_ROTOR);
				for (Ic2CropSpecies sp : Ic2CropSpecies.values()) {
					if (sp != Ic2CropSpecies.WEED) {
						output.accept(CropSeedBagItem.create(sp, 1, 1, 1, true));
					}
				}
			})
			.build()
	);

	private Ic2Items() {
	}

	private static Map<DyeColor, Item> registerColoredCfWallItems() {
		Map<DyeColor, Item> map = new EnumMap<>(DyeColor.class);
		for (DyeColor color : DyeColor.values()) {
			Block block = Ic2Blocks.coloredCfWall(color);
			map.put(color, registerBlock("cf_wall_" + color.getName(), block));
		}
		return map;
	}

	private static Map<Ic2ArmorModuleItem.ModuleType, Item> registerArmorModules() {
		Map<Ic2ArmorModuleItem.ModuleType, Item> map = new EnumMap<>(Ic2ArmorModuleItem.ModuleType.class);
		for (Ic2ArmorModuleItem.ModuleType type : Ic2ArmorModuleItem.ModuleType.values()) {
			map.put(type, register(type.id(), props -> new Ic2ArmorModuleItem(props, type), new Item.Properties().stacksTo(16)));
		}
		return map;
	}

	private static Item registerBlock(final String name, final Block block) {
		return register(name, props -> new BlockItem(block, props), new Item.Properties().useBlockDescriptionPrefix());
	}

	private static Item registerReactor(final String name, final ReactorComponentItem.ComponentType type) {
		return register(name, props -> new ReactorComponentItem(props, type), new Item.Properties().stacksTo(1));
	}

	private static <T extends Item> T register(final String name, final Function<Item.Properties, T> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, IndustrialReNew.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void initialize() {
	}
}
