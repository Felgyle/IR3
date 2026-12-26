package com.felgyle.ir.registry;

import com.mojang.serialization.Codec;
import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.cosmetic.CosmeticEquipmentData;
import com.felgyle.ir.cosmetic.CosmeticSlotType;
import com.felgyle.ir.world.entity.SlimeVariantHelper;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Registers Fabric Data Attachments for player cosmetic equipment with persistence,
 * automatic multiplayer syncing, and death/respawn handling.
 */
public final class ModAttachments {
	public static final int SLIME_VARIANT_COUNT = SlimeVariantHelper.VARIANT_COUNT;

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

	public static final AttachmentType<Boolean> SLIME_HAS_TNT = AttachmentRegistry.create(
		IndustrialReNew.id("slime_has_tnt"),
		builder -> builder
			.initializer(() -> false)
			.persistent(Codec.BOOL)
			.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
	);

	public static final AttachmentType<Integer> SLIME_TNT_FUSE = AttachmentRegistry.create(
		IndustrialReNew.id("slime_tnt_fuse"),
		builder -> builder
			.initializer(() -> -1)
			.persistent(Codec.INT)
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
	);

	public static final AttachmentType<Integer> TRIDENT_SLOT = AttachmentRegistry.create(
		IndustrialReNew.id("trident_slot"),
		builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT)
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

	public static boolean getSlimeHasTnt(final Slime slime) {
		Boolean v = slime.getAttached(SLIME_HAS_TNT);
		return v != null && v;
	}

	public static void setSlimeHasTnt(final Slime slime, final boolean hasTnt) {
		slime.setAttached(SLIME_HAS_TNT, hasTnt);
	}

	public static int getSlimeTntFuse(final Slime slime) {
		Integer v = slime.getAttached(SLIME_TNT_FUSE);
		return v != null ? v : -1;
	}

	public static void setSlimeTntFuse(final Slime slime, final int fuse) {
		slime.setAttached(SLIME_TNT_FUSE, fuse);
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
			if (entity.getClass() == Slime.class && entity.level() instanceof ServerLevel serverLevel) {
				SlimeVariantHelper.dropBonusLoot(serverLevel, (Slime) entity);
				return;
			}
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

		// Assign a Sludgy Slime variant (0..29) to every spawning vanilla Slime (inheriting parent variant on split!)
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
					int chosen = inherited >= 0 ? inherited : SlimeVariantHelper.pickSpawnVariant(world, slime);
					setSlimeVariant(slime, chosen);
				}
			}
		});

		// Right-click any Slime with TNT to put TNT inside (+ red "TNT" name), or Flint & Steel to ignite & explode!
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (entity.getClass() != Slime.class || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			Slime slime = (Slime) entity;
			ItemStack held = player.getItemInHand(hand);
			if (held.is(Items.TNT) && !getSlimeHasTnt(slime)) {
				if (!world.isClientSide()) {
					SlimeVariantHelper.embedTnt(slime);
					if (!player.isCreative()) {
						held.shrink(1);
					}
				}
				return InteractionResult.SUCCESS;
			}
			if (held.is(Items.FLINT_AND_STEEL) && getSlimeHasTnt(slime) && getSlimeTntFuse(slime) < 0) {
				if (!world.isClientSide()) {
					SlimeVariantHelper.igniteTnt(slime);
					if (!player.isCreative()) {
						EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
						held.hurtAndBreak(1, player, slot);
					}
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}
}
