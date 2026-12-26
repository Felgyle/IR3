package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Classic IC2 portable EU energy storage (Single-Use Battery, RE-Battery, Energy Crystal, Lapotron Crystal).
 * Right-clicking in hand transfers EU into rechargeable items in the player's hotbar!
 */
public class BatteryItem extends Item implements IElectricItem {
	private final int maxEu;
	private final EuTier tier;
	private final int transferLimit;
	private final boolean singleUse;

	public BatteryItem(
		final Properties properties,
		final int maxEu,
		final EuTier tier,
		final int transferLimit,
		final boolean singleUse
	) {
		super(properties);
		this.maxEu = maxEu;
		this.tier = tier;
		this.transferLimit = transferLimit;
		this.singleUse = singleUse;
	}

	public boolean isSingleUse() {
		return this.singleUse;
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return this.maxEu;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return this.tier;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return this.transferLimit;
	}

	@Override
	public boolean canProvideEnergy(final ItemStack stack) {
		return true;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		if (this.singleUse) {
			return false;
		}
		return EuItemHelper.getEu(stack) > 0 || EuItemHelper.hasTag(stack);
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		return EuItemHelper.getBarWidth(stack);
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		return EuItemHelper.getBarColor(stack);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		int available = this.singleUse ? this.maxEu : EuItemHelper.getEu(held);
		if (available <= 0) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			int totalTransferred = 0;
			int budget = Math.min(available, this.transferLimit * 10);
			for (int i = 0; i < 9 && budget > 0; i++) {
				ItemStack target = player.getInventory().getItem(i);
				if (target == held || target.isEmpty() || !(target.getItem() instanceof IElectricItem)) {
					continue;
				}
				if (target.getItem() instanceof BatteryItem) {
					continue;
				}
				int charged = EuItemHelper.charge(target, budget, this.tier.level(), false);
				if (charged > 0) {
					budget -= charged;
					totalTransferred += charged;
				}
			}
			if (totalTransferred > 0) {
				if (this.singleUse) {
					if (!player.getAbilities().instabuild) {
						held.shrink(1);
					}
				} else {
					EuItemHelper.setEu(held, available - totalTransferred);
				}
				level.playSound(null, player.blockPosition(), Ic2Sounds.BATTERY, SoundSource.PLAYERS, 0.75F, 1.0F);
				return InteractionResult.SUCCESS;
			}
		}
		return InteractionResult.PASS;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		if (this.singleUse) {
			tooltipAdder.accept(Component.literal(String.format("%,d EU (%s)", this.maxEu, this.tier.shortName())).withStyle(this.tier.color()));
			tooltipAdder.accept(Component.translatable("tooltip.ir.ic2.single_use_battery").withStyle(ChatFormatting.GRAY));
		} else {
			tooltipAdder.accept(EuItemHelper.formatEuTooltip(stack));
		}
	}

	public ItemStack createChargedStack() {
		ItemStack stack = new ItemStack(this);
		if (!this.singleUse) {
			EuItemHelper.setEu(stack, this.maxEu);
		}
		return stack;
	}
}
