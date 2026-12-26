package com.felgyle.ir.mixin;

import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Enchantment.Builder.class)
public interface EnchantmentBuilderAccessor {
	@Invoker("getEffectsList")
	<E> List<E> ir$getEffectsList(DataComponentType<List<E>> type);
}
