package com.felgyle.ir.ic2;

import com.felgyle.ir.ic2.recipe.Ic2Recipes;

/**
 * Entry point for Industrial Craft 2 Classic integration inside Industrial ReNew.
 */
public final class Ic2ClassicIntegration {
	private Ic2ClassicIntegration() {
	}

	public static void initialize() {
		Ic2Sounds.initialize();
		Ic2Blocks.initialize();
		Ic2BlockEntities.initialize();
		Ic2Menus.initialize();
		Ic2Items.initialize();
		Ic2Recipes.initialize();
	}
}
