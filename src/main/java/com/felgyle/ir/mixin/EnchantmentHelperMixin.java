package com.felgyle.ir.mixin;

import com.felgyle.ir.holddrop.mc.LootSource;
import com.felgyle.ir.holddrop.mc.Throwing;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hold Drop to Throw KKP: applies Looting from a thrown weapon when rolling death loot.
 */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
	@Inject(method = "getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I", at = @At("RETURN"), cancellable = true)
	private static void ir$holdDropThrownLooting(
		final Holder<Enchantment> enchantment,
		final LivingEntity entity,
		final CallbackInfoReturnable<Integer> cir
	) {
		DamageSource source = LootSource.current();
		if (source != null && source.getEntity() == entity && enchantment.is(Enchantments.LOOTING)) {
			int level = Throwing.lootingLevel(source);
			if (level >= 0) {
				cir.setReturnValue(level);
			}
		}
	}
}
