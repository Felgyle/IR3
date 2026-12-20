package com.okoro4ok.ir.client.renderer.state;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.registry.ModAttachments;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;

/**
 * Shared RenderStateDataKey and texture table carrying a Slime's synced color variant index (0..47)
 * into both SlimeRenderer (inner core) and SlimeOuterLayer (outer translucent gel).
 */
public final class SlimeVariantRenderData {
	public static final RenderStateDataKey<Integer> KEY = RenderStateDataKey.create(() -> "ir:slime_variant");
	private static final Identifier[] TEXTURES = createTextures();

	private SlimeVariantRenderData() {
	}

	private static Identifier[] createTextures() {
		Identifier[] textures = new Identifier[ModAttachments.SLIME_VARIANT_COUNT];
		for (int i = 0; i < textures.length; i++) {
			textures[i] = IndustrialReNew.id("textures/entity/slime/slime_" + i + ".png");
		}
		return textures;
	}

	public static Identifier getTextureOrDefault(final SlimeRenderState state, final Identifier fallback) {
		Integer variant = state.getData(KEY);
		if (variant != null && variant >= 0 && variant < TEXTURES.length) {
			return TEXTURES[variant];
		}
		return fallback;
	}
}
