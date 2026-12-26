package com.felgyle.ir.client.compat.jei;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
import com.felgyle.ir.ic2.recipe.Ic2Recipes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * JEI recipe category displaying all IC2 Classic dual-input machine recipes:
 * Alloy Smelter, Canning Machine, Ore Washer, Refinery, and Wood Gasificator.
 */
public final class Ic2DualRecipeCategory extends AbstractRecipeCategory<Ic2Recipes.DualRecipe> {
	public static final IRecipeType<Ic2Recipes.DualRecipe> ALLOY_SMELTER_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_alloy_smelter"), Ic2Recipes.DualRecipe.class);
	public static final IRecipeType<Ic2Recipes.DualRecipe> CANNER_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_canner"), Ic2Recipes.DualRecipe.class);
	public static final IRecipeType<Ic2Recipes.DualRecipe> ORE_WASHER_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_ore_washer"), Ic2Recipes.DualRecipe.class);
	public static final IRecipeType<Ic2Recipes.DualRecipe> REFINERY_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_refinery"), Ic2Recipes.DualRecipe.class);
	public static final IRecipeType<Ic2Recipes.DualRecipe> WOOD_GASIFICATOR_TYPE =
		IRecipeType.create(IndustrialReNew.id("ic2_wood_gasificator"), Ic2Recipes.DualRecipe.class);

	public Ic2DualRecipeCategory(
		final IRecipeType<Ic2Recipes.DualRecipe> recipeType,
		final Ic2MachineType machineType,
		final Item iconItem,
		final IGuiHelper guiHelper
	) {
		super(
			recipeType,
			Component.translatable("block.ir." + machineType.id()),
			guiHelper.createDrawableItemStack(new ItemStack(iconItem)),
			116,
			36
		);
	}

	@Override
	public void setRecipe(
		final IRecipeLayoutBuilder builder,
		final Ic2Recipes.DualRecipe recipe,
		final IFocusGroup focuses
	) {
		builder.addInputSlot(6, 10).add(new ItemStack(recipe.inputA(), recipe.countA()));
		builder.addInputSlot(28, 10).add(new ItemStack(recipe.inputB(), recipe.countB()));
		builder.addOutputSlot(74, 10).add(recipe.createOutput1());
		ItemStack out2 = recipe.createOutput2();
		if (!out2.isEmpty()) {
			builder.addOutputSlot(94, 10).add(out2);
		}
	}

	@Override
	public void draw(
		final Ic2Recipes.DualRecipe recipe,
		final IRecipeSlotsView recipeSlotsView,
		final GuiGraphicsExtractor graphics,
		final double mouseX,
		final double mouseY
	) {
		// Clean steel card with recessed slots and animated green progress bar
		graphics.fill(0, 0, 116, 36, 0xFFC6C6C6);
		graphics.fill(0, 0, 116, 1, 0xFFFFFFFF);
		graphics.fill(0, 0, 1, 36, 0xFFFFFFFF);
		graphics.fill(0, 35, 116, 36, 0xFF555555);
		graphics.fill(115, 0, 116, 36, 0xFF555555);
		drawSlot(graphics, 5, 9);
		drawSlot(graphics, 27, 9);
		drawSlot(graphics, 73, 9);
		if (!recipe.createOutput2().isEmpty()) {
			drawSlot(graphics, 93, 9);
		}
		graphics.fill(49, 13, 69, 23, 0xFF373737);
		graphics.fill(50, 14, 68, 22, 0xFF555555);
		int animW = (int) ((System.currentTimeMillis() / 110L) % 19L);
		if (animW > 0) {
			graphics.fill(50, 14, 50 + animW, 22, 0xFF55DD55);
		}
	}

	private static void drawSlot(final GuiGraphicsExtractor g, final int x, final int y) {
		g.fill(x, y, x + 18, y + 18, 0xFF373737);
		g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
		g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
	}
}
