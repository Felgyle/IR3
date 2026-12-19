package com.okoro4ok.ir.client.sign;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * Draws the rubber sign and hanging sign edit-screen backgrounds directly from the 64x32 sign textures
 * without requiring vanilla-namespaced GUI textures or modifying artist PNG files.
 */
public final class RubberSignEditRenderer {
	private static final Identifier RUBBER_SIGN_TEX = IndustrialReNew.id("textures/block/rubber_sign.png");
	private static final Identifier RUBBER_HANGING_SIGN_TEX = IndustrialReNew.id("textures/block/rubber_hanging_sign.png");

	private RubberSignEditRenderer() {
	}

	public static boolean isRubberWood(final WoodType woodType) {
		return woodType == ModBlocks.RUBBER_WOOD_TYPE;
	}

	public static void renderSignBackground(final GuiGraphicsExtractor graphics, final int displayedHeight) {
		graphics.pose().translate(0.0F, 27.0F);
		graphics.pose().scale(3.9F, 3.9F);
		// Board front face in 64x32 entity texture: (2..26, 2..14) = 24x12
		graphics.blit(RenderPipelines.GUI_TEXTURED, RUBBER_SIGN_TEX, -12, -13, 2.0F, 2.0F, 24, 12, 64, 32);
		// Standing sign post in 64x32 entity texture: (2..4, 16..30) = 2x14
		if (displayedHeight > 12) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, RUBBER_SIGN_TEX, -1, -1, 2.0F, 16.0F, 2, 14, 64, 32);
		}
	}

	public static void renderHangingSignBackground(final GuiGraphicsExtractor graphics) {
		graphics.pose().translate(0.0F, -13.0F);
		graphics.pose().scale(4.5F, 4.5F);
		// V-chains in 64x32 texture: (14..28, 6..12) = 14x6; board front: (2..16, 14..24) = 14x10
		graphics.blit(RenderPipelines.GUI_TEXTURED, RUBBER_HANGING_SIGN_TEX, -7, -8, 14.0F, 6.0F, 14, 6, 64, 32);
		graphics.blit(RenderPipelines.GUI_TEXTURED, RUBBER_HANGING_SIGN_TEX, -7, -2, 2.0F, 14.0F, 14, 10, 64, 32);
	}
}
