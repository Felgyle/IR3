package com.felgyle.ir.ic2.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Interactive IC2 Classic Guidebook (Wiki): right-click to open the multi-chapter in-game manual
 * covering all 8 stages of IC2 Classic integrated into Industrial ReNew (IR³).
 */
public class Ic2GuidebookItem extends Item {
	private static Runnable clientOpenHook = () -> {
	};

	public Ic2GuidebookItem(final Properties properties) {
		super(properties);
	}

	public static void setClientOpenHook(final Runnable hook) {
		clientOpenHook = hook != null ? hook : () -> {
		};
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (level.isClientSide()) {
			player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.9F, 1.0F);
			clientOpenHook.run();
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay display,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		tooltipAdder.accept(Component.translatable("item.ir.ic2_guidebook.desc").withStyle(ChatFormatting.GRAY));
	}
}
