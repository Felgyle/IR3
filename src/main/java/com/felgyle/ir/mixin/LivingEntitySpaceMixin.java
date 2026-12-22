package com.felgyle.ir.mixin;

import com.felgyle.ir.space.SpaceManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Integrates bSpace vacuum suffocation & optional Glass underwater breathing directly into
 * LivingEntity.baseTick() so the authentic vanilla air-bubble bar drains, pops, and deals drowning damage.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySpaceMixin {
	@WrapOperation(
		method = "baseTick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z")
	)
	private boolean ir$spaceVacuumAirCheck(final LivingEntity instance, final TagKey<Fluid> fluidTag, final Operation<Boolean> original) {
		boolean inFluid = original.call(instance, fluidTag);
		if (fluidTag == FluidTags.WATER) {
			if (inFluid && SpaceManager.isProtectedUnderwater(instance)) {
				return false;
			}
			if (!inFluid && SpaceManager.isSuffocatingInSpace(instance)) {
				return true;
			}
		}
		return inFluid;
	}
}
