package com.okoro4ok.ir.client.cosmetic;

import com.okoro4ok.ir.cosmetic.CosmeticEquipmentData;
import com.okoro4ok.ir.registry.ModAttachments;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Per-frame extracted render states for a player's equipped glasses, mask, hat, and ears,
 * stored on {@link AvatarRenderState} via Fabric's {@link RenderStateDataKey}.
 */
public final class CosmeticHeadRenderData {
	public static final RenderStateDataKey<CosmeticHeadRenderData> KEY = RenderStateDataKey.create(() -> "ir:cosmetic_head");

	public final ItemStackRenderState glasses = new ItemStackRenderState();
	public final ItemStackRenderState mask = new ItemStackRenderState();
	public final ItemStackRenderState hat = new ItemStackRenderState();
	public final ItemStackRenderState ears = new ItemStackRenderState();

	public void clear() {
		this.glasses.clear();
		this.mask.clear();
		this.hat.clear();
		this.ears.clear();
	}

	public boolean isEmpty() {
		return this.glasses.isEmpty() && this.mask.isEmpty() && this.hat.isEmpty() && this.ears.isEmpty();
	}

	public static void extract(final Avatar entity, final AvatarRenderState state, final ItemModelResolver itemModelResolver) {
		CosmeticHeadRenderData renderData = state.getData(KEY);
		if (renderData == null) {
			renderData = new CosmeticHeadRenderData();
			state.setData(KEY, renderData);
		}
		renderData.clear();

		if (!(entity instanceof Player player)) {
			return;
		}
		CosmeticEquipmentData equipment = ModAttachments.getCosmeticEquipment(player);
		if (equipment.isEmpty()) {
			return;
		}

		if (!equipment.glasses().isEmpty()) {
			itemModelResolver.updateForLiving(renderData.glasses, equipment.glasses(), ItemDisplayContext.HEAD, player);
		}
		if (!equipment.mask().isEmpty()) {
			itemModelResolver.updateForLiving(renderData.mask, equipment.mask(), ItemDisplayContext.HEAD, player);
		}
		if (!equipment.ears().isEmpty()) {
			itemModelResolver.updateForLiving(renderData.ears, equipment.ears(), ItemDisplayContext.HEAD, player);
		}
		if (!equipment.hat().isEmpty()) {
			itemModelResolver.updateForLiving(renderData.hat, equipment.hat(), ItemDisplayContext.HEAD, player);
			// Wearing a hat in the cosmetic hat slot hides the vanilla helmet / head item visually while keeping its stats.
			state.headEquipment = ItemStack.EMPTY;
			state.headItem.clear();
			state.wornHeadType = null;
			state.wornHeadProfile = null;
		}
	}
}
