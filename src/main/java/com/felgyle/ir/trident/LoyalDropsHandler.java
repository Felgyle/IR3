package com.felgyle.ir.trident;

import com.felgyle.ir.holddrop.mc.Throwing;
import com.felgyle.ir.holddrop.mc.ThrownWeapon;
import com.felgyle.ir.mixin.ThrownTridentAccessor;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Handles Loyalty capturing killed mob item drops and experience orbs back to the killer.
 */
public final class LoyalDropsHandler {
	private static final Capture NONE = new Capture(null, null, 0);
	private static final ThreadLocal<Deque<Capture>> ACTIVE_CAPTURES = new ThreadLocal<>();

	public record Capture(@Nullable ServerLevel level, @Nullable Player owner, int loyaltyLevel) {
	}

	private LoyalDropsHandler() {
	}

	public static void pushCapture(final @Nullable ServerLevel level, final @Nullable DamageSource source) {
		Deque<Capture> stack = ACTIVE_CAPTURES.get();
		if (stack == null) {
			stack = new ArrayDeque<>();
			ACTIVE_CAPTURES.set(stack);
		}
		int loyaltyLevel = getLoyaltyLevel(source);
		if (level != null && loyaltyLevel > 0 && source != null && source.getEntity() instanceof Player player) {
			stack.push(new Capture(level, player, loyaltyLevel));
		} else {
			stack.push(NONE);
		}
	}

	public static void popCapture() {
		Deque<Capture> stack = ACTIVE_CAPTURES.get();
		if (stack == null) {
			return;
		}
		if (!stack.isEmpty()) {
			stack.pop();
		}
		if (stack.isEmpty()) {
			ACTIVE_CAPTURES.remove();
		}
	}

	public static @Nullable Capture activeCapture() {
		Deque<Capture> stack = ACTIVE_CAPTURES.get();
		if (stack == null || stack.isEmpty()) {
			return null;
		}
		Capture top = stack.peek();
		return top == NONE ? null : top;
	}

	public static int getLoyaltyLevel(final @Nullable DamageSource source) {
		if (source != null && source.getEntity() instanceof Player player) {
			if (source.getDirectEntity() instanceof ThrownTrident trident) {
				return trident.getEntityData().get(ThrownTridentAccessor.ir$getIdLoyalty());
			}
			if (source.getDirectEntity() instanceof ThrownWeapon weapon) {
				return Throwing.rules().enchantEffects
					? Throwing.enchant(weapon.level(), Enchantments.LOYALTY, weapon.getItem())
					: 0;
			}
			if (source.getDirectEntity() == player) {
				Holder<Enchantment> loyalty = player.level()
					.registryAccess()
					.lookup(Registries.ENCHANTMENT)
					.flatMap(reg -> reg.get(Enchantments.LOYALTY))
					.orElse(null);
				return loyalty != null ? EnchantmentHelper.getEnchantmentLevel(loyalty, player) : 0;
			}
		}
		return 0;
	}

	public static void awardExperienceOrbs(final ServerLevel level, final Vec3 pos, int amount, final Player player, final int loyaltyLevel) {
		while (amount > 0) {
			int value = ExperienceOrb.getExperienceValue(amount);
			amount -= value;
			level.addFreshEntity(new LoyalExperienceOrb(level, pos, value, player.getUUID(), loyaltyLevel));
		}
	}

	public static void tickLoyalEntity(final Entity entity, final Player owner, final int loyaltyLevel) {
		entity.xo = entity.getX();
		entity.yo = entity.getY();
		entity.zo = entity.getZ();
		entity.noPhysics = true;
		Vec3 vec3 = owner.getEyePosition().subtract(entity.position());
		entity.setPosRaw(entity.getX(), entity.getY() + vec3.y * 0.015 * loyaltyLevel, entity.getZ());
		if (entity.level().isClientSide()) {
			entity.yOld = entity.getY();
		}

		entity.setDeltaMovement(entity.getDeltaMovement().scale(0.95).add(vec3.normalize().scale(0.05 * loyaltyLevel)));
		entity.baseTick();
		if (!entity.onGround() || entity.getDeltaMovement().horizontalDistanceSqr() > 1.0E-5F || (entity.tickCount + entity.getId()) % 4 == 0) {
			entity.move(MoverType.SELF, entity.getDeltaMovement());
		}

		if (!entity.level().isClientSide() && entity.getDeltaMovement().subtract(vec3).lengthSqr() > 0.01) {
			entity.needsSync = true;
		}
	}
}
