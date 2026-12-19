package com.okoro4ok.ir.mixin;

import com.okoro4ok.ir.cosmetic.CosmeticInventoryHelper;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	// Why: Vanilla handleSetCreativeModeSlot hardcodes slotNum <= 45, silently dropping Creative updates
	// for our appended cosmetic InventoryMenu slots (46..49). Fallback: remove if Fabric adds a creative slot hook.
	@Inject(
		method = "handleSetCreativeModeSlot",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
			shift = At.Shift.AFTER
		),
		cancellable = true
	)
	private void ir$handleCreativeCosmeticSlot(final ServerboundSetCreativeModeSlotPacket packet, final CallbackInfo ci) {
		if (CosmeticInventoryHelper.tryHandleCreativeSlot(this.player, packet.slotNum(), packet.itemStack())) {
			ci.cancel();
		}
	}
}
