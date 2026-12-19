package com.okoro4ok.ir.world.item;

import com.okoro4ok.ir.cosmetic.CosmeticEquipmentData;
import com.okoro4ok.ir.cosmetic.CosmeticSlotType;
import com.okoro4ok.ir.registry.ModAttachments;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Wearable cosmetic item (glasses, mask, hat, or ears) that equips directly into its matching cosmetic slot on right-click.
 */
public class CosmeticAccessoryItem extends Item {
	public CosmeticAccessoryItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		CosmeticSlotType targetSlot = CosmeticSlotType.forStack(held);
		if (targetSlot == null) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			CosmeticEquipmentData current = ModAttachments.getCosmeticEquipment(player);
			ItemStack previous = current.get(targetSlot).copy();
			ItemStack toEquip = held.copyWithCount(1);
			ModAttachments.setCosmeticEquipment(player, current.with(targetSlot, toEquip));

			if (player.hasInfiniteMaterials()) {
				// In creative mode keep the held stack intact so testing hats is effortless.
			} else if (held.getCount() == 1) {
				player.setItemInHand(hand, previous);
			} else {
				held.shrink(1);
				if (!previous.isEmpty() && !player.getInventory().add(previous)) {
					var drop = player.createItemStackToDrop(previous, false, false);
					if (drop != null) {
						level.addFreshEntity(drop);
					}
				}
			}
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}
}
