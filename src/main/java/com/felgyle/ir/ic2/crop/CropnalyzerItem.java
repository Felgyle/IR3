package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Classic IC2 Cropnalyzer (10,000 EU, LV):
 * - Right-click a planted IC2 Crop to inspect exact species, tier, G/Ga/R genetics, nutrients, hydration, & Weed-EX!
 * - Right-click in air with a Seed Bag in your offhand to scan and reveal its genetics!
 */
public class CropnalyzerItem extends Item implements IElectricItem {
	public static final int MAX_EU = 10_000;
	public static final int SCAN_COST = 100;

	public CropnalyzerItem(final Properties properties) {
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
		Player player = context.getPlayer();
		if (player == null || !(level.getBlockEntity(pos) instanceof Ic2CropBlockEntity be)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = context.getItemInHand();
		if (!player.getAbilities().instabuild && !EuItemHelper.useEu(stack, SCAN_COST)) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			level.playSound(null, pos, Ic2Sounds.SCANNER, SoundSource.PLAYERS, 0.7F, 1.25F);
			Ic2CropSpecies sp = be.getSpecies();
			if (sp == null) {
				player.sendSystemMessage(Component.literal(String.format(
					"Empty Crop | Nutrients: %d | Hydration: %d | Weed-EX: %d",
					be.getNutrients(), be.getHydration(), be.getWeedEx()
				)).withStyle(ChatFormatting.YELLOW));
			} else {
				int stage = level.getBlockState(pos).getValue(Ic2CropBlock.STAGE);
				player.sendSystemMessage(
					Component.translatable("crop.ir." + sp.id()).withStyle(ChatFormatting.GREEN)
						.append(Component.literal(String.format(
							" (Tier %d, Stage %d/3) | G:%d Ga:%d R:%d | N:%d H:%d W:%d",
							sp.tier(), stage, be.getGrowth(), be.getGain(), be.getResistance(),
							be.getNutrients(), be.getHydration(), be.getWeedEx()
						)).withStyle(ChatFormatting.AQUA))
				);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		if (other.getItem() instanceof CropSeedBagItem && CropSeedBagItem.getScanLevel(other) < 4) {
			if (!player.getAbilities().instabuild && !EuItemHelper.useEu(held, SCAN_COST)) {
				return InteractionResult.FAIL;
			}
			if (!level.isClientSide()) {
				CropSeedBagItem.setScanned(other);
				level.playSound(null, player.blockPosition(), Ic2Sounds.SCANNER, SoundSource.PLAYERS, 0.75F, 1.3F);
				Ic2CropSpecies sp = CropSeedBagItem.getSpecies(other);
				player.sendSystemMessage(
					Component.translatable("crop.ir." + sp.id()).withStyle(ChatFormatting.GREEN)
						.append(Component.literal(String.format(
							" (Tier %d) | G:%d Ga:%d R:%d",
							sp.tier(), CropSeedBagItem.getGrowth(other), CropSeedBagItem.getGain(other), CropSeedBagItem.getResistance(other)
						)).withStyle(ChatFormatting.AQUA))
				);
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
