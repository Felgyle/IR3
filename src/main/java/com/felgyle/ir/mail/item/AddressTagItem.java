package com.felgyle.ir.mail.item;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.mail.MailNetworking;
import com.felgyle.ir.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Address Tag (and Payback Tag): right-click to write recipient mailbox address (with world mailbox list),
 * then right-click onto any Letter or Package in inventory to attach it!
 */
public class AddressTagItem extends Item {
	private final boolean payback;

	public AddressTagItem(final Properties properties, final boolean payback) {
		super(properties);
		this.payback = payback;
	}

	public boolean isPayback() {
		return this.payback;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide() && player instanceof ServerPlayer sp) {
			level.playSound(null, player.blockPosition(), ModSounds.ITEM_PAPER_CRACKLE, SoundSource.PLAYERS, 0.7F, 1.1F);
			MailNetworking.sendOpenScreen(
				sp,
				MailNetworking.OpenScreenPayload.KIND_ADDRESS_TAG,
				hand,
				MailData.getPaybackNote(stack),
				this.payback ? "payback" : "",
				MailData.getAddress(stack)
			);
		}
		return InteractionResult.SUCCESS;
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
		if (MailData.isMailable(target) && target.getCount() == 1) {
			return MailData.tryApplyAddressTag(target, self, player);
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
		String addr = MailData.getAddress(stack);
		if (!addr.isEmpty()) {
			tooltip.accept(Component.literal("Адрес: " + addr).withStyle(ChatFormatting.GOLD));
			tooltip.accept(Component.literal("ПКМ по письму/посылке в инвентаре — приклеить").withStyle(ChatFormatting.GRAY));
		} else {
			tooltip.accept(Component.literal("ПКМ — указать адрес получателя").withStyle(ChatFormatting.GRAY));
		}
		String note = MailData.getPaybackNote(stack);
		if (!note.isEmpty()) {
			tooltip.accept(Component.literal("Обмен: " + note).withStyle(ChatFormatting.YELLOW));
		}
	}
}
