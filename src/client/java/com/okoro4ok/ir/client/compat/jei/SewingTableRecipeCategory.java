package com.okoro4ok.ir.client.compat.jei;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.registry.ModItems;
import com.okoro4ok.ir.world.inventory.SewingTableMenu;
import com.okoro4ok.ir.world.level.block.entity.SewingTableRecipes;
import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/**
 * JEI recipe category displaying shaped 3x3 tailoring recipes for the Sewing Table.
 */
public final class SewingTableRecipeCategory extends AbstractRecipeCategory<SewingTableRecipes.Recipe> {
	public static final IRecipeType<SewingTableRecipes.Recipe> RECIPE_TYPE = IRecipeType.create(
		IndustrialReNew.id("sewing"),
		SewingTableRecipes.Recipe.class
	);

	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/container/sewing_table.png");
	private static final int CROP_U = 15;
	private static final int CROP_V = 10;
	private static final int CATEGORY_WIDTH = 150;
	private static final int CATEGORY_HEIGHT = 76;

	private static final int GRID_X = SewingTableMenu.GRID_ORIGIN_X - CROP_U;
	private static final int GRID_Y = SewingTableMenu.GRID_ORIGIN_Y - CROP_V;
	private static final int OUTPUT_X = SewingTableMenu.OUTPUT_SLOT_X - CROP_U;
	private static final int OUTPUT_Y = SewingTableMenu.OUTPUT_SLOT_Y - CROP_V;
	private static final int PROGRESS_X = 95 - CROP_U;
	private static final int PROGRESS_Y = 62 - CROP_V;
	private static final int SPOOL_W = 15;
	private static final int SPOOL_H = 19;
	private static final int NEEDLE_OFFSET_X = 17;
	private static final int NEEDLE_W = 22;

	private final IDrawableStatic background;
	private final IDrawableStatic spoolDrawable;
	private final IDrawableStatic needleDrawable;
	private final ITickTimer progressTimer;

	public SewingTableRecipeCategory(final IGuiHelper guiHelper) {
		super(
			RECIPE_TYPE,
			Component.translatable("container.ir.sewing_table"),
			guiHelper.createDrawableItemLike(ModItems.SEWING_TABLE),
			CATEGORY_WIDTH,
			CATEGORY_HEIGHT
		);
		this.background = guiHelper.drawableBuilder(TEXTURE, CROP_U, CROP_V, CATEGORY_WIDTH, CATEGORY_HEIGHT)
			.setTextureSize(256, 256)
			.build();
		this.spoolDrawable = guiHelper.drawableBuilder(TEXTURE, 179, 7, SPOOL_W, SPOOL_H)
			.setTextureSize(256, 256)
			.build();
		this.needleDrawable = guiHelper.drawableBuilder(TEXTURE, 196, 7, NEEDLE_W, SPOOL_H)
			.setTextureSize(256, 256)
			.build();
		this.progressTimer = guiHelper.createTickTimer(
			SewingTableRecipes.DEFAULT_SEW_TIME,
			SewingTableRecipes.DEFAULT_SEW_TIME,
			false
		);
	}

	@Override
	public void setRecipe(
		final IRecipeLayoutBuilder builder,
		final SewingTableRecipes.Recipe recipe,
		final IFocusGroup focuses
	) {
		for (int y = 0; y < recipe.height(); y++) {
			for (int x = 0; x < recipe.width(); x++) {
				Item ingredient = recipe.at(x, y);
				if (ingredient != null) {
					builder.addInputSlot(GRID_X + x * 18, GRID_Y + y * 18).add(ingredient);
				}
			}
		}
		builder.addOutputSlot(OUTPUT_X, OUTPUT_Y).add(recipe.createResult());
	}

	@Override
	public void draw(
		final SewingTableRecipes.Recipe recipe,
		final IRecipeSlotsView recipeSlotsView,
		final GuiGraphicsExtractor guiGraphics,
		final double mouseX,
		final double mouseY
	) {
		this.background.draw(guiGraphics);
		int value = this.progressTimer.getValue();
		int max = Math.max(1, this.progressTimer.getMaxValue());
		int half = max / 2;
		float spoolRatio = Math.min(1.0F, (float) value / (float) Math.max(1, half));
		int spoolFillHeight = Math.round((float) SPOOL_H * spoolRatio);
		if (spoolFillHeight > 0) {
			this.spoolDrawable.draw(guiGraphics, PROGRESS_X, PROGRESS_Y, SPOOL_H - spoolFillHeight, 0, 0, 0);
		}
		if (value > half) {
			float needleRatio = Math.min(1.0F, (float) (value - half) / (float) Math.max(1, max - half));
			int needleFillWidth = Math.round((float) NEEDLE_W * needleRatio);
			if (needleFillWidth > 0) {
				this.needleDrawable.draw(guiGraphics, PROGRESS_X + NEEDLE_OFFSET_X, PROGRESS_Y, 0, 0, 0, NEEDLE_W - needleFillWidth);
			}
		}
	}

	@Override
	public Identifier getIdentifier(final SewingTableRecipes.Recipe recipe) {
		return IndustrialReNew.id("sewing/" + BuiltInRegistries.ITEM.getKey(recipe.resultItem()).getPath());
	}
}
