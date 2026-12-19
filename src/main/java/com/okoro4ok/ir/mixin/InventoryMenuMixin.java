package com.okoro4ok.ir.mixin;

import com.okoro4ok.ir.cosmetic.CosmeticInventoryHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractCraftingMenu {
	protected InventoryMenuMixin(final MenuType<?> menuType, final int containerId, final int width, final int height) {
		super(menuType, containerId, width, height);
	}

	// Why: Fabric API has no event to append custom equipment slots to the player's Survival InventoryMenu.
	// Fallback: switch to a dedicated Fabric inventory slot API if introduced in a future version.
	@Inject(method = "<init>", at = @At("TAIL"))
	private void ir$addCosmeticEquipmentSlots(
		final Inventory inventory,
		final boolean active,
		final Player owner,
		final CallbackInfo ci
	) {
		CosmeticInventoryHelper.appendCosmeticSlots(owner, this::addSlot);
	}

	// Why: Route Shift-click to/from the appended cosmetic slots (glasses, hat, mask, ears).
	// Fallback: remove if custom slots move to a separate container menu.
	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void ir$quickMoveCosmeticSlots(
		final Player player,
		final int slotIndex,
		final CallbackInfoReturnable<ItemStack> cir
	) {
		ItemStack handled = CosmeticInventoryHelper.tryQuickMove(
			(InventoryMenu) (Object) this,
			player,
			slotIndex,
			this::moveItemStackTo
		);
		if (handled != null) {
			cir.setReturnValue(handled);
		}
	}
}
