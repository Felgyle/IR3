package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.item.BatteryItem;
import com.felgyle.ir.ic2.item.EuReaderItem;
import com.felgyle.ir.ic2.item.FluidCellItem;
import com.felgyle.ir.ic2.item.InsulationCutterItem;
import com.felgyle.ir.ic2.item.ScrapBoxItem;
import com.felgyle.ir.ic2.item.TreetapItem;
import com.felgyle.ir.ic2.item.UpgradeItem;
import com.felgyle.ir.ic2.item.WrenchItem;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
			})
			.build()
	);

	private Ic2Items() {
	}

	private static Item registerBlock(final String name, final Block block) {
		return register(name, props -> new BlockItem(block, props), new Item.Properties().useBlockDescriptionPrefix());
	}

	private static <T extends Item> T register(final String name, final Function<Item.Properties, T> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, IndustrialReNew.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void initialize() {
	}
}
