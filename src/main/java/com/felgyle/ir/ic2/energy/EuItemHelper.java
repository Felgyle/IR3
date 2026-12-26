package com.felgyle.ir.ic2.energy;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Helper for storing, charging, discharging, and formatting EU on {@link IElectricItem} stacks.
 */
public final class EuItemHelper {
	private static final String TAG_EU = "ic2_eu";

	private EuItemHelper() {
	}

	public static int getEu(final ItemStack stack) {
		if (!(stack.getItem() instanceof IElectricItem electric)) {
			return 0;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return 0;
		}
		return Mth.clamp(data.copyTag().getIntOr(TAG_EU, 0), 0, electric.getMaxEu(stack));
	}

	public static void setEu(final ItemStack stack, final int eu) {
		if (!(stack.getItem() instanceof IElectricItem electric)) {
			return;
		}
		int clamped = Mth.clamp(eu, 0, electric.getMaxEu(stack));
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_EU, clamped));
	}

	/**
	 * Charges an electric item up to {@code amount} EU (respecting transfer limit & tier).
	 * Returns EU actually stored.
	 */
	public static int charge(final ItemStack stack, final int amount, final int sourceTierLevel, final boolean ignoreTransferLimit) {
		if (stack.isEmpty() || amount <= 0 || !(stack.getItem() instanceof IElectricItem electric)) {
			return 0;
		}
		if (sourceTierLevel < electric.getTier(stack).level()) {
			return 0;
		}
		int stored = getEu(stack);
		int max = electric.getMaxEu(stack);
		int space = max - stored;
		if (space <= 0) {
			return 0;
		}
		int limit = ignoreTransferLimit ? space : Math.min(space, electric.getTransferLimit(stack));
		int added = Math.min(amount, limit);
		if (added > 0) {
			setEu(stack, stored + added);
		}
		return added;
	}

	/**
	 * Discharges up to {@code amount} EU from an electric item (respecting transfer limit & tier).
	 * Returns EU actually extracted.
	 */
	public static int discharge(final ItemStack stack, final int amount, final int sinkTierLevel, final boolean ignoreTransferLimit) {
		if (stack.isEmpty() || amount <= 0 || !(stack.getItem() instanceof IElectricItem electric)) {
			return 0;
		}
		if (!electric.canProvideEnergy(stack) || sinkTierLevel < electric.getTier(stack).level()) {
			return 0;
		}
		int stored = getEu(stack);
		if (stored <= 0) {
			return 0;
		}
		int limit = ignoreTransferLimit ? stored : Math.min(stored, electric.getTransferLimit(stack));
		int taken = Math.min(amount, limit);
		if (taken > 0) {
			setEu(stack, stored - taken);
		}
		return taken;
	}

	public static float getChargeRatio(final ItemStack stack) {
		if (!(stack.getItem() instanceof IElectricItem electric)) {
			return 0.0F;
		}
		int max = Math.max(1, electric.getMaxEu(stack));
		return Mth.clamp((float) getEu(stack) / (float) max, 0.0F, 1.0F);
	}

	public static int getBarWidth(final ItemStack stack) {
		return Math.round(getChargeRatio(stack) * 13.0F);
	}

	public static int getBarColor(final ItemStack stack) {
		float ratio = getChargeRatio(stack);
		return Mth.hsvToRgb(0.55F * ratio, 0.85F, 0.95F);
	}

	public static Component formatEuTooltip(final ItemStack stack) {
		if (!(stack.getItem() instanceof IElectricItem electric)) {
			return Component.empty();
		}
		int stored = getEu(stack);
		int max = electric.getMaxEu(stack);
		EuTier tier = electric.getTier(stack);
		return Component.literal(String.format("%,d / %,d EU (%s)", stored, max, tier.shortName())).withStyle(tier.color());
	}

	public static boolean hasTag(final ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return false;
		}
		CompoundTag tag = data.copyTag();
		return tag.contains(TAG_EU);
	}

	public static boolean useEu(final ItemStack stack, final int amount) {
		if (amount <= 0) {
			return true;
		}
		int stored = getEu(stack);
		if (stored < amount) {
			return false;
		}
		setEu(stack, stored - amount);
		return true;
	}

	public static boolean getCustomBool(final ItemStack stack, final String key) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.copyTag().getBooleanOr(key, false);
	}

	public static void setCustomBool(final ItemStack stack, final String key, final boolean value) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(key, value));
	}

	public static int getCustomInt(final ItemStack stack, final String key, final int fallback) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null ? data.copyTag().getIntOr(key, fallback) : fallback;
	}

	public static void setCustomInt(final ItemStack stack, final String key, final int value) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(key, value));
	}

	public static ItemStack createCharged(final net.minecraft.world.item.Item item) {
		ItemStack stack = new ItemStack(item);
		if (item instanceof IElectricItem electric) {
			setEu(stack, electric.getMaxEu(stack));
		}
		return stack;
	}
}
