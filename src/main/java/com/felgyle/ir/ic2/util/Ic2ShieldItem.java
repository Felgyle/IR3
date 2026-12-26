package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * IC2 Classic Shields: Bronze Shield, Alloy Shield, and EU-powered Nano Shield!
 */
public class Ic2ShieldItem extends ShieldItem implements IElectricItem {
	public enum ShieldKind {
		BRONZE(false, 0, EuTier.LV, 0),
		ALUMINIUM(false, 0, EuTier.LV, 0),
		ALLOY(false, 0, EuTier.MV, 0),
		NANO(true, 250_000, EuTier.HV, 1000);

		public final boolean electric;
		public final int maxEu;
		public final EuTier tier;
		public final int transferLimit;

		ShieldKind(final boolean electric, final int maxEu, final EuTier tier, final int transferLimit) {
			this.electric = electric;
			this.maxEu = maxEu;
			this.tier = tier;
			this.transferLimit = transferLimit;
		}
	}

	private final ShieldKind kind;

	public Ic2ShieldItem(final Properties properties, final ShieldKind kind) {
		super(applyBlocksAttacks(properties, kind));
		this.kind = kind;
	}

	private static Item.Properties applyBlocksAttacks(final Item.Properties props, final ShieldKind kind) {
		BlocksAttacks ba = new BlocksAttacks(
			kind == ShieldKind.NANO ? 0.1F : 0.2F,
			kind == ShieldKind.NANO ? 0.4F : (kind == ShieldKind.ALLOY ? 0.75F : 1.0F),
			List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
			kind == ShieldKind.NANO
				? new BlocksAttacks.ItemDamageFunction(999.0F, 0.0F, 0.0F)
				: new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
			Optional.empty(),
			Optional.of(SoundEvents.SHIELD_BLOCK),
			Optional.of(SoundEvents.SHIELD_BREAK)
		);
		return props.component(DataComponents.BLOCKS_ATTACKS, ba);
	}

	public ShieldKind getShieldKind() {
		return this.kind;
	}

	@Override
	public Component getName(final ItemStack stack) {
		return Component.translatable(this.getDescriptionId());
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return this.kind.maxEu;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return this.kind.tier;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return this.kind.transferLimit;
	}

	@Override
	public boolean canProvideEnergy(final ItemStack stack) {
		return false;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		return this.kind.electric || super.isBarVisible(stack);
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		return this.kind.electric ? EuItemHelper.getBarWidth(stack) : super.getBarWidth(stack);
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		return this.kind.electric ? EuItemHelper.getBarColor(stack) : super.getBarColor(stack);
	}

	@Override
	public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final TooltipDisplay disp, final Consumer<Component> out, final TooltipFlag flag) {
		if (this.kind.electric) {
			out.accept(EuItemHelper.formatEuTooltip(stack));
			out.accept(Component.literal("Fast-deploy Nano Energy Shield").withStyle(ChatFormatting.AQUA));
		}
	}
}
