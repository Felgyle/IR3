package com.felgyle.ir.ic2.util;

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
 * Precision Wrench: 100% lossless electric wrench (MV, 40,000 EU) — Shift+Right-click dismantles any
 * IC2 machine/generator/storage/tube with zero breakage risk; Right-click rotates facing!
 */
public class PrecisionWrenchItem extends Item implements IElectricItem {
	private static final int MAX_EU = 40_000;

	public PrecisionWrenchItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		BlockState state = level.getBlockState(pos);
		if (player == null || !(state.getBlock() instanceof IWrenchable wrenchable)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			if (!player.getAbilities().instabuild && !EuItemHelper.useEu(stack, 100)) {
				return InteractionResult.FAIL;
			}
			if (player.isShiftKeyDown()) {
				if (wrenchable.wrenchDismantle(level, pos, state, player)) {
					level.playSound(null, pos, Ic2Sounds.WRENCH, SoundSource.PLAYERS, 0.9F, 1.15F);
					return InteractionResult.SUCCESS;
				}
			} else {
				Direction target = context.getClickedFace();
				if (wrenchable.wrenchCanSetFacing(level, pos, state, target, player)
					&& wrenchable.wrenchSetFacing(level, pos, state, target, player)) {
					level.playSound(null, pos, Ic2Sounds.WRENCH, SoundSource.PLAYERS, 0.9F, 1.15F);
					return InteractionResult.SUCCESS;
				}
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return MAX_EU;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return EuTier.MV;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return 256;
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
	public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final TooltipDisplay disp, final Consumer<Component> out, final TooltipFlag flag) {
		out.accept(EuItemHelper.formatEuTooltip(stack));
		out.accept(Component.literal("100% Lossless Precision Dismantle").withStyle(ChatFormatting.GREEN));
	}
}
