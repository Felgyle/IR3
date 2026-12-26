package com.felgyle.ir.holddrop.mc;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.damagesource.DamageSource;
import org.jspecify.annotations.Nullable;

/**
 * Tracks the active kill DamageSource during LivingEntity.dropAllDeathLoot
 * so Looting on Hold Drop ThrownWeapon entities works identically to melee hits.
 */
public final class LootSource {
	private static final ThreadLocal<Deque<DamageSource>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

	private LootSource() {
	}

	public static void push(final DamageSource source) {
		STACK.get().push(source);
	}

	public static void pop() {
		Deque<DamageSource> stack = STACK.get();
		if (!stack.isEmpty()) {
			stack.pop();
		}
		if (stack.isEmpty()) {
			STACK.remove();
		}
	}

	public static @Nullable DamageSource current() {
		Deque<DamageSource> stack = STACK.get();
		return stack.isEmpty() ? null : stack.peek();
	}
}
