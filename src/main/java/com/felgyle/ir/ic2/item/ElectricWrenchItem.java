package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IWrenchable;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Electric Wrench (12,000 EU, LV):
 * - Right-click: rotates IC2 machines/storages/transformers (50 EU).
 * - Shift + Right-click: lossless safe dismantle (500 EU, or 1000 EU in Lossless Mode).
 */
public class ElectricWrenchItem extends Item implements IElectricItem, IModeSwitchable {
	private static final String TAG_LOSSLESS = "ic2_wrench_lossless";
	public static final int MAX_EU = 12_000;

	public ElectricWrenchItem(final Properties properties) {
		super(properties);
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return MAX_EU;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return EuTier.LV;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return 100;
	}

	@Override
	public boolean canProvideEnergy(final ItemStack stack) {
		return false;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		return EuItemHelper.getBarWidth(stack);
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		return EuItemHelper.getBarColor(stack);
	}

	@Override
	public void switchMode(final ServerPlayer player, final ItemStack stack) {
		boolean next = !EuItemHelper.getCustomBool(stack, TAG_LOSSLESS);
		EuItemHelper.setCustomBool(stack, TAG_LOSSLESS, next);
		player.sendOverlayMessage(Component.translatable(
			next ? "message.ir.ic2.wrench_lossless" : "message.ir.ic2.wrench_normal"
		).withStyle(next ? ChatFormatting.AQUA : ChatFormatting.YELLOW));
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		Player player = context.getPlayer();
		if (player == null || !(state.getBlock() instanceof IWrenchable wrenchable)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = context.getItemInHand();
		boolean dismantle = player.isShiftKeyDown();
		boolean lossless = EuItemHelper.getCustomBool(stack, TAG_LOSSLESS);
		int cost = dismantle ? (lossless ? 1000 : 500) : 50;
		if (!player.getAbilities().instabuild && EuItemHelper.getEu(stack) < cost) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			boolean acted;
			if (dismantle) {
				acted = wrenchable.wrenchDismantle(level, pos, state, player);
			} else {
				Direction targetDir = context.getClickedFace();
				if (wrenchable.wrenchCanSetFacing(level, pos, state, targetDir, player)) {
					acted = wrenchable.wrenchSetFacing(level, pos, state, targetDir, player);
				} else {
					acted = wrenchable.wrenchSetFacing(level, pos, state, targetDir.getOpposite(), player);
				}
			}
			if (acted) {
				if (!player.getAbilities().instabuild) {
					EuItemHelper.useEu(stack, cost);
				}
				level.playSound(null, pos, Ic2Sounds.WRENCH, SoundSource.BLOCKS, 0.9F, 1.05F + level.getRandom().nextFloat() * 0.1F);
				return InteractionResult.SUCCESS;
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		tooltipAdder.accept(EuItemHelper.formatEuTooltip(stack));
		boolean lossless = EuItemHelper.getCustomBool(stack, TAG_LOSSLESS);
		tooltipAdder.accept(Component.translatable(
			lossless ? "message.ir.ic2.wrench_lossless" : "message.ir.ic2.wrench_normal"
		).withStyle(ChatFormatting.GRAY));
	}
}
