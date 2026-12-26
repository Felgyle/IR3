package com.felgyle.ir.registry;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.item.AddressTagItem;
import com.felgyle.ir.mail.item.LetterAndQuillItem;
import com.felgyle.ir.mail.item.LetterItem;
import com.felgyle.ir.mail.item.LostMailItem;
import com.felgyle.ir.mail.item.PackageItem;
import com.felgyle.ir.mail.item.PaperBoxItem;
import com.felgyle.ir.mail.item.SealStampItem;
import com.felgyle.ir.mail.item.SealedLetterItem;
import com.felgyle.ir.world.item.CosmeticAccessoryItem;
import com.felgyle.ir.world.item.PhantomEyeItem;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BoatDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Registers all rubber tree items, creative tab entries, and dispenser behaviors.
 */
public final class ModItems {
	public static final Item RUBBER_LOG = registerBlock("rubber_log", ModBlocks.RUBBER_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_LOG_SAP = registerBlock("rubber_log_sap", ModBlocks.RUBBER_LOG_SAP, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item STRIPPED_RUBBER_LOG = registerBlock("stripped_rubber_log", ModBlocks.STRIPPED_RUBBER_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_WOOD = registerBlock("rubber_wood", ModBlocks.RUBBER_WOOD, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item STRIPPED_RUBBER_WOOD = registerBlock("stripped_rubber_wood", ModBlocks.STRIPPED_RUBBER_WOOD, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_PLANKS = registerBlock("rubber_planks", ModBlocks.RUBBER_PLANKS, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_STAIRS = registerBlock("rubber_stairs", ModBlocks.RUBBER_STAIRS, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_SLAB = registerBlock("rubber_slab", ModBlocks.RUBBER_SLAB, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));
	public static final Item RUBBER_FENCE = registerBlock("rubber_fence", ModBlocks.RUBBER_FENCE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_FENCE_GATE = registerBlock("rubber_fence_gate", ModBlocks.RUBBER_FENCE_GATE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_DOOR = registerBlock("rubber_door", ModBlocks.RUBBER_DOOR, DoubleHighBlockItem::new, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
	public static final Item RUBBER_TRAPDOOR = registerBlock("rubber_trapdoor", ModBlocks.RUBBER_TRAPDOOR, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_PRESSURE_PLATE = registerBlock("rubber_pressure_plate", ModBlocks.RUBBER_PRESSURE_PLATE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item RUBBER_BUTTON = registerBlock("rubber_button", ModBlocks.RUBBER_BUTTON, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL));
	public static final Item RUBBER_LEAVES = registerBlock("rubber_leaves", ModBlocks.RUBBER_LEAVES, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
	public static final Item RUBBER_SAPLING = registerBlock("rubber_sapling", ModBlocks.RUBBER_SAPLING, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL));
	public static final Item RUBBER_LEAF_CARPET = registerBlock("rubber_leaf_carpet", ModBlocks.RUBBER_LEAF_CARPET, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));
	public static final Item WILTED_RUBBER_LEAF_CARPET = registerBlock("wilted_rubber_leaf_carpet", ModBlocks.WILTED_RUBBER_LEAF_CARPET, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));
	public static final Item YELLOWED_RUBBER_LEAF_CARPET = registerBlock("yellowed_rubber_leaf_carpet", ModBlocks.YELLOWED_RUBBER_LEAF_CARPET, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));
	public static final Item DRIED_RUBBER_LEAF_CARPET = registerBlock("dried_rubber_leaf_carpet", ModBlocks.DRIED_RUBBER_LEAF_CARPET, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));
	public static final Item SILVER_RUBBER_LEAF_CARPET = registerBlock("silver_rubber_leaf_carpet", ModBlocks.SILVER_RUBBER_LEAF_CARPET, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));

	public static final Item RUBBER_SIGN = registerBlock(
		"rubber_sign",
		ModBlocks.RUBBER_SIGN,
		(block, properties) -> new StandingAndWallBlockItem(block, ModBlocks.RUBBER_WALL_SIGN, Direction.DOWN, properties),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE).stacksTo(16).signText()
	);
	public static final Item RUBBER_HANGING_SIGN = registerBlock(
		"rubber_hanging_sign",
		ModBlocks.RUBBER_HANGING_SIGN,
		(block, properties) -> new HangingSignItem(block, ModBlocks.RUBBER_WALL_HANGING_SIGN, properties),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_HANGING_SIGNS).stacksTo(16).signText()
	);

	public static final Item RUBBER_BOAT = registerItem(
		"rubber_boat",
		properties -> new BoatItem(ModEntities.RUBBER_BOAT, properties),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_BOATS).stacksTo(1)
	);
	public static final Item RUBBER_CHEST_BOAT = registerItem(
		"rubber_chest_boat",
		properties -> new BoatItem(ModEntities.RUBBER_CHEST_BOAT, properties),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_BOATS).stacksTo(1)
	);

	public static final Item SIMPLE_MANIPULATOR = registerItem("simple_manipulator", Item::new, new Item.Properties());
	public static final Item RUBBER_RESIN = registerItem("rubber_resin", Item::new, new Item.Properties());
	public static final Item SILICONE = registerItem("silicone", Item::new, new Item.Properties());
	public static final Item BIOMASS = registerItem("biomass", Item::new, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH));
	public static final Item CHAFF = registerItem("chaff", Item::new, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH));
	public static final Item PHANTOM_EYE = registerItem("phantom_eye", PhantomEyeItem::new, new Item.Properties());
	public static final Item TRIDENT_FRAGMENT = registerItem("trident_fragment", Item::new, new Item.Properties());
	public static final Item PLACER = registerBlock("placer", ModBlocks.PLACER, new Item.Properties());
	public static final Item BREAKER = registerBlock("breaker", ModBlocks.BREAKER, new Item.Properties());
	public static final Item BRIDGER = registerBlock("bridger", ModBlocks.BRIDGER, new Item.Properties());
	public static final Item WHITE_REDSTONE_LAMP = registerBlock("white_redstone_lamp", ModBlocks.WHITE_REDSTONE_LAMP, new Item.Properties());
	public static final Item LIGHT_GRAY_REDSTONE_LAMP = registerBlock("light_gray_redstone_lamp", ModBlocks.LIGHT_GRAY_REDSTONE_LAMP, new Item.Properties());
	public static final Item GRAY_REDSTONE_LAMP = registerBlock("gray_redstone_lamp", ModBlocks.GRAY_REDSTONE_LAMP, new Item.Properties());
	public static final Item BLACK_REDSTONE_LAMP = registerBlock("black_redstone_lamp", ModBlocks.BLACK_REDSTONE_LAMP, new Item.Properties());
	public static final Item BROWN_REDSTONE_LAMP = registerBlock("brown_redstone_lamp", ModBlocks.BROWN_REDSTONE_LAMP, new Item.Properties());
	public static final Item RED_REDSTONE_LAMP = registerBlock("red_redstone_lamp", ModBlocks.RED_REDSTONE_LAMP, new Item.Properties());
	public static final Item ORANGE_REDSTONE_LAMP = registerBlock("orange_redstone_lamp", ModBlocks.ORANGE_REDSTONE_LAMP, new Item.Properties());
	public static final Item YELLOW_REDSTONE_LAMP = registerBlock("yellow_redstone_lamp", ModBlocks.YELLOW_REDSTONE_LAMP, new Item.Properties());
	public static final Item LIME_REDSTONE_LAMP = registerBlock("lime_redstone_lamp", ModBlocks.LIME_REDSTONE_LAMP, new Item.Properties());
	public static final Item GREEN_REDSTONE_LAMP = registerBlock("green_redstone_lamp", ModBlocks.GREEN_REDSTONE_LAMP, new Item.Properties());
	public static final Item CYAN_REDSTONE_LAMP = registerBlock("cyan_redstone_lamp", ModBlocks.CYAN_REDSTONE_LAMP, new Item.Properties());
	public static final Item LIGHT_BLUE_REDSTONE_LAMP = registerBlock("light_blue_redstone_lamp", ModBlocks.LIGHT_BLUE_REDSTONE_LAMP, new Item.Properties());
	public static final Item BLUE_REDSTONE_LAMP = registerBlock("blue_redstone_lamp", ModBlocks.BLUE_REDSTONE_LAMP, new Item.Properties());
	public static final Item PURPLE_REDSTONE_LAMP = registerBlock("purple_redstone_lamp", ModBlocks.PURPLE_REDSTONE_LAMP, new Item.Properties());
	public static final Item MAGENTA_REDSTONE_LAMP = registerBlock("magenta_redstone_lamp", ModBlocks.MAGENTA_REDSTONE_LAMP, new Item.Properties());
	public static final Item PINK_REDSTONE_LAMP = registerBlock("pink_redstone_lamp", ModBlocks.PINK_REDSTONE_LAMP, new Item.Properties());
	public static final Item SOUL_LAMP = registerBlock("soul_lamp", ModBlocks.SOUL_LAMP, new Item.Properties());
	public static final Item END_STONE_BRICK_LAMP = registerBlock("end_stone_brick_lamp", ModBlocks.END_STONE_BRICK_LAMP, new Item.Properties());
	public static final Item NETHER_BRICK_LAMP = registerBlock("nether_brick_lamp", ModBlocks.NETHER_BRICK_LAMP, new Item.Properties());
	public static final Item SILICONE_BLOCK = registerBlock("silicone_block", ModBlocks.SILICONE_BLOCK, new Item.Properties());

	public static final Item BRASS_BLOCK = registerBlock("brass_block", ModBlocks.BRASS_BLOCK, new Item.Properties());
	public static final Item BRASS_INGOT = registerItem("brass_ingot", Item::new, new Item.Properties());
	public static final Item BRASS_NUGGET = registerItem("brass_nugget", Item::new, new Item.Properties());
	public static final Item BRASS_PLATE = registerItem("brass_plate", Item::new, new Item.Properties());
	public static final Item BRASS_SHEET = registerItem("brass_sheet", Item::new, new Item.Properties());
	public static final Item BRASS_DUST = registerItem("brass_dust", Item::new, new Item.Properties());
	public static final Item TINY_BRASS_DUST = registerItem("tiny_brass_dust", Item::new, new Item.Properties());
	public static final Item BRASS_GEAR = registerItem("brass_gear", Item::new, new Item.Properties());

	public static final Item BRONZE_BLOCK = registerBlock("bronze_block", ModBlocks.BRONZE_BLOCK, new Item.Properties());
	public static final Item BRONZE_DUST_BLOCK = registerBlock("bronze_dust_block", ModBlocks.BRONZE_DUST_BLOCK, new Item.Properties());
	public static final Item BRONZE_INGOT = registerItem("bronze_ingot", Item::new, new Item.Properties());
	public static final Item BRONZE_NUGGET = registerItem("bronze_nugget", Item::new, new Item.Properties());
	public static final Item BRONZE_PLATE = registerItem("bronze_plate", Item::new, new Item.Properties());
	public static final Item BRONZE_SHEET = registerItem("bronze_sheet", Item::new, new Item.Properties());
	public static final Item BRONZE_DUST = registerItem("bronze_dust", Item::new, new Item.Properties());
	public static final Item TINY_BRONZE_DUST = registerItem("tiny_bronze_dust", Item::new, new Item.Properties());
	public static final Item BRONZE_GEAR = registerItem("bronze_gear", Item::new, new Item.Properties());

	public static final Item SILVER_ORE = registerBlock("silver_ore", ModBlocks.SILVER_ORE, new Item.Properties());
	public static final Item DEEPSLATE_SILVER_ORE = registerBlock("deepslate_silver_ore", ModBlocks.DEEPSLATE_SILVER_ORE, new Item.Properties());
	public static final Item NETHER_SILVER_ORE = registerBlock("nether_silver_ore", ModBlocks.NETHER_SILVER_ORE, new Item.Properties());
	public static final Item RAW_SILVER_BLOCK = registerBlock("raw_silver_block", ModBlocks.RAW_SILVER_BLOCK, new Item.Properties());
	public static final Item SILVER_BLOCK = registerBlock("silver_block", ModBlocks.SILVER_BLOCK, new Item.Properties());
	public static final Item SILVER_DUST_BLOCK = registerBlock("silver_dust_block", ModBlocks.SILVER_DUST_BLOCK, new Item.Properties());
	public static final Item RAW_SILVER = registerItem("raw_silver", Item::new, new Item.Properties());
	public static final Item SILVER_INGOT = registerItem("silver_ingot", Item::new, new Item.Properties());
	public static final Item SILVER_NUGGET = registerItem("silver_nugget", Item::new, new Item.Properties());
	public static final Item DIAMOND_NUGGET = registerItem("diamond_nugget", Item::new, new Item.Properties());
	public static final Item SILVER_PLATE = registerItem("silver_plate", Item::new, new Item.Properties());
	public static final Item SILVER_SHEET = registerItem("silver_sheet", Item::new, new Item.Properties());
	public static final Item SILVER_DUST = registerItem("silver_dust", Item::new, new Item.Properties());
	public static final Item TINY_SILVER_DUST = registerItem("tiny_silver_dust", Item::new, new Item.Properties());
	public static final Item SILVER_GEAR = registerItem("silver_gear", Item::new, new Item.Properties());

	public static final Item TIN_ORE = registerBlock("tin_ore", ModBlocks.TIN_ORE, new Item.Properties());
	public static final Item DEEPSLATE_TIN_ORE = registerBlock("deepslate_tin_ore", ModBlocks.DEEPSLATE_TIN_ORE, new Item.Properties());
	public static final Item TIN_BLOCK = registerBlock("tin_block", ModBlocks.TIN_BLOCK, new Item.Properties());
	public static final Item TIN_DUST_BLOCK = registerBlock("tin_dust_block", ModBlocks.TIN_DUST_BLOCK, new Item.Properties());
	public static final Item RAW_TIN = registerItem("raw_tin", Item::new, new Item.Properties());
	public static final Item TIN_INGOT = registerItem("tin_ingot", Item::new, new Item.Properties());
	public static final Item TIN_NUGGET = registerItem("tin_nugget", Item::new, new Item.Properties());
	public static final Item TIN_PLATE = registerItem("tin_plate", Item::new, new Item.Properties());
	public static final Item TIN_SHEET = registerItem("tin_sheet", Item::new, new Item.Properties());
	public static final Item TIN_DUST = registerItem("tin_dust", Item::new, new Item.Properties());
	public static final Item TINY_TIN_DUST = registerItem("tiny_tin_dust", Item::new, new Item.Properties());
	public static final Item TIN_GEAR = registerItem("tin_gear", Item::new, new Item.Properties());

	public static final Item COPPER_PIPE = registerBlock("copper_pipe", ModBlocks.COPPER_PIPE, new Item.Properties());
	public static final Item BRASS_PIPE = registerBlock("brass_pipe", ModBlocks.BRASS_PIPE, new Item.Properties());
	public static final Item COPPER_SPIGOT = registerBlock("copper_spigot", ModBlocks.COPPER_SPIGOT, new Item.Properties());
	public static final Item BRASS_SPIGOT = registerBlock("brass_spigot", ModBlocks.BRASS_SPIGOT, new Item.Properties());
	public static final Item CRUCIBLE = registerBlock("crucible", ModBlocks.CRUCIBLE, new Item.Properties());
	public static final Item SEWING_TABLE = registerBlock("sewing_table", ModBlocks.SEWING_TABLE, new Item.Properties());
	public static final Item PEBBLE = registerBlock("pebble", ModBlocks.PEBBLE, new Item.Properties());
	public static final Item THICK_PEBBLE = registerBlock("thick_pebble", ModBlocks.THICK_PEBBLE, new Item.Properties());
	public static final Item FLAT_PEBBLE = registerBlock("flat_pebble", ModBlocks.FLAT_PEBBLE, new Item.Properties());
	public static final Item ELONGATED_PEBBLE = registerBlock("elongated_pebble", ModBlocks.ELONGATED_PEBBLE, new Item.Properties());
	public static final Item HOLLOW_OAK_LOG = registerBlock("hollow_oak_log", ModBlocks.HOLLOW_OAK_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_BIRCH_LOG = registerBlock("hollow_birch_log", ModBlocks.HOLLOW_BIRCH_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_SPRUCE_LOG = registerBlock("hollow_spruce_log", ModBlocks.HOLLOW_SPRUCE_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_JUNGLE_LOG = registerBlock("hollow_jungle_log", ModBlocks.HOLLOW_JUNGLE_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_ACACIA_LOG = registerBlock("hollow_acacia_log", ModBlocks.HOLLOW_ACACIA_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_DARK_OAK_LOG = registerBlock("hollow_dark_oak_log", ModBlocks.HOLLOW_DARK_OAK_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_MANGROVE_LOG = registerBlock("hollow_mangrove_log", ModBlocks.HOLLOW_MANGROVE_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_CHERRY_LOG = registerBlock("hollow_cherry_log", ModBlocks.HOLLOW_CHERRY_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_PALE_OAK_LOG = registerBlock("hollow_pale_oak_log", ModBlocks.HOLLOW_PALE_OAK_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_POPLAR_LOG = registerBlock("hollow_poplar_log", ModBlocks.HOLLOW_POPLAR_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item HOLLOW_CRIMSON_STEM = registerBlock("hollow_crimson_stem", ModBlocks.HOLLOW_CRIMSON_STEM, new Item.Properties());
	public static final Item HOLLOW_WARPED_STEM = registerBlock("hollow_warped_stem", ModBlocks.HOLLOW_WARPED_STEM, new Item.Properties());
	public static final Item HOLLOW_RUBBER_LOG = registerBlock("hollow_rubber_log", ModBlocks.HOLLOW_RUBBER_LOG, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item COBBLESTONE_BRICKS = registerBlock("cobblestone_bricks", ModBlocks.COBBLESTONE_BRICKS, new Item.Properties());
	public static final Item COBBLESTONE_BRICK_STAIRS = registerBlock("cobblestone_brick_stairs", ModBlocks.COBBLESTONE_BRICK_STAIRS, new Item.Properties());
	public static final Item COBBLESTONE_BRICK_SLAB = registerBlock("cobblestone_brick_slab", ModBlocks.COBBLESTONE_BRICK_SLAB, new Item.Properties());
	public static final Item COBBLESTONE_BRICK_WALL = registerBlock("cobblestone_brick_wall", ModBlocks.COBBLESTONE_BRICK_WALL, new Item.Properties());
	public static final Item MOSSY_COBBLESTONE_BRICKS = registerBlock("mossy_cobblestone_bricks", ModBlocks.MOSSY_COBBLESTONE_BRICKS, new Item.Properties());
	public static final Item MOSSY_COBBLESTONE_BRICK_STAIRS = registerBlock("mossy_cobblestone_brick_stairs", ModBlocks.MOSSY_COBBLESTONE_BRICK_STAIRS, new Item.Properties());
	public static final Item MOSSY_COBBLESTONE_BRICK_SLAB = registerBlock("mossy_cobblestone_brick_slab", ModBlocks.MOSSY_COBBLESTONE_BRICK_SLAB, new Item.Properties());
	public static final Item MOSSY_COBBLESTONE_BRICK_WALL = registerBlock("mossy_cobblestone_brick_wall", ModBlocks.MOSSY_COBBLESTONE_BRICK_WALL, new Item.Properties());
	public static final Item SOUL_SANDSTONE = registerBlock("soul_sandstone", ModBlocks.SOUL_SANDSTONE, new Item.Properties());
	public static final Item SOUL_SANDSTONE_STAIRS = registerBlock("soul_sandstone_stairs", ModBlocks.SOUL_SANDSTONE_STAIRS, new Item.Properties());
	public static final Item SOUL_SANDSTONE_SLAB = registerBlock("soul_sandstone_slab", ModBlocks.SOUL_SANDSTONE_SLAB, new Item.Properties());
	public static final Item SOUL_SANDSTONE_WALL = registerBlock("soul_sandstone_wall", ModBlocks.SOUL_SANDSTONE_WALL, new Item.Properties());
	public static final Item CUT_SOUL_SANDSTONE = registerBlock("cut_soul_sandstone", ModBlocks.CUT_SOUL_SANDSTONE, new Item.Properties());
	public static final Item CUT_SOUL_SANDSTONE_SLAB = registerBlock("cut_soul_sandstone_slab", ModBlocks.CUT_SOUL_SANDSTONE_SLAB, new Item.Properties());
	public static final Item CHISELED_SOUL_SANDSTONE = registerBlock("chiseled_soul_sandstone", ModBlocks.CHISELED_SOUL_SANDSTONE, new Item.Properties());
	public static final Item SMOOTH_SOUL_SANDSTONE = registerBlock("smooth_soul_sandstone", ModBlocks.SMOOTH_SOUL_SANDSTONE, new Item.Properties());
	public static final Item SMOOTH_SOUL_SANDSTONE_STAIRS = registerBlock("smooth_soul_sandstone_stairs", ModBlocks.SMOOTH_SOUL_SANDSTONE_STAIRS, new Item.Properties());
	public static final Item SMOOTH_SOUL_SANDSTONE_SLAB = registerBlock("smooth_soul_sandstone_slab", ModBlocks.SMOOTH_SOUL_SANDSTONE_SLAB, new Item.Properties());

	public static final Item GECKO_SPAWN_EGG = registerSpawnEgg("gecko_spawn_egg", ModEntities.GECKO);
	public static final Item TOUCAN_SPAWN_EGG = registerSpawnEgg("toucan_spawn_egg", ModEntities.TOUCAN);
	public static final Item OTTER_SPAWN_EGG = registerSpawnEgg("otter_spawn_egg", ModEntities.OTTER);
	public static final Item JUMPING_SPIDER_SPAWN_EGG = registerSpawnEgg("jumping_spider_spawn_egg", ModEntities.JUMPING_SPIDER);
	public static final Item ROLY_POLY_SPAWN_EGG = registerSpawnEgg("roly_poly_spawn_egg", ModEntities.ROLY_POLY);
	public static final Item PIGEON_SPAWN_EGG = registerSpawnEgg("pigeon_spawn_egg", ModEntities.PIGEON);
	public static final Item CHARRED_PIGEON_SPAWN_EGG = registerSpawnEgg("charred_pigeon_spawn_egg", ModEntities.CHARRED_PIGEON);
	public static final Item SNAIL_SPAWN_EGG = registerSpawnEgg("snail_spawn_egg", ModEntities.SNAIL);

	// Envelope Mail & Pigeons blocks/items
	public static final Item MAILBOX = registerBlock("mailbox", ModBlocks.MAILBOX, new Item.Properties());
	public static final Item BLACK_HOLE = registerBlock("black_hole", ModBlocks.BLACK_HOLE, new Item.Properties());
	public static final Item[] SPACE_LIGHTS = registerSpaceLightItems();

	private static Item[] registerSpaceLightItems() {
		Item[] items = new Item[16];
		for (int level = 0; level <= 15; level++) {
			items[level] = registerBlock("space_light_" + level, ModBlocks.SPACE_LIGHTS[level], new Item.Properties());
		}
		return items;
	}
	public static final Item OAK_PIGEONHOLE = registerBlock("oak_pigeonhole", ModBlocks.OAK_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item SPRUCE_PIGEONHOLE = registerBlock("spruce_pigeonhole", ModBlocks.SPRUCE_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item BIRCH_PIGEONHOLE = registerBlock("birch_pigeonhole", ModBlocks.BIRCH_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item JUNGLE_PIGEONHOLE = registerBlock("jungle_pigeonhole", ModBlocks.JUNGLE_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item ACACIA_PIGEONHOLE = registerBlock("acacia_pigeonhole", ModBlocks.ACACIA_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item DARK_OAK_PIGEONHOLE = registerBlock("dark_oak_pigeonhole", ModBlocks.DARK_OAK_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item MANGROVE_PIGEONHOLE = registerBlock("mangrove_pigeonhole", ModBlocks.MANGROVE_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item CHERRY_PIGEONHOLE = registerBlock("cherry_pigeonhole", ModBlocks.CHERRY_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item BAMBOO_PIGEONHOLE = registerBlock("bamboo_pigeonhole", ModBlocks.BAMBOO_PIGEONHOLE, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
	public static final Item CRIMSON_PIGEONHOLE = registerBlock("crimson_pigeonhole", ModBlocks.CRIMSON_PIGEONHOLE, new Item.Properties());
	public static final Item WARPED_PIGEONHOLE = registerBlock("warped_pigeonhole", ModBlocks.WARPED_PIGEONHOLE, new Item.Properties());

	public static final Item LETTER_AND_QUILL = registerItem("letter_and_quill", LetterAndQuillItem::new, new Item.Properties().stacksTo(1));
	public static final Item LETTER = registerBlock("letter", ModBlocks.LETTER, LetterItem::new, new Item.Properties().stacksTo(16));
	public static final Item SEALED_LETTER = registerItem("sealed_letter", SealedLetterItem::new, new Item.Properties().stacksTo(16));
	public static final Item SERVICE_LETTER = registerBlock("service_letter", ModBlocks.SERVICE_LETTER, LetterItem::new, new Item.Properties().stacksTo(16));
	public static final Item SEALED_SERVICE_LETTER = registerItem("sealed_service_letter", SealedLetterItem::new, new Item.Properties().stacksTo(16));
	public static final Item TATTERED_LETTER = registerBlock("tattered_letter", ModBlocks.TATTERED_LETTER, LetterItem::new, new Item.Properties().stacksTo(16));
	public static final Item SEALED_TATTERED_LETTER = registerItem("sealed_tattered_letter", SealedLetterItem::new, new Item.Properties().stacksTo(16));

	public static final Item PAPER_BOX = registerBlock("paper_box", ModBlocks.PAPER_BOX, (block, props) -> new PaperBoxItem(block, props, false), new Item.Properties());
	public static final Item PACKAGE = registerBlock("package", ModBlocks.PACKAGE, (block, props) -> new PackageItem(block, props, false), new Item.Properties().stacksTo(1));
	public static final Item SEALED_PACKAGE = registerBlock("sealed_package", ModBlocks.SEALED_PACKAGE, (block, props) -> new PackageItem(block, props, true), new Item.Properties().stacksTo(1));
	public static final Item PAYBACK_BOX = registerItem("payback_box", props -> new PaperBoxItem(ModBlocks.PAPER_BOX, props, true), new Item.Properties());
	public static final Item PAYBACK_PACKAGE = registerItem("payback_package", props -> new PackageItem(ModBlocks.PACKAGE, props, false), new Item.Properties().stacksTo(1));

	public static final Item ADDRESS_TAG = registerItem("address_tag", props -> new AddressTagItem(props, false), new Item.Properties());
	public static final Item PAYBACK_TAG = registerItem("payback_tag", props -> new AddressTagItem(props, true), new Item.Properties());
	public static final Item LOST_MAIL = registerItem("lost_mail", LostMailItem::new, new Item.Properties().stacksTo(16));

	public static final Item SEAL_STAMP = registerSealStamp("seal_stamp", "Воск", 0xD8A838, false);
	public static final Item SOULBOUND_SEAL_STAMP = registerSealStamp("soulbound_seal_stamp", "Душевная", 0x0E5663, true);
	public static final Item WHITE_SEAL_STAMP = registerSealStamp("white_seal_stamp", "Белый", 0xF0F0EB, false);
	public static final Item LIGHT_GRAY_SEAL_STAMP = registerSealStamp("light_gray_seal_stamp", "Светло-серый", 0x9D9D97, false);
	public static final Item GRAY_SEAL_STAMP = registerSealStamp("gray_seal_stamp", "Серый", 0x4E5358, false);
	public static final Item BLACK_SEAL_STAMP = registerSealStamp("black_seal_stamp", "Чёрный", 0x222228, false);
	public static final Item BROWN_SEAL_STAMP = registerSealStamp("brown_seal_stamp", "Коричневый", 0x835432, false);
	public static final Item RED_SEAL_STAMP = registerSealStamp("red_seal_stamp", "Красный", 0xC33639, false);
	public static final Item ORANGE_SEAL_STAMP = registerSealStamp("orange_seal_stamp", "Оранжевый", 0xE87A24, false);
	public static final Item YELLOW_SEAL_STAMP = registerSealStamp("yellow_seal_stamp", "Жёлтый", 0xF2CA38, false);
	public static final Item LIME_SEAL_STAMP = registerSealStamp("lime_seal_stamp", "Лаймовый", 0x7DC722, false);
	public static final Item GREEN_SEAL_STAMP = registerSealStamp("green_seal_stamp", "Зелёный", 0x4E7D28, false);
	public static final Item CYAN_SEAL_STAMP = registerSealStamp("cyan_seal_stamp", "Бирюзовый", 0x169C9C, false);
	public static final Item LIGHT_BLUE_SEAL_STAMP = registerSealStamp("light_blue_seal_stamp", "Голубой", 0x3AB3DA, false);
	public static final Item BLUE_SEAL_STAMP = registerSealStamp("blue_seal_stamp", "Синий", 0x344BC0, false);
	public static final Item PURPLE_SEAL_STAMP = registerSealStamp("purple_seal_stamp", "Фиолетовый", 0x8932B8, false);
	public static final Item MAGENTA_SEAL_STAMP = registerSealStamp("magenta_seal_stamp", "Пурпурный", 0xC74EBD, false);
	public static final Item PINK_SEAL_STAMP = registerSealStamp("pink_seal_stamp", "Розовый", 0xF38BAA, false);

	public static final Item APPLE_HAT = registerHat("apple_hat");
	public static final Item APPLE_WITH_ARROW_HAT = registerHat("apple_with_arrow_hat");
	public static final Item ARROW_HAT = registerHat("arrow_hat");
	public static final Item BEEKEEPER_MASK = registerHat("beekeeper_mask");
	public static final Item CHEF_TOQUE = registerHat("chef_toque");
	public static final Item CHEMICAL_RESPIRATOR = registerHat("chemical_respirator");
	public static final Item CIGARETTE_HAT = registerHat("cigarette_hat");
	public static final Item COWBOY_HAT = registerHat("cowboy_hat");
	public static final Item CROWN = registerHat("crown");
	public static final Item BLUE_CROWN = registerHat("blue_crown");
	public static final Item CYAN_CROWN = registerHat("cyan_crown");
	public static final Item GREEN_CROWN = registerHat("green_crown");
	public static final Item ORANGE_CROWN = registerHat("orange_crown");
	public static final Item PURPLE_CROWN = registerHat("purple_crown");
	public static final Item SILVER_CROWN = registerHat("silver_crown");
	public static final Item DISGUISE_HAT = registerHat("disguise_hat");
	public static final Item FIRE_HAT = registerHat("fire_hat");
	public static final Item FROG_HAT = registerHat("frog_hat");
	public static final Item HEADPHONES = registerHat("headphones");
	public static final Item KABUTO_HELMET = registerHat("kabuto_helmet");
	public static final Item NECOARC_EYES = registerHat("necoarc_eyes");
	public static final Item PROPELLER_HAT = registerHat("propeller_hat");
	public static final Item REINDEER_ANTLERS = registerHat("reindeer_antlers");
	public static final Item RESPIRATOR = registerHat("respirator");
	public static final Item SAFETY_HELMET = registerHat("safety_helmet");
	public static final Item SOMIE = registerHat("somie");
	public static final Item SOUL_FIRE_HAT = registerHat("soul_fire_hat");
	public static final Item TALL_TOP_HAT = registerHat("tall_top_hat");
	public static final Item TOP_HAT = registerHat("top_hat");
	public static final Item USHANKA = registerHat("ushanka");
	public static final Item ANGEL_AND_DEVIL = registerHat("angel_and_devil");
	public static final Item BEE_FRIEND = registerHat("bee_friend");
	public static final Item BEEHOLDER = registerHat("beeholder");
	public static final Item BEETLE_FRIEND = registerHat("beetle_friend");
	public static final Item BINKY = registerHat("binky");
	public static final Item BLACK_CHEF_TOQUE = registerHat("black_chef_toque");
	public static final Item RED_CHEF_TOQUE = registerHat("red_chef_toque");
	public static final Item BUNNY_EARS = registerHat("bunny_ears");
	public static final Item BUNNY_ON_HEAD = registerHat("bunny_on_head");
	public static final Item BURGER_HAT = registerHat("burger_hat");
	public static final Item CANDLE_HAT = registerHat("candle_hat");
	public static final Item CARTOON_EGG = registerHat("cartoon_egg");
	public static final Item CATERPILLAR_FRIEND = registerHat("caterpillar_friend");
	public static final Item CHEESE_SLICE = registerHat("cheese_slice");
	public static final Item CHI_EARS = registerHat("chi_ears");
	public static final Item CIRCULAR_GLASSES = registerHat("circular_glasses");
	public static final Item DARK_MIMIC = registerHat("dark_mimic");
	public static final Item DEJIKO_HAT = registerHat("dejiko_hat");
	public static final Item DIGLETT = registerHat("diglett");
	public static final Item DOCTORS_GEAR = registerHat("doctors_gear");
	public static final Item DORK_GLASSES = registerHat("dork_glasses");
	public static final Item DRAGON_SKULL = registerHat("dragon_skull");
	public static final Item DUNGEON_SLIME_CUBE = registerHat("dungeon_slime_cube");
	public static final Item ENDER_DRAGON_SKULL = registerHat("ender_dragon_skull");
	public static final Item FINN_HOOD = registerHat("finn_hood");
	public static final Item FOX_HAT = registerHat("fox_hat");
	public static final Item FROZEN_HEAD = registerHat("frozen_head");
	public static final Item GOLD_MIMIC = registerHat("gold_mimic");
	public static final Item GREY_FOX_HAT = registerHat("grey_fox_hat");
	public static final Item ICE_DRAGON_SKULL = registerHat("ice_dragon_skull");
	public static final Item LONG_FOX_EARS = registerHat("long_fox_ears");
	public static final Item MIMIC = registerHat("mimic");
	public static final Item MONOCLE = registerHat("monocle");
	public static final Item NEKO_EARS = registerHat("neko_ears");
	public static final Item POTION_HEAD = registerHat("potion_head");
	public static final Item RAINCLOUD = registerHat("raincloud");
	public static final Item RIM_GLASSES = registerHat("rim_glasses");
	public static final Item SHAKE_HEAD = registerHat("shake_head");
	public static final Item SHEEP_HEAD = registerHat("sheep_head");
	public static final Item SLIME_HEAD = registerHat("slime_head");
	public static final Item SPORT_SUNGLASSES = registerHat("sport_sunglasses");
	public static final Item SPROUT = registerHat("sprout");
	public static final Item STUCK_LOLLIPOP = registerHat("stuck_lollipop");
	public static final Item SUMMER_DANGERESQUE_SHADES = registerHat("summer_dangeresque_shades");
	public static final Item SUMMER_FLAG = registerHat("summer_flag");
	public static final Item SUMMER_HAT = registerHat("summer_hat");
	public static final Item SUNGLASSES = registerHat("sunglasses");
	public static final Item TANUKI_LEAF = registerHat("tanuki_leaf");
	public static final Item TICK_FRIEND = registerHat("tick_friend");
	public static final Item TOAST = registerHat("toast");
	public static final Item PLUSHIE = registerBlock(
		"plushie",
		ModBlocks.PLUSHIE,
		com.felgyle.ir.world.item.PlushieItem::new,
		new Item.Properties().stacksTo(1)
	);

	public static final List<Item> HATS = List.of(
		PLUSHIE,
		APPLE_HAT,
		APPLE_WITH_ARROW_HAT,
		ARROW_HAT,
		CHEF_TOQUE,
		CHEMICAL_RESPIRATOR,
		BLACK_CHEF_TOQUE,
		RED_CHEF_TOQUE,
		COWBOY_HAT,
		CROWN,
		BLUE_CROWN,
		CYAN_CROWN,
		GREEN_CROWN,
		ORANGE_CROWN,
		PURPLE_CROWN,
		SILVER_CROWN,
		FIRE_HAT,
		FROG_HAT,
		KABUTO_HELMET,
		PROPELLER_HAT,
		REINDEER_ANTLERS,
		SAFETY_HELMET,
		SOMIE,
		SOUL_FIRE_HAT,
		TALL_TOP_HAT,
		TOP_HAT,
		USHANKA,
		ANGEL_AND_DEVIL,
		BEE_FRIEND,
		BEEHOLDER,
		BEETLE_FRIEND,
		BUNNY_ON_HEAD,
		BURGER_HAT,
		CANDLE_HAT,
		CARTOON_EGG,
		CATERPILLAR_FRIEND,
		DARK_MIMIC,
		DEJIKO_HAT,
		DIGLETT,
		DRAGON_SKULL,
		DUNGEON_SLIME_CUBE,
		ENDER_DRAGON_SKULL,
		FINN_HOOD,
		FOX_HAT,
		FROZEN_HEAD,
		GOLD_MIMIC,
		GREY_FOX_HAT,
		ICE_DRAGON_SKULL,
		MIMIC,
		POTION_HEAD,
		RAINCLOUD,
		SHAKE_HEAD,
		SHEEP_HEAD,
		SLIME_HEAD,
		SPROUT,
		STUCK_LOLLIPOP,
		SUMMER_FLAG,
		SUMMER_HAT,
		TANUKI_LEAF,
		TICK_FRIEND
	);

	public static final List<Item> EARS = List.of(
		BUNNY_EARS,
		CHI_EARS,
		HEADPHONES,
		LONG_FOX_EARS,
		NEKO_EARS
	);

	public static final List<Item> MASKS = List.of(
		RESPIRATOR,
		BEEKEEPER_MASK,
		CHEESE_SLICE,
		DOCTORS_GEAR,
		CIGARETTE_HAT,
		BINKY,
		TOAST
	);

	public static final List<Item> GLASSES = List.of(
		DISGUISE_HAT,
		NECOARC_EYES,
		CIRCULAR_GLASSES,
		DORK_GLASSES,
		MONOCLE,
		RIM_GLASSES,
		SPORT_SUNGLASSES,
		SUMMER_DANGERESQUE_SHADES,
		SUNGLASSES
	);

	public static final List<Item> ALL_HATS = Stream.of(HATS, EARS, MASKS, GLASSES)
		.flatMap(List::stream)
		.toList();

	public static final CreativeModeTab HATS_TAB = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		IndustrialReNew.id("hats"),
		FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.ir.hats"))
			.icon(() -> new ItemStack(PLUSHIE))
			.displayItems((parameters, output) -> ALL_HATS.forEach(output::accept))
			.build()
	);

	public static final CreativeModeTab MAIL_TAB = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		IndustrialReNew.id("mail"),
		FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.ir.mail"))
			.icon(() -> new ItemStack(LETTER))
			.displayItems((parameters, output) -> {
				output.accept(MAILBOX);
				output.accept(LETTER_AND_QUILL);
				output.accept(LETTER);
				output.accept(SEALED_LETTER);
				output.accept(SERVICE_LETTER);
				output.accept(SEALED_SERVICE_LETTER);
				output.accept(TATTERED_LETTER);
				output.accept(SEALED_TATTERED_LETTER);
				output.accept(PAPER_BOX);
				output.accept(PACKAGE);
				output.accept(SEALED_PACKAGE);
				output.accept(PAYBACK_BOX);
				output.accept(PAYBACK_PACKAGE);
				output.accept(ADDRESS_TAG);
				output.accept(PAYBACK_TAG);
				output.accept(LOST_MAIL);
				output.accept(SEAL_STAMP);
				output.accept(SOULBOUND_SEAL_STAMP);
				output.accept(WHITE_SEAL_STAMP);
				output.accept(LIGHT_GRAY_SEAL_STAMP);
				output.accept(GRAY_SEAL_STAMP);
				output.accept(BLACK_SEAL_STAMP);
				output.accept(BROWN_SEAL_STAMP);
				output.accept(RED_SEAL_STAMP);
				output.accept(ORANGE_SEAL_STAMP);
				output.accept(YELLOW_SEAL_STAMP);
				output.accept(LIME_SEAL_STAMP);
				output.accept(GREEN_SEAL_STAMP);
				output.accept(CYAN_SEAL_STAMP);
				output.accept(LIGHT_BLUE_SEAL_STAMP);
				output.accept(BLUE_SEAL_STAMP);
				output.accept(PURPLE_SEAL_STAMP);
				output.accept(MAGENTA_SEAL_STAMP);
				output.accept(PINK_SEAL_STAMP);
				output.accept(OAK_PIGEONHOLE);
				output.accept(SPRUCE_PIGEONHOLE);
				output.accept(BIRCH_PIGEONHOLE);
				output.accept(JUNGLE_PIGEONHOLE);
				output.accept(ACACIA_PIGEONHOLE);
				output.accept(DARK_OAK_PIGEONHOLE);
				output.accept(MANGROVE_PIGEONHOLE);
				output.accept(CHERRY_PIGEONHOLE);
				output.accept(BAMBOO_PIGEONHOLE);
				output.accept(CRIMSON_PIGEONHOLE);
				output.accept(WARPED_PIGEONHOLE);
				output.accept(PIGEON_SPAWN_EGG);
				output.accept(CHARRED_PIGEON_SPAWN_EGG);
				output.accept(SNAIL_SPAWN_EGG);
			})
			.build()
	);

	public static final CreativeModeTab INDUSTRIAL_RENEW_TAB = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		IndustrialReNew.id("main"),
		FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.ir.main"))
			.icon(() -> new ItemStack(RUBBER_SAPLING))
			.displayItems((parameters, output) -> {
				output.accept(RUBBER_SAPLING);
				output.accept(RUBBER_LOG);
				output.accept(RUBBER_LOG_SAP);
				output.accept(RUBBER_RESIN);
				output.accept(STRIPPED_RUBBER_LOG);
				output.accept(RUBBER_WOOD);
				output.accept(STRIPPED_RUBBER_WOOD);
				output.accept(RUBBER_LEAVES);
				output.accept(RUBBER_LEAF_CARPET);
				output.accept(WILTED_RUBBER_LEAF_CARPET);
				output.accept(YELLOWED_RUBBER_LEAF_CARPET);
				output.accept(DRIED_RUBBER_LEAF_CARPET);
				output.accept(SILVER_RUBBER_LEAF_CARPET);
				output.accept(RUBBER_PLANKS);
				output.accept(RUBBER_STAIRS);
				output.accept(RUBBER_SLAB);
				output.accept(RUBBER_FENCE);
				output.accept(RUBBER_FENCE_GATE);
				output.accept(RUBBER_DOOR);
				output.accept(RUBBER_TRAPDOOR);
				output.accept(RUBBER_PRESSURE_PLATE);
				output.accept(RUBBER_BUTTON);
				output.accept(RUBBER_SIGN);
				output.accept(RUBBER_HANGING_SIGN);
				output.accept(RUBBER_BOAT);
				output.accept(RUBBER_CHEST_BOAT);
				output.accept(SIMPLE_MANIPULATOR);
				output.accept(SILICONE);
				output.accept(SILICONE_BLOCK);
				output.accept(BIOMASS);
			output.accept(CHAFF);
				output.accept(PHANTOM_EYE);
				output.accept(TRIDENT_FRAGMENT);
				output.accept(PLACER);
				output.accept(BREAKER);
				output.accept(TIN_ORE);
				output.accept(DEEPSLATE_TIN_ORE);
				output.accept(RAW_TIN);
				output.accept(TIN_INGOT);
				output.accept(TIN_NUGGET);
				output.accept(TIN_PLATE);
				output.accept(TIN_SHEET);
				output.accept(TIN_DUST);
				output.accept(TINY_TIN_DUST);
				output.accept(TIN_BLOCK);
				output.accept(TIN_DUST_BLOCK);
				output.accept(SILVER_ORE);
				output.accept(DEEPSLATE_SILVER_ORE);
				output.accept(NETHER_SILVER_ORE);
				output.accept(RAW_SILVER);
				output.accept(RAW_SILVER_BLOCK);
				output.accept(SILVER_INGOT);
				output.accept(SILVER_NUGGET);
				output.accept(DIAMOND_NUGGET);
				output.accept(SILVER_PLATE);
				output.accept(SILVER_SHEET);
				output.accept(SILVER_DUST);
				output.accept(TINY_SILVER_DUST);
				output.accept(SILVER_BLOCK);
				output.accept(SILVER_DUST_BLOCK);
				output.accept(BRONZE_INGOT);
				output.accept(BRONZE_NUGGET);
				output.accept(BRONZE_PLATE);
				output.accept(BRONZE_SHEET);
				output.accept(BRONZE_DUST);
				output.accept(TINY_BRONZE_DUST);
				output.accept(BRONZE_BLOCK);
				output.accept(BRONZE_DUST_BLOCK);
				output.accept(BRASS_INGOT);
				output.accept(BRASS_NUGGET);
				output.accept(BRASS_PLATE);
				output.accept(BRASS_SHEET);
				output.accept(BRASS_DUST);
				output.accept(TINY_BRASS_DUST);
				output.accept(BRASS_BLOCK);
				output.accept(COPPER_PIPE);
				output.accept(BRASS_PIPE);
				output.accept(COPPER_SPIGOT);
				output.accept(BRASS_SPIGOT);
				output.accept(CRUCIBLE);
				output.accept(SEWING_TABLE);
				output.accept(PEBBLE);
				output.accept(THICK_PEBBLE);
				output.accept(FLAT_PEBBLE);
				output.accept(ELONGATED_PEBBLE);
				output.accept(HOLLOW_OAK_LOG);
				output.accept(HOLLOW_BIRCH_LOG);
				output.accept(HOLLOW_SPRUCE_LOG);
				output.accept(HOLLOW_JUNGLE_LOG);
				output.accept(HOLLOW_ACACIA_LOG);
				output.accept(HOLLOW_DARK_OAK_LOG);
				output.accept(HOLLOW_MANGROVE_LOG);
				output.accept(HOLLOW_CHERRY_LOG);
				output.accept(HOLLOW_PALE_OAK_LOG);
				output.accept(HOLLOW_POPLAR_LOG);
				output.accept(HOLLOW_CRIMSON_STEM);
				output.accept(HOLLOW_WARPED_STEM);
				output.accept(HOLLOW_RUBBER_LOG);
				output.accept(COBBLESTONE_BRICKS);
				output.accept(COBBLESTONE_BRICK_STAIRS);
				output.accept(COBBLESTONE_BRICK_SLAB);
				output.accept(COBBLESTONE_BRICK_WALL);
				output.accept(MOSSY_COBBLESTONE_BRICKS);
				output.accept(MOSSY_COBBLESTONE_BRICK_STAIRS);
				output.accept(MOSSY_COBBLESTONE_BRICK_SLAB);
				output.accept(MOSSY_COBBLESTONE_BRICK_WALL);
				output.accept(SOUL_SANDSTONE);
				output.accept(SOUL_SANDSTONE_STAIRS);
				output.accept(SOUL_SANDSTONE_SLAB);
				output.accept(SOUL_SANDSTONE_WALL);
				output.accept(CUT_SOUL_SANDSTONE);
				output.accept(CUT_SOUL_SANDSTONE_SLAB);
				output.accept(CHISELED_SOUL_SANDSTONE);
				output.accept(SMOOTH_SOUL_SANDSTONE);
				output.accept(SMOOTH_SOUL_SANDSTONE_STAIRS);
				output.accept(SMOOTH_SOUL_SANDSTONE_SLAB);
				output.accept(GECKO_SPAWN_EGG);
				output.accept(TOUCAN_SPAWN_EGG);
				output.accept(OTTER_SPAWN_EGG);
				output.accept(JUMPING_SPIDER_SPAWN_EGG);
				output.accept(ROLY_POLY_SPAWN_EGG);
			})
			.build()
	);

	private ModItems() {
	}

	private static Item registerSealStamp(final String name, final String colorLabel, final int rgb, final boolean soulbound) {
		return registerItem(name, props -> new SealStampItem(props, colorLabel, rgb, soulbound), new Item.Properties().stacksTo(1));
	}

	private static Item registerHat(final String name) {
		return registerItem(name, CosmeticAccessoryItem::new, new Item.Properties().stacksTo(1));
	}

	private static Item registerSpawnEgg(final String name, final net.minecraft.world.entity.EntityType<?> entityType) {
		return registerItem(name, SpawnEggItem::new, new Item.Properties().spawnEgg(entityType));
	}

	private static Item registerBlock(final String name, final Block block, final Item.Properties properties) {
		return registerBlock(name, block, BlockItem::new, properties);
	}

	private static Item registerBlock(
		final String name,
		final Block block,
		final BiFunction<Block, Item.Properties, Item> factory,
		final Item.Properties properties
	) {
		return registerItem(name, props -> factory.apply(block, props), properties.useBlockDescriptionPrefix());
	}

	private static Item registerItem(
		final String name,
		final Function<Item.Properties, Item> factory,
		final Item.Properties properties
	) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, IndustrialReNew.id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static void initialize() {
		DispenserBlock.registerBehavior(RUBBER_BOAT, new BoatDispenseItemBehavior(ModEntities.RUBBER_BOAT));
		DispenserBlock.registerBehavior(RUBBER_CHEST_BOAT, new BoatDispenseItemBehavior(ModEntities.RUBBER_CHEST_BOAT));

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output -> {
			output.insertAfter(
				Items.PALE_OAK_BUTTON,
				RUBBER_LOG,
				RUBBER_LOG_SAP,
				RUBBER_WOOD,
				STRIPPED_RUBBER_LOG,
				STRIPPED_RUBBER_WOOD,
				RUBBER_PLANKS,
				RUBBER_STAIRS,
				RUBBER_SLAB,
				RUBBER_FENCE,
				RUBBER_FENCE_GATE,
				RUBBER_DOOR,
				RUBBER_TRAPDOOR,
				RUBBER_PRESSURE_PLATE,
				RUBBER_BUTTON
			);
			output.accept(SILICONE_BLOCK);
			output.accept(TIN_BLOCK);
			output.accept(SILVER_BLOCK);
			output.accept(BRONZE_BLOCK);
			output.accept(BRASS_BLOCK);
			output.accept(TIN_DUST_BLOCK);
			output.accept(SILVER_DUST_BLOCK);
			output.accept(BRONZE_DUST_BLOCK);
			output.accept(COBBLESTONE_BRICKS);
			output.accept(COBBLESTONE_BRICK_STAIRS);
			output.accept(COBBLESTONE_BRICK_SLAB);
			output.accept(COBBLESTONE_BRICK_WALL);
			output.accept(MOSSY_COBBLESTONE_BRICKS);
			output.accept(MOSSY_COBBLESTONE_BRICK_STAIRS);
			output.accept(MOSSY_COBBLESTONE_BRICK_SLAB);
			output.accept(MOSSY_COBBLESTONE_BRICK_WALL);
			output.accept(SOUL_SANDSTONE);
			output.accept(SOUL_SANDSTONE_STAIRS);
			output.accept(SOUL_SANDSTONE_SLAB);
			output.accept(SOUL_SANDSTONE_WALL);
			output.accept(CUT_SOUL_SANDSTONE);
			output.accept(CUT_SOUL_SANDSTONE_SLAB);
			output.accept(CHISELED_SOUL_SANDSTONE);
			output.accept(SMOOTH_SOUL_SANDSTONE);
			output.accept(SMOOTH_SOUL_SANDSTONE_STAIRS);
			output.accept(SMOOTH_SOUL_SANDSTONE_SLAB);
			output.accept(HOLLOW_OAK_LOG);
			output.accept(HOLLOW_BIRCH_LOG);
			output.accept(HOLLOW_SPRUCE_LOG);
			output.accept(HOLLOW_JUNGLE_LOG);
			output.accept(HOLLOW_ACACIA_LOG);
			output.accept(HOLLOW_DARK_OAK_LOG);
			output.accept(HOLLOW_MANGROVE_LOG);
			output.accept(HOLLOW_CHERRY_LOG);
			output.accept(HOLLOW_PALE_OAK_LOG);
			output.accept(HOLLOW_POPLAR_LOG);
			output.accept(HOLLOW_CRIMSON_STEM);
			output.accept(HOLLOW_WARPED_STEM);
			output.accept(HOLLOW_RUBBER_LOG);
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			output.insertAfter(Items.PALE_OAK_HANGING_SIGN, RUBBER_SIGN, RUBBER_HANGING_SIGN);
			output.accept(COPPER_PIPE);
			output.accept(BRASS_PIPE);
			output.accept(COPPER_SPIGOT);
			output.accept(BRASS_SPIGOT);
			output.accept(CRUCIBLE);
			output.accept(SEWING_TABLE);
			for (Item light : SPACE_LIGHTS) {
				output.accept(light);
			}
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.OP_BLOCKS).register(output -> {
			for (Item light : SPACE_LIGHTS) {
				output.accept(light);
			}
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output -> {
			output.insertAfter(Items.PALE_OAK_LOG, RUBBER_LOG, RUBBER_LOG_SAP);
			output.insertAfter(Items.PALE_OAK_LEAVES, RUBBER_LEAVES);
			output.insertAfter(Items.PALE_OAK_SAPLING, RUBBER_SAPLING);
			output.insertAfter(
				Items.LEAF_LITTER,
				RUBBER_LEAF_CARPET,
				WILTED_RUBBER_LEAF_CARPET,
				YELLOWED_RUBBER_LEAF_CARPET,
				DRIED_RUBBER_LEAF_CARPET,
				SILVER_RUBBER_LEAF_CARPET
			);
			output.accept(TIN_ORE);
			output.accept(DEEPSLATE_TIN_ORE);
			output.accept(SILVER_ORE);
			output.accept(DEEPSLATE_SILVER_ORE);
			output.accept(NETHER_SILVER_ORE);
			output.accept(RAW_SILVER_BLOCK);
			output.accept(PEBBLE);
			output.accept(THICK_PEBBLE);
			output.accept(FLAT_PEBBLE);
			output.accept(ELONGATED_PEBBLE);
			output.accept(HOLLOW_OAK_LOG);
			output.accept(HOLLOW_BIRCH_LOG);
			output.accept(HOLLOW_SPRUCE_LOG);
			output.accept(HOLLOW_JUNGLE_LOG);
			output.accept(HOLLOW_ACACIA_LOG);
			output.accept(HOLLOW_DARK_OAK_LOG);
			output.accept(HOLLOW_MANGROVE_LOG);
			output.accept(HOLLOW_CHERRY_LOG);
			output.accept(HOLLOW_PALE_OAK_LOG);
			output.accept(HOLLOW_POPLAR_LOG);
			output.accept(HOLLOW_CRIMSON_STEM);
			output.accept(HOLLOW_WARPED_STEM);
			output.accept(HOLLOW_RUBBER_LOG);
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(output -> {
			output.accept(RUBBER_BUTTON);
			output.accept(RUBBER_PRESSURE_PLATE);
			output.accept(RUBBER_DOOR);
			output.accept(RUBBER_FENCE_GATE);
			output.accept(RUBBER_TRAPDOOR);
			output.accept(PLACER);
			output.accept(BREAKER);
			output.accept(BRIDGER);
			output.accept(WHITE_REDSTONE_LAMP);
			output.accept(LIGHT_GRAY_REDSTONE_LAMP);
			output.accept(GRAY_REDSTONE_LAMP);
			output.accept(BLACK_REDSTONE_LAMP);
			output.accept(BROWN_REDSTONE_LAMP);
			output.accept(RED_REDSTONE_LAMP);
			output.accept(ORANGE_REDSTONE_LAMP);
			output.accept(YELLOW_REDSTONE_LAMP);
			output.accept(LIME_REDSTONE_LAMP);
			output.accept(GREEN_REDSTONE_LAMP);
			output.accept(CYAN_REDSTONE_LAMP);
			output.accept(LIGHT_BLUE_REDSTONE_LAMP);
			output.accept(BLUE_REDSTONE_LAMP);
			output.accept(PURPLE_REDSTONE_LAMP);
			output.accept(MAGENTA_REDSTONE_LAMP);
			output.accept(PINK_REDSTONE_LAMP);
			output.accept(SOUL_LAMP);
			output.accept(END_STONE_BRICK_LAMP);
			output.accept(NETHER_BRICK_LAMP);
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> {
			output.accept(SIMPLE_MANIPULATOR);
			output.accept(RUBBER_RESIN);
			output.accept(SILICONE);
			output.accept(BIOMASS);
			output.accept(CHAFF);
			output.accept(PHANTOM_EYE);
			output.accept(RAW_TIN);
			output.accept(TIN_INGOT);
			output.accept(TIN_NUGGET);
			output.accept(TIN_PLATE);
			output.accept(TIN_SHEET);
			output.accept(TIN_DUST);
			output.accept(TINY_TIN_DUST);
			output.accept(TIN_GEAR);
			output.accept(RAW_SILVER);
			output.accept(SILVER_INGOT);
			output.accept(SILVER_NUGGET);
			output.accept(DIAMOND_NUGGET);
			output.accept(SILVER_PLATE);
			output.accept(SILVER_SHEET);
			output.accept(SILVER_DUST);
			output.accept(TINY_SILVER_DUST);
			output.accept(SILVER_GEAR);
			output.accept(BRONZE_INGOT);
			output.accept(BRONZE_NUGGET);
			output.accept(BRONZE_PLATE);
			output.accept(BRONZE_SHEET);
			output.accept(BRONZE_DUST);
			output.accept(TINY_BRONZE_DUST);
			output.accept(BRONZE_GEAR);
			output.accept(BRASS_INGOT);
			output.accept(BRASS_NUGGET);
			output.accept(BRASS_PLATE);
			output.accept(BRASS_SHEET);
			output.accept(BRASS_DUST);
			output.accept(TINY_BRASS_DUST);
			output.accept(BRASS_GEAR);
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(output ->
			output.accept(PHANTOM_EYE)
		);

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output ->
			output.insertAfter(Items.PALE_OAK_CHEST_BOAT, RUBBER_BOAT, RUBBER_CHEST_BOAT)
		);

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output ->
			ALL_HATS.forEach(output::accept)
		);

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> {
			output.accept(GECKO_SPAWN_EGG);
			output.accept(TOUCAN_SPAWN_EGG);
			output.accept(OTTER_SPAWN_EGG);
			output.accept(JUMPING_SPIDER_SPAWN_EGG);
			output.accept(ROLY_POLY_SPAWN_EGG);
			output.accept(PIGEON_SPAWN_EGG);
			output.accept(CHARRED_PIGEON_SPAWN_EGG);
			output.accept(SNAIL_SPAWN_EGG);
			output.accept(BLACK_HOLE);
		});
	}
}
