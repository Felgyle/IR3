package com.felgyle.ir.holddrop.mc;

import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

public final class Stun {
	private static final Map<LivingEntity, Held> ON = new WeakHashMap<>();

	private Stun() {
	}

	public static void start(final LivingEntity target) {
		int ticks = Throwing.rules().stunTenths * 2;
		if (ticks > 0 && target.isAlive() && target.level() instanceof ServerLevel level && !immune(target)) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks * 2, 0, false, false, true));
			if (target instanceof Player) {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1, false, false, true));
			} else {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6, false, false, true));
				LivingEntity fought = null;
				if (target instanceof Mob mob) {
					Held before = ON.get(target);
					fought = before != null ? before.fought() : mob.getTarget();
					ON.remove(target);
					mob.setTarget(null);
					mob.getNavigation().stop();
				}
				ON.put(target, new Held(level.getGameTime() + ticks, fought));
			}
		}
	}

	static boolean immune(final LivingEntity target) {
		if (Loader.get().isBoss(target.getType())) {
			return true;
		}
		Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
		return id != null && Throwing.rules().has("noStun", id.toString());
	}

	public static boolean blocksTarget(final LivingEntity mob) {
		Held held = ON.get(mob);
		return held != null && mob.level().getGameTime() < held.until();
	}

	public static void tick() {
		Fuse.tick();
		if (!ON.isEmpty()) {
			Iterator<Entry<LivingEntity, Held>> it = ON.entrySet().iterator();
			while (it.hasNext()) {
				Entry<LivingEntity, Held> entry = it.next();
				LivingEntity who = entry.getKey();
				Held held = entry.getValue();
				if (who.level() instanceof ServerLevel level && who.isAlive() && !who.isRemoved()) {
					long now = level.getGameTime();
					if (now >= held.until()) {
						it.remove();
						LivingEntity fought = held.fought();
						if (who instanceof Mob mob
							&& mob.getTarget() == null
							&& fought != null
							&& fought.isAlive()
							&& fought.level() == who.level()
							&& !(fought instanceof Player p && (p.isCreative() || p.isSpectator()))) {
							mob.setTarget(fought);
						}
					} else {
						if (who instanceof Mob mob) {
							mob.getNavigation().stop();
						}
						if (now % 4L == 0L) {
							double a = now * 0.5;
							double r = Math.max(0.3, who.getBbWidth() * 0.6);
							double y = who.getY() + who.getBbHeight() + 0.25;
							for (int k = 0; k < 3; k++) {
								double b = a + k * Math.PI * 2.0 / 3.0;
								level.sendParticles(
									ParticleTypes.ELECTRIC_SPARK,
									who.getX() + Math.cos(b) * r,
									y,
									who.getZ() + Math.sin(b) * r,
									1,
									0.0,
									0.0,
									0.0,
									0.0
								);
							}
						}
					}
				} else {
					it.remove();
				}
			}
		}
	}

	private record Held(long until, LivingEntity fought) {
	}
}
