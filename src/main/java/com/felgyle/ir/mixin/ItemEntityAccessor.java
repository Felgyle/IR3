package com.felgyle.ir.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemEntity.class)
public interface ItemEntityAccessor {
	@Accessor("age")
	void ir$setAge(int age);

	@Mutable
	@Accessor("bobOffs")
	void ir$setBobOffs(float bobOffs);
}
