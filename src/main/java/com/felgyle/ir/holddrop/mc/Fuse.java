package com.felgyle.ir.holddrop.mc;

import com.felgyle.ir.holddrop.LitTnt;
import com.felgyle.ir.holddrop.Rules;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;

public final class Fuse {
	private static final Map<ServerPlayer, Lit> ON = new WeakHashMap<>();
	private static final Map<PrimedTnt, Boolean> NO_BREAK = new WeakHashMap<>();

	private Fuse() {
	}

	static void charge(final ServerPlayer player, final boolean on) {
		if (on) {
			if (mayLight(player)) {
				ON.put(player, new Lit(player.getInventory().getSelectedSlot(), player.level().getGameTime()));
			}
		} else {
			Lit lit = ON.get(player);
			if (lit != null && lit.litAt < 0L) {
				ON.remove(player);
			}
		}
	}

	static boolean mayLight(final ServerPlayer player) {
		Rules rules = Throwing.rules();
		ItemStack main = player.getMainHandItem();
		return rules.litTnt && !player.isSpectator() && main.is(Items.TNT) && Throwing.mayThrow(main) && isLighter(player.getOffhandItem(), rules);
	}

	static boolean isLighter(final ItemStack stack, final Rules rules) {
		return !stack.isEmpty()
			&& (stack.getItem() instanceof FlintAndSteelItem || stack.getItem() instanceof FireChargeItem || rules.has("lighters", Throwing.idOf(stack)));
	}

	static void tick() {
		if (!ON.isEmpty()) {
			Iterator<Entry<ServerPlayer, Lit>> it = ON.entrySet().iterator();
			while (it.hasNext()) {
				Entry<ServerPlayer, Lit> entry = it.next();
				if (step(entry.getKey(), entry.getValue())) {
					it.remove();
				}
			}
		}
		if (!NO_BREAK.isEmpty()) {
			Iterator<PrimedTnt> it = NO_BREAK.keySet().iterator();
			while (it.hasNext()) {
				PrimedTnt tnt = it.next();
				if (tnt.isRemoved()) {
					it.remove();
				} else if (tnt.getFuse() <= 1) {
					it.remove();
					tnt.discard();
					tnt.level().explode(tnt, tnt.getX(), tnt.getY(0.0625), tnt.getZ(), 4.0F, ExplosionInteraction.NONE);
				}
			}
		}
	}

	private static boolean step(final ServerPlayer player, final Lit lit) {
		if (player.isRemoved() || !player.isAlive()) {
			return true;
		}
		ServerLevel level = player.level();
		long now = level.getGameTime();
		Rules rules = Throwing.rules();
		if (lit.litAt >= 0L) {
			int left = lit.fuse - (int) (now - lit.litAt);
			boolean held = Throwing.charging(player) && player.getInventory().getSelectedSlot() == lit.slot && player.getMainHandItem().is(Items.TNT);
			if (!held) {
				drop(player, lit, left);
				return true;
			}
			if (left <= 0) {
				Throwing.endCharge(player);
				if (rules.tntBlastInHand) {
					if (take(player, lit)) {
						Vec3 at = Throwing.startPoint(player);
						spawn(level, player, at, 1, rules);
					}
				} else {
					drop(player, lit, 1);
				}
				return true;
			}
			if (!rules.tntBlastInHand && left <= 10) {
				Throwing.endCharge(player);
				drop(player, lit, left);
				return true;
			}
			if (now % 2L == 0L) {
				Vec3 at = Throwing.startPoint(player);
				level.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.15, at.z, 1, 0.02, 0.02, 0.02, 0.0);
			}
			return false;
		}
		if (!Throwing.charging(player)) {
			return true;
		}
		if ((float) (now - lit.start + 1L) < LitTnt.lightTicks(rules.tntLightTenths)) {
			return false;
		}
		if (player.getInventory().getSelectedSlot() == lit.slot && mayLight(player)) {
			light(player, lit, rules);
			return false;
		}
		return true;
	}

	private static void light(final ServerPlayer player, final Lit lit, final Rules rules) {
		ServerLevel level = player.level();
		ItemStack off = player.getOffhandItem();
		boolean charge = off.getItem() instanceof FireChargeItem;
		if (off.isDamageableItem()) {
			off.hurtAndBreak(1, player, EquipmentSlot.OFFHAND);
		} else if (!player.getAbilities().instabuild) {
			off.shrink(1);
		}

		lit.litAt = level.getGameTime();
		lit.fuse = LitTnt.fuseTicks(rules.tntFuseTenths);
		float pitch = 0.9F + level.getRandom().nextFloat() * 0.2F;
		level.playSound(
			null,
			player.getX(),
			player.getY(),
			player.getZ(),
			charge ? SoundEvents.FIRECHARGE_USE : SoundEvents.FLINTANDSTEEL_USE,
			SoundSource.PLAYERS,
			1.0F,
			pitch
		);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 0.8F, 1.0F);
		Vec3 at = Throwing.startPoint(player);
		if (charge) {
			level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.1, at.z, 4, 0.05, 0.05, 0.05, 0.01);
		} else {
			level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.15, at.z, 8, 0.06, 0.04, 0.06, 0.15);
			level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.1, at.z, 2, 0.04, 0.02, 0.04, 0.0);
			level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y + 0.1, at.z, 2, 0.03, 0.03, 0.03, 0.005);
		}
	}

	private static void drop(final ServerPlayer player, final Lit lit, final int left) {
		if (take(player, lit)) {
			PrimedTnt tnt = spawn(player.level(), player, player.position(), Math.max(1, left), Throwing.rules());
			tnt.setDeltaMovement(0.0, 0.1, 0.0);
		}
	}

	private static boolean take(final ServerPlayer player, final Lit lit) {
		ItemStack stack = player.getInventory().getItem(lit.slot);
		if (!stack.is(Items.TNT)) {
			return false;
		}
		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
		}
		return true;
	}

	private static PrimedTnt spawn(final ServerLevel level, final ServerPlayer player, final Vec3 at, final int fuse, final Rules rules) {
		PrimedTnt tnt = new PrimedTnt(level, at.x, at.y, at.z, player);
		tnt.setFuse(fuse);
		level.addFreshEntity(tnt);
		if (!rules.tntBreaksBlocks) {
			NO_BREAK.put(tnt, Boolean.TRUE);
		}
		return tnt;
	}

	static boolean thrown(final ServerPlayer player, final ServerLevel level, final ItemStack one, final Vec3 from, final float speed) {
		Lit lit = ON.get(player);
		if (lit != null && lit.litAt >= 0L && one.is(Items.TNT)) {
			ON.remove(player);
			int left = lit.fuse - (int) (level.getGameTime() - lit.litAt);
			PrimedTnt tnt = spawn(level, player, from, Math.max(1, left), Throwing.rules());
			Vec3 way = Throwing.aim(player, 0.0F).scale(speed);
			Vec3 move = player.getDeltaMovement();
			tnt.setDeltaMovement(way.add(move.x, player.onGround() ? 0.0 : move.y, move.z));
			return true;
		}
		ON.remove(player);
		return false;
	}

	private static final class Lit {
		final int slot;
		final long start;
		long litAt = -1L;
		int fuse;

		Lit(final int slot, final long start) {
			this.slot = slot;
			this.start = start;
		}
	}
}
