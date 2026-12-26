package com.felgyle.ir.client.compat.jei;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.gui.SewingTableScreen;
import com.felgyle.ir.client.inventory.ExpandableInventoryController;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
import com.felgyle.ir.ic2.recipe.Ic2Recipes;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.world.level.block.entity.SewingTableRecipes;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ItemLike;

/**
 * Full JEI integration plugin registering Sewing Table, ALL 10 IC2 Classic machine
 * recipe categories (single & dual-input), all machine catalysts, and obtaining info pages
 * for worldgen, reactor, brewing, crop, fluid-cell, CF-foam, and special IC2 items.
 */
@JeiPlugin
public final class IrJeiPlugin implements IModPlugin {
	private static final Identifier PLUGIN_UID = IndustrialReNew.id("jei_plugin");

	@Override
	public Identifier getPluginUid() {
		return PLUGIN_UID;
	}

	@Override
	public void registerCategories(final IRecipeCategoryRegistration registration) {
		var guiHelper = registration.getJeiHelpers().getGuiHelper();
		registration.addRecipeCategories(
			new SewingTableRecipeCategory(guiHelper),
			new Ic2MachineRecipeCategory(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2MachineType.MACERATOR, Ic2Items.MACERATOR, guiHelper),
			new Ic2MachineRecipeCategory(Ic2MachineRecipeCategory.EXTRACTOR_TYPE, Ic2MachineType.EXTRACTOR, Ic2Items.EXTRACTOR, guiHelper),
			new Ic2MachineRecipeCategory(Ic2MachineRecipeCategory.COMPRESSOR_TYPE, Ic2MachineType.COMPRESSOR, Ic2Items.COMPRESSOR, guiHelper),
			new Ic2MachineRecipeCategory(Ic2MachineRecipeCategory.SAWMILL_TYPE, Ic2MachineType.SAWMILL, Ic2Items.SAWMILL, guiHelper),
			new Ic2MachineRecipeCategory(Ic2MachineRecipeCategory.RARE_EARTH_TYPE, Ic2MachineType.RARE_EARTH_EXTRACTOR, Ic2Items.RARE_EARTH_EXTRACTOR, guiHelper),
			new Ic2DualRecipeCategory(Ic2DualRecipeCategory.ALLOY_SMELTER_TYPE, Ic2MachineType.ALLOY_SMELTER, Ic2Items.ALLOY_SMELTER, guiHelper),
			new Ic2DualRecipeCategory(Ic2DualRecipeCategory.CANNER_TYPE, Ic2MachineType.CANNER, Ic2Items.CANNER, guiHelper),
			new Ic2DualRecipeCategory(Ic2DualRecipeCategory.ORE_WASHER_TYPE, Ic2MachineType.ORE_WASHER, Ic2Items.ORE_WASHER, guiHelper),
			new Ic2DualRecipeCategory(Ic2DualRecipeCategory.REFINERY_TYPE, Ic2MachineType.REFINERY, Ic2Items.REFINERY, guiHelper),
			new Ic2DualRecipeCategory(Ic2DualRecipeCategory.WOOD_GASIFICATOR_TYPE, Ic2MachineType.WOOD_GASIFICATOR, Ic2Items.WOOD_GASIFICATOR, guiHelper)
		);
	}

	@Override
	public void registerRecipes(final IRecipeRegistration registration) {
		registration.addRecipes(SewingTableRecipeCategory.RECIPE_TYPE, SewingTableRecipes.allRecipes());
		registration.addRecipes(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Recipes.allFor(Ic2MachineType.MACERATOR));
		registration.addRecipes(Ic2MachineRecipeCategory.EXTRACTOR_TYPE, Ic2Recipes.allFor(Ic2MachineType.EXTRACTOR));
		registration.addRecipes(Ic2MachineRecipeCategory.COMPRESSOR_TYPE, Ic2Recipes.allFor(Ic2MachineType.COMPRESSOR));
		registration.addRecipes(Ic2MachineRecipeCategory.SAWMILL_TYPE, Ic2Recipes.allFor(Ic2MachineType.SAWMILL));
		registration.addRecipes(Ic2MachineRecipeCategory.RARE_EARTH_TYPE, Ic2Recipes.allFor(Ic2MachineType.RARE_EARTH_EXTRACTOR));
		registration.addRecipes(Ic2DualRecipeCategory.ALLOY_SMELTER_TYPE, Ic2Recipes.allDualFor(Ic2MachineType.ALLOY_SMELTER));
		registration.addRecipes(Ic2DualRecipeCategory.CANNER_TYPE, Ic2Recipes.allDualFor(Ic2MachineType.CANNER));
		registration.addRecipes(Ic2DualRecipeCategory.ORE_WASHER_TYPE, Ic2Recipes.allDualFor(Ic2MachineType.ORE_WASHER));
		registration.addRecipes(Ic2DualRecipeCategory.REFINERY_TYPE, Ic2Recipes.allDualFor(Ic2MachineType.REFINERY));
		registration.addRecipes(Ic2DualRecipeCategory.WOOD_GASIFICATOR_TYPE, Ic2Recipes.allDualFor(Ic2MachineType.WOOD_GASIFICATOR));

		// Obtaining & usage descriptions for non-crafting IC2 Classic items
		addInfo(registration, Ic2Items.UU_MATTER, "ir.jei.info.ic2.uu_matter");
		addInfo(registration, Ic2Items.IRIDIUM_ORE, "ir.jei.info.ic2.iridium");
		addInfo(registration, Ic2Items.IRIDIUM_SHARD, "ir.jei.info.ic2.iridium");
		addInfo(registration, Ic2Items.URANIUM_ORE, "ir.jei.info.ic2.uranium_ore");
		addInfo(registration, Ic2Items.DEEPSLATE_URANIUM_ORE, "ir.jei.info.ic2.uranium_ore");
		addInfo(registration, Ic2Items.RAW_URANIUM, "ir.jei.info.ic2.uranium_ore");
		addInfo(registration, Ic2Items.NETHER_ALUMINIUM_ORE, "ir.jei.info.ic2.aluminium");
		addInfo(registration, Ic2Items.RAW_ALUMINIUM, "ir.jei.info.ic2.aluminium");
		addInfo(registration, Ic2Items.ALUMINIUM_INGOT, "ir.jei.info.ic2.aluminium");
		addInfo(registration, Ic2Items.ALUMINIUM_DUST, "ir.jei.info.ic2.aluminium");
		addInfo(registration, Ic2Items.SCRAP, "ir.jei.info.ic2.scrap");
		addInfo(registration, Ic2Items.SCRAP_BOX, "ir.jei.info.ic2.scrap_box");
		addInfo(registration, Ic2Items.RARE_EARTH_CHUNK, "ir.jei.info.ic2.rare_earth");
		addInfo(registration, Ic2Items.PLASMA_CORE, "ir.jei.info.ic2.plasma");
		addInfo(registration, Ic2Items.PLASMA_CELL, "ir.jei.info.ic2.plasma");
		addInfo(registration, Ic2Items.ELECTROLYZED_WATER_CELL, "ir.jei.info.ic2.electrolyzer");
		addInfo(registration, Ic2Items.WATER_CELL, "ir.jei.info.ic2.fluid_cell");
		addInfo(registration, Ic2Items.LAVA_CELL, "ir.jei.info.ic2.fluid_cell");
		addInfo(registration, Ic2Items.STEAM_CELL, "ir.jei.info.ic2.steam_cell");
		addInfo(registration, Ic2Items.ALCOHOL_CELL, "ir.jei.info.ic2.brewing");
		addInfo(registration, Ic2Items.WHISKY_CELL, "ir.jei.info.ic2.brewing");
		addInfo(registration, Ic2Items.BLAZING_LAVA_CELL, "ir.jei.info.ic2.blazing_lava");
		addInfo(registration, Ic2Items.NUCLEAR_WASTE, "ir.jei.info.ic2.nuclear_waste");
		addInfo(registration, Ic2Items.SLAG, "ir.jei.info.ic2.slag");
		addInfo(registration, Ic2Items.CONSTRUCTION_FOAM, "ir.jei.info.ic2.cf_foam");
		addInfo(registration, Ic2Items.CF_WALL, "ir.jei.info.ic2.cf_foam");
		for (DyeColor color : DyeColor.values()) {
			var cfItem = Ic2Items.COLORED_CF_WALL_ITEMS.get(color);
			if (cfItem != null) {
				addInfo(registration, cfItem, "ir.jei.info.ic2.cf_foam");
			}
		}
		for (ItemLike brew : new ItemLike[]{
			Ic2Items.BEER_MUG, Ic2Items.WHISKY_MUG, Ic2Items.WHISKY_50Y_MUG, Ic2Items.RUM_MUG,
			Ic2Items.COFFEE_MUG, Ic2Items.DARK_COFFEE_MUG, Ic2Items.COLD_COFFEE_MUG,
			Ic2Items.TEA_MUG, Ic2Items.GREEN_TEA_MUG, Ic2Items.FRUIT_TEA_MUG, Ic2Items.ICED_TEA_MUG,
			Ic2Items.HOT_COCOA_MUG, Ic2Items.DRAGONBLOOD_MUG
		}) {
			addInfo(registration, brew, "ir.jei.info.ic2.brewing");
		}
		for (ItemLike crop : new ItemLike[]{
			Ic2Items.SEED_BAG, Ic2Items.HOPS, Ic2Items.COFFEE_BEANS, Ic2Items.TEA_LEAF,
			Ic2Items.HEMP, Ic2Items.GRIN_POWDER, Ic2Items.TERRA_WART
		}) {
			addInfo(registration, crop, "ir.jei.info.ic2.crops");
		}
		addInfo(registration, Ic2Items.CREATIVE_SOURCE, "ir.jei.info.ic2.creative");
		addInfo(registration, Ic2Items.IRIDIUM_STONE, "ir.jei.info.ic2.iridium");
		addInfo(registration, Ic2Items.IC2_GUIDEBOOK, "ir.jei.info.ic2.guidebook");
		addInfo(registration, Ic2Items.MONITOR, "ir.jei.info.ic2.monitor");
		addInfo(registration, Ic2Items.TANK_VALVE, "ir.jei.info.ic2.tank");
		addInfo(registration, Ic2Items.TANK_WALL, "ir.jei.info.ic2.tank");
		addInfo(registration, Ic2Items.BATBOX_MINECART, "ir.jei.info.ic2.cart");
		addInfo(registration, Ic2Items.FILLED_TIN_CAN, "ir.jei.info.ic2.canner");
	}

	private static void addInfo(final IRecipeRegistration reg, final ItemLike item, final String key) {
		reg.addIngredientInfo(item, Component.translatable(key));
	}

	@Override
	public void registerRecipeCatalysts(final IRecipeCatalystRegistration registration) {
		registration.addCraftingStation(SewingTableRecipeCategory.RECIPE_TYPE, ModItems.SEWING_TABLE);
		registration.addCraftingStation(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Items.MACERATOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Items.ROTARY_MACERATOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Items.COLOSSAL_MACERATOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Items.STONE_MACERATOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Items.SLOW_GRINDER);
		registration.addCraftingStation(Ic2MachineRecipeCategory.EXTRACTOR_TYPE, Ic2Items.EXTRACTOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.EXTRACTOR_TYPE, Ic2Items.CENTRIFUGAL_EXTRACTOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.EXTRACTOR_TYPE, Ic2Items.COLOSSAL_EXTRACTOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.COMPRESSOR_TYPE, Ic2Items.COMPRESSOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.COMPRESSOR_TYPE, Ic2Items.SINGULARITY_COMPRESSOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.COMPRESSOR_TYPE, Ic2Items.COLOSSAL_COMPRESSOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.SAWMILL_TYPE, Ic2Items.SAWMILL);
		registration.addCraftingStation(Ic2MachineRecipeCategory.RARE_EARTH_TYPE, Ic2Items.RARE_EARTH_EXTRACTOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.RARE_EARTH_TYPE, Ic2Items.CENTRIFUGAL_RARE_EARTH_EXTRACTOR);
		registration.addCraftingStation(Ic2DualRecipeCategory.ALLOY_SMELTER_TYPE, Ic2Items.ALLOY_SMELTER);
		registration.addCraftingStation(Ic2DualRecipeCategory.ALLOY_SMELTER_TYPE, Ic2Items.PRESSURE_ALLOY_FURNACE);
		registration.addCraftingStation(Ic2DualRecipeCategory.CANNER_TYPE, Ic2Items.CANNER);
		registration.addCraftingStation(Ic2DualRecipeCategory.CANNER_TYPE, Ic2Items.VACUUM_CANNER);
		registration.addCraftingStation(Ic2DualRecipeCategory.CANNER_TYPE, Ic2Items.STONE_CANNER);
		registration.addCraftingStation(Ic2DualRecipeCategory.ORE_WASHER_TYPE, Ic2Items.ORE_WASHER);
		registration.addCraftingStation(Ic2DualRecipeCategory.REFINERY_TYPE, Ic2Items.REFINERY);
		registration.addCraftingStation(Ic2DualRecipeCategory.WOOD_GASIFICATOR_TYPE, Ic2Items.WOOD_GASIFICATOR);
		registration.addCraftingStation(Ic2DualRecipeCategory.WOOD_GASIFICATOR_TYPE, Ic2Items.STONE_WOOD_GASIFICATOR);
	}

	@Override
	public void registerGuiHandlers(final IGuiHandlerRegistration registration) {
		registration.addRecipeClickArea(SewingTableScreen.class, 95, 62, 39, 19, SewingTableRecipeCategory.RECIPE_TYPE);
		registration.addGuiContainerHandler(
			CreativeModeInventoryScreen.class,
			new IGuiContainerHandler<>() {
				@Override
				public List<Rect2i> getGuiExtraAreas(final CreativeModeInventoryScreen screen) {
					return ExpandableInventoryController.getCreativeJeiExtraAreas(screen);
				}
			}
		);
		registration.addGuiContainerHandler(
			InventoryScreen.class,
			new IGuiContainerHandler<>() {
				@Override
				public List<Rect2i> getGuiExtraAreas(final InventoryScreen screen) {
					return ExpandableInventoryController.getInventoryJeiExtraAreas(screen);
				}
			}
		);
	}
}
