package com.okoro4ok.ir.registry;

import com.mojang.serialization.Codec;
import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.cosmetic.CosmeticEquipmentData;
import com.okoro4ok.ir.cosmetic.CosmeticSlotType;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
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
	public static final int SLIME_VARIANT_COUNT = 48;

	public static final AttachmentType<CosmeticEquipmentData> COSMETIC_EQUIPMENT = AttachmentRegistry.create(
		IndustrialReNew.id("cosmetic_equipment"),
		builder -> builder
			.initializer(() -> CosmeticEquipmentData.EMPTY)
			.persistent(CosmeticEquipmentData.CODEC)
			.syncWith(CosmeticEquipmentData.STREAM_CODEC, AttachmentSyncPredicate.all())
	);

	public static final AttachmentType<Integer> SLIME_VARIANT = AttachmentRegistry.create(
		IndustrialReNew.id("slime_variant"),
		builder -> builder
			.initializer(() -> -1)
			.persistent(Codec.INT)
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
	);

	private ModAttachments() {
	}

	public static int getSlimeVariant(final Slime slime) {
		Integer v = slime.getAttached(SLIME_VARIANT);
		return v != null ? v : -1;
	}

	public static void setSlimeVariant(final Slime slime, final int variant) {
		slime.setAttached(SLIME_VARIANT, variant);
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

		// Assign a random color variant (0..47) to every spawning vanilla Slime (inheriting parent color on split!)
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity.getClass() == Slime.class) {
				Slime slime = (Slime) entity;
				int existing = getSlimeVariant(slime);
				if (existing < 0 || existing >= SLIME_VARIANT_COUNT) {
					int inherited = -1;
					List<Slime> nearby = world.getEntitiesOfClass(
						Slime.class,
						slime.getBoundingBox().inflate(2.5D),
						other -> other != slime && other.getClass() == Slime.class && (other.isDeadOrDying() || other.isRemoved())
					);
					for (Slime parent : nearby) {
						int pv = getSlimeVariant(parent);
						if (pv >= 0 && pv < SLIME_VARIANT_COUNT) {
							inherited = pv;
							break;
						}
					}
					int chosen = inherited >= 0 ? inherited : slime.getRandom().nextInt(SLIME_VARIANT_COUNT);
					setSlimeVariant(slime, chosen);
				}
			}
		});
	}
}
