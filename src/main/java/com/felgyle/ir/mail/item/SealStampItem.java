package com.felgyle.ir.mail.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Reusable Wax Seal Stamp (natural wax, 16 dyed colors, or Soulbound lock stamp):
 * right-click onto any Letter or Package in inventory to wax-seal it!
 */
public class SealStampItem extends Item {
	private final String sealColor;
	private final boolean soulbound;

	public SealStampItem(final Properties properties, final String sealColor, final boolean soulbound) {
		super(properties);
		this.sealColor = sealColor;
		this.soulbound = soulbound;
	}

	public String getSealColor() {
		return this.sealColor;
	}

	public boolean isSoulbound() {
		return this.soulbound;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay display,
		final Consumer<Component> tooltip,
		final TooltipFlag flag
	) {
		tooltip.accept(Component.literal("ПКМ по письму/посылке в инвентаре — запечатать").withStyle(ChatFormatting.GRAY));
		if (this.soulbound) {
			tooltip.accept(Component.literal("Вскрыть сможет только адресат или отправитель!").withStyle(ChatFormatting.DARK_AQUA));
		}
	}
}
