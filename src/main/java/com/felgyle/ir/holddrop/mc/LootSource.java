package com.felgyle.ir.holddrop.mc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import org.jspecify.annotations.Nullable;

/**
 * Tracks the active kill DamageSource during LivingEntity.dropAllDeathLoot
 * so Looting on Hold Drop ThrownWeapon entities works identically to melee hits.
 */
public final class LootSource {
	private static final ThreadLocal<List<@Nullable DamageSource>> STACK = new ThreadLocal<>();

	private LootSource() {
	}

	public static void push(final @Nullable DamageSource source) {
		List<@Nullable DamageSource> stack = STACK.get();
		if (stack == null) {
			stack = new ArrayList<>();
			STACK.set(stack);
		}
		stack.add(source);
	}

	public static void pop() {
		List<@Nullable DamageSource> stack = STACK.get();
		if (stack == null) {
			return;
		}
		if (!stack.isEmpty()) {
			stack.remove(stack.size() - 1);
		}
		if (stack.isEmpty()) {
			STACK.remove();
		}
	}

	public static @Nullable DamageSource current() {
		List<@Nullable DamageSource> stack = STACK.get();
		return (stack == null || stack.isEmpty()) ? null : stack.get(stack.size() - 1);
	}
}
