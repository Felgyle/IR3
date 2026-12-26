package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Chainsaw (30,000 EU, LV):
 * - Electric Axe + Shears (cuts logs, planks, leaves, wool, cobwebs fast and drops leaves/cobwebs intact!).
 * - Shears sheep on right-click (50 EU).
 * - Deals 9 melee damage when charged (100 EU/hit) with authentic IC2 chainsaw audio!
 */
public class ChainsawItem extends Item implements IElectricItem {
	public static final int MAX_EU = 30_000;
	public static final int COST_MINE = 50;
	public static final int COST_HIT = 100;

	public ChainsawItem(final Properties properties) {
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
	public float getDestroySpeed(final ItemStack stack, final BlockState state) {
		if (EuItemHelper.getEu(stack) < COST_MINE) {
			return 1.0F;
		}
		if (state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL) || state.is(Blocks.COBWEB)) {
			return 12.0F;
		}
		return 1.0F;
	}

	@Override
	public boolean isCorrectToolForDrops(final ItemStack stack, final BlockState state) {
		if (EuItemHelper.getEu(stack) < COST_MINE) {
			return false;
		}
		return state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL) || state.is(Blocks.COBWEB);
	}

	@Override
	public boolean mineBlock(
		final ItemStack stack,
		final Level level,
		final BlockState state,
		final BlockPos pos,
		final LivingEntity miner
	) {
		if (!level.isClientSide()) {
			boolean creative = miner instanceof Player p && p.getAbilities().instabuild;
			if (EuItemHelper.getEu(stack) >= COST_MINE || creative) {
				if (!creative) {
					EuItemHelper.useEu(stack, COST_MINE);
				}
				// Shear-like drop for leaves & cobweb!
				if (!creative && (state.is(BlockTags.LEAVES) || state.is(Blocks.COBWEB))) {
					Block.popResource(level, pos, new ItemStack(state.getBlock().asItem()));
				}
				level.playSound(
					null,
					pos,
					level.getRandom().nextBoolean() ? Ic2Sounds.CHAINSAW_USE_1 : Ic2Sounds.CHAINSAW_USE_2,
					SoundSource.PLAYERS,
					0.6F,
					0.95F + level.getRandom().nextFloat() * 0.1F
				);
			}
		}
		return true;
	}

	@Override
	public void hurtEnemy(final ItemStack stack, final LivingEntity target, final LivingEntity attacker) {
		if (attacker.level() instanceof ServerLevel serverLevel) {
			boolean creative = attacker instanceof Player p && p.getAbilities().instabuild;
			if (creative || EuItemHelper.useEu(stack, COST_HIT)) {
				// Bonus chainsaw tear damage (total ~9 dmg with base fist/item hit)
				target.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(attacker), 8.0F);
				serverLevel.playSound(
					null,
					attacker.blockPosition(),
					Ic2Sounds.CHAINSAW_USE_1,
					SoundSource.PLAYERS,
					0.75F,
					1.0F
				);
			}
		}
	}

	@Override
	public InteractionResult interactLivingEntity(
		final ItemStack stack,
		final Player player,
		final LivingEntity target,
		final InteractionHand hand
	) {
		if (target instanceof Sheep sheep && sheep.readyForShearing()) {
			boolean creative = player.getAbilities().instabuild;
			if (!creative && EuItemHelper.getEu(stack) < COST_MINE) {
				return InteractionResult.FAIL;
			}
			if (player.level() instanceof ServerLevel serverLevel) {
				if (!creative) {
					EuItemHelper.useEu(stack, COST_MINE);
				}
				sheep.shear(serverLevel, SoundSource.PLAYERS, stack);
				serverLevel.playSound(null, sheep.blockPosition(), Ic2Sounds.CHAINSAW_USE_2, SoundSource.PLAYERS, 0.7F, 1.15F);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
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
