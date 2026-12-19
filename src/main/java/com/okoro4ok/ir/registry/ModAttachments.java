package com.okoro4ok.ir.registry;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.cosmetic.CosmeticEquipmentData;
import com.okoro4ok.ir.cosmetic.CosmeticSlotType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Registers Fabric Data Attachments for player cosmetic equipment with persistence,
 * automatic multiplayer syncing, and death/respawn handling.
 */
public final class ModAttachments {
	public static final AttachmentType<CosmeticEquipmentData> COSMETIC_EQUIPMENT = AttachmentRegistry.create(
		IndustrialReNew.id("cosmetic_equipment"),
		builder -> builder
			.initializer(() -> CosmeticEquipmentData.EMPTY)
			.persistent(CosmeticEquipmentData.CODEC)
			.syncWith(CosmeticEquipmentData.STREAM_CODEC, AttachmentSyncPredicate.all())
	);

	private ModAttachments() {
	}

	public static CosmeticEquipmentData getCosmeticEquipment(final Player player) {
		CosmeticEquipmentData data = player.getAttached(COSMETIC_EQUIPMENT);
		return data != null ? data : CosmeticEquipmentData.EMPTY;
	}

	public static void setCosmeticEquipment(final Player player, final CosmeticEquipmentData data) {
		player.setAttached(COSMETIC_EQUIPMENT, data);
	}

	public static void initialize() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (!(entity instanceof ServerPlayer player) || player.isSpectator()) {
				return;
			}
			if (player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
				return;
			}
			CosmeticEquipmentData data = getCosmeticEquipment(player);
			if (data.isEmpty()) {
				return;
			}
			for (CosmeticSlotType slotType : CosmeticSlotType.values()) {
				ItemStack stack = data.get(slotType);
				if (!stack.isEmpty() && !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
					ItemEntity drop = player.createItemStackToDrop(stack.copy(), true, false);
					if (drop != null) {
						player.level().addFreshEntity(drop);
					}
				}
			}
			setCosmeticEquipment(player, CosmeticEquipmentData.EMPTY);
		});

		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
			if (alive || newPlayer.level().getGameRules().get(GameRules.KEEP_INVENTORY) || oldPlayer.isSpectator()) {
				CosmeticEquipmentData data = getCosmeticEquipment(oldPlayer);
				if (!data.isEmpty()) {
					setCosmeticEquipment(newPlayer, data);
				}
			}
		});
	}
}
