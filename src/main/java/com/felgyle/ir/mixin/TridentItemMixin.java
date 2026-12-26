package com.felgyle.ir.mixin;

import com.felgyle.ir.registry.ModAttachments;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Records the exact inventory slot (0-8 hotbar or 40 offhand) a Trident was thrown from
 * so Better Tridents returns it to the exact slot.
 */
@Mixin(TridentItem.class)
abstract class TridentItemMixin extends Item {
	protected TridentItemMixin(final Properties properties) {
		super(properties);
	}

	@ModifyVariable(method = "releaseUsing", at = @At("STORE"), ordinal = 0)
	private ThrownTrident ir$recordTridentThrowSlot(
		final ThrownTrident trident,
		final ItemStack itemStack,
		final Level level,
		final LivingEntity entity
	) {
		if (entity instanceof Player player && entity.getUseItem() == itemStack) {
			if (entity.getUsedItemHand() == InteractionHand.OFF_HAND) {
				trident.setAttached(ModAttachments.TRIDENT_SLOT, 40);
			} else {
				trident.setAttached(ModAttachments.TRIDENT_SLOT, player.getInventory().getSelectedSlot());
			}
		}
		return trident;
	}
}
