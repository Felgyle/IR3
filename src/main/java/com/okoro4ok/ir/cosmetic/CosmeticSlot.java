package com.okoro4ok.ir.cosmetic;

import java.util.function.Predicate;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Inventory slot for a specific cosmetic accessory type (glasses, mask, hat, or ears).
 * On the server it is always active; on the client its visibility follows the expanded inventory panel state.
 */
public final class CosmeticSlot extends Slot {
	private static Predicate<CosmeticSlotType> clientActivePredicate = type -> false;

	private final Player owner;
	private final CosmeticSlotType slotType;

	public CosmeticSlot(final Container container, final Player owner, final CosmeticSlotType slotType) {
		super(container, slotType.containerIndex(), slotType.slotX(), slotType.slotY());
		this.owner = owner;
		this.slotType = slotType;
	}

	public static void setClientActivePredicate(final Predicate<CosmeticSlotType> predicate) {
		clientActivePredicate = predicate;
	}

	public CosmeticSlotType slotType() {
		return this.slotType;
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean mayPlace(final ItemStack stack) {
		return this.slotType.matches(stack);
	}

	@Override
	public boolean isActive() {
		if (this.owner.level().isClientSide()) {
			return clientActivePredicate.test(this.slotType);
		}
		return true;
	}

	@Override
	public void setByPlayer(final ItemStack newStack, final ItemStack previous) {
		super.setByPlayer(newStack, previous);
		if (!this.owner.level().isClientSide() && !newStack.isEmpty() && !ItemStack.isSameItemSameComponents(newStack, previous)) {
			this.owner.level().playSound(
				null,
				this.owner.getX(),
				this.owner.getY(),
				this.owner.getZ(),
				SoundEvents.ARMOR_EQUIP_GENERIC.value(),
				SoundSource.PLAYERS,
				1.0F,
				1.0F
			);
		}
	}
}
