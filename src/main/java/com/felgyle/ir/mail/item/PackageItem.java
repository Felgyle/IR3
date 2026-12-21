package com.felgyle.ir.mail.item;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.registry.ModSounds;
import java.util.List;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Packed Package / Sealed Package / Payback Package:
 * right-click to unseal or unpack all stored items into inventory, Shift+right-click to place as a 3D block,
 * or right-click with Address Tag / Seal Stamp in inventory!
 */
public class PackageItem extends BlockItem {
	private final boolean sealed;

	public PackageItem(final Block block, final Properties properties, final boolean sealed) {
		super(block, properties);
		this.sealed = sealed;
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
		if (!level.isClientSide()) {
			if (this.sealed) {
				if (!MailData.canUnseal(stack, player)) {
					player.sendOverlayMessage(Component.literal("Запечатано душевной печатью! Только адресат может вскрыть.").withStyle(ChatFormatting.RED));
					return InteractionResult.FAIL;
				}
				ItemStack unsealed = MailData.createUnsealedCopy(stack);
				player.setItemInHand(hand, unsealed);
				level.playSound(null, player.blockPosition(), ModSounds.ITEM_PAPER_TEAR, SoundSource.PLAYERS, 0.9F, 1.0F);
				return InteractionResult.SUCCESS;
			}
			List<ItemStack> contents = MailData.getPackageContents(stack);
			for (ItemStack item : contents) {
				if (!item.isEmpty()) {
					MailData.giveOrDrop(player, item.copy());
				}
			}
			if (!player.isCreative()) {
				stack.shrink(1);
			}
			level.playSound(null, player.blockPosition(), ModSounds.PAPER_BREAK, SoundSource.PLAYERS, 0.9F, 1.0F);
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
		if (other.getItem() instanceof SealStampItem stamp && (!this.sealed || MailData.canUnseal(self, player))) {
			ItemStack sealedStack = MailData.createSealedCopy(self, stamp.getSealColor(), stamp.getSealRgb(), stamp.isSoulbound(), player);
			slot.set(sealedStack);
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
		if (!this.sealed) {
			List<ItemStack> contents = MailData.getPackageContents(stack);
			int shown = 0;
			for (ItemStack item : contents) {
				if (!item.isEmpty()) {
					tooltip.accept(Component.literal(" • " + item.getHoverName().getString() + " x" + item.getCount()).withStyle(ChatFormatting.AQUA));
					shown++;
				}
			}
			if (shown == 0) {
				tooltip.accept(Component.literal("(Пустая посылка)").withStyle(ChatFormatting.DARK_GRAY));
			}
			tooltip.accept(Component.literal("ПКМ — распаковать | Shift+ПКМ — поставить").withStyle(ChatFormatting.DARK_GRAY));
		} else {
			tooltip.accept(Component.literal("ПКМ — сломать печать | Shift+ПКМ — поставить").withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
