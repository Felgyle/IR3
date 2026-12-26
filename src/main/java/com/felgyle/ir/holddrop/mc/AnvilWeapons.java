package com.felgyle.ir.holddrop.mc;

import com.felgyle.ir.holddrop.View;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public final class AnvilWeapons {
	private AnvilWeapons() {
	}

	public static boolean allows(final Enchantment enchantment, final ItemStack stack) {
		return throwBack(enchantment) && weapon(stack);
	}

	public static boolean allows(final Holder<Enchantment> enchantment, final ItemStack stack) {
		return (enchantment.is(Enchantments.LOYALTY) || enchantment.is(Enchantments.CHANNELING) || throwBack(enchantment.value())) && weapon(stack);
	}

	private static boolean weapon(final ItemStack stack) {
		return Throwing.kindOf(stack) == Throwing.Kind.WEAPON && ruleOn();
	}

	private static boolean throwBack(final Enchantment enchantment) {
		return enchantment.description().getContents() instanceof TranslatableContents text
			&& ("enchantment.minecraft.loyalty".equals(text.getKey()) || "enchantment.minecraft.channeling".equals(text.getKey()));
	}

	private static boolean ruleOn() {
		return Loader.client() != null ? View.rule("anvilThrowEnchants") != 0 : Throwing.rules().anvilThrowEnchants;
	}
}
