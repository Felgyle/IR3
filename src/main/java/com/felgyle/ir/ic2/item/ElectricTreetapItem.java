package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.world.level.block.RubberSapLogBlock;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Electric Treetap (10,000 EU, LV) adapted directly to IR3's native Hevea sap log ({@code ir:rubber_log_sap}).
 */
public class ElectricTreetapItem extends Item implements IElectricItem {
	public static final int MAX_EU = 10_000;
	public static final int COST_PER_TAP = 50;

	public ElectricTreetapItem(final Properties properties) {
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
		BlockState state = level.getBlockState(pos);
		if (!state.is(ModBlocks.RUBBER_LOG_SAP)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = context.getItemInHand();
		Player player = context.getPlayer();
		boolean creative = player != null && player.getAbilities().instabuild;
		if (!creative && EuItemHelper.getEu(stack) < COST_PER_TAP) {
			return InteractionResult.FAIL;
		}
		if (level instanceof ServerLevel serverLevel) {
			if (!creative) {
				EuItemHelper.useEu(stack, COST_PER_TAP);
			}
			Direction dropSide = state.hasProperty(RubberSapLogBlock.FACING)
				? state.getValue(RubberSapLogBlock.FACING)
				: context.getClickedFace();
			int count = 2 + serverLevel.getRandom().nextInt(3); // Electric treetap yields rich 2-4 resin!
			double dx = pos.getX() + 0.5 + dropSide.getStepX() * 0.65;
			double dy = pos.getY() + 0.5 + dropSide.getStepY() * 0.65;
			double dz = pos.getZ() + 0.5 + dropSide.getStepZ() * 0.65;
			ItemEntity resinDrop = new ItemEntity(serverLevel, dx, dy, dz, new ItemStack(ModItems.RUBBER_RESIN, count));
			resinDrop.setDeltaMovement(
				dropSide.getStepX() * 0.14 + (serverLevel.getRandom().nextDouble() - 0.5) * 0.05,
				0.18,
				dropSide.getStepZ() * 0.14 + (serverLevel.getRandom().nextDouble() - 0.5) * 0.05
			);
			serverLevel.addFreshEntity(resinDrop);
			serverLevel.playSound(null, pos, Ic2Sounds.TREETAP, SoundSource.BLOCKS, 0.9F, 1.1F);
			serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), dx, dy, dz, 8, 0.12, 0.12, 0.12, 0.04);

			if (serverLevel.getRandom().nextInt(3) != 0) {
				BlockState dryLog = ModBlocks.RUBBER_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
				serverLevel.setBlock(pos, dryLog, Block.UPDATE_ALL);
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
	}
}
