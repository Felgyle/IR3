package com.felgyle.ir.mail.item;

import com.felgyle.ir.mail.MailData;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Lost Mail bundle: right-click to open and discover a lost tattered letter or random postal treasure!
 */
public class LostMailItem extends Item {
	private static final String[] LOST_NOTES = {
		"Посылка задержалась из-за сильного ветра. Надеюсь, голубь долетел!",
		"Не забудь почистить голубятню лопатой — накопилась костная мука.",
		"Встречаемся у старого маяка на закате. Возьми динамит и огниво.",
		"Пишу тебе из далёких земель: здесь полно редких слизней и выдр!"
	};

	public LostMailItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide()) {
			RandomSource rng = player.getRandom();
			ItemStack reward = switch (rng.nextInt(7)) {
				case 0 -> {
					ItemStack letter = new ItemStack(ModItems.TATTERED_LETTER);
					MailData.setText(letter, LOST_NOTES[rng.nextInt(LOST_NOTES.length)]);
					MailData.setAuthor(letter, "Неизвестный отправитель");
					yield letter;
				}
				case 1 -> new ItemStack(Items.EMERALD, 1 + rng.nextInt(2));
				case 2 -> new ItemStack(Items.GOLD_NUGGET, 3 + rng.nextInt(5));
				case 3 -> new ItemStack(ModItems.DIAMOND_NUGGET, 1 + rng.nextInt(2));
				case 4 -> new ItemStack(Items.HONEY_BOTTLE, 1);
				case 5 -> new ItemStack(ModItems.ADDRESS_TAG, 2);
				default -> new ItemStack(Items.BOOK, 1);
			};
			if (!player.isCreative()) {
				stack.shrink(1);
			}
			MailData.giveOrDrop(player, reward);
			level.playSound(null, player.blockPosition(), ModSounds.ITEM_PAPER_TEAR, SoundSource.PLAYERS, 0.9F, 1.0F);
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
		tooltip.accept(Component.literal("ПКМ — открыть утерянную почту").withStyle(ChatFormatting.GRAY));
	}
}
