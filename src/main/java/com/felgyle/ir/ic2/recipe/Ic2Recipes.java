package com.felgyle.ir.ic2.recipe;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Complete IC2 Classic machine recipe registry (Stage 1 Core + Stage 5 Advanced Machines),
 * unified natively with Industrial ReNew's Hevea rubber resin, tin, bronze, silver, and brass.
 */
public final class Ic2Recipes {
	public record MachineRecipe(Item input, int inputCount, Item output, int outputCount) {
		public ItemStack createInputStack() {
			return new ItemStack(this.input, this.inputCount);
		}

		public ItemStack createOutputStack() {
			return new ItemStack(this.output, this.outputCount);
		}
	}

	public record DualRecipe(
		Item inputA, int countA,
		Item inputB, int countB,
		Item output1, int outCount1,
		@Nullable Item output2, int outCount2
	) {
		public ItemStack createOutput1() {
			return new ItemStack(this.output1, this.outCount1);
		}

		public ItemStack createOutput2() {
			return this.output2 == null || this.outCount2 <= 0 ? ItemStack.EMPTY : new ItemStack(this.output2, this.outCount2);
		}
	}

	private static final Map<Item, MachineRecipe> MACERATOR = new LinkedHashMap<>();
	private static final Map<Item, MachineRecipe> EXTRACTOR = new LinkedHashMap<>();
	private static final Map<Item, MachineRecipe> COMPRESSOR = new LinkedHashMap<>();
	private static final Map<Item, MachineRecipe> SAWMILL = new LinkedHashMap<>();
	private static final Map<Item, MachineRecipe> RARE_EARTH = new LinkedHashMap<>();

	private static final List<DualRecipe> ALLOY_SMELTER = new ArrayList<>();
	private static final List<DualRecipe> CANNER = new ArrayList<>();
	private static final List<DualRecipe> ORE_WASHER = new ArrayList<>();
	private static final List<DualRecipe> REFINERY = new ArrayList<>();
	private static final List<DualRecipe> WOOD_GASIFICATOR = new ArrayList<>();
	private static boolean initialized = false;

	private Ic2Recipes() {
	}

	public static void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;

		// ================= MACERATOR (Ore Doubling + Dusts + Crushing) =================
		add(MACERATOR, Items.IRON_ORE, 1, Ic2Items.IRON_DUST, 2);
		add(MACERATOR, Items.DEEPSLATE_IRON_ORE, 1, Ic2Items.IRON_DUST, 2);
		add(MACERATOR, Items.RAW_IRON, 1, Ic2Items.IRON_DUST, 2);
		add(MACERATOR, Items.GOLD_ORE, 1, Ic2Items.GOLD_DUST, 2);
		add(MACERATOR, Items.DEEPSLATE_GOLD_ORE, 1, Ic2Items.GOLD_DUST, 2);
		add(MACERATOR, Items.RAW_GOLD, 1, Ic2Items.GOLD_DUST, 2);
		add(MACERATOR, Items.NETHER_GOLD_ORE, 1, Ic2Items.GOLD_DUST, 2);
		add(MACERATOR, Items.COPPER_ORE, 1, Ic2Items.COPPER_DUST, 2);
		add(MACERATOR, Items.DEEPSLATE_COPPER_ORE, 1, Ic2Items.COPPER_DUST, 2);
		add(MACERATOR, Items.RAW_COPPER, 1, Ic2Items.COPPER_DUST, 2);
		// IR3 unified Tin & Silver ores & raw metals -> 2x IR3 dust!
		add(MACERATOR, ModItems.TIN_ORE, 1, ModItems.TIN_DUST, 2);
		add(MACERATOR, ModItems.DEEPSLATE_TIN_ORE, 1, ModItems.TIN_DUST, 2);
		add(MACERATOR, ModItems.RAW_TIN, 1, ModItems.TIN_DUST, 2);
		add(MACERATOR, ModItems.SILVER_ORE, 1, ModItems.SILVER_DUST, 2);
		add(MACERATOR, ModItems.DEEPSLATE_SILVER_ORE, 1, ModItems.SILVER_DUST, 2);
		add(MACERATOR, ModItems.NETHER_SILVER_ORE, 1, ModItems.SILVER_DUST, 2);
		add(MACERATOR, ModItems.RAW_SILVER, 1, ModItems.SILVER_DUST, 2);
		add(MACERATOR, Ic2Items.URANIUM_ORE, 1, Ic2Items.RAW_URANIUM, 2);
		add(MACERATOR, Ic2Items.DEEPSLATE_URANIUM_ORE, 1, Ic2Items.RAW_URANIUM, 2);
		add(MACERATOR, Ic2Items.URANIUM_INGOT, 1, Ic2Items.URANIUM_DUST, 1);
		add(MACERATOR, Ic2Items.IRIDIUM_ORE, 1, Ic2Items.IRIDIUM_SHARD, 2);
		// Authentic IC2 Classic Aluminium maceration chain
		add(MACERATOR, Ic2Items.NETHER_ALUMINIUM_ORE, 1, Ic2Items.ALUMINIUM_DUST, 2);
		add(MACERATOR, Ic2Items.RAW_ALUMINIUM, 1, Ic2Items.ALUMINIUM_DUST, 2);
		add(MACERATOR, Ic2Items.RAW_ALUMINIUM_BLOCK, 1, Ic2Items.ALUMINIUM_DUST, 9);
		add(MACERATOR, Ic2Items.ALUMINIUM_INGOT, 1, Ic2Items.ALUMINIUM_DUST, 1);
		add(MACERATOR, Ic2Items.ALUMINIUM_BLOCK, 1, Ic2Items.ALUMINIUM_DUST, 9);

		// Ingots -> 1x dust
		add(MACERATOR, Items.IRON_INGOT, 1, Ic2Items.IRON_DUST, 1);
		add(MACERATOR, Ic2Items.REFINED_IRON_INGOT, 1, Ic2Items.IRON_DUST, 1);
		add(MACERATOR, Items.GOLD_INGOT, 1, Ic2Items.GOLD_DUST, 1);
		add(MACERATOR, Items.COPPER_INGOT, 1, Ic2Items.COPPER_DUST, 1);
		add(MACERATOR, ModItems.TIN_INGOT, 1, ModItems.TIN_DUST, 1);
		add(MACERATOR, ModItems.SILVER_INGOT, 1, ModItems.SILVER_DUST, 1);
		add(MACERATOR, ModItems.BRONZE_INGOT, 1, ModItems.BRONZE_DUST, 1);
		add(MACERATOR, ModItems.BRASS_INGOT, 1, ModItems.BRASS_DUST, 1);

		// Classic IC2 utility maceration
		add(MACERATOR, Items.COAL, 1, Ic2Items.COAL_DUST, 1);
		add(MACERATOR, Items.CHARCOAL, 1, Ic2Items.COAL_DUST, 1);
		add(MACERATOR, Items.OBSIDIAN, 1, Ic2Items.OBSIDIAN_DUST, 4);
		add(MACERATOR, Items.COBBLESTONE, 1, Items.SAND, 1);
		add(MACERATOR, Items.STONE, 1, Items.COBBLESTONE, 1);
		add(MACERATOR, Items.GRAVEL, 1, Items.FLINT, 1);
		add(MACERATOR, Items.SANDSTONE, 1, Items.SAND, 4);
		add(MACERATOR, Items.RED_SANDSTONE, 1, Items.RED_SAND, 4);
		add(MACERATOR, Items.BLAZE_ROD, 1, Items.BLAZE_POWDER, 5);
		add(MACERATOR, Items.BONE, 1, Items.BONE_MEAL, 5);
		add(MACERATOR, Items.GLOWSTONE, 1, Items.GLOWSTONE_DUST, 4);
		add(MACERATOR, Items.CLAY, 1, Items.CLAY_BALL, 4);
		add(MACERATOR, Items.WOOL.white(), 1, Items.STRING, 4);
		add(MACERATOR, Items.WHEAT, 1, ModItems.CHAFF, 2);
		add(MACERATOR, Ic2Items.COFFEE_BEANS, 1, Ic2Items.COFFEE_POWDER, 1);
		add(MACERATOR, Items.QUARTZ_BLOCK, 1, Items.QUARTZ, 4);
		add(MACERATOR, Items.AMETHYST_BLOCK, 1, Items.AMETHYST_SHARD, 4);
		add(MACERATOR, Ic2Items.RARE_EARTH_CHUNK, 1, ModItems.SILVER_DUST, 2);

		// ================= EXTRACTOR (IR3 Hevea Rubber 3x + Classic Extraction) =================
		add(EXTRACTOR, ModItems.RUBBER_RESIN, 1, Ic2Items.RUBBER, 3);
		add(EXTRACTOR, ModBlocks.RUBBER_LOG.asItem(), 1, Ic2Items.RUBBER, 1);
		add(EXTRACTOR, ModBlocks.RUBBER_LOG_SAP.asItem(), 1, Ic2Items.RUBBER, 2);
		add(EXTRACTOR, ModBlocks.RUBBER_SAPLING.asItem(), 1, Ic2Items.RUBBER, 1);
		add(EXTRACTOR, Items.CLAY, 1, Items.CLAY_BALL, 4);
		add(EXTRACTOR, Items.SNOW_BLOCK, 1, Items.SNOWBALL, 4);
		add(EXTRACTOR, Items.BRICKS, 1, Items.BRICK, 4);
		add(EXTRACTOR, Items.NETHER_BRICKS, 1, Items.NETHER_BRICK, 4);
		add(EXTRACTOR, Items.TNT, 1, Items.GUNPOWDER, 4);
		add(EXTRACTOR, Items.DANDELION, 1, Items.DYE.yellow(), 2);
		add(EXTRACTOR, Items.POPPY, 1, Items.DYE.red(), 2);
		add(EXTRACTOR, Items.BLUE_ORCHID, 1, Items.DYE.lightBlue(), 2);
		add(EXTRACTOR, Items.ALLIUM, 1, Items.DYE.magenta(), 2);
		add(EXTRACTOR, Items.CORNFLOWER, 1, Items.DYE.blue(), 2);
		add(EXTRACTOR, Items.OXEYE_DAISY, 1, Items.DYE.lightGray(), 2);
		add(EXTRACTOR, Items.SUNFLOWER, 1, Items.DYE.yellow(), 4);
		add(EXTRACTOR, Items.ROSE_BUSH, 1, Items.DYE.red(), 4);
		add(EXTRACTOR, Items.SUGAR_CANE, 1, Items.SUGAR, 2);
		add(EXTRACTOR, Ic2Items.WATER_CELL, 1, Ic2Items.EMPTY_CELL, 1);
		add(EXTRACTOR, Ic2Items.LAVA_CELL, 1, Ic2Items.EMPTY_CELL, 1);
		add(EXTRACTOR, Ic2Items.RARE_EARTH_CHUNK, 1, Ic2Items.RAW_URANIUM, 1);

		// ================= COMPRESSOR (Alloys, Carbon, Industrial Diamond, Plates, Blocks) =================
		add(COMPRESSOR, Ic2Items.MIXED_METAL_INGOT, 1, Ic2Items.ADVANCED_ALLOY, 1);
		add(COMPRESSOR, Ic2Items.CARBON_MESH, 1, Ic2Items.CARBON_PLATE, 1);
		add(COMPRESSOR, Ic2Items.COAL_BALL, 1, Ic2Items.COMPRESSED_COAL_BALL, 1);
		add(COMPRESSOR, Ic2Items.COAL_CHUNK, 1, Ic2Items.INDUSTRIAL_DIAMOND, 1);
		add(COMPRESSOR, Ic2Items.RAW_URANIUM, 1, Ic2Items.URANIUM_INGOT, 1);
		add(COMPRESSOR, Ic2Items.URANIUM_DUST, 1, Ic2Items.URANIUM_INGOT, 1);
		add(COMPRESSOR, Ic2Items.IRIDIUM_SHARD, 4, Ic2Items.IRIDIUM_ORE, 1);
		add(COMPRESSOR, Ic2Items.ALUMINIUM_INGOT, 9, Ic2Items.ALUMINIUM_BLOCK, 1);
		add(COMPRESSOR, Ic2Items.RAW_ALUMINIUM, 9, Ic2Items.RAW_ALUMINIUM_BLOCK, 1);
		add(COMPRESSOR, Ic2Items.ADVANCED_ALLOY, 1, Ic2Items.MIXED_METAL_PLATE, 1);
		add(COMPRESSOR, Items.SNOWBALL, 4, Items.ICE, 1);
		add(COMPRESSOR, Items.SAND, 4, Items.SANDSTONE, 1);
		add(COMPRESSOR, Items.RED_SAND, 4, Items.RED_SANDSTONE, 1);
		add(COMPRESSOR, Items.CLAY_BALL, 4, Items.CLAY, 1);
		add(COMPRESSOR, Items.GLOWSTONE_DUST, 4, Items.GLOWSTONE, 1);
		add(COMPRESSOR, Items.BLAZE_POWDER, 4, Items.BLAZE_ROD, 1);
		add(COMPRESSOR, Items.BRICK, 4, Items.BRICKS, 1);
		add(COMPRESSOR, Items.NETHER_BRICK, 4, Items.NETHER_BRICKS, 1);
		add(COMPRESSOR, Items.QUARTZ, 4, Items.QUARTZ_BLOCK, 1);
		add(COMPRESSOR, ModItems.BIOMASS, 8, Items.COAL, 1);
		add(COMPRESSOR, ModItems.TIN_INGOT, 1, ModItems.TIN_PLATE, 1);
		add(COMPRESSOR, ModItems.SILVER_INGOT, 1, ModItems.SILVER_PLATE, 1);
		add(COMPRESSOR, ModItems.BRONZE_INGOT, 1, ModItems.BRONZE_PLATE, 1);
		add(COMPRESSOR, ModItems.BRASS_INGOT, 1, ModItems.BRASS_PLATE, 1);
		add(COMPRESSOR, Items.IRON_INGOT, 9, Items.IRON_BLOCK, 1);
		add(COMPRESSOR, Items.GOLD_INGOT, 9, Items.GOLD_BLOCK, 1);
		add(COMPRESSOR, Items.COPPER_INGOT, 9, Items.COPPER_BLOCK.weathering().unaffected(), 1);
		add(COMPRESSOR, Items.DIAMOND, 9, Items.DIAMOND_BLOCK, 1);
		add(COMPRESSOR, Items.EMERALD, 9, Items.EMERALD_BLOCK, 1);
		add(COMPRESSOR, Items.REDSTONE, 9, Items.REDSTONE_BLOCK, 1);
		add(COMPRESSOR, Items.LAPIS_LAZULI, 9, Items.LAPIS_BLOCK, 1);
		add(COMPRESSOR, Items.COAL, 9, Items.COAL_BLOCK, 1);
		add(COMPRESSOR, Ic2Items.RARE_EARTH_CHUNK, 4, Ic2Items.IRIDIUM_ORE, 1);

		// ================= SAWMILL (1 Log -> 6 Planks + native IR3 Rubber Log!) =================
		add(SAWMILL, Items.OAK_LOG, 1, Items.OAK_PLANKS, 6);
		add(SAWMILL, Items.SPRUCE_LOG, 1, Items.SPRUCE_PLANKS, 6);
		add(SAWMILL, Items.BIRCH_LOG, 1, Items.BIRCH_PLANKS, 6);
		add(SAWMILL, Items.JUNGLE_LOG, 1, Items.JUNGLE_PLANKS, 6);
		add(SAWMILL, Items.ACACIA_LOG, 1, Items.ACACIA_PLANKS, 6);
		add(SAWMILL, Items.DARK_OAK_LOG, 1, Items.DARK_OAK_PLANKS, 6);
		add(SAWMILL, Items.MANGROVE_LOG, 1, Items.MANGROVE_PLANKS, 6);
		add(SAWMILL, Items.CHERRY_LOG, 1, Items.CHERRY_PLANKS, 6);
		add(SAWMILL, Items.CRIMSON_STEM, 1, Items.CRIMSON_PLANKS, 6);
		add(SAWMILL, Items.WARPED_STEM, 1, Items.WARPED_PLANKS, 6);
		add(SAWMILL, ModBlocks.RUBBER_LOG.asItem(), 1, ModBlocks.RUBBER_PLANKS.asItem(), 6);
		add(SAWMILL, ModBlocks.RUBBER_LOG_SAP.asItem(), 1, ModBlocks.RUBBER_PLANKS.asItem(), 6);
		add(SAWMILL, Items.OAK_PLANKS, 1, Items.STICK, 4);
		add(SAWMILL, Items.BAMBOO_BLOCK, 1, Items.BAMBOO_PLANKS, 6);

		// ================= RARE EARTH EXTRACTOR =================
		add(RARE_EARTH, Items.STONE, 4, Ic2Items.RARE_EARTH_CHUNK, 1);
		add(RARE_EARTH, Items.COBBLESTONE, 4, Ic2Items.RARE_EARTH_CHUNK, 1);
		add(RARE_EARTH, Items.DEEPSLATE, 2, Ic2Items.RARE_EARTH_CHUNK, 1);
		add(RARE_EARTH, Items.COBBLED_DEEPSLATE, 2, Ic2Items.RARE_EARTH_CHUNK, 1);
		add(RARE_EARTH, Items.GRANITE, 3, Ic2Items.RARE_EARTH_CHUNK, 1);
		add(RARE_EARTH, Items.DIORITE, 3, Ic2Items.RARE_EARTH_CHUNK, 1);
		add(RARE_EARTH, Items.ANDESITE, 3, Ic2Items.RARE_EARTH_CHUNK, 1);
		add(RARE_EARTH, Items.NETHERRACK, 4, Ic2Items.RARE_EARTH_CHUNK, 1);
		add(RARE_EARTH, Items.END_STONE, 2, Ic2Items.RARE_EARTH_CHUNK, 2);
		add(RARE_EARTH, Items.OBSIDIAN, 1, Ic2Items.RARE_EARTH_CHUNK, 2);
		add(RARE_EARTH, Ic2Items.SCRAP, 4, Ic2Items.RARE_EARTH_CHUNK, 1);

		// ================= ALLOY SMELTER (Dual-Input Alloys, unified with IR3!) =================
		ALLOY_SMELTER.add(new DualRecipe(Items.COPPER_INGOT, 3, ModItems.TIN_INGOT, 1, ModItems.BRONZE_INGOT, 4, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Ic2Items.COPPER_DUST, 3, ModItems.TIN_DUST, 1, ModItems.BRONZE_INGOT, 4, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Items.COPPER_INGOT, 1, Items.GOLD_INGOT, 1, ModItems.BRASS_INGOT, 2, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Items.IRON_INGOT, 1, Ic2Items.COAL_DUST, 1, Ic2Items.REFINED_IRON_INGOT, 1, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Ic2Items.REFINED_IRON_INGOT, 1, ModItems.BRONZE_INGOT, 1, Ic2Items.MIXED_METAL_INGOT, 2, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Ic2Items.OBSIDIAN_DUST, 2, Items.IRON_INGOT, 1, Ic2Items.REINFORCED_STONE, 2, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Items.SAND, 2, Ic2Items.COAL_DUST, 1, Items.GLASS, 2, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Items.GOLD_INGOT, 2, Items.GLOWSTONE_DUST, 4, Ic2Items.GLOWTRONIC_CRYSTAL, 1, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Items.REDSTONE, 4, Items.DIAMOND, 1, Ic2Items.ENERGY_CRYSTAL, 1, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Ic2Items.RAW_ALUMINIUM, 1, Ic2Items.COAL_DUST, 1, Ic2Items.ALUMINIUM_INGOT, 2, null, 0));
		ALLOY_SMELTER.add(new DualRecipe(Ic2Items.URANIUM_INGOT, 1, Items.GLOWSTONE_DUST, 2, Ic2Items.ENRICHED_URANIUM_INGOT, 1, null, 0));

		// ================= CANNING MACHINE / VACUUM CANNER =================
		CANNER.add(new DualRecipe(Ic2Items.COAL_DUST, 4, Ic2Items.EMPTY_CELL, 1, Ic2Items.COALFUEL_CELL, 1, null, 0));
		CANNER.add(new DualRecipe(ModItems.BIOMASS, 4, Ic2Items.EMPTY_CELL, 1, Ic2Items.BIO_FUEL_CELL, 1, null, 0));
		CANNER.add(new DualRecipe(Ic2Items.COFFEE_POWDER, 1, Ic2Items.MUG, 1, Ic2Items.COLD_COFFEE_MUG, 1, null, 0));
		CANNER.add(new DualRecipe(Ic2Items.URANIUM_INGOT, 1, Ic2Items.EMPTY_CELL, 1, Ic2Items.URANIUM_CELL, 1, null, 0));
		CANNER.add(new DualRecipe(Items.LAPIS_LAZULI, 2, Ic2Items.WATER_CELL, 1, Ic2Items.COOLANT_CELL_10K, 1, null, 0));
		CANNER.add(new DualRecipe(Ic2Items.LAVA_CELL, 1, Items.BLAZE_POWDER, 2, Ic2Items.BLAZING_LAVA_CELL, 1, null, 0));
		CANNER.add(new DualRecipe(Ic2Items.URANIUM_DUST, 1, Ic2Items.EMPTY_CELL, 1, Ic2Items.URANIUM_CELL, 1, null, 0));

		// ================= ORE WASHER (Ore + Water Cell -> 3x Dust + Empty Cell!) =================
		ORE_WASHER.add(new DualRecipe(Items.IRON_ORE, 1, Ic2Items.WATER_CELL, 1, Ic2Items.IRON_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Items.DEEPSLATE_IRON_ORE, 1, Ic2Items.WATER_CELL, 1, Ic2Items.IRON_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Items.RAW_IRON, 1, Ic2Items.WATER_CELL, 1, Ic2Items.IRON_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Items.GOLD_ORE, 1, Ic2Items.WATER_CELL, 1, Ic2Items.GOLD_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Items.DEEPSLATE_GOLD_ORE, 1, Ic2Items.WATER_CELL, 1, Ic2Items.GOLD_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Items.RAW_GOLD, 1, Ic2Items.WATER_CELL, 1, Ic2Items.GOLD_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Items.COPPER_ORE, 1, Ic2Items.WATER_CELL, 1, Ic2Items.COPPER_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Items.RAW_COPPER, 1, Ic2Items.WATER_CELL, 1, Ic2Items.COPPER_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(ModItems.TIN_ORE, 1, Ic2Items.WATER_CELL, 1, ModItems.TIN_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(ModItems.RAW_TIN, 1, Ic2Items.WATER_CELL, 1, ModItems.TIN_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(ModItems.SILVER_ORE, 1, Ic2Items.WATER_CELL, 1, ModItems.SILVER_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(ModItems.RAW_SILVER, 1, Ic2Items.WATER_CELL, 1, ModItems.SILVER_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Ic2Items.URANIUM_ORE, 1, Ic2Items.WATER_CELL, 1, Ic2Items.RAW_URANIUM, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Ic2Items.NETHER_ALUMINIUM_ORE, 1, Ic2Items.WATER_CELL, 1, Ic2Items.ALUMINIUM_DUST, 3, Ic2Items.EMPTY_CELL, 1));
		ORE_WASHER.add(new DualRecipe(Ic2Items.RAW_ALUMINIUM, 1, Ic2Items.WATER_CELL, 1, Ic2Items.ALUMINIUM_DUST, 3, Ic2Items.EMPTY_CELL, 1));

		// ================= REFINERY (Fuel & Rare Earth Refining) =================
		REFINERY.add(new DualRecipe(Ic2Items.COALFUEL_CELL, 1, Ic2Items.WATER_CELL, 1, Ic2Items.FUEL_CELL, 2, null, 0));
		REFINERY.add(new DualRecipe(Ic2Items.WOODGAS_CELL, 1, Ic2Items.EMPTY_CELL, 1, Ic2Items.FUEL_CELL, 1, Ic2Items.EMPTY_CELL, 1));
		REFINERY.add(new DualRecipe(Ic2Items.BIO_FUEL_CELL, 1, Ic2Items.WATER_CELL, 1, Ic2Items.FUEL_CELL, 2, null, 0));
		REFINERY.add(new DualRecipe(Ic2Items.RARE_EARTH_CHUNK, 2, Ic2Items.WATER_CELL, 1, Ic2Items.RAW_URANIUM, 1, ModItems.SILVER_DUST, 2));
		REFINERY.add(new DualRecipe(Ic2Items.RARE_EARTH_CHUNK, 1, Ic2Items.COALFUEL_CELL, 1, Ic2Items.RAW_ALUMINIUM, 2, Ic2Items.SLAG, 1));

		// ================= WOOD GASIFICATOR (Log + Empty Cell -> 2x Charcoal + Wood Gas Cell!) =================
		for (Item log : new Item[]{
			Items.OAK_LOG, Items.SPRUCE_LOG, Items.BIRCH_LOG, Items.JUNGLE_LOG,
			Items.ACACIA_LOG, Items.DARK_OAK_LOG, Items.MANGROVE_LOG, Items.CHERRY_LOG,
			ModBlocks.RUBBER_LOG.asItem(), ModBlocks.RUBBER_LOG_SAP.asItem()
		}) {
			WOOD_GASIFICATOR.add(new DualRecipe(log, 1, Ic2Items.EMPTY_CELL, 1, Items.CHARCOAL, 2, Ic2Items.WOODGAS_CELL, 1));
		}
	}

	private static void add(final Map<Item, MachineRecipe> map, final Item in, final int inCount, final Item out, final int outCount) {
		map.put(in, new MachineRecipe(in, inCount, out, outCount));
	}

	public static @Nullable MachineRecipe find(final Ic2MachineType type, final ItemStack input) {
		if (input.isEmpty()) {
			return null;
		}
		initialize();
		Ic2MachineType cat = type.baseRecipeCategory();
		Map<Item, MachineRecipe> map = switch (cat) {
			case MACERATOR -> MACERATOR;
			case EXTRACTOR -> EXTRACTOR;
			case COMPRESSOR -> COMPRESSOR;
			case SAWMILL -> SAWMILL;
			case RARE_EARTH_EXTRACTOR -> RARE_EARTH;
			default -> null;
		};
		if (map == null) {
			return null;
		}
		MachineRecipe recipe = map.get(input.getItem());
		if (recipe != null && input.getCount() >= recipe.inputCount()) {
			return recipe;
		}
		return null;
	}

	/**
	 * Resolves a dual-input recipe (order-insensitive!) for Alloy Smelter, Canner, Vacuum Canner,
	 * Ore Washer, Refinery, and Wood Gasificator. Returns the matched recipe and whether slots were swapped.
	 */
	public record DualMatch(DualRecipe recipe, boolean swapped) {
	}

	public static @Nullable DualMatch findDual(final Ic2MachineType type, final ItemStack in1, final ItemStack in2) {
		if (in1.isEmpty() || in2.isEmpty()) {
			return null;
		}
		initialize();
		Ic2MachineType cat = type.baseRecipeCategory();
		// Dynamic food-canning support for Canner & Vacuum Canner: ANY food + Tin Can -> Filled Tin Can!
		if (cat == Ic2MachineType.CANNER) {
			if (in1.has(DataComponents.FOOD) && in2.is(Ic2Items.TIN_CAN)) {
				return new DualMatch(new DualRecipe(in1.getItem(), 1, Ic2Items.TIN_CAN, 1, Ic2Items.FILLED_TIN_CAN, 1, null, 0), false);
			}
			if (in2.has(DataComponents.FOOD) && in1.is(Ic2Items.TIN_CAN)) {
				return new DualMatch(new DualRecipe(in2.getItem(), 1, Ic2Items.TIN_CAN, 1, Ic2Items.FILLED_TIN_CAN, 1, null, 0), true);
			}
		}
		List<DualRecipe> list = switch (cat) {
			case ALLOY_SMELTER -> ALLOY_SMELTER;
			case CANNER -> CANNER;
			case ORE_WASHER -> ORE_WASHER;
			case REFINERY -> REFINERY;
			case WOOD_GASIFICATOR -> WOOD_GASIFICATOR;
			default -> List.of();
		};
		for (DualRecipe r : list) {
			if (in1.is(r.inputA()) && in1.getCount() >= r.countA() && in2.is(r.inputB()) && in2.getCount() >= r.countB()) {
				return new DualMatch(r, false);
			}
			if (in2.is(r.inputA()) && in2.getCount() >= r.countA() && in1.is(r.inputB()) && in1.getCount() >= r.countB()) {
				return new DualMatch(r, true);
			}
		}
		return null;
	}

	public static List<MachineRecipe> allFor(final Ic2MachineType type) {
		initialize();
		return switch (type.baseRecipeCategory()) {
			case MACERATOR -> new ArrayList<>(MACERATOR.values());
			case EXTRACTOR -> new ArrayList<>(EXTRACTOR.values());
			case COMPRESSOR -> new ArrayList<>(COMPRESSOR.values());
			case SAWMILL -> new ArrayList<>(SAWMILL.values());
			case RARE_EARTH_EXTRACTOR -> new ArrayList<>(RARE_EARTH.values());
			default -> List.of();
		};
	}

	public static List<DualRecipe> allDualFor(final Ic2MachineType type) {
		initialize();
		return switch (type.baseRecipeCategory()) {
			case ALLOY_SMELTER -> List.copyOf(ALLOY_SMELTER);
			case CANNER -> List.copyOf(CANNER);
			case ORE_WASHER -> List.copyOf(ORE_WASHER);
			case REFINERY -> List.copyOf(REFINERY);
			case WOOD_GASIFICATOR -> List.copyOf(WOOD_GASIFICATOR);
			default -> List.of();
		};
	}
}
