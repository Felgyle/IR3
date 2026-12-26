package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2Items;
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
 * Classic IC2 Drinks & Terra Wart:
 * - Beer Mug, Whisky Mug, Rum Mug, Cold Coffee, Dark Coffee, Coffee (returns empty Stone Mug on consumption!)
 * - Terra Wart (cleanses negative status effects!)
 */
public class Ic2DrinkItem extends Item {
	public enum DrinkType {
		BEER(true),
		WHISKY(true),
		RUM(true),
		COLD_COFFEE(true),
		DARK_COFFEE(true),
		COFFEE(true),
		TERRA_WART(false);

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
					ItemStack mug = new ItemStack(Ic2Items.MUG);
					if (held.isEmpty()) {
						player.setItemInHand(hand, mug);
					} else if (!player.getInventory().add(mug)) {
						level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
							level, player.getX(), player.getY() + 0.5, player.getZ(), mug
						));
					}
				}
			}
			player.getCooldowns().addCooldown(held, 15);
		}
		return InteractionResult.SUCCESS;
	}

	private void applyEffect(final LivingEntity entity) {
		switch (this.drinkType) {
			case BEER -> {
				entity.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1200, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 160, 0));
			}
			case WHISKY -> {
				entity.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 2400, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 2400, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 2400, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 220, 0));
			}
			case RUM -> {
				entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1800, 0));
				entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1800, 1));
				entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 0));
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
		}
	}
}
