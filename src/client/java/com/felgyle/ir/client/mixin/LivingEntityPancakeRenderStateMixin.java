package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.pancake.PancakeRenderStateAccess;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityPancakeRenderStateMixin implements PancakeRenderStateAccess {
	@Unique
	private float ir$pancakeSquish;
	@Unique
	private boolean ir$pancakeFatal;

	@Override
	public float ir$getPancakeSquish() {
		return this.ir$pancakeSquish;
	}

	@Override
	public boolean ir$isPancakeFatal() {
		return this.ir$pancakeFatal;
	}

	@Override
	public void ir$setPancakeSquish(final float squish, final boolean fatal) {
		this.ir$pancakeSquish = squish;
		this.ir$pancakeFatal = fatal;
	}
}
