package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * IC2 Classic Electric Jackhammer: ultra-high-speed stone, deepslate, and ore breaker (30,000 EU, 100 EU/block)!
 */
public class JackhammerItem extends Item implements IElectricItem {
	private static final int MAX_EU = 30_000;
	private static final int COST = 100;

	public JackhammerItem(final Properties properties) {
		super(properties);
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
	public boolean isCorrectToolForDrops(final ItemStack stack, final BlockState state) {
		return EuItemHelper.getEu(stack) >= COST && state.is(BlockTags.MINEABLE_WITH_PICKAXE);
	}

	@Override
	public float getDestroySpeed(final ItemStack stack, final BlockState state) {
		if (EuItemHelper.getEu(stack) < COST) return 1.0F;
		return state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? 32.0F : 1.0F;
	}

	@Override
	public boolean mineBlock(final ItemStack stack, final Level level, final BlockState state, final BlockPos pos, final LivingEntity miner) {
		if (!level.isClientSide() && state.getDestroySpeed(level, pos) > 0.0F) {
			EuItemHelper.useEu(stack, COST);
			level.playSound(null, pos, Ic2Sounds.DRILL_HARD, SoundSource.PLAYERS, 0.55F, 0.85F);
		}
		return true;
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
	}
}
