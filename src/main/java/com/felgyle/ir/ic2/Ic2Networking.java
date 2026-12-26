package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import com.felgyle.ir.ic2.armor.Ic2ElectricArmorItem;
import com.felgyle.ir.ic2.item.IModeSwitchable;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Custom Fabric C2S networking for IC2 Classic Stage 2:
 * - Live Jump/Boost/Forward input sync for Jetpack flight & Quantum sprint/jump
 * - Mode Switch ({@code M}) and Nightvision Toggle ({@code N}) actions
 */
public final class Ic2Networking {
	public static final byte ACTION_MODE_SWITCH = 0;
	public static final byte ACTION_NIGHTVISION_TOGGLE = 1;

	private Ic2Networking() {
	}

	public record Ic2InputStatePayload(boolean jumpHeld, boolean boostHeld, boolean forwardHeld) implements CustomPacketPayload {
		public static final Type<Ic2InputStatePayload> TYPE = new Type<>(IndustrialReNew.id("ic2_input_state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Ic2InputStatePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, Ic2InputStatePayload::jumpHeld,
			ByteBufCodecs.BOOL, Ic2InputStatePayload::boostHeld,
			ByteBufCodecs.BOOL, Ic2InputStatePayload::forwardHeld,
			Ic2InputStatePayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record Ic2ActionKeyPayload(byte action) implements CustomPacketPayload {
		public static final Type<Ic2ActionKeyPayload> TYPE = new Type<>(IndustrialReNew.id("ic2_action_key"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Ic2ActionKeyPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BYTE, Ic2ActionKeyPayload::action,
			Ic2ActionKeyPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(Ic2InputStatePayload.TYPE, Ic2InputStatePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Ic2ActionKeyPayload.TYPE, Ic2ActionKeyPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Ic2InputStatePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			Ic2ArmorHandler.updateInput(player.getUUID(), payload.jumpHeld(), payload.boostHeld(), payload.forwardHeld());
		});

		ServerPlayNetworking.registerGlobalReceiver(Ic2ActionKeyPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (payload.action() == ACTION_MODE_SWITCH) {
				// Priority 1: Held main-hand tool implementing IModeSwitchable (Mining Laser, Iridium Drill, Electric Wrench)
				ItemStack main = player.getMainHandItem();
				if (main.getItem() instanceof IModeSwitchable switchable) {
					switchable.switchMode(player, main);
					return;
				}
				// Priority 2: Worn chestplate implementing IModeSwitchable (Jetpack, Electric Jetpack, Quantum Jetplate Hover Mode!)
				ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
				if (chest.getItem() instanceof IModeSwitchable switchable) {
					switchable.switchMode(player, chest);
				}
			} else if (payload.action() == ACTION_NIGHTVISION_TOGGLE) {
				ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
				if (head.getItem() instanceof Ic2ElectricArmorItem headArmor && headArmor.getKind().hasNightVision()) {
					boolean next = !Ic2ElectricArmorItem.isNightVisionEnabled(head);
					Ic2ElectricArmorItem.setNightVisionEnabled(head, next);
					if (!next) {
						player.removeEffect(MobEffects.NIGHT_VISION);
					}
					player.sendOverlayMessage(Component.translatable(
						next ? "message.ir.ic2.nv_on" : "message.ir.ic2.nv_off"
					).withStyle(next ? ChatFormatting.GREEN : ChatFormatting.GRAY));
				}
			}
		});
	}
}
