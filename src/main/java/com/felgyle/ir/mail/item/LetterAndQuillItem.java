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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Letter and Quill: right-click to open the Envelope letter writing screen and compose a Letter!
 */
public class LetterAndQuillItem extends Item {
	public LetterAndQuillItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide() && player instanceof ServerPlayer sp) {
			level.playSound(null, player.blockPosition(), ModSounds.ITEM_PAPER_CRACKLE, SoundSource.PLAYERS, 0.75F, 1.0F);
			MailNetworking.sendOpenScreen(
				sp,
				MailNetworking.OpenScreenPayload.KIND_LETTER_EDIT,
				hand,
				MailData.getText(stack),
				player.getName().getString(),
				MailData.getAddress(stack)
			);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay display,
		final Consumer<Component> tooltip,
		final TooltipFlag flag
	) {
		tooltip.accept(Component.literal("ПКМ — написать письмо").withStyle(ChatFormatting.GRAY));
	}
}
