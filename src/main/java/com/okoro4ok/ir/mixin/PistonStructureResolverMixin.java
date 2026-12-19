package com.okoro4ok.ir.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.okoro4ok.ir.compat.PistonStickinessCompat;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PistonStructureResolver.class)
public abstract class PistonStructureResolverMixin {
	// Why: Minecraft 26.3 hardcodes SLIME_BLOCK and HONEY_BLOCK inside PistonStructureResolver,
	// and Fabric API provides no sticky-block hook. Fallback: remove this Mixin if a stickiness API is added.
	@ModifyReturnValue(method = "isSticky", at = @At("RETURN"))
	private static boolean ir$includeSiliconeInStickyCheck(final boolean original, final BlockState state) {
		return original || PistonStickinessCompat.isSiliconeSticky(state);
	}

	// Why: Make silicone_block behave like slime_block for pistons while preventing sticking
	// to slime_block or honey_block in either direction. Fallback: native stickiness API if added.
	@ModifyReturnValue(method = "canStickToEachOther", at = @At("RETURN"))
	private static boolean ir$applySiliconeStickinessRules(
		final boolean original,
		final BlockState state1,
		final BlockState state2
	) {
		return PistonStickinessCompat.canStickToEachOther(original, state1, state2);
	}
}
