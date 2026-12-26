package com.felgyle.ir.client.compat.jei;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
import com.felgyle.ir.ic2.recipe.Ic2Recipes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * JEI recipe category displaying IC2 Classic Macerator, Extractor, and Compressor recipes.
 */
public final class Ic2MachineRecipeCategory extends AbstractRecipeCategory<Ic2Recipes.MachineRecipe> {
	public static final IRecipeType<Ic2Recipes.MachineRecipe> MACERATOR_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_macerator"), Ic2Recipes.MachineRecipe.class);
	public static final IRecipeType<Ic2Recipes.MachineRecipe> EXTRACTOR_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_extractor"), Ic2Recipes.MachineRecipe.class);
	public static final IRecipeType<Ic2Recipes.MachineRecipe> COMPRESSOR_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_compressor"), Ic2Recipes.MachineRecipe.class);
	public static final IRecipeType<Ic2Recipes.MachineRecipe> SAWMILL_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_sawmill"), Ic2Recipes.MachineRecipe.class);
	public static final IRecipeType<Ic2Recipes.MachineRecipe> RARE_EARTH_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_rare_earth"), Ic2Recipes.MachineRecipe.class);

	private final Ic2MachineType machineType;
	private final IDrawable background;

	public Ic2MachineRecipeCategory(
		final IRecipeType<Ic2Recipes.MachineRecipe> recipeType,
		final Ic2MachineType machineType,
		final Item iconItem,
		final IGuiHelper guiHelper
	) {
		super(
			recipeType,
			Component.translatable("block.ir." + machineType.id()),
			guiHelper.createDrawableItemStack(new ItemStack(iconItem)),
			96,
			46
		);
		this.machineType = machineType;
		this.background = guiHelper.createDrawable(machineType.guiTexture(), 48, 12, 96, 46);
	}

	@Override
	public void setRecipe(
		final IRecipeLayoutBuilder builder,
		final Ic2Recipes.MachineRecipe recipe,
		final IFocusGroup focuses
	) {
		builder.addInputSlot(8, 5).add(recipe.createInputStack());
		builder.addOutputSlot(68, 23).add(recipe.createOutputStack());
	}

	@Override
	public void draw(
		final Ic2Recipes.MachineRecipe recipe,
		final IRecipeSlotsView recipeSlotsView,
		final GuiGraphicsExtractor graphics,
		final double mouseX,
		final double mouseY
	) {
		this.background.draw(graphics, 0, 0);
		graphics.blit(RenderPipelines.GUI_TEXTURED, this.machineType.guiTexture(), 8, 24, 176.0F, 0.0F, 14, 14, 256, 256);
		int animW = (int) ((System.currentTimeMillis() / 120L) % 25L);
		if (animW > 0) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, this.machineType.guiTexture(), 31, 22, 176.0F, 14.0F, animW, 17, 256, 256);
		}
	}
}
