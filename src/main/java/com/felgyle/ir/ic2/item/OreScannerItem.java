package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.registry.ModBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
 * Classic IC2 Ore Scanners:
 * - OD Scanner (LV, 10,000 EU, 50 EU/scan): 5x5 column ore density score.
 * - OV Scanner (MV, 100,000 EU, 250 EU/scan): 9x9 column detailed ore breakdown (including IR3 Tin & Silver!).
 */
public class OreScannerItem extends Item implements IElectricItem {
	private final boolean ovScanner;

	public OreScannerItem(final Properties properties, final boolean ovScanner) {
		super(properties);
		this.ovScanner = ovScanner;
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return this.ovScanner ? 100_000 : 10_000;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return this.ovScanner ? EuTier.MV : EuTier.LV;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return this.ovScanner ? 256 : 100;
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
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		int cost = this.ovScanner ? 250 : 50;
		boolean creative = player.getAbilities().instabuild;
		if (!creative && EuItemHelper.getEu(stack) < cost) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			if (!creative) {
				EuItemHelper.useEu(stack, cost);
			}
			level.playSound(null, player.blockPosition(), Ic2Sounds.SCANNER, SoundSource.PLAYERS, 0.85F, 1.0F);
			int radius = this.ovScanner ? 4 : 2;
			BlockPos origin = player.blockPosition();
			int minY = level.getMinY();
			int maxY = origin.getY();
			int totalBlocks = 0;
			int totalValue = 0;
			Map<Block, Integer> foundCounts = new LinkedHashMap<>();

			BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					for (int y = maxY; y >= minY; y--) {
						cursor.set(origin.getX() + dx, y, origin.getZ() + dz);
						BlockState state = level.getBlockState(cursor);
						if (state.isAir()) {
							continue;
						}
						totalBlocks++;
						int val = getOreValue(state.getBlock());
						if (val > 0) {
							totalValue += val;
							foundCounts.merge(state.getBlock(), 1, Integer::sum);
						}
					}
				}
			}

			int density = totalBlocks > 0 ? Math.round((totalValue * 1000.0F) / totalBlocks) : 0;
			if (!this.ovScanner) {
				player.sendSystemMessage(Component.translatable(
					"message.ir.ic2.od_scan",
					density,
					foundCounts.values().stream().mapToInt(Integer::intValue).sum()
				).withStyle(ChatFormatting.YELLOW));
			} else {
				player.sendSystemMessage(Component.translatable("message.ir.ic2.ov_scan_header", density).withStyle(ChatFormatting.AQUA));
				if (foundCounts.isEmpty()) {
					player.sendSystemMessage(Component.translatable("message.ir.ic2.ov_scan_none").withStyle(ChatFormatting.GRAY));
				} else {
					foundCounts.entrySet().stream()
						.sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
						.limit(8)
						.forEach(entry -> player.sendSystemMessage(
							Component.literal(" • ").withStyle(ChatFormatting.DARK_GRAY)
								.append(entry.getKey().getName().copy().withStyle(ChatFormatting.WHITE))
								.append(Component.literal(": " + entry.getValue()).withStyle(ChatFormatting.GOLD))
						));
				}
			}
			player.getCooldowns().addCooldown(stack, 15);
		}
		return InteractionResult.SUCCESS;
	}

	private static int getOreValue(final Block block) {
		if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE || block == Blocks.ANCIENT_DEBRIS) {
			return 6;
		}
		if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) {
			return 5;
		}
		if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE
			|| block == ModBlocks.SILVER_ORE || block == ModBlocks.DEEPSLATE_SILVER_ORE || block == ModBlocks.NETHER_SILVER_ORE) {
			return 4;
		}
		if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE
			|| block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE
			|| block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) {
			return 3;
		}
		if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE
			|| block == ModBlocks.TIN_ORE || block == ModBlocks.DEEPSLATE_TIN_ORE) {
			return 2;
		}
		if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE || block == Blocks.NETHER_QUARTZ_ORE) {
			return 1;
		}
		String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
		return path.endsWith("_ore") ? 2 : 0;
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
