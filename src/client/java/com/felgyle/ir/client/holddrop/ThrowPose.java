package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.LitTnt;
import com.felgyle.ir.holddrop.Settings;
import com.felgyle.ir.holddrop.ThrowMotion;
import com.felgyle.ir.holddrop.View;
import com.felgyle.ir.holddrop.mc.Loader;
import com.felgyle.ir.holddrop.mc.Throwing;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ThrowPose {
	public static final byte OFF = 0;
	public static final byte CHARGE = 1;
	public static final byte THROWN = 2;
	private static final float THROW_TICKS = 4.5F;
	private static final float RECOVER_TICKS = 8.0F;
	private static final float LOWER_TICKS = 5.0F;
	private static final Map<Integer, Anim> ANIMS = new HashMap<>();
	static final float TRIDENT_USE = 10.0F;
	private static final Map<Integer, Integer> USING = new HashMap<>();
	private static final float HEAVE_TICKS = 6.0F;
	private static final float SECOND_HAND = 0.13F;
	private static final Map<Integer, float[]> HEAVY_WAY = new HashMap<>();

	private ThrowPose() {
	}

	private static float shown(final Anim anim, final float now) {
		if (!anim.lit) {
			return charge(anim, now);
		}
		float light = LitTnt.lightTicks(View.rule("tntLightTenths"));
		return LitTnt.wind(now - anim.start, light, Throwing.chargeTicks(View.rule("chargeTenths"), false));
	}

	private static void litArms(final Anim anim, final float now, final boolean right, final ModelPart main, final ModelPart off) {
		float light = LitTnt.lightTicks(View.rule("tntLightTenths"));
		float s = now - anim.start;
		float aim = LitTnt.touchEnd(light);
		float leave = anim.phase == Phase.CHARGE ? aim : Math.min(aim, anim.at - anim.start);
		float hold = anim.phase == Phase.CHARGE ? 1.0F - ThrowMotion.smooth(shown(anim, now)) : 0.0F;
		float in = right ? 1.0F : -1.0F;
		float[] r = LitTnt.thirdPerson(
			s,
			light,
			leave,
			hold,
			new float[]{in * main.x, main.y, main.z},
			new float[]{main.xRot, in * main.yRot, in * main.zRot},
			new float[]{in * off.x, off.y, off.z},
			new float[]{off.xRot, in * off.yRot, in * off.zRot},
			anim.litIk,
			anim.litStrikes
		);
		main.xRot = r[0];
		main.yRot = in * r[1];
		off.xRot = r[2];
		off.yRot = in * r[3];
	}

	public static boolean litWhite(final int entity) {
		Anim anim = ANIMS.get(entity);
		if (anim != null && anim.lit && anim.phase == Phase.CHARGE) {
			float light = LitTnt.lightTicks(View.rule("tntLightTenths"));
			return LitTnt.white(now() - anim.start - light, LitTnt.fuseTicks(View.rule("tntFuseTenths")));
		}
		return false;
	}

	private static float now() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null ? 0.0F : (float) mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
	}

	public static void set(final int entity, final byte state) {
		float now = now();
		Anim anim = ANIMS.get(entity);
		if (state == CHARGE) {
			anim = new Anim();
			anim.start = now;
			ANIMS.put(entity, anim);
		} else if (state == THROWN) {
			if (anim == null) {
				anim = new Anim();
				anim.from = 1.0F;
				ANIMS.put(entity, anim);
			} else if (anim.phase == Phase.CHARGE) {
				anim.from = shown(anim, now);
			}
			anim.phase = Phase.THROW;
			anim.at = now;
		} else if (anim != null && anim.phase == Phase.CHARGE) {
			anim.from = shown(anim, now);
			anim.phase = Phase.LOWER;
			anim.at = now;
		}
	}

	static void useTick() {
		Minecraft mc = Minecraft.getInstance();
		Settings s = Loader.clientSettings();
		boolean on = mc.level != null && s != null && s.tridentUse && Loader.animates();
		Set<Integer> seen = new HashSet<>();
		if (on) {
			for (Player player : mc.level.players()) {
				if (usesTrident(player)) {
					int id = player.getId();
					if (!USING.containsKey(id)) {
						Anim was = ANIMS.get(id);
						if (was != null && was.phase == Phase.CHARGE && !was.byUse) {
							continue;
						}
						set(id, CHARGE);
						ANIMS.get(id).byUse = true;
					}
					seen.add(id);
					USING.put(id, player.getTicksUsingItem());
				}
			}
		}

		Iterator<Entry<Integer, Integer>> it = USING.entrySet().iterator();
		while (it.hasNext()) {
			Entry<Integer, Integer> e = it.next();
			if (!seen.contains(e.getKey())) {
				it.remove();
				Anim anim = ANIMS.get(e.getKey());
				if (anim != null && anim.byUse && anim.phase == Phase.CHARGE) {
					boolean thrown = on && e.getValue() + 1 >= TRIDENT_USE;
					float from = charge(anim, now());
					set(e.getKey(), thrown ? THROWN : OFF);
					if (mc.player != null && e.getKey() == mc.player.getId()) {
						ClientThrow.useEnded(thrown, from);
					}
				}
			}
		}
	}

	static float useCharge(final float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && USING.containsKey(mc.player.getId())) {
			Anim anim = ANIMS.get(mc.player.getId());
			return anim != null && anim.byUse && anim.phase == Phase.CHARGE
				? Math.min(1.0F, Math.max(0.0F, (mc.player.getTicksUsingItem() + partial) / TRIDENT_USE))
				: -1.0F;
		}
		return -1.0F;
	}

	private static boolean usesTrident(final Player player) {
		if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
			ItemStack stack = player.getUseItem();
			return Throwing.kindOf(stack) == Throwing.Kind.TRIDENT && !Throwing.riptide(player.level(), stack);
		}
		return false;
	}

	static void clear() {
		ANIMS.clear();
		HEAVY_WAY.clear();
		USING.clear();
	}

	public static boolean javelin(final int entity) {
		if (!Loader.animates()) {
			return false;
		}
		Anim anim = ANIMS.get(entity);
		return anim != null && anim.javelin && anim.phase != Phase.THROW;
	}

	public static boolean active(final int entity) {
		if (!Loader.animates()) {
			return false;
		}
		Anim anim = ANIMS.get(entity);
		if (anim == null) {
			return false;
		}
		float spent = now() - anim.at;
		boolean done = anim.phase == Phase.LOWER
			? spent >= LOWER_TICKS
			: anim.phase == Phase.THROW && spent >= (anim.heavy ? HEAVE_TICKS : THROW_TICKS) + RECOVER_TICKS;
		if (done) {
			ANIMS.remove(entity);
			HEAVY_WAY.remove(entity);
		}
		return !done;
	}

	private static float charge(final Anim anim, final float now) {
		return Mth.clamp((now - anim.start) / (anim.byUse ? TRIDENT_USE : Math.max(1.0F, Throwing.chargeTicks(View.rule("chargeTenths"), anim.javelin))), 0.0F, 1.0F);
	}

	private static float ease(final float x) {
		float k = 1.0F - Mth.clamp(x, 0.0F, 1.0F);
		return 1.0F - k * k * k;
	}

	private static boolean lob(final ItemStack stack) {
		Throwing.Kind kind = Throwing.kindOf(stack);
		return kind == Throwing.Kind.BLOCK || kind == Throwing.Kind.BUCKET;
	}

	private static boolean javelin(final ItemStack stack) {
		return ClientThrow.longFlight(stack);
	}

	static float[] windUp(final float charge, final boolean lob, final boolean javelin) {
		float c = ThrowMotion.smooth(charge);
		if (javelin && !lob) {
			return new float[]{
				Mth.lerp(c, 0.0F, -150.0F),
				Mth.lerp(c, 0.0F, 80.0F),
				Mth.lerp(c, 0.0F, 24.0F),
				Mth.lerp(c, 0.0F, -18.0F),
				Mth.lerp(c, 0.0F, -20.0F),
				Mth.lerp(c, 0.0F, 32.0F)
			};
		}
		return lob
			? new float[]{
				Mth.lerp(c, 0.0F, -70.0F), Mth.lerp(c, 0.0F, -30.0F), Mth.lerp(c, 0.0F, 18.0F), Mth.lerp(c, 0.0F, -12.0F), Mth.lerp(c, 0.0F, 8.0F), 0.0F
			}
			: new float[]{
				Mth.lerp(c, 0.0F, -155.0F),
				Mth.lerp(c, 0.0F, 70.0F),
				Mth.lerp(c, 0.0F, 20.0F),
				Mth.lerp(c, 0.0F, -16.0F),
				Mth.lerp(c, 0.0F, 10.0F),
				Mth.lerp(c, 0.0F, 16.0F)
			};
	}

	static float[] poseAt(
		final Phase phase,
		final float spent,
		final float from,
		final float charge,
		final boolean lob,
		final boolean javelin,
		final float shake
	) {
		if (phase == Phase.CHARGE) {
			float[] p = windUp(charge, lob, javelin);
			p[0] += shake;
			return p;
		}
		if (phase == Phase.LOWER) {
			return windUp(from * (1.0F - ease(spent / LOWER_TICKS)), lob, javelin);
		}
		float[] f = windUp(from, lob, javelin);
		float[] end = lob
			? new float[]{125.0F, 20.0F, f[2] * 0.3F, 8.0F, 0.0F, 0.0F}
			: (javelin ? new float[]{-300.0F, -45.0F, f[2] * 0.3F, 16.0F, -15.0F, -32.0F} : new float[]{-330.0F, -50.0F, f[2] * 0.3F, 16.0F, -22.0F, -16.0F});
		if (spent < THROW_TICKS) {
			float k = ease(spent / THROW_TICKS);
			return new float[]{
				Mth.lerp(k, f[0], end[0]),
				Mth.lerp(k, f[1], end[1]),
				Mth.lerp(k, f[2], end[2]),
				Mth.lerp(k, f[3], end[3]),
				Mth.lerp(k, f[4], end[4]),
				Mth.lerp(k, f[5], end[5])
			};
		}
		float k = ThrowMotion.smooth((spent - THROW_TICKS) / RECOVER_TICKS);
		float arm = lob ? end[0] : end[0] + 360.0F;
		return new float[]{
			Mth.lerp(k, arm, 0.0F),
			Mth.lerp(k, end[1], 0.0F),
			Mth.lerp(k, end[2], 0.0F),
			Mth.lerp(k, end[3], 0.0F),
			Mth.lerp(k, end[4], 0.0F),
			Mth.lerp(k, end[5], 0.0F)
		};
	}

	static float[] heaveAt(final Phase phase, final float spent, final float from, final float charge, final float now) {
		if (phase == Phase.THROW) {
			return ThrowMotion.heaveBody(1.0F, spent, now);
		}
		float c = phase == Phase.LOWER ? from * (1.0F - ease(spent / LOWER_TICKS)) : charge;
		return ThrowMotion.heaveBody(c, -1.0F, now);
	}

	private static void heave(final HumanoidModel<?> model, final boolean right, final float[] h, final int entityId) {
		float s = right ? 1.0F : -1.0F;
		ModelPart main = right ? model.rightArm : model.leftArm;
		ModelPart off = right ? model.leftArm : model.rightArm;
		ModelPart front = right ? model.leftLeg : model.rightLeg;
		ModelPart back = right ? model.rightLeg : model.leftLeg;
		float twist = s * h[6] * (float) (Math.PI / 180.0);
		turnBody(model, twist);
		float lean = h[7] * (float) (Math.PI / 180.0);
		bend(model, lean);
		back.xRot += -h[8] * (float) (Math.PI / 180.0);
		front.xRot += -h[10] * (float) (Math.PI / 180.0);
		float show = h[12];
		float[] spot = turned(-s * h[0] * 16.0F, (0.75F - h[1]) * 16.0F + (lean > 0.0F ? 3.2F * lean / 0.5F : 0.0F), h[2] * 16.0F, twist);
		aimAt(main, spot[0], spot[1], spot[2], show);
		float[] way = turned(-s * h[3], -h[4], h[5], twist);
		Vector3f here = handAt(main, right);
		Vector3f t = new Vector3f(way[0], way[1], way[2]).mul(SECOND_HAND).add(here).mul(16.0F);
		aimAt(off, t.x, t.y, t.z, show);
		if (h[13] > 0.0F && show > 0.5F) {
			HEAVY_WAY.put(entityId, way);
		} else {
			HEAVY_WAY.remove(entityId);
		}
	}

	public static float[] heavyWay(final int entity) {
		return Loader.animates() ? HEAVY_WAY.get(entity) : null;
	}

	private static void javelinOn(final HumanoidModel<?> model, final boolean right, final float[] j) {
		float s = right ? 1.0F : -1.0F;
		ModelPart main = right ? model.rightArm : model.leftArm;
		ModelPart off = right ? model.leftArm : model.rightArm;
		ModelPart front = right ? model.leftLeg : model.rightLeg;
		ModelPart back = right ? model.rightLeg : model.leftLeg;
		float look = ThrowMotion.lookTurn(model.head.yRot) * j[7];
		turnBody(model, look + s * j[6] * (float) (Math.PI / 180.0));
		float[] a = turned(-s * j[0], -j[1], j[2], look);
		aimAt(main, main.x + a[0] * 10.0F, main.y + a[1] * 10.0F, main.z + a[2] * 10.0F, 1.0F);
		float[] b = turned(-s * j[3], -j[4], j[5], look);
		aimAt(off, off.x + b[0] * 10.0F, off.y + b[1] * 10.0F, off.z + b[2] * 10.0F, 1.0F);
		back.xRot += -j[8] * (float) (Math.PI / 180.0);
		front.xRot += -j[10] * (float) (Math.PI / 180.0);
	}

	private static void turnBody(final HumanoidModel<?> model, final float twist) {
		model.body.yRot = twist;
		model.rightArm.z = Mth.sin(twist) * 5.0F;
		model.rightArm.x = -Mth.cos(twist) * 5.0F;
		model.leftArm.z = -Mth.sin(twist) * 5.0F;
		model.leftArm.x = Mth.cos(twist) * 5.0F;
	}

	private static float[] turned(final float x, final float y, final float z, final float twist) {
		return new float[]{x * Mth.cos(twist) + z * Mth.sin(twist), y, -x * Mth.sin(twist) + z * Mth.cos(twist)};
	}

	private static void aimAt(final ModelPart arm, final float x, final float y, final float z, final float show) {
		Vector3f t = new Vector3f(x - arm.x, y - arm.y, z - arm.z);
		if (!(t.lengthSquared() < 1.0E-6F)) {
			t.normalize();
			arm.xRot = Mth.lerp(show, arm.xRot, -((float) Math.acos(Mth.clamp(t.y, -1.0F, 1.0F))));
			arm.yRot = Mth.lerp(show, arm.yRot, (float) Math.atan2(-t.x, -t.z));
			arm.zRot = Mth.lerp(show, arm.zRot, 0.0F);
		}
	}

	private static Vector3f handAt(final ModelPart part, final boolean right) {
		return new Matrix4f()
			.translate(part.x / 16.0F, part.y / 16.0F, part.z / 16.0F)
			.rotateZYX(part.zRot, part.yRot, part.xRot)
			.transformPosition(new Vector3f((right ? -1.0F : 1.0F) / 16.0F, 0.625F, -0.125F));
	}

	private static void bend(final HumanoidModel<?> model, final float lean) {
		model.body.xRot += lean;
		if (lean > 0.0F) {
			float f = lean / 0.5F;
			model.body.y += 3.2F * f;
			model.head.y += 4.2F * f;
			model.rightArm.y += 3.2F * f;
			model.leftArm.y += 3.2F * f;
			model.rightLeg.z += 4.0F * f;
			model.leftLeg.z += 4.0F * f;
			model.rightLeg.y += 0.2F * f;
			model.leftLeg.y += 0.2F * f;
		}
	}

	public static void apply(final HumanoidModel<?> model, final int entityId) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.level.getEntity(entityId) instanceof LivingEntity entity) {
			apply(model, entity, entity.getMainArm());
		}
	}

	public static void apply(final HumanoidModel<?> model, final LivingEntity entity, final HumanoidArm arm) {
		Anim anim = ANIMS.get(entity.getId());
		if (anim == null) {
			return;
		}
		float now = now();
		if (anim.phase == Phase.CHARGE) {
			if (!anim.litKnown) {
				anim.lit = ClientThrow.litMay(entity);
				anim.litKnown = true;
				anim.litStrikes = !(entity.getOffhandItem().getItem() instanceof FireChargeItem);
			}
			boolean litNow = anim.lit && now - anim.start >= LitTnt.lightTicks(View.rule("tntLightTenths"));
			anim.lob = lob(entity.getMainHandItem()) && !litNow;
			anim.javelin = anim.byUse || javelin(entity.getMainHandItem());
			anim.heavy = !anim.lob && !anim.javelin && ClientThrow.twoHanded(entity);
		}

		float charge = shown(anim, now);
		float shake = anim.phase == Phase.CHARGE && charge >= 1.0F ? Mth.sin(now * 0.32F) * 1.5F : 0.0F;
		if (anim.heavy) {
			heave(model, arm == HumanoidArm.RIGHT, heaveAt(anim.phase, now - anim.at, anim.from, charge, now), entity.getId());
		} else if (anim.javelin && !anim.lob) {
			float spent = now - anim.at;
			float[] j = anim.phase == Phase.THROW
				? ThrowMotion.javelinBody(1.0F, spent, now)
				: ThrowMotion.javelinBody(anim.phase == Phase.LOWER ? anim.from * (1.0F - ease(spent / LOWER_TICKS)) : charge, -1.0F, now);
			javelinOn(model, arm == HumanoidArm.RIGHT, j);
		} else {
			float[] p = poseAt(anim.phase, now - anim.at, anim.from, charge, anim.lob, anim.javelin, shake);
			boolean right = arm == HumanoidArm.RIGHT;
			ModelPart main = right ? model.rightArm : model.leftArm;
			ModelPart off = right ? model.leftArm : model.rightArm;
			ModelPart front = right ? model.leftLeg : model.rightLeg;
			ModelPart back = right ? model.rightLeg : model.leftLeg;
			float twist = (right ? 1.0F : -1.0F) * p[5] * (float) (Math.PI / 180.0);
			model.body.yRot = twist;
			model.rightArm.z = Mth.sin(twist) * 5.0F;
			model.rightArm.x = -Mth.cos(twist) * 5.0F;
			model.leftArm.z = -Mth.sin(twist) * 5.0F;
			model.leftArm.x = Mth.cos(twist) * 5.0F;
			main.xRot = -p[0] * (float) (Math.PI / 180.0);
			main.yRot = twist;
			main.zRot = (right ? 1.0F : -1.0F) * p[4] * (float) (Math.PI / 180.0);
			off.xRot = -p[1] * (float) (Math.PI / 180.0);
			off.yRot = twist;
			front.xRot += -p[2] * (float) (Math.PI / 180.0);
			back.xRot += -p[3] * (float) (Math.PI / 180.0);
			if (anim.lit) {
				litArms(anim, now, right, main, off);
			}
		}
	}

	private static final class Anim {
		Phase phase = Phase.CHARGE;
		float start;
		float at;
		float from;
		boolean lob;
		boolean javelin;
		boolean heavy;
		boolean lit;
		boolean litKnown;
		final float[] litIk = new float[2];
		boolean litStrikes;
		boolean byUse;
	}

	private enum Phase {
		CHARGE,
		LOWER,
		THROW
	}
}
