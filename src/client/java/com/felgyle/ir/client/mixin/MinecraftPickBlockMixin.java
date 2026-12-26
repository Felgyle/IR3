package com.felgyle.ir.client.mixin;

import com.felgyle.ir.client.ModKeyBindings;
import com.felgyle.ir.network.ExtraMechanicsNetworking;
import com.felgyle.ir.world.level.block.PlushieBlock;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts middle-click (pick block) on a placed Plushie to toggle cape display and trigger tap animation + sound
 * whenever Plushie Cape Toggle is bound to the same key as Pick Block.
 * Hold Shift or Ctrl + Middle Click to still perform Creative pick-block on the plushie.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftPickBlockMixin {
	@Shadow
	public @Nullable ClientLevel level;

	@Shadow
	public @Nullable LocalPlayer player;

	@Shadow
	public @Nullable HitResult hitResult;

	@Shadow
	@Final
	public Options options;

	@Shadow
	public abstract boolean hasControlDown();

	@Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
	private void ir$togglePlushieCapeOnMiddleClick(final CallbackInfo ci) {
		if (ModKeyBindings.PLUSHIE_CAPE_TOGGLE != null && !ModKeyBindings.PLUSHIE_CAPE_TOGGLE.same(this.options.keyPickItem)) {
			return;
		}
		if (this.level == null || this.player == null || !(this.hitResult instanceof BlockHitResult bhr)) {
			return;
		}
		if (this.hasControlDown() || this.player.isShiftKeyDown()) {
			return;
		}
		BlockPos pos = bhr.getBlockPos();
		if (this.level.getBlockState(pos).getBlock() instanceof PlushieBlock) {
			ClientPlayNetworking.send(new ExtraMechanicsNetworking.TogglePlushieCapePayload(pos));
			ci.cancel();
		}
	}
}
