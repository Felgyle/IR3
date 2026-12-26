package com.felgyle.ir.ic2.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Classic IC2 machine upgrades installed into the 4 right-side machine upgrade slots.
 */
public class UpgradeItem extends Item {
	public enum Type {
		OVERCLOCKER("tooltip.ir.ic2.upgrade.overclocker"),
		TRANSFORMER("tooltip.ir.ic2.upgrade.transformer"),
		ENERGY_STORAGE("tooltip.ir.ic2.upgrade.energy_storage"),
		EJECTOR("tooltip.ir.ic2.upgrade.ejector");

		private final String tooltipKey;

		Type(final String tooltipKey) {
			this.tooltipKey = tooltipKey;
		}

		public String tooltipKey() {
			return this.tooltipKey;
		}
	}

	private final Type upgradeType;

	public UpgradeItem(final Properties properties, final Type upgradeType) {
		super(properties);
		this.upgradeType = upgradeType;
	}

	public Type getUpgradeType() {
		return this.upgradeType;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		tooltipAdder.accept(Component.translatable(this.upgradeType.tooltipKey()).withStyle(ChatFormatting.GRAY));
	}
}
