package com.okoro4ok.ir.client.renderer.state;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/**
 * Shared RenderStateDataKey carrying a Slime's synced color variant index (0..47) into SlimeRenderer.
 */
public final class SlimeVariantRenderData {
	public static final RenderStateDataKey<Integer> KEY = RenderStateDataKey.create(() -> "ir:slime_variant");

	private SlimeVariantRenderData() {
	}
}
