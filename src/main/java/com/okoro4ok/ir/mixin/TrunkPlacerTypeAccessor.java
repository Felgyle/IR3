package com.okoro4ok.ir.mixin;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes the private {@link TrunkPlacerType} constructor so custom rubber tree trunk placers can register.
 */
@Mixin(TrunkPlacerType.class)
public interface TrunkPlacerTypeAccessor {
	// Why: TrunkPlacerType constructor is private in vanilla with no Fabric API helper for custom trunk placer registration.
	// Fallback: replace with a Fabric API TrunkPlacerType factory if added.
	@Invoker("<init>")
	static <P extends TrunkPlacer> TrunkPlacerType<P> ir$create(final MapCodec<P> codec) {
		throw new AssertionError();
	}
}
