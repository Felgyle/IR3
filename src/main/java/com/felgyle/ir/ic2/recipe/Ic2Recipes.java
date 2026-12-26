package com.felgyle.ir.ic2.recipe;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 machine recipe registry for Macerator, Extractor, Compressor, and Recycler,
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

	private static final Map<Item, MachineRecipe> MACERATOR = new LinkedHashMap<>();
	private static final Map<Item, MachineRecipe> EXTRACTOR = new LinkedHashMap<>();
	private static final Map<Item, MachineRecipe> COMPRESSOR = new LinkedHashMap<>();
	private static boolean initialized = false;

	private Ic2Recipes() {
	}

	public static void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;

		// ================= MACERATOR (Ore Doubling + Dusts + Crushing) =================
		// Vanilla ores & raw metals -> 2x dust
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

		// ================= COMPRESSOR (Alloys, Carbon, Industrial Diamond, Plates, Blocks) =================
		add(COMPRESSOR, Ic2Items.MIXED_METAL_INGOT, 1, Ic2Items.ADVANCED_ALLOY, 1);
		add(COMPRESSOR, Ic2Items.CARBON_MESH, 1, Ic2Items.CARBON_PLATE, 1);
		add(COMPRESSOR, Ic2Items.COAL_BALL, 1, Ic2Items.COMPRESSED_COAL_BALL, 1);
		add(COMPRESSOR, Ic2Items.COAL_CHUNK, 1, Ic2Items.INDUSTRIAL_DIAMOND, 1);
		add(COMPRESSOR, Ic2Items.RAW_URANIUM, 1, Ic2Items.URANIUM_INGOT, 1);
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
	}

	private static void add(final Map<Item, MachineRecipe> map, final Item in, final int inCount, final Item out, final int outCount) {
		map.put(in, new MachineRecipe(in, inCount, out, outCount));
	}

	public static @Nullable MachineRecipe find(final Ic2MachineType type, final ItemStack input) {
		if (input.isEmpty()) {
			return null;
		}
		initialize();
		Map<Item, MachineRecipe> map = switch (type) {
			case MACERATOR -> MACERATOR;
			case EXTRACTOR -> EXTRACTOR;
			case COMPRESSOR -> COMPRESSOR;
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

	public static List<MachineRecipe> allFor(final Ic2MachineType type) {
		initialize();
		return switch (type) {
			case MACERATOR -> new ArrayList<>(MACERATOR.values());
			case EXTRACTOR -> new ArrayList<>(EXTRACTOR.values());
			case COMPRESSOR -> new ArrayList<>(COMPRESSOR.values());
			default -> List.of();
		};
	}
}
