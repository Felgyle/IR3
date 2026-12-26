package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Classic IC2 Crop Seed Bag carrying species + Growth/Gain/Resistance (1..31) genetics.
 */
public class CropSeedBagItem extends Item {
	private static final String TAG_SPECIES = "ic2_crop_species";
	private static final String TAG_GROWTH = "ic2_crop_g";
	private static final String TAG_GAIN = "ic2_crop_ga";
	private static final String TAG_RESIST = "ic2_crop_r";
	private static final String TAG_SCAN = "ic2_crop_scan";

	public CropSeedBagItem(final Properties properties) {
		super(properties);
	}

	public static ItemStack create(final Ic2CropSpecies species, final int g, final int ga, final int r, final boolean scanned) {
		return createBag(species, g, ga, r, scanned ? 4 : 0);
	}

	public static ItemStack createBag(final Ic2CropSpecies species, final int g, final int ga, final int r, final int scanLevel) {
		ItemStack stack = new ItemStack(Ic2Items.SEED_BAG);
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			tag.putString(TAG_SPECIES, species.id());
			tag.putInt(TAG_GROWTH, g);
			tag.putInt(TAG_GAIN, ga);
			tag.putInt(TAG_RESIST, r);
			tag.putInt(TAG_SCAN, scanLevel);
		});
		return stack;
	}

	public static Ic2CropSpecies getSpecies(final ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return Ic2CropSpecies.WHEAT;
		}
		return Ic2CropSpecies.byId(data.copyTag().getStringOr(TAG_SPECIES, "wheat"));
	}

	public static int getGrowth(final ItemStack stack) {
		return EuItemHelper.getCustomInt(stack, TAG_GROWTH, 1);
	}

	public static int getGain(final ItemStack stack) {
		return EuItemHelper.getCustomInt(stack, TAG_GAIN, 1);
	}

	public static int getResistance(final ItemStack stack) {
		return EuItemHelper.getCustomInt(stack, TAG_RESIST, 1);
	}

	public static int getScanLevel(final ItemStack stack) {
		return EuItemHelper.getCustomInt(stack, TAG_SCAN, 0);
	}

	public static void setScanned(final ItemStack stack) {
		EuItemHelper.setCustomInt(stack, TAG_SCAN, 4);
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		int scan = getScanLevel(stack);
		Ic2CropSpecies sp = getSpecies(stack);
		if (scan <= 0) {
			tooltipAdder.accept(Component.translatable("tooltip.ir.ic2.seed_unscanned").withStyle(ChatFormatting.GRAY));
		} else {
			tooltipAdder.accept(Component.translatable("crop.ir." + sp.id()).withStyle(ChatFormatting.GREEN)
				.append(Component.literal(" (Tier " + sp.tier() + ")").withStyle(ChatFormatting.YELLOW)));
			tooltipAdder.accept(Component.literal(
				String.format("G: %d | Ga: %d | R: %d", getGrowth(stack), getGain(stack), getResistance(stack))
			).withStyle(ChatFormatting.AQUA));
		}
	}
}
