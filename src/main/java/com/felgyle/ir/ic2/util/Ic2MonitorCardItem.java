package com.felgyle.ir.ic2.util;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import org.jspecify.annotations.Nullable;

/**
 * All 9 authentic IC2 Classic Industrial Monitor Info Cards:
 * Activity, Energy, Lag/TPS, Progress, Reactor, Text, Time, Detector, and Inventory.
 * Shift+Right-Click any machine/storage/reactor/chest to bind the card's target position,
 * then insert it into an Industrial Monitor!
 */
public class Ic2MonitorCardItem extends Item {
	public enum CardKind {
		ACTIVITY("activity_card"),
		ENERGY("energy_card"),
		LAG("lag_card"),
		PROGRESS("progress_card"),
		REACTOR("reactor_card"),
		TEXT("text_card"),
		TIME("time_card"),
		DETECTOR("detector_card"),
		INVENTORY("inv_card");

		public final String id;

		CardKind(final String id) {
			this.id = id;
		}
	}

	private final CardKind kind;

	public Ic2MonitorCardItem(final Properties properties, final CardKind kind) {
		super(properties);
		this.kind = kind;
	}

	public CardKind getKind() {
		return this.kind;
	}

	public static @Nullable BlockPos getBoundPos(final ItemStack stack) {
		CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return null;
		CompoundTag tag = cd.copyTag();
		if (tag.getIntOr("Bound", 0) == 0) return null;
		return new BlockPos(tag.getIntOr("BX", 0), tag.getIntOr("BY", 0), tag.getIntOr("BZ", 0));
	}

	public static void setBoundPos(final ItemStack stack, final BlockPos pos) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			tag.putInt("Bound", 1);
			tag.putInt("BX", pos.getX());
			tag.putInt("BY", pos.getY());
			tag.putInt("BZ", pos.getZ());
		});
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
			if (!context.getLevel().isClientSide()) {
				BlockPos pos = context.getClickedPos();
				setBoundPos(context.getItemInHand(), pos);
				context.getPlayer().sendOverlayMessage(
					Component.literal("Monitor Card bound to " + pos.toShortString()).withStyle(ChatFormatting.GREEN)
				);
			}
			return InteractionResult.SUCCESS;
		}
		return super.useOn(context);
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay display,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		BlockPos bp = getBoundPos(stack);
		if (bp != null) {
			tooltipAdder.accept(Component.literal("Target: " + bp.toShortString()).withStyle(ChatFormatting.AQUA));
		} else {
			tooltipAdder.accept(Component.literal("Shift+Right-Click block to bind target").withStyle(ChatFormatting.GRAY));
		}
	}
}
