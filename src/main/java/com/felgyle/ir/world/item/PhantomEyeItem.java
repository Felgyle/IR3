package com.felgyle.ir.world.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Phantom Eye ported from the Phantom Eye mod:
 * - Drops from Phantoms (15% + 5% per Looting) and appears in Jungle Temple chests (28%, 1-2x)
 * - Edible (nutrition 2, saturation 0.5, always edible): grants 10s Levitation + 30% Poison II (5s) or 70% Weakness (30s)
 * - Brews Awkward Potion into Potion of Levitation, and serves as Night Courier Bat food in Mailboxes!
 */
public class PhantomEyeItem extends Item {
	public static final FoodProperties FOOD = new FoodProperties.Builder()
		.nutrition(2)
		.saturationModifier(0.5F)
		.alwaysEdible()
		.build();

	public PhantomEyeItem(final Properties properties) {
		super(properties.food(FOOD));
	}

	@Override
	public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity entity) {
		ItemStack result = super.finishUsingItem(stack, level, entity);
		if (!level.isClientSide()) {
			entity.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 0, false, true));
			if (level.getRandom().nextInt(100) < 30) {
				entity.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1, false, true));
			} else {
				entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0, false, true));
			}
		}
		return result;
	}
}
