package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.block.Ic2TeleporterBlockEntity;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Classic IC2 Frequency Transmitter:
 * - Right-click Teleporter A to record its coordinates.
 * - Right-click Teleporter B to link B -> A (Shift+Right-Click links both ways A <-> B!).
 */
public class FrequencyTransmitterItem extends Item {
	private static final String TAG_LINKED = "ic2_ft_linked";
	private static final String TAG_X = "ic2_ft_x";
	private static final String TAG_Y = "ic2_ft_y";
	private static final String TAG_Z = "ic2_ft_z";
	private static final String TAG_DIM = "ic2_ft_dim";

	public FrequencyTransmitterItem(final Properties properties) {
		super(properties);
	}

	public static boolean hasLink(final ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.copyTag().getBooleanOr(TAG_LINKED, false);
	}

	public static @org.jspecify.annotations.Nullable BlockPos getLinkedPos(final ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || !data.copyTag().getBooleanOr(TAG_LINKED, false)) {
			return null;
		}
		CompoundTag t = data.copyTag();
		return new BlockPos(t.getIntOr(TAG_X, 0), t.getIntOr(TAG_Y, 0), t.getIntOr(TAG_Z, 0));
	}

	public static @org.jspecify.annotations.Nullable String getLinkedDim(final ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || !data.copyTag().getBooleanOr(TAG_LINKED, false)) {
			return null;
		}
		return data.copyTag().getStringOr(TAG_DIM, "minecraft:overworld");
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		if (player == null || !(level.getBlockEntity(pos) instanceof Ic2TeleporterBlockEntity tp)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = context.getItemInHand();
		if (level instanceof ServerLevel serverLevel) {
			CustomData existing = stack.get(DataComponents.CUSTOM_DATA);
			CompoundTag tag = existing != null ? existing.copyTag() : new CompoundTag();
			boolean hasSaved = tag.getBooleanOr(TAG_LINKED, false);

			if (!hasSaved || player.isShiftKeyDown()) {
				// Record Teleporter coordinates
				CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> {
					t.putBoolean(TAG_LINKED, true);
					t.putInt(TAG_X, pos.getX());
					t.putInt(TAG_Y, pos.getY());
					t.putInt(TAG_Z, pos.getZ());
					t.putString(TAG_DIM, serverLevel.dimension().identifier().toString());
				});
				player.sendSystemMessage(Component.translatable(
					"message.ir.ic2.freq_saved", pos.getX(), pos.getY(), pos.getZ()
				).withStyle(ChatFormatting.AQUA));
			} else {
				BlockPos savedPos = new BlockPos(tag.getIntOr(TAG_X, 0), tag.getIntOr(TAG_Y, 0), tag.getIntOr(TAG_Z, 0));
				String savedDim = tag.getStringOr(TAG_DIM, "minecraft:overworld");
				ResourceKey<Level> destKey = ResourceKey.create(Registries.DIMENSION, Identifier.parse(savedDim));
				tp.setTarget(destKey, savedPos);
				// Also link return path if destination Teleporter is loaded!
				ServerLevel destLevel = serverLevel.getServer().getLevel(destKey);
				if (destLevel != null && destLevel.isLoaded(savedPos) && destLevel.getBlockEntity(savedPos) instanceof Ic2TeleporterBlockEntity otherTp) {
					otherTp.setTarget(serverLevel.dimension(), pos);
				}
				player.sendSystemMessage(Component.translatable(
					"message.ir.ic2.freq_linked", savedPos.getX(), savedPos.getY(), savedPos.getZ()
				).withStyle(ChatFormatting.GREEN));
			}
			serverLevel.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.3F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data != null && data.copyTag().getBooleanOr(TAG_LINKED, false)) {
			CompoundTag t = data.copyTag();
			tooltipAdder.accept(Component.literal(String.format(
				"Target: %d, %d, %d",
				t.getIntOr(TAG_X, 0),
				t.getIntOr(TAG_Y, 0),
				t.getIntOr(TAG_Z, 0)
			)).withStyle(ChatFormatting.AQUA));
		} else {
			tooltipAdder.accept(Component.translatable("tooltip.ir.ic2.freq_empty").withStyle(ChatFormatting.GRAY));
		}
	}
}
