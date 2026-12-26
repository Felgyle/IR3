package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.armor.FuelJetpackItem;
import com.felgyle.ir.ic2.armor.Ic2ArmorAssets;
import com.felgyle.ir.ic2.armor.Ic2ElectricArmorItem;
import com.felgyle.ir.ic2.crop.CropSeedBagItem;
import com.felgyle.ir.ic2.crop.CropnalyzerItem;
import com.felgyle.ir.ic2.crop.Ic2DrinkItem;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;

/**
 * Registers all Stage 1 IC2 Classic block items, tools, batteries, materials, upgrades, and the IC2 Classic creative tab.
 */
public final class Ic2Items {
	// Block items: Cables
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

	// Block items: Casings
	public static final Item MACHINE_BLOCK = registerBlock("machine_block", Ic2Blocks.MACHINE_BLOCK);
	public static final Item ADVANCED_MACHINE_BLOCK = registerBlock("advanced_machine_block", Ic2Blocks.ADVANCED_MACHINE_BLOCK);

	// Block items: Generators
	public static final Item GENERATOR = registerBlock("generator", Ic2Blocks.GENERATOR);
	public static final Item GEOTHERMAL_GENERATOR = registerBlock("geothermal_generator", Ic2Blocks.GEOTHERMAL_GENERATOR);
	public static final Item SOLAR_PANEL = registerBlock("solar_panel", Ic2Blocks.SOLAR_PANEL);
	public static final Item LV_SOLAR_PANEL = registerBlock("lv_solar_panel", Ic2Blocks.LV_SOLAR_PANEL);
	public static final Item MV_SOLAR_PANEL = registerBlock("mv_solar_panel", Ic2Blocks.MV_SOLAR_PANEL);
	public static final Item HV_SOLAR_PANEL = registerBlock("hv_solar_panel", Ic2Blocks.HV_SOLAR_PANEL);
	public static final Item WATER_MILL = registerBlock("water_mill", Ic2Blocks.WATER_MILL);
	public static final Item WIND_MILL = registerBlock("wind_mill", Ic2Blocks.WIND_MILL);

	// Block items: Storages & Transformers
	public static final Item BATBOX = registerBlock("batbox", Ic2Blocks.BATBOX);
	public static final Item MFE = registerBlock("mfe", Ic2Blocks.MFE);
	public static final Item MFSU = registerBlock("mfsu", Ic2Blocks.MFSU);
	public static final Item LV_TRANSFORMER = registerBlock("lv_transformer", Ic2Blocks.LV_TRANSFORMER);
	public static final Item MV_TRANSFORMER = registerBlock("mv_transformer", Ic2Blocks.MV_TRANSFORMER);
	public static final Item HV_TRANSFORMER = registerBlock("hv_transformer", Ic2Blocks.HV_TRANSFORMER);

	// Block items: Machines
	public static final Item IRON_FURNACE = registerBlock("iron_furnace", Ic2Blocks.IRON_FURNACE);
	public static final Item ELECTRIC_FURNACE = registerBlock("electric_furnace", Ic2Blocks.ELECTRIC_FURNACE);
	public static final Item MACERATOR = registerBlock("macerator", Ic2Blocks.MACERATOR);
	public static final Item EXTRACTOR = registerBlock("extractor", Ic2Blocks.EXTRACTOR);
	public static final Item COMPRESSOR = registerBlock("compressor", Ic2Blocks.COMPRESSOR);
	public static final Item RECYCLER = registerBlock("recycler", Ic2Blocks.RECYCLER);
	public static final Item INDUCTION_FURNACE = registerBlock("induction_furnace", Ic2Blocks.INDUCTION_FURNACE);

	// Core IC2 Tools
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
	public static final BatteryItem LAPOTRON_CRYSTAL = register("lapotron_crystal",
		props -> new BatteryItem(props, 1_000_000, EuTier.HV, 1000, false), new Item.Properties().stacksTo(1));

	// Core Materials & Components (no duplicates of IR3 tin/bronze/silver/hevea!)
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

	// Fluid Cells
	public static final Item EMPTY_CELL = register("empty_cell", props -> new FluidCellItem(props, FluidCellItem.Content.EMPTY), new Item.Properties());
	public static final Item WATER_CELL = register("water_cell", props -> new FluidCellItem(props, FluidCellItem.Content.WATER), new Item.Properties());
	public static final Item LAVA_CELL = register("lava_cell", props -> new FluidCellItem(props, FluidCellItem.Content.LAVA), new Item.Properties());

	// Machine Upgrades
	public static final Item OVERCLOCKER_UPGRADE = register("overclocker_upgrade",
		props -> new UpgradeItem(props, UpgradeItem.Type.OVERCLOCKER), new Item.Properties().stacksTo(16));
	public static final Item TRANSFORMER_UPGRADE = register("transformer_upgrade",
		props -> new UpgradeItem(props, UpgradeItem.Type.TRANSFORMER), new Item.Properties().stacksTo(4));
	public static final Item ENERGY_STORAGE_UPGRADE = register("energy_storage_upgrade",
		props -> new UpgradeItem(props, UpgradeItem.Type.ENERGY_STORAGE), new Item.Properties().stacksTo(16));
	public static final Item EJECTOR_UPGRADE = register("ejector_upgrade",
		props -> new UpgradeItem(props, UpgradeItem.Type.EJECTOR), new Item.Properties().stacksTo(1));

	// ================= STAGE 2: MATERIALS =================
	public static final Item IRIDIUM_ORE = register("iridium_ore", Item::new, new Item.Properties());
	public static final Item IRIDIUM_PLATE = register("iridium_plate", Item::new, new Item.Properties());
	public static final Item COALFUEL_CELL = register("coalfuel_cell", Item::new, new Item.Properties());

	// ================= STAGE 2: ELECTRIC TOOLS & WEAPONS =================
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

	// ================= STAGE 2: NON-ELECTRIC ARMOR & UTILITY GEAR =================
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

	// ================= STAGE 2: JETPACKS, POWER PACKS & ELECTRIC ARMOR =================
	public static final FuelJetpackItem JETPACK = register("jetpack", FuelJetpackItem::new,
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.JETPACK_FUEL, SoundEvents.ARMOR_EQUIP_IRON, 2, 0.0F, 0.0F, "jetpack"));
	public static final Ic2ElectricArmorItem ELECTRIC_JETPACK = register("electric_jetpack",
		props -> new Ic2ElectricArmorItem(props, Ic2ElectricArmorItem.Kind.ELECTRIC_JETPACK),
		Ic2ArmorAssets.electricArmorProperties(EquipmentSlot.CHEST, Ic2ArmorAssets.JETPACK_ELECTRIC, SoundEvents.ARMOR_EQUIP_IRON, 2, 0.0F, 0.0F, "electric_jetpack"));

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

	// ================= STAGE 3: BLOCK ITEMS =================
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

	// ================= STAGE 3: MATERIALS, EXPLOSIVES, TOOLS & REACTOR COMPONENTS =================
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

	// ================= STAGE 4: BLOCK ITEMS =================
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

	// ================= STAGE 4: CROPS, BREWING, COINS, CELLS & TFBP BLUEPRINTS =================
	public static final CropnalyzerItem CROPNALYZER = register("cropnalyzer", CropnalyzerItem::new, new Item.Properties().stacksTo(1));
	public static final CropSeedBagItem SEED_BAG = register("seed_bag", CropSeedBagItem::new, new Item.Properties().stacksTo(1));
	public static final Item FERTILIZER = register("fertilizer", Item::new, new Item.Properties());
	public static final Item HYDRATION_CELL = register("hydration_cell", Item::new, new Item.Properties());
	public static final Item WEED_EX = register("weed_ex", Item::new, new Item.Properties());
	public static final Item HOPS = register("hops", Item::new, new Item.Properties());
	public static final Item COFFEE_BEANS = register("coffee_beans", Item::new, new Item.Properties());
	public static final Item COFFEE_POWDER = register("coffee_powder", Item::new, new Item.Properties());
	public static final Item TERRA_WART = register("terra_wart", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.TERRA_WART), new Item.Properties());
	public static final Item MUG = register("mug", Item::new, new Item.Properties().stacksTo(16));
	public static final Item BEER_MUG = register("beer_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.BEER), new Item.Properties().stacksTo(1));
	public static final Item WHISKY_MUG = register("whisky_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.WHISKY), new Item.Properties().stacksTo(1));
	public static final Item RUM_MUG = register("rum_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.RUM), new Item.Properties().stacksTo(1));
	public static final Item COLD_COFFEE_MUG = register("cold_coffee_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.COLD_COFFEE), new Item.Properties().stacksTo(1));
	public static final Item DARK_COFFEE_MUG = register("dark_coffee_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.DARK_COFFEE), new Item.Properties().stacksTo(1));
	public static final Item COFFEE_MUG = register("coffee_mug", props -> new Ic2DrinkItem(props, Ic2DrinkItem.DrinkType.COFFEE), new Item.Properties().stacksTo(1));
	public static final Item INDUSTRIAL_COIN = register("industrial_coin", Item::new, new Item.Properties());
	public static final Item ELECTROLYZED_WATER_CELL = register("electrolyzed_water_cell", Item::new, new Item.Properties());

	public static final Item TFBP_BLANK = register("tfbp_blank", props -> new TfbpItem(props, TfbpItem.Mode.BLANK), new Item.Properties().stacksTo(1));
	public static final Item TFBP_CULTIVATION = register("tfbp_cultivation", props -> new TfbpItem(props, TfbpItem.Mode.CULTIVATION), new Item.Properties().stacksTo(1));
	public static final Item TFBP_IRRIGATION = register("tfbp_irrigation", props -> new TfbpItem(props, TfbpItem.Mode.IRRIGATION), new Item.Properties().stacksTo(1));
	public static final Item TFBP_CHILLING = register("tfbp_chilling", props -> new TfbpItem(props, TfbpItem.Mode.CHILLING), new Item.Properties().stacksTo(1));
	public static final Item TFBP_DESERTIFICATION = register("tfbp_desertification", props -> new TfbpItem(props, TfbpItem.Mode.DESERTIFICATION), new Item.Properties().stacksTo(1));
	public static final Item TFBP_FLATIFICATION = register("tfbp_flatification", props -> new TfbpItem(props, TfbpItem.Mode.FLATIFICATION), new Item.Properties().stacksTo(1));
	public static final Item TFBP_MUSHROOM = register("tfbp_mushroom", props -> new TfbpItem(props, TfbpItem.Mode.MUSHROOM), new Item.Properties().stacksTo(1));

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
				// Generators
				output.accept(GENERATOR);
				output.accept(GEOTHERMAL_GENERATOR);
				output.accept(SOLAR_PANEL);
				output.accept(LV_SOLAR_PANEL);
				output.accept(MV_SOLAR_PANEL);
				output.accept(HV_SOLAR_PANEL);
				output.accept(WATER_MILL);
				output.accept(WIND_MILL);
				// Storages & Transformers
				output.accept(BATBOX);
				output.accept(MFE);
				output.accept(MFSU);
				output.accept(LV_TRANSFORMER);
				output.accept(MV_TRANSFORMER);
				output.accept(HV_TRANSFORMER);
				// Machines & Casings
				output.accept(MACHINE_BLOCK);
				output.accept(ADVANCED_MACHINE_BLOCK);
				output.accept(IRON_FURNACE);
				output.accept(ELECTRIC_FURNACE);
				output.accept(MACERATOR);
				output.accept(EXTRACTOR);
				output.accept(COMPRESSOR);
				output.accept(RECYCLER);
				output.accept(INDUCTION_FURNACE);
				// Cables
				output.accept(TIN_CABLE);
				output.accept(COPPER_CABLE);
				output.accept(INSULATED_COPPER_CABLE);
				output.accept(GOLD_CABLE);
				output.accept(INSULATED_GOLD_CABLE);
				output.accept(DOUBLE_INSULATED_GOLD_CABLE);
				output.accept(HV_CABLE);
				output.accept(INSULATED_HV_CABLE);
				output.accept(TRIPLE_INSULATED_HV_CABLE);
				output.accept(GLASS_FIBRE_CABLE);
				output.accept(DETECTOR_CABLE);
				output.accept(SPLITTER_CABLE);
				// Tools & Batteries (both empty & charged for convenience!)
				output.accept(TREETAP);
				output.accept(WRENCH);
				output.accept(INSULATION_CUTTER);
				output.accept(EU_READER);
				output.accept(SINGLE_USE_BATTERY);
				output.accept(RE_BATTERY);
				output.accept(RE_BATTERY.createChargedStack());
				output.accept(ENERGY_CRYSTAL);
				output.accept(ENERGY_CRYSTAL.createChargedStack());
				output.accept(LAPOTRON_CRYSTAL);
				output.accept(LAPOTRON_CRYSTAL.createChargedStack());
				// Upgrades
				output.accept(OVERCLOCKER_UPGRADE);
				output.accept(TRANSFORMER_UPGRADE);
				output.accept(ENERGY_STORAGE_UPGRADE);
				output.accept(EJECTOR_UPGRADE);
				// Materials & Cells
				output.accept(RUBBER);
				output.accept(REFINED_IRON_INGOT);
				output.accept(ELECTRONIC_CIRCUIT);
				output.accept(ADVANCED_CIRCUIT);
				output.accept(MIXED_METAL_INGOT);
				output.accept(ADVANCED_ALLOY);
				output.accept(CARBON_FIBER);
				output.accept(CARBON_MESH);
				output.accept(CARBON_PLATE);
				output.accept(COAL_DUST);
				output.accept(IRON_DUST);
				output.accept(GOLD_DUST);
				output.accept(COPPER_DUST);
				output.accept(OBSIDIAN_DUST);
				output.accept(COAL_BALL);
				output.accept(COMPRESSED_COAL_BALL);
				output.accept(COAL_CHUNK);
				output.accept(INDUSTRIAL_DIAMOND);
				output.accept(SCRAP);
				output.accept(SCRAP_BOX);
				output.accept(EMPTY_CELL);
				output.accept(WATER_CELL);
				output.accept(LAVA_CELL);
				output.accept(COALFUEL_CELL);
				output.accept(IRIDIUM_ORE);
				output.accept(IRIDIUM_PLATE);
				// Stage 2: Electric Tools & Weapons (charged stacks for instant Creative testing!)
				output.accept(EuItemHelper.createCharged(MINING_DRILL));
				output.accept(EuItemHelper.createCharged(DIAMOND_DRILL));
				output.accept(EuItemHelper.createCharged(IRIDIUM_DRILL));
				output.accept(EuItemHelper.createCharged(CHAINSAW));
				output.accept(EuItemHelper.createCharged(ELECTRIC_WRENCH));
				output.accept(EuItemHelper.createCharged(ELECTRIC_TREETAP));
				output.accept(EuItemHelper.createCharged(ELECTRIC_HOE));
				output.accept(EuItemHelper.createCharged(MINING_LASER));
				output.accept(EuItemHelper.createCharged(NANO_SABER));
				output.accept(EuItemHelper.createCharged(OD_SCANNER));
				output.accept(EuItemHelper.createCharged(OV_SCANNER));
				// Stage 2: Jetpacks & Power Packs
				output.accept(FuelJetpackItem.createFueledStack());
				output.accept(EuItemHelper.createCharged(ELECTRIC_JETPACK));
				output.accept(EuItemHelper.createCharged(BATPACK));
				output.accept(EuItemHelper.createCharged(LAPPACK));
				output.accept(EuItemHelper.createCharged(QUANTUM_PACK));
				// Stage 2: Solar Helmets, Nightvision, Static & Rubber Boots, Hazmat, Composite
				output.accept(SOLAR_HELMET);
				output.accept(ADVANCED_SOLAR_HELMET);
				output.accept(EuItemHelper.createCharged(NIGHTVISION_GOGGLES));
				output.accept(STATIC_BOOTS);
				output.accept(RUBBER_BOOTS);
				output.accept(SCUBA_HELMET);
				output.accept(HAZMAT_SUIT);
				output.accept(HAZMAT_LEGGINGS);
				output.accept(COMPOSITE_HELMET);
				output.accept(COMPOSITE_VEST);
				output.accept(COMPOSITE_PANTS);
				output.accept(COMPOSITE_BOOTS);
				// Stage 2: NanoSuit & QuantumSuit (charged!)
				output.accept(EuItemHelper.createCharged(NANO_HELMET));
				output.accept(EuItemHelper.createCharged(NANO_BODYARMOR));
				output.accept(EuItemHelper.createCharged(NANO_LEGGINGS));
				output.accept(EuItemHelper.createCharged(NANO_BOOTS));
				output.accept(EuItemHelper.createCharged(QUANTUM_HELMET));
				output.accept(EuItemHelper.createCharged(QUANTUM_BODYARMOR));
				output.accept(EuItemHelper.createCharged(QUANTUM_JETPLATE));
				output.accept(EuItemHelper.createCharged(QUANTUM_LEGGINGS));
				output.accept(EuItemHelper.createCharged(QUANTUM_BOOTS));
				// Stage 3: Nuclear Reactor, Advanced Machines, Uranium, Reinforced, Explosives & CF Foam
				output.accept(NUCLEAR_REACTOR);
				output.accept(REACTOR_CHAMBER);
				output.accept(MASS_FABRICATOR);
				output.accept(MINER);
				output.accept(MINING_PIPE);
				output.accept(PUMP);
				output.accept(TELEPORTER);
				output.accept(FREQUENCY_TRANSMITTER);
				output.accept(UU_MATTER);
				output.accept(URANIUM_ORE);
				output.accept(DEEPSLATE_URANIUM_ORE);
				output.accept(RAW_URANIUM);
				output.accept(URANIUM_INGOT);
				output.accept(URANIUM_BLOCK);
				output.accept(URANIUM_CELL);
				output.accept(DUAL_URANIUM_CELL);
				output.accept(QUAD_URANIUM_CELL);
				output.accept(COOLANT_CELL_10K);
				output.accept(COOLANT_CELL_30K);
				output.accept(COOLANT_CELL_60K);
				output.accept(HEAT_VENT);
				output.accept(REACTOR_HEAT_VENT);
				output.accept(OVERCLOCKED_HEAT_VENT);
				output.accept(COMPONENT_HEAT_VENT);
				output.accept(HEAT_EXCHANGER);
				output.accept(ADVANCED_HEAT_EXCHANGER);
				output.accept(REACTOR_PLATING);
				output.accept(CONTAINMENT_PLATING);
				output.accept(NEUTRON_REFLECTOR);
				output.accept(THICK_NEUTRON_REFLECTOR);
				output.accept(REINFORCED_STONE);
				output.accept(REINFORCED_GLASS);
				output.accept(REINFORCED_DOOR);
				output.accept(CF_SPRAYER);
				output.accept(CF_PELLET);
				output.accept(CONSTRUCTION_FOAM);
				output.accept(CF_WALL);
				output.accept(INDUSTRIAL_TNT);
				output.accept(NUKE);
				output.accept(DYNAMITE);
				output.accept(STICKY_DYNAMITE);
				// Stage 4: Crops, Brewing, Personal, Trade, Transport, Defense & Specialty Machines
				output.accept(CROP_STICKS);
				output.accept(EuItemHelper.createCharged(CROPNALYZER));
				output.accept(CROP_MATRON);
				output.accept(FERTILIZER);
				output.accept(HYDRATION_CELL);
				output.accept(WEED_EX);
				output.accept(HOPS);
				output.accept(COFFEE_BEANS);
				output.accept(COFFEE_POWDER);
				output.accept(TERRA_WART);
				output.accept(BOOZE_BARREL);
				output.accept(MUG);
				output.accept(BEER_MUG);
				output.accept(WHISKY_MUG);
				output.accept(RUM_MUG);
				output.accept(COLD_COFFEE_MUG);
				output.accept(DARK_COFFEE_MUG);
				output.accept(COFFEE_MUG);
				output.accept(PERSONAL_SAFE);
				output.accept(TRADE_O_MAT);
				output.accept(INDUSTRIAL_COIN);
				output.accept(SCAFFOLD);
				output.accept(IRON_SCAFFOLD);
				output.accept(IRON_FENCE);
				output.accept(RUBBER_SHEET);
				output.accept(MAGNETIZER);
				output.accept(LUMINATOR);
				output.accept(TESLA_COIL);
				output.accept(ELECTROLYZER);
				output.accept(ELECTROLYZED_WATER_CELL);
				output.accept(TERRAFORMER);
				output.accept(TFBP_BLANK);
				output.accept(TFBP_CULTIVATION);
				output.accept(TFBP_IRRIGATION);
				output.accept(TFBP_CHILLING);
				output.accept(TFBP_DESERTIFICATION);
				output.accept(TFBP_FLATIFICATION);
				output.accept(TFBP_MUSHROOM);
			})
			.build()
	);

	private Ic2Items() {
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
