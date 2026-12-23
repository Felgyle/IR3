package com.felgyle.ir.mixin;

import com.felgyle.ir.compat.SpaceZombificationCompat;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Why: AbstractPiglin.isConverting() checks dimension EnvironmentAttributes.PIGLINS_ZOMBIFY, causing Piglins
 * and Piglin Brutes inside ir:space Nether-biome spheres to zombify. Fabric API has no event for zombification;
 * this thin hook delegates to SpaceZombificationCompat so they remain immune inside Nether spheres.
 * Fallback: If AbstractPiglin.isConverting changes name/signature, re-target the zombification check.
 */
@Mixin(AbstractPiglin.class)
public abstract class AbstractPiglinSpaceMixin {
	@ModifyReturnValue(method = "isConverting", at = @At("RETURN"))
	private boolean ir$preventNetherDomePiglinZombification(final boolean original) {
		return SpaceZombificationCompat.adjustIsConverting((AbstractPiglin) (Object) this, original);
	}
}
