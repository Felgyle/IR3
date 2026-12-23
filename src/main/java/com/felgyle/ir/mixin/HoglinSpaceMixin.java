package com.felgyle.ir.mixin;

import com.felgyle.ir.compat.SpaceZombificationCompat;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Why: Hoglin.isConverting() checks dimension EnvironmentAttributes.PIGLINS_ZOMBIFY, causing Hoglins
 * inside ir:space Nether-biome spheres to zombify. Fabric API has no event for zombification;
 * this thin hook delegates to SpaceZombificationCompat so they remain immune inside Nether spheres.
 * Fallback: If Hoglin.isConverting changes name/signature, re-target the zombification check.
 */
@Mixin(Hoglin.class)
public abstract class HoglinSpaceMixin {
	@ModifyReturnValue(method = "isConverting", at = @At("RETURN"))
	private boolean ir$preventNetherDomeHoglinZombification(final boolean original) {
		return SpaceZombificationCompat.adjustIsConverting((Hoglin) (Object) this, original);
	}
}
