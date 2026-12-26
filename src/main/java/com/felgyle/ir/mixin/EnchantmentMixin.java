package com.felgyle.ir.mixin;

import com.felgyle.ir.holddrop.mc.AnvilWeapons;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hold Drop to Throw KKP: allows Loyalty and Channeling enchantment checks to accept weapons.
 */
@Mixin(Enchantment.class)
abstract class EnchantmentMixin {
	@Inject(method = "canEnchant(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
	private void ir$holdDropCanEnchant(final ItemStack stack, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && AnvilWeapons.allows((Enchantment) (Object) this, stack)) {
			cir.setReturnValue(true);
		}
	}
}
