package com.felgyle.ir.mail.item;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Reusable Wax Seal Stamp (natural wax, 16 dyed colors, or Soulbound lock stamp):
 * right-click onto any Letter or Package in inventory to wax-seal it in this stamp's exact color!
 */
public class SealStampItem extends Item {
	private final String sealColor;
	private final int sealRgb;
	private final boolean soulbound;

	public SealStampItem(final Properties properties, final String sealColor, final int sealRgb, final boolean soulbound) {
		super(properties);
		this.sealColor = sealColor;
		this.sealRgb = sealRgb;
		this.soulbound = soulbound;
	}

	public String getSealColor() {
		return this.sealColor;
	}

	public int getSealRgb() {
		return this.sealRgb;
	}

	public boolean isSoulbound() {
		return this.soulbound;
	}

	@Override
	public boolean overrideStackedOnOther(
		final ItemStack self,
		final Slot slot,
		final ClickAction action,
		final Player player
	) {
		if (action != ClickAction.SECONDARY) {
			return false;
		}
		ItemStack target = slot.getItem();
		if (target.getCount() == 1 && MailData.isMailable(target) && MailData.canUnseal(target, player)) {
			ItemStack sealed = MailData.createSealedCopy(target, this.sealColor, this.sealRgb, this.soulbound, player);
			slot.set(sealed);
			player.level().playSound(
				null,
				player.blockPosition(),
				this.soulbound ? ModSounds.ITEM_SOULBOUND_LOCK : ModSounds.ITEM_SEAL_STAMP_APPLY,
				SoundSource.PLAYERS,
				0.9F,
				1.0F
			);
			return true;
		}
		return false;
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
