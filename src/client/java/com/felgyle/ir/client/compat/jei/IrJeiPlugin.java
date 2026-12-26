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
import net.minecraft.resources.Identifier;

/**
 * JEI integration plugin registering Sewing Table recipes, GUI click area,
 * and Creative accessory drawer exclusion bounds.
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
			new Ic2MachineRecipeCategory(Ic2MachineRecipeCategory.RARE_EARTH_TYPE, Ic2MachineType.RARE_EARTH_EXTRACTOR, Ic2Items.RARE_EARTH_EXTRACTOR, guiHelper)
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
	}

	@Override
	public void registerRecipeCatalysts(final IRecipeCatalystRegistration registration) {
		registration.addCraftingStation(SewingTableRecipeCategory.RECIPE_TYPE, ModItems.SEWING_TABLE);
		registration.addCraftingStation(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Items.MACERATOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Items.ROTARY_MACERATOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.MACERATOR_TYPE, Ic2Items.COLOSSAL_MACERATOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.EXTRACTOR_TYPE, Ic2Items.EXTRACTOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.EXTRACTOR_TYPE, Ic2Items.CENTRIFUGAL_EXTRACTOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.EXTRACTOR_TYPE, Ic2Items.COLOSSAL_EXTRACTOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.COMPRESSOR_TYPE, Ic2Items.COMPRESSOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.COMPRESSOR_TYPE, Ic2Items.SINGULARITY_COMPRESSOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.COMPRESSOR_TYPE, Ic2Items.COLOSSAL_COMPRESSOR);
		registration.addCraftingStation(Ic2MachineRecipeCategory.SAWMILL_TYPE, Ic2Items.SAWMILL);
		registration.addCraftingStation(Ic2MachineRecipeCategory.RARE_EARTH_TYPE, Ic2Items.RARE_EARTH_EXTRACTOR);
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
