package com.felgyle.ir.mixin;

import com.felgyle.ir.trident.LoyalDropsHandler;
import com.felgyle.ir.trident.LoyalItemEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Converts freshly spawned death-drop ItemEntities into LoyalItemEntities when a Loyalty kill is dropping loot.
 */
@Mixin(ServerLevel.class)
abstract class ServerLevelLoyalDropMixin {
	@ModifyVariable(method = "addFreshEntity", at = @At("HEAD"), argsOnly = true)
	private Entity ir$convertLoyalItemDrop(final Entity entity) {
		if (entity instanceof ItemEntity itemEntity && !(entity instanceof LoyalItemEntity)) {
			LoyalDropsHandler.Capture capture = LoyalDropsHandler.activeCapture();
			if (capture != null && capture.level() == (Object) this) {
				return new LoyalItemEntity(itemEntity, capture.owner(), capture.loyaltyLevel());
			}
		}
		return entity;
	}
}
