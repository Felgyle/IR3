package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.effect.Ic2MobEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Classic IC2 Drinks, Teas, Rare Aged Spirits, Cakes & Terra Wart!
 */
public class Ic2DrinkItem extends Item {
	public enum DrinkType {
		BEER(true),
		WHISKY(true),
		WHISKY_50Y(true),
		RUM(true),
		COLD_COFFEE(true),
		DARK_COFFEE(true),
		COFFEE(true),
		TEA(true),
		GREEN_TEA(true),
		FRUIT_TEA(true),
		ICED_TEA(true),
		HOT_COCOA(true),
		DRAGONBLOOD(true),
		TERRA_WART(false),
		CHOCOLATE_CAKE(false),
		COFFEE_CAKE(false),
		HONEY_CAKE(false),
		LEMON_CAKE(false),
		FILLED_TIN_CAN(false);

		final boolean returnsMug;

		DrinkType(final boolean returnsMug) {
			this.returnsMug = returnsMug;
		}
	}

	private final DrinkType drinkType;

	public Ic2DrinkItem(final Properties properties, final DrinkType drinkType) {
		super(properties);
		this.drinkType = drinkType;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (!level.isClientSide()) {
			applyEffect(player);
			level.playSound(
				null,
				player.blockPosition(),
				this.drinkType.returnsMug ? SoundEvents.GENERIC_DRINK.value() : SoundEvents.GENERIC_EAT.value(),
				SoundSource.PLAYERS,
				0.9F,
				1.0F
			);
			if (!player.getAbilities().instabuild) {
				held.shrink(1);
				if (this.drinkType.returnsMug) {
					giveReturn(level, player, hand, held, new ItemStack(Ic2Items.MUG));
				} else if (this.drinkType == DrinkType.FILLED_TIN_CAN) {
					giveReturn(level, player, hand, held, new ItemStack(Ic2Items.TIN_CAN));
				}
			}
			player.getCooldowns().addCooldown(held, 15);
		}
		return InteractionResult.SUCCESS;
	}

	private static void giveReturn(final Level level, final Player player, final InteractionHand hand, final ItemStack held, final ItemStack ret) {
		if (held.isEmpty()) {
			player.setItemInHand(hand, ret);
		} else if (!player.getInventory().add(ret)) {
			level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
				level, player.getX(), player.getY() + 0.5, player.getZ(), ret
			));
		}
	}

	private void applyEffect(final LivingEntity entity) {
		switch (this.drinkType) {
			case BEER -> {
				entity.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1200, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0));
				entity.addEffect(new MobEffectInstance(Ic2MobEffects.SHAKY, 200, 0));
			}
			case WHISKY -> {
				entity.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 2400, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 2400, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 2400, 1));
				entity.addEffect(new MobEffectInstance(Ic2MobEffects.SHAKY, 320, 1));
			}
			case WHISKY_50Y -> {
				entity.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 6000, 2));
				entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 2));
				entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 4800, 2));
				entity.addEffect(new MobEffectInstance(Ic2MobEffects.SHAKY, 400, 1));
			}
			case RUM -> {
				entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1800, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1800, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 0));
				entity.addEffect(new MobEffectInstance(Ic2MobEffects.SHAKY, 240, 0));
			}
			case COLD_COFFEE -> {
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 600, 0));
			}
			case DARK_COFFEE -> {
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 1200, 1));
			}
			case COFFEE -> {
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 2400, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 2400, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0));
			}
			case TEA -> {
				entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 0));
				if (entity instanceof Player p) p.getFoodData().eat(3, 0.4F);
			}
			case GREEN_TEA -> {
				entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 1200, 0));
				if (entity instanceof Player p) p.getFoodData().eat(4, 0.5F);
			}
			case FRUIT_TEA -> {
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 0));
				if (entity instanceof Player p) p.getFoodData().eat(5, 0.6F);
			}
			case ICED_TEA -> {
				entity.clearFire();
				entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 1000, 0));
			}
			case HOT_COCOA -> {
				entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
				if (entity instanceof Player p) p.getFoodData().eat(6, 0.8F);
			}
			case DRAGONBLOOD -> {
				entity.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 4800, 2));
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 4800, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 4800, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 1));
			}
			case TERRA_WART -> {
				entity.removeEffect(MobEffects.POISON);
				entity.removeEffect(MobEffects.WITHER);
				entity.removeEffect(MobEffects.NAUSEA);
				entity.removeEffect(MobEffects.BLINDNESS);
				entity.removeEffect(MobEffects.MINING_FATIGUE);
				entity.removeEffect(MobEffects.SLOWNESS);
				entity.removeEffect(MobEffects.HUNGER);
				entity.removeEffect(MobEffects.WEAKNESS);
			}
			case CHOCOLATE_CAKE -> {
				if (entity instanceof Player p) p.getFoodData().eat(10, 0.9F);
				entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
			}
			case COFFEE_CAKE -> {
				if (entity instanceof Player p) p.getFoodData().eat(8, 0.8F);
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 1200, 0));
			}
			case HONEY_CAKE -> {
				if (entity instanceof Player p) p.getFoodData().eat(10, 0.9F);
				entity.removeEffect(MobEffects.POISON);
				entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0));
			}
			case LEMON_CAKE -> {
				if (entity instanceof Player p) p.getFoodData().eat(8, 0.8F);
				entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 1800, 1));
			}
			case FILLED_TIN_CAN -> {
				if (entity instanceof Player p) p.getFoodData().eat(6, 0.8F);
			}
		}
	}
}
