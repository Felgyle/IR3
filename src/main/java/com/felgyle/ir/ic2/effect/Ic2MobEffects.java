package com.felgyle.ir.ic2.effect;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Authentic IC2 Classic status effects:
 * - {@link #RADIATION}: radioactive poisoning from unshielded Uranium / reactor meltdowns (blocked by full Hazmat Suit!).
 * - {@link #SHAKY}: classic IC2 alcohol / caffeine tremor from strong Booze Barrel brews & Dragonblood.
 */
public final class Ic2MobEffects {
	public static final Holder<MobEffect> RADIATION = Registry.registerForHolder(
		BuiltInRegistries.MOB_EFFECT,
		IndustrialReNew.id("radiation"),
		new RadiationEffect()
	);

	public static final Holder<MobEffect> SHAKY = Registry.registerForHolder(
		BuiltInRegistries.MOB_EFFECT,
		IndustrialReNew.id("shaky"),
		new ShakyEffect()
	);

	private Ic2MobEffects() {
	}

	public static void initialize() {
	}

	private static final class RadiationEffect extends MobEffect {
		RadiationEffect() {
			super(MobEffectCategory.HARMFUL, 0x76D424);
		}

		@Override
		public boolean shouldApplyEffectTickThisTick(final int duration, final int amplifier) {
			int interval = Math.max(10, 40 >> Math.min(2, amplifier));
			return duration % interval == 0;
		}

		@Override
		public boolean applyEffectTick(final ServerLevel level, final LivingEntity entity, final int amplifier) {
			if (Ic2ArmorHandler.hasFullHazmat(entity)) {
				return false; // Hazmat Suit neutralizes radiation!
			}
			float dmg = 1.0F + amplifier * 0.75F;
			entity.hurtServer(level, level.damageSources().magic(), dmg);
			return true;
		}
	}

	private static final class ShakyEffect extends MobEffect {
		ShakyEffect() {
			super(MobEffectCategory.NEUTRAL, 0xC68B3A);
		}

		@Override
		public boolean shouldApplyEffectTickThisTick(final int duration, final int amplifier) {
			return duration % 5 == 0;
		}

		@Override
		public boolean applyEffectTick(final ServerLevel level, final LivingEntity entity, final int amplifier) {
			// Gentle camera/heading wobble matching IC2 Classic's Shaky drunkenness effect
			float strength = (amplifier + 1) * 1.4F;
			float yawJitter = (level.getRandom().nextFloat() - 0.5F) * strength;
			float pitchJitter = (level.getRandom().nextFloat() - 0.5F) * strength * 0.6F;
			entity.setYRot(entity.getYRot() + yawJitter);
			entity.setXRot(Mth.clamp(entity.getXRot() + pitchJitter, -89.0F, 89.0F));
			return true;
		}
	}
}
