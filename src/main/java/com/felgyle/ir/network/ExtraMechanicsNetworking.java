package com.felgyle.ir.network;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.registry.ModSounds;
import com.felgyle.ir.world.item.PlushieItem;
import com.felgyle.ir.world.level.block.PlushieBlock;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Custom Fabric packets for Plushie middle-click cape toggle (C2S) and Pancake Mace squish feedback (S2C).
 */
public final class ExtraMechanicsNetworking {
	private ExtraMechanicsNetworking() {
	}

	public record TogglePlushieCapePayload(BlockPos pos) implements CustomPacketPayload {
		public static final Type<TogglePlushieCapePayload> TYPE = new Type<>(IndustrialReNew.id("plushie_toggle_cape"));
		public static final StreamCodec<RegistryFriendlyByteBuf, TogglePlushieCapePayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, TogglePlushieCapePayload::pos,
			TogglePlushieCapePayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record TogglePlushieItemCapePayload(int containerId, int slotIndex) implements CustomPacketPayload {
		public static final Type<TogglePlushieItemCapePayload> TYPE = new Type<>(IndustrialReNew.id("plushie_toggle_item_cape"));
		public static final StreamCodec<RegistryFriendlyByteBuf, TogglePlushieItemCapePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, TogglePlushieItemCapePayload::containerId,
			ByteBufCodecs.VAR_INT, TogglePlushieItemCapePayload::slotIndex,
			TogglePlushieItemCapePayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record AfterAfkReturnPayload() implements CustomPacketPayload {
		public static final Type<AfterAfkReturnPayload> TYPE = new Type<>(IndustrialReNew.id("after_afk_return"));
		public static final StreamCodec<RegistryFriendlyByteBuf, AfterAfkReturnPayload> CODEC = StreamCodec.unit(new AfterAfkReturnPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record PancakeSquishPayload(int entityId, boolean fatal) implements CustomPacketPayload {
		public static final Type<PancakeSquishPayload> TYPE = new Type<>(IndustrialReNew.id("pancake_squish"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PancakeSquishPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PancakeSquishPayload::entityId,
			ByteBufCodecs.BOOL, PancakeSquishPayload::fatal,
			PancakeSquishPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(TogglePlushieCapePayload.TYPE, TogglePlushieCapePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TogglePlushieItemCapePayload.TYPE, TogglePlushieItemCapePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(AfterAfkReturnPayload.TYPE, AfterAfkReturnPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PancakeSquishPayload.TYPE, PancakeSquishPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(TogglePlushieCapePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			BlockPos pos = payload.pos();
			if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 64.0D) {
				return;
			}
			Level level = player.level();
			if (!level.isLoaded(pos)) {
				return;
			}
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof PlushieBlock plushieBlock) {
				plushieBlock.toggleCape(level, pos, state);
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(TogglePlushieItemCapePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (player.containerMenu.containerId != payload.containerId()) {
				return;
			}
			ItemStack stack;
			if (payload.slotIndex() == -1) {
				stack = player.containerMenu.getCarried();
			} else if (payload.slotIndex() >= 0 && payload.slotIndex() < player.containerMenu.slots.size()) {
				stack = player.containerMenu.getSlot(payload.slotIndex()).getItem();
			} else {
				return;
			}
			if (stack.isEmpty() || !(stack.getItem() instanceof PlushieItem)) {
				return;
			}
			PlushieItem.toggleCapeEnabled(stack);
			player.containerMenu.broadcastChanges();
			float pitch = 0.94F + player.level().getRandom().nextFloat() * 0.14F;
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PLUSHIE_TAP, SoundSource.PLAYERS, 0.85F, pitch);
		});

		ServerPlayNetworking.registerGlobalReceiver(AfterAfkReturnPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			float pitch = 0.97F + player.level().getRandom().nextFloat() * 0.06F;
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.AFTER_AFK, SoundSource.PLAYERS, 1.0F, pitch);
		});
	}

	public static void broadcastPancakeSquish(final LivingEntity entity, final boolean fatal) {
		PancakeSquishPayload payload = new PancakeSquishPayload(entity.getId(), fatal);
		for (ServerPlayer watcher : PlayerLookup.tracking(entity)) {
			ServerPlayNetworking.send(watcher, payload);
		}
		if (entity instanceof ServerPlayer selfPlayer) {
			ServerPlayNetworking.send(selfPlayer, payload);
		}
	}
}
