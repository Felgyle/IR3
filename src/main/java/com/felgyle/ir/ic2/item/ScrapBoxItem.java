package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.registry.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Classic IC2 Scrap Box (crafted from 9 Scrap): right-click to open for random industrial loot!
 */
public class ScrapBoxItem extends Item {
	public ScrapBoxItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (!level.isClientSide()) {
			ItemStack reward = rollReward(level.getRandom());
			if (!player.getAbilities().instabuild) {
				held.shrink(1);
			}
			if (!player.getInventory().add(reward)) {
				level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY() + 0.5D, player.getZ(), reward));
			}
			level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.85F, 1.1F);
		}
		return InteractionResult.SUCCESS;
	}

	public static ItemStack rollReward(final RandomSource random) {
		int roll = random.nextInt(100);
		if (roll < 14) {
			return new ItemStack(Items.WOODEN_HOE);
		}
		if (roll < 26) {
			return new ItemStack(Items.DIRT, 1);
		}
		if (roll < 38) {
			return new ItemStack(Items.COAL, 1);
		}
		if (roll < 48) {
			return new ItemStack(Ic2Items.RUBBER, 1);
		}
		if (roll < 58) {
			return new ItemStack(Items.REDSTONE, 1);
		}
		if (roll < 66) {
			return new ItemStack(Items.GLOWSTONE_DUST, 1);
		}
		if (roll < 74) {
			return new ItemStack(Ic2Items.COPPER_DUST, 1);
		}
		if (roll < 81) {
			return new ItemStack(ModItems.TIN_DUST, 1);
		}
		if (roll < 88) {
			return new ItemStack(Ic2Items.IRON_DUST, 1);
		}
		if (roll < 93) {
			return new ItemStack(Ic2Items.GOLD_DUST, 1);
		}
		if (roll < 96) {
			return new ItemStack(ModItems.SILVER_DUST, 1);
		}
		if (roll < 98) {
			return new ItemStack(Items.CAKE, 1);
		}
		return new ItemStack(Items.DIAMOND, 1);
	}
}
