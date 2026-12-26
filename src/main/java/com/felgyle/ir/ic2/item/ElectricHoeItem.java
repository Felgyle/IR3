package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Electric Hoe (10,000 EU, LV): tills soil at 50 EU per block without wearing out.
 */
public class ElectricHoeItem extends Item implements IElectricItem {
	public static final int MAX_EU = 10_000;
	public static final int COST_PER_TILL = 50;

	public ElectricHoeItem(final Properties properties) {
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
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (context.getClickedFace() == Direction.DOWN || !level.getBlockState(pos.above()).isAir()) {
			return InteractionResult.PASS;
		}
		BlockState state = level.getBlockState(pos);
		BlockState tilled = null;
		boolean dropHangingRoots = false;
		if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.DIRT)) {
			tilled = Blocks.FARMLAND.defaultBlockState();
		} else if (state.is(Blocks.COARSE_DIRT)) {
			tilled = Blocks.DIRT.defaultBlockState();
		} else if (state.is(Blocks.ROOTED_DIRT)) {
			tilled = Blocks.DIRT.defaultBlockState();
			dropHangingRoots = true;
		}
		if (tilled == null) {
			return InteractionResult.PASS;
		}
		ItemStack stack = context.getItemInHand();
		Player player = context.getPlayer();
		boolean creative = player != null && player.getAbilities().instabuild;
		if (!creative && EuItemHelper.getEu(stack) < COST_PER_TILL) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			if (!creative) {
				EuItemHelper.useEu(stack, COST_PER_TILL);
			}
			level.setBlock(pos, tilled, Block.UPDATE_ALL_IMMEDIATE);
			if (dropHangingRoots) {
				level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, new ItemStack(Items.HANGING_ROOTS)));
			}
			level.playSound(null, pos, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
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
	}
}
