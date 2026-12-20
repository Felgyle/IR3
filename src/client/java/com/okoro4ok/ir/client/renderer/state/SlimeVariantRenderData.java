package com.okoro4ok.ir.client.renderer.state;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.world.entity.SlimeVariantHelper;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;

/**
 * Shared RenderStateDataKeys and texture table carrying a Slime's synced Sludgy Slime variant (0..29),
 * TNT-loaded state, and fuse countdown into SlimeRenderer and SlimeOuterLayer.
 */
public final class SlimeVariantRenderData {
	public static final RenderStateDataKey<Integer> KEY = RenderStateDataKey.create(() -> "ir:slime_variant");
	public static final RenderStateDataKey<Boolean> HAS_TNT_KEY = RenderStateDataKey.create(() -> "ir:slime_has_tnt");
	public static final RenderStateDataKey<Integer> TNT_FUSE_KEY = RenderStateDataKey.create(() -> "ir:slime_tnt_fuse");

	private static final Identifier TNT_CORE_TEXTURE = IndustrialReNew.id("textures/entity/slime/tnt_slime_core.png");
	private static final Identifier[] TEXTURES = createTextures();

	private SlimeVariantRenderData() {
	}

	private static Identifier[] createTextures() {
		Identifier[] textures = new Identifier[SlimeVariantHelper.VARIANT_COUNT];
		for (int i = 0; i < textures.length; i++) {
			textures[i] = IndustrialReNew.id("textures/entity/slime/slime_" + i + ".png");
		}
		return textures;
	}

	/**
	 * Outer translucent gelatin / opaque shell texture (always the slime's own Sludgy Slime variant).
	 */
	public static Identifier getTextureOrDefault(final SlimeRenderState state, final Identifier fallback) {
		Integer variant = state.getData(KEY);
		if (variant != null && variant >= 0 && variant < TEXTURES.length) {
			return TEXTURES[variant];
		}
		return fallback;
	}

	/**
	 * Inner cube texture: if this slime is TNT-loaded AND has a transparent outer layer,
	 * renders the 3D TNT block inside the transparent slime!
	 */
	public static Identifier getInnerTextureOrDefault(final SlimeRenderState state, final Identifier fallback) {
		Integer variant = state.getData(KEY);
		Boolean hasTnt = state.getData(HAS_TNT_KEY);
		int v = variant != null ? variant : 0;
		if (Boolean.TRUE.equals(hasTnt) && SlimeVariantHelper.isTransparent(v)) {
			return TNT_CORE_TEXTURE;
		}
		return getTextureOrDefault(state, fallback);
	}
}
