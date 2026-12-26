package com.felgyle.ir.mixin;

import com.felgyle.ir.trident.TridentSlotHandler;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Better Tridents:
 * 1) Loyalty tridents return to their owner when falling into the void instead of being destroyed.
 * 2) Returning tridents return directly to the exact inventory slot they were thrown from.
 */
@Mixin(ThrownTrident.class)
abstract class ThrownTridentMixin extends AbstractArrow {
	@Shadow
	@Final
	private static EntityDataAccessor<Byte> ID_LOYALTY;

	protected ThrownTridentMixin(final EntityType<? extends AbstractArrow> entityType, final Level level) {
		super(entityType, level);
	}

	@Shadow
	private boolean isAcceptibleReturnOwner() {
		throw new AssertionError();
	}

	@Override
	protected void onBelowWorld() {
		if (this.entityData.get(ID_LOYALTY) > 0 && this.isAcceptibleReturnOwner() && this.getOwner() instanceof Player player) {
			this.setNoPhysics(true);
			this.playerTouch(player);
		} else {
			super.onBelowWorld();
		}
	}

	@Inject(method = "tryPickup", at = @At("HEAD"), cancellable = true)
	protected void ir$returnTridentToOriginalSlot(final Player player, final CallbackInfoReturnable<Boolean> cir) {
		ThrownTrident self = (ThrownTrident) (Object) this;
		boolean addedToInventory;
		if (this.pickup == Pickup.ALLOWED) {
			addedToInventory = TridentSlotHandler.addItemToInventory(self, player, this.getPickupItem());
		} else {
			addedToInventory = super.tryPickup(player);
		}

		if (!addedToInventory) {
			addedToInventory = this.isNoPhysics()
				&& this.ownedBy(player)
				&& TridentSlotHandler.addItemToInventory(self, player, this.getPickupItem());
		}

		cir.setReturnValue(addedToInventory);
	}
}
