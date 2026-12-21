package com.felgyle.ir.mail.item;

import com.felgyle.ir.mail.inventory.PackageMenu;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Cardboard Paper Box / Payback Box: right-click to open the 6-slot packing GUI and create a Package;
 * Shift+right-click to place up to 5 stacked Paper Boxes in the world!
 */
public class PaperBoxItem extends BlockItem {
	private final boolean paybackMode;

	public PaperBoxItem(final Block block, final Properties properties, final boolean paybackMode) {
		super(block, properties);
		this.paybackMode = paybackMode;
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
		if (!level.isClientSide()) {
			Component title = Component.literal(this.paybackMode ? "Упаковка обмена" : "Упаковка посылки");
			player.openMenu(new SimpleMenuProvider(
				(syncId, inv, p) -> new PackageMenu(syncId, inv, hand, this.paybackMode),
				title
			));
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
		tooltip.accept(Component.literal("ПКМ — упаковать предметы | Shift+ПКМ — поставить").withStyle(ChatFormatting.GRAY));
	}
}
