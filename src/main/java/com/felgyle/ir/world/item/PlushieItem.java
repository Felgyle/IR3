package com.felgyle.ir.world.item;

import com.felgyle.ir.cosmetic.CosmeticEquipmentData;
import com.felgyle.ir.cosmetic.CosmeticSlotType;
import com.felgyle.ir.registry.ModAttachments;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Wearable AND placeable player Plushie mini-toy:
 * - Right Click (normal): equips onto the player's head in the Hat cosmetic slot.
 * - Shift + Right Click on any block: places the plushie down facing the player!
 * - Each player gets their own bound plushie (skin + yellow nickname) on pickup/inventory tick,
 *   so players on a server/LAN host can freely trade their plushies without overwriting ownership.
 */
public class PlushieItem extends BlockItem {
	public static final String TAG_SHOW_CAPE = "ShowCape";

	private static volatile @Nullable Supplier<@Nullable String> clientLocalNameSupplier;
	private static volatile @Nullable Predicate<@Nullable ResolvableProfile> clientHasCapePredicate;

	public PlushieItem(final Block block, final Properties properties) {
		super(block, properties);
	}

	public static void setClientLocalNameSupplier(final Supplier<@Nullable String> supplier) {
		clientLocalNameSupplier = supplier;
	}

	public static void setClientHasCapePredicate(final Predicate<@Nullable ResolvableProfile> predicate) {
		clientHasCapePredicate = predicate;
	}

	public static boolean isCapeEnabled(final ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return true;
		}
		return data.copyTag().getBooleanOr(TAG_SHOW_CAPE, true);
	}

	public static void setCapeEnabled(final ItemStack stack, final boolean enabled) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(TAG_SHOW_CAPE, enabled));
	}

	public static boolean toggleCapeEnabled(final ItemStack stack) {
		boolean next = !isCapeEnabled(stack);
		setCapeEnabled(stack, next);
		return next;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final Item.TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		Predicate<@Nullable ResolvableProfile> hasCapePred = clientHasCapePredicate;
		if (hasCapePred != null && !hasCapePred.test(stack.get(DataComponents.PROFILE))) {
			tooltipAdder.accept(Component.translatable("tooltip.ir.plushie.no_cape_equipped").withStyle(ChatFormatting.GRAY));
		} else if (isCapeEnabled(stack)) {
			tooltipAdder.accept(Component.translatable("tooltip.ir.plushie.with_cape").withStyle(ChatFormatting.GRAY));
		} else {
			tooltipAdder.accept(Component.translatable("tooltip.ir.plushie.without_cape").withStyle(ChatFormatting.GRAY));
		}
	}

	@Override
	public Component getName(final ItemStack stack) {
		String ownerName = null;
		ResolvableProfile profile = stack.get(DataComponents.PROFILE);
		if (profile != null) {
			ownerName = profile.name().orElse(profile.partialProfile().name());
		}
		if (ownerName == null || ownerName.isBlank()) {
			Supplier<@Nullable String> sup = clientLocalNameSupplier;
			if (sup != null) {
				ownerName = sup.get();
			}
		}
		if (ownerName != null && !ownerName.isBlank()) {
			return Component.translatable(
				"item.ir.plushie.named",
				Component.literal(ownerName).withStyle(ChatFormatting.YELLOW)
			);
		}
		return Component.translatable("item.ir.plushie");
	}

	@Override
	public void inventoryTick(
		final ItemStack stack,
		final ServerLevel level,
		final Entity entity,
		final @Nullable EquipmentSlot slot
	) {
		super.inventoryTick(stack, level, entity, slot);
		if (entity instanceof ServerPlayer player && stack.get(DataComponents.PROFILE) == null) {
			stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		}
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Player player = context.getPlayer();
		if (player != null && !player.isShiftKeyDown()) {
			// Normal right click equips onto head (delegated to use()) instead of placing!
			return InteractionResult.PASS;
		}
		return super.useOn(context);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player.isShiftKeyDown()) {
			return InteractionResult.PASS;
		}
		ItemStack held = player.getItemInHand(hand);
		CosmeticSlotType targetSlot = CosmeticSlotType.forStack(held);
		if (targetSlot == null) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			if (held.get(DataComponents.PROFILE) == null && player instanceof ServerPlayer sp) {
				held.set(DataComponents.PROFILE, ResolvableProfile.createResolved(sp.getGameProfile()));
			}
			CosmeticEquipmentData current = ModAttachments.getCosmeticEquipment(player);
			ItemStack previous = current.get(targetSlot).copy();
			ItemStack toEquip = held.copyWithCount(1);
			ModAttachments.setCosmeticEquipment(player, current.with(targetSlot, toEquip));

			if (player.hasInfiniteMaterials()) {
				// Keep creative stack intact
			} else if (held.getCount() == 1) {
				player.setItemInHand(hand, previous);
			} else {
				held.shrink(1);
				if (!previous.isEmpty() && !player.getInventory().add(previous)) {
					var drop = player.createItemStackToDrop(previous, false, false);
					if (drop != null) {
						level.addFreshEntity(drop);
					}
				}
			}
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}
}
