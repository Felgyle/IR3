package com.felgyle.ir.mail.item;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Wax-sealed letter (ordinary or soulbound): right-click to break the seal and read!
 */
public class SealedLetterItem extends Item {
	public SealedLetterItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide()) {
			if (!MailData.canUnseal(stack, player)) {
				player.sendOverlayMessage(Component.literal("Запечатано душевной печатью! Только адресат может вскрыть.").withStyle(ChatFormatting.RED));
				return InteractionResult.FAIL;
			}
			ItemStack unsealed = MailData.createUnsealedCopy(stack);
			player.setItemInHand(hand, unsealed);
			level.playSound(null, player.blockPosition(), ModSounds.ITEM_PAPER_TEAR, SoundSource.PLAYERS, 0.9F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean overrideOtherStackedOnMe(
		final ItemStack self,
		final ItemStack other,
		final Slot slot,
		final ClickAction action,
		final Player player,
		final SlotAccess carriedAccess
	) {
		if (action != ClickAction.SECONDARY || self.getCount() != 1) {
			return false;
		}
		if (other.getItem() instanceof AddressTagItem) {
			return MailData.tryApplyAddressTag(self, other, player);
		}
		if (other.getItem() instanceof SealStampItem stamp && MailData.canUnseal(self, player)) {
			ItemStack restamped = MailData.createSealedCopy(self, stamp.getSealColor(), stamp.getSealRgb(), stamp.isSoulbound(), player);
			slot.set(restamped);
			player.level().playSound(
				null,
				player.blockPosition(),
				stamp.isSoulbound() ? ModSounds.ITEM_SOULBOUND_LOCK : ModSounds.ITEM_SEAL_STAMP_APPLY,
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
		MailData.appendMailTooltip(stack, tooltip);
		tooltip.accept(Component.literal("ПКМ — сломать печать и вскрыть").withStyle(ChatFormatting.GRAY));
	}
}
