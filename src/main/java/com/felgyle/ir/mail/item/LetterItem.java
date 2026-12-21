package com.felgyle.ir.mail.item;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.mail.MailNetworking;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Finished Letter item: right-click to read, Shift+right-click to place on a desk/floor,
 * or right-click with an Address Tag or Seal Stamp in inventory to address/wax-seal!
 */
public class LetterItem extends BlockItem {
	public LetterItem(final Block block, final Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Player player = context.getPlayer();
		if (player != null && player.isShiftKeyDown()) {
			return super.useOn(context);
		}
		return InteractionResult.PASS;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide() && player instanceof ServerPlayer sp) {
			level.playSound(null, player.blockPosition(), ModSounds.ITEM_PAPER_CRACKLE, SoundSource.PLAYERS, 0.8F, 1.0F);
			int style = stack.is(ModItems.SERVICE_LETTER) ? 1 : (stack.is(ModItems.TATTERED_LETTER) ? 2 : 0);
			MailNetworking.sendOpenLetterView(
				sp,
				style,
				MailData.getText(stack),
				MailData.getAuthor(stack),
				MailData.getAddress(stack)
			);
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
		if (other.getItem() instanceof SealStampItem stamp) {
			ItemStack sealed = MailData.createSealedCopy(self, stamp.getSealColor(), stamp.getSealRgb(), stamp.isSoulbound(), player);
			slot.set(sealed);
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
		tooltip.accept(Component.literal("ПКМ — читать | Shift+ПКМ — положить").withStyle(ChatFormatting.DARK_GRAY));
	}
}
