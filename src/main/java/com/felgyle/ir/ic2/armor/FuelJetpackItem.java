package com.felgyle.ir.ic2.armor;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.item.IModeSwitchable;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Classic IC2 Fuel Jetpack (30,000 fuel ticks):
 * - Hold Space in midair to thrust upward with fiery exhaust!
 * - Press IC2 Mode Switch ({@code M}) to toggle Hover Mode.
 * - Shift+Right-Click while holding to refuel from Coalfuel Cells in your inventory (5,000 fuel each)!
 */
public class FuelJetpackItem extends Item implements IModeSwitchable {
	public static final String TAG_FUEL = "ic2_jetpack_fuel";
	public static final int MAX_FUEL = 30_000;
	public static final int FUEL_PER_CELL = 5_000;

	public FuelJetpackItem(final Properties properties) {
		super(properties);
	}

	public static int getFuel(final ItemStack stack) {
		return Mth.clamp(EuItemHelper.getCustomInt(stack, TAG_FUEL, 0), 0, MAX_FUEL);
	}

	public static void setFuel(final ItemStack stack, final int fuel) {
		EuItemHelper.setCustomInt(stack, TAG_FUEL, Mth.clamp(fuel, 0, MAX_FUEL));
	}

	public static boolean useFuel(final ItemStack stack, final int amount) {
		int cur = getFuel(stack);
		if (cur < amount) {
			return false;
		}
		setFuel(stack, cur - amount);
		return true;
	}

	public static ItemStack createFueledStack() {
		ItemStack stack = new ItemStack(Ic2Items.JETPACK);
		setFuel(stack, MAX_FUEL);
		return stack;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		return Math.round(((float) getFuel(stack) / (float) MAX_FUEL) * 13.0F);
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		float ratio = (float) getFuel(stack) / (float) MAX_FUEL;
		return Mth.hsvToRgb(0.08F + 0.08F * ratio, 0.9F, 0.95F);
	}

	@Override
	public void switchMode(final ServerPlayer player, final ItemStack stack) {
		boolean next = !Ic2ElectricArmorItem.isHoverMode(stack);
		Ic2ElectricArmorItem.setHoverMode(stack, next);
		player.sendOverlayMessage(Component.translatable(
			next ? "message.ir.ic2.hover_on" : "message.ir.ic2.hover_off"
		).withStyle(next ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (player.isShiftKeyDown() && getFuel(held) < MAX_FUEL) {
			if (!level.isClientSide()) {
				int added = 0;
				for (int i = 0; i < player.getInventory().getContainerSize() && getFuel(held) < MAX_FUEL; i++) {
					ItemStack slot = player.getInventory().getItem(i);
					if (slot.is(Ic2Items.COALFUEL_CELL)) {
						int canAdd = Math.min(FUEL_PER_CELL, MAX_FUEL - getFuel(held));
						setFuel(held, getFuel(held) + canAdd);
						if (!player.getAbilities().instabuild) {
							slot.shrink(1);
							ItemStack empty = new ItemStack(Ic2Items.EMPTY_CELL);
							if (!player.getInventory().add(empty)) {
								level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
									level, player.getX(), player.getY() + 0.5, player.getZ(), empty
								));
							}
						}
						added += canAdd;
					}
				}
				if (added > 0) {
					level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.85F, 1.1F);
					return InteractionResult.SUCCESS;
				}
			}
		}
		return super.use(level, player, hand);
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		int fuel = getFuel(stack);
		int pct = Math.round((fuel * 100.0F) / MAX_FUEL);
		tooltipAdder.accept(Component.translatable("tooltip.ir.ic2.jetpack_fuel", fuel, MAX_FUEL, pct).withStyle(ChatFormatting.GOLD));
		boolean hover = Ic2ElectricArmorItem.isHoverMode(stack);
		tooltipAdder.accept(Component.translatable(
			hover ? "message.ir.ic2.hover_on" : "message.ir.ic2.hover_off"
		).withStyle(hover ? ChatFormatting.AQUA : ChatFormatting.GRAY));
	}
}
