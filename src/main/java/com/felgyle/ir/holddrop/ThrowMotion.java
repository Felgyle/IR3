package com.felgyle.ir.holddrop;

public final class ThrowMotion {
   public static final int OVERHAND = 0;
   public static final int LOB = 1;
   public static final int JAVELIN = 2;
   public static final int HEAVY = 3;
   public static final float HEAVE_TICKS = 6.0F;
   public static final float THROW_TICKS = 4.5F;
   public static final float THRUST_TICKS = 3.0F;
   public static final float LEAVE = 2.0F;
   public static final float RISE = 6.0F;
   public static final float LOWER = 5.0F;
   public static final float REACH = 0.25F;
   public static final float ARM_DROP = 0.55F;
   public static final float[] REST = new float[]{0.56F, -0.52F, -0.72F};
   public static final float[] BARE_HAND = new float[]{0.735F, -0.479F, -1.138F};
   public static final float[] JAVELIN_REST = new float[]{0.56F, -0.5F, -0.72F, -55.0F};
   public static final float[] GRIP_FLAT = new float[]{0.07F, -0.06F, -0.04F};
   public static final float[] GRIP_BLOCK = new float[]{0.07F, -0.15F, 0.0F};
   private static final float[] END_OVERHAND = new float[]{0.4F, -0.6F, -0.9F, 50.0F, -25.0F};
   private static final float[] END_LOB = new float[]{0.44F, -0.38F, -0.95F, 0.0F, 28.0F};
   private static final float[] END_JAVELIN = new float[]{0.48F, -0.22F, -1.12F, -9.0F};
   private static final float[] JAVELIN_READY = new float[]{0.48F, -0.26F, -0.84F, -10.0F};
   private static final float[] JAVELIN_DRAWN = new float[]{0.54F, -0.16F, -0.7F, -14.0F};
   public static final float JAVELIN_SIZE = 0.72F;
   public static final float FIST_SIZE = 0.8F;
   public static final float FIST_DROP = 1.2F;
   private static final float FIST_SHOW = 0.15F;
   public static final float FIST_DROP_TICKS = 1.5F;
   public static final float THRUST_LEAN = 0.7F;
   public static final float FIST_UNDER = 0.07F;
   public static final float JAVELIN_GRIP = 0.4F;
   public static final float JAVELIN_TURN_IN = 1.0F;
   private static final float JAVELIN_THRUST = 2.0F;
   private static final float JAVELIN_FOLLOW_END = 4.0F;
   private static final float[] JAVELIN_FOLLOW = new float[]{0.42F, -0.4F, -1.06F};
   private static final float JAVELIN_RISE_AT = 5.0F;
   private static final float RISE_JAVELIN = 5.0F;
   public static final float LOOK_MOST = 70.0F;
   public static final float[] ARM_PIVOT = new float[]{0.36F, -0.8F, -0.55F};
   public static final float[] ARM_PIVOT_ONE = new float[]{0.8F, -0.85F, -0.5F};
   public static final float[] ARM_PIVOT_OTHER = new float[]{0.02F, -0.86F, -0.6F};
   public static final float ARM_LENGTH = 0.6F;
   private static final float[] ARM_DOWN = new float[]{-0.05F, -0.35F, -0.94F};
   private static final float[] HEAVE_D0 = new float[]{-0.25F, 0.75F, -0.6F};
   private static final float[] HEAVE_W0 = new float[]{0.45F, 0.85F, -0.1F};
   private static final float[] HEAVE_D1 = new float[]{0.2F, 0.8F, -0.3F};
   private static final float[] HEAVE_W1 = new float[]{0.45F, 0.6F, 0.65F};
   private static final float[] HEAVE_DUP = new float[]{-0.1F, 0.9F, -0.45F};
   private static final float[] HEAVE_WUP = new float[]{0.15F, 1.0F, -0.15F};
   private static final float[] HEAVE_D2 = new float[]{-0.3F, 0.22F, -0.93F};
   private static final float[] HEAVE_W2 = new float[]{0.06F, 0.32F, -0.95F};
   private static final float[] HEAVE_AWAY = new float[]{-0.2F, -0.3F, -0.93F};
   public static final float[] REST_WAY = new float[]{0.0F, 0.9397F, 0.342F};
   public static final float HEAVY_SIZE = 0.72F;
   public static final float HEAVY_GRIP = 0.15F;
   private static final float[] TP_REST_HANDS = new float[]{0.08F, 0.24F, -0.44F};
   private static final float[] TP_REST_WAY = new float[]{0.3F, -0.25F, -0.9F};
   private static final float[] TP_LIFT_HANDS = new float[]{0.0F, 0.42F, -0.55F};
   private static final float[] TP_LIFT_WAY = new float[]{0.25F, 0.9F, -0.45F};
   private static final float[] TP_COIL_HANDS = new float[]{0.12F, 0.55F, -0.5F};
   private static final float[] TP_COIL_WAY = new float[]{0.9F, 0.6F, 0.3F};
   private static final float[] TP_MID_HANDS = new float[]{0.06F, 0.55F, -0.5F};
   private static final float[] TP_MID_WAY = new float[]{0.45F, 1.0F, -0.05F};
   private static final float[] TP_LEAVE_HANDS = new float[]{0.0F, 0.5F, -0.5F};
   private static final float[] TP_LEAVE_WAY = new float[]{0.1F, 0.45F, -1.0F};
   private static final float[] TP_FOLLOW_HANDS = new float[]{-0.02F, 0.28F, -0.42F};
   private static final float[] TP_FOLLOW_WAY = new float[]{0.0F, -0.3F, -1.0F};
   public static final float HEAVE_LEAVE = 0.55F;
   private static final float[] J_REST = new float[]{0.1F, -1.0F, 0.0F};
   private static final float[] J_COIL = new float[]{0.75F, 0.15F, 0.65F};
   private static final float[] J_UP = new float[]{0.45F, 1.0F, 0.1F};
   private static final float[] J_LEAVE = new float[]{0.28F, 0.55F, -1.0F};
   private static final float[] J_FOLLOW = new float[]{-0.3F, -0.6F, -1.0F};
   private static final float[] J_OFF_REST = new float[]{-0.1F, -1.0F, 0.0F};
   private static final float[] J_OFF_AIM = new float[]{0.15F, 0.3F, -1.0F};
   private static final float[] J_OFF_FOLLOW = new float[]{-0.25F, -0.8F, 0.45F};
   private static final float J_LEAVE_AT = 0.55F;

   private ThrowMotion() {
   }

   public static float clamp01(float x) {
      return x < 0.0F ? 0.0F : Math.min(1.0F, x);
   }

   public static float smooth(float x) {
      float k = clamp01(x);
      return k * k * (3.0F - 2.0F * k);
   }

   public static float easeOut(float x) {
      float k = 1.0F - clamp01(x);
      return 1.0F - k * k * k;
   }

   private static float lerp(float a, float b, float k) {
      return a + (b - a) * k;
   }

   private static float[] lerp(float[] a, float[] b, float k) {
      float[] out = new float[a.length];

      for (int i = 0; i < a.length; i++) {
         out[i] = lerp(a[i], b[i], k);
      }

      return out;
   }

   public static float sway(float charge, float ticks) {
      return charge >= 1.0F ? (float)Math.sin(ticks * 0.32F) : 0.0F;
   }

   public static float[] wound(int style, float charge, float ticks) {
      float c = smooth(charge);
      float s = sway(charge, ticks);
      return style == 1
         ? new float[]{0.56F + 0.02F * c, -0.52F - 0.06F * c + 0.004F * s, -0.72F - 0.04F * c, 0.0F, -22.0F * c + 1.5F * s}
         : new float[]{0.56F + 0.06F * c + 0.004F * s, -0.52F + 0.2F * c, -0.72F - 0.08F * c, -8.0F * c, 30.0F * c + 1.5F * s};
   }

   public static float[] javelin(float charge, float ticks) {
      float r = smooth((charge - 0.12F) / 0.4F);
      float pull = smooth((charge - 0.52F) / 0.48F);
      float s = sway(charge, ticks);
      float[] p = lerp(lerp(JAVELIN_REST, JAVELIN_READY, r), JAVELIN_DRAWN, pull);
      p[0] += 0.004F * s;
      p[3] += 1.5F * s;
      return p;
   }

   public static float fistShow(float charge) {
      return smooth(charge / 0.15F);
   }

   public static float fistDrop(float u) {
      return smooth((u - 4.0F) / 1.5F);
   }

   public static float backOut(float x) {
      float k = clamp01(x) - 1.0F;
      return 1.0F + 2.4F * k * k * k + 1.4F * k * k;
   }

   public static float[] javelinThrust(float from, float u) {
      return lerp(javelin(from, 0.0F), END_JAVELIN, backOut(u / 2.0F));
   }

   public static float[] javelinFollow(float u) {
      float q = clamp01((u - 2.0F) / 2.0F);
      q = 1.0F - (1.0F - q) * (1.0F - q);
      return new float[]{lerp(END_JAVELIN[0], JAVELIN_FOLLOW[0], q), lerp(END_JAVELIN[1], JAVELIN_FOLLOW[1], q), lerp(END_JAVELIN[2], JAVELIN_FOLLOW[2], q)};
   }

   public static float[] javelinEnd() {
      return (float[])END_JAVELIN.clone();
   }

   public static float lookTurn(float yaw) {
      double d = Math.IEEEremainder(yaw, Math.PI * 2);
      double most = Math.toRadians(70.0);
      return (float)Math.max(-most, Math.min(most, d));
   }

   public static float javelinYaw(float side) {
      return 180.0F + side * 1.0F;
   }

   public static float[] javelinWay(float pitch, float side) {
      float a = (float)Math.toRadians(pitch);
      float y = (float)Math.toRadians(javelinYaw(side));
      return new float[]{(float)(Math.sin(y) * Math.cos(a)), (float)(-Math.sin(a)), (float)(Math.cos(y) * Math.cos(a))};
   }

   private static float[] sub3(float[] a, float[] b) {
      return new float[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
   }

   private static float dot3(float[] a, float[] b) {
      return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
   }

   private static float[] cross3(float[] a, float[] b) {
      return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
   }

   private static float[] norm3(float[] a) {
      float l = (float)Math.sqrt(dot3(a, a));
      return l < 1.0E-6F ? null : new float[]{a[0] / l, a[1] / l, a[2] / l};
   }

   public static float[] rigid(float[] want, float show, float[] lean, float side, boolean other) {
      return rigid(want, show, lean, side, other ? ARM_PIVOT_OTHER : ARM_PIVOT);
   }

   public static float[] rigid(float[] want, float show, float[] lean, float side, float[] base) {
      float[] pivot = new float[]{side * base[0] + lean[0], base[1] + lean[1], base[2] + lean[2]};
      float[] aim = norm3(sub3(want, pivot));
      if (aim == null) {
         aim = new float[]{0.0F, 1.0F, 0.0F};
      }

      float e = smooth(show);
      float[] down = new float[]{side * ARM_DOWN[0], ARM_DOWN[1], ARM_DOWN[2]};
      float[] a = norm3(new float[]{lerp(down[0], aim[0], e), lerp(down[1], aim[1], e), lerp(down[2], aim[2], e)});
      if (a == null) {
         a = aim;
      }

      float out = 0.1F;
      float reach = 0.6F - out;
      float[] x = norm3(new float[]{1.0F - a[0] * a[0], -a[0] * a[1], -a[0] * a[2]});
      if (x == null) {
         x = new float[]{0.0F, 0.0F, 1.0F};
      }

      float[] n = cross3(x, a);
      return new float[]{
         pivot[0] + a[0] * 0.6F,
         pivot[1] + a[1] * 0.6F,
         pivot[2] + a[2] * 0.6F,
         a[0],
         a[1],
         a[2],
         n[0],
         n[1],
         n[2],
         x[0],
         x[1],
         x[2],
         pivot[0],
         pivot[1],
         pivot[2],
         (pivot[0] + aim[0] * reach - want[0]) * e,
         (pivot[1] + aim[1] * reach - want[1]) * e,
         (pivot[2] + aim[2] * reach - want[2]) * e
      };
   }

   public static float[] shiftOf(float[] rigid) {
      return rigid == null ? new float[]{0.0F, 0.0F, 0.0F} : new float[]{rigid[15], rigid[16], rigid[17]};
   }

   private static float[] nlerp3(float[] a, float[] b, float k) {
      float[] m = norm3(new float[]{lerp(a[0], b[0], k), lerp(a[1], b[1], k), lerp(a[2], b[2], k)});
      return m == null ? norm3(b) : m;
   }

   public static float[] heave(float charge, float u, float ticks, float side) {
      float show = 1.0F;
      float held = 1.0F;
      float[] way;
      float[] d;
      if (u < 0.0F) {
         float up = smooth((charge - 0.25F) / 0.75F);
         show = smooth(charge / 0.25F);
         d = nlerp3(HEAVE_D0, HEAVE_D1, up);
         way = nlerp3(HEAVE_W0, HEAVE_W1, up);
         float s = sway(charge, ticks) * 0.03F;
         d = norm3(new float[]{d[0], d[1], d[2] + s});
      } else {
         float k = smooth(u / 6.0F);
         float kk = Math.min(1.0F, k / 0.6F);
         d = k < 0.4F ? nlerp3(HEAVE_D1, HEAVE_DUP, smooth(k / 0.4F)) : nlerp3(HEAVE_DUP, HEAVE_D2, smooth((k - 0.4F) / 0.6F));
         way = kk < 0.5F ? nlerp3(HEAVE_W1, HEAVE_WUP, smooth(kk / 0.5F)) : nlerp3(HEAVE_WUP, HEAVE_W2, smooth((kk - 0.5F) / 0.5F));
         held = u < 2.0F ? 1.0F : 0.0F;
         float drop = smooth((u - 6.0F) / 3.0F);
         if (drop > 0.0F) {
            d = nlerp3(d, HEAVE_AWAY, drop);
         }
      }

      float reach = 0.5F;
      float[] grip = new float[]{side * ARM_PIVOT[0] + side * d[0] * reach, ARM_PIVOT[1] + d[1] * reach, ARM_PIVOT[2] + d[2] * reach};
      float[] w = new float[]{side * way[0], way[1], way[2]};
      float[] other = otherFist(grip, w, side, reach);
      return new float[]{grip[0], grip[1], grip[2], w[0], w[1], w[2], other[0], other[1], other[2], show, held};
   }

   private static float[] otherFist(float[] grip, float[] way, float side, float reach) {
      float[] pivot = new float[]{side * ARM_PIVOT_OTHER[0], ARM_PIVOT_OTHER[1], ARM_PIVOT_OTHER[2]};
      float[] q = sub3(grip, pivot);
      float qw = -dot3(q, way);
      float disc = qw * qw - dot3(q, q) + reach * reach;
      if (disc >= 0.0F) {
         float best = -1.0F;

         for (float x : new float[]{qw - (float)Math.sqrt(disc), qw + (float)Math.sqrt(disc)}) {
            if (x > 0.04F && x < 0.3F && (best < 0.0F || Math.abs(x - 0.15F) < Math.abs(best - 0.15F))) {
               best = x;
            }
         }

         if (best > 0.0F) {
            return new float[]{grip[0] + way[0] * best, grip[1] + way[1] * best, grip[2] + way[2] * best};
         }
      }

      float[] t = norm3(sub3(new float[]{grip[0] + way[0] * 0.15F, grip[1] + way[1] * 0.15F, grip[2] + way[2] * 0.15F}, pivot));
      return t == null ? grip : new float[]{pivot[0] + t[0] * reach, pivot[1] + t[1] * reach, pivot[2] + t[2] * reach};
   }

   public static float duration(int style) {
      return style == 2 ? 3.0F : (style == 3 ? 6.0F : 4.5F);
   }

   public static float[] thrown(int style, float from, float u) {
      float k = easeOut(u / duration(style));
      return style == 2 ? lerp(javelin(from, 0.0F), END_JAVELIN, k) : lerp(wound(style, from, 0.0F), style == 1 ? END_LOB : END_OVERHAND, k);
   }

   public static float[] lowered(int style, float from, float u) {
      float q = smooth(u / 5.0F);
      return style == 2 ? lerp(javelin(from, 0.0F), JAVELIN_REST, q) : wound(style, from * (1.0F - q), 0.0F);
   }

   public static boolean throwing(int style, float u) {
      return style == 2 ? u < 10.0F : u < duration(style) + 6.0F;
   }

   public static float back(int style, float u) {
      return style == 2 ? smooth((u - 5.0F) / 5.0F) : smooth((u - duration(style)) / 6.0F);
   }

   public static float reach(float charge) {
      return 0.55F * (1.0F - smooth(charge / 0.25F));
   }

   public static float[] gripOf(float[] p, float side, boolean block) {
      float[] off = block ? GRIP_BLOCK : GRIP_FLAT;
      return new ThrowMotion.M().move(side * p[0], p[1], p[2]).turnZ(side * p[3]).turnX(p[4]).at(side * off[0], off[1], off[2]);
   }

   public static float[] spearGrip(float pull, float side) {
      float[] at = new ThrowMotion.M()
         .move(0.56F, -0.52F, -0.72F)
         .move(-0.5F, 0.7F, 0.1F)
         .turnX(-55.0F)
         .turnY(35.3F)
         .turnZ(-9.785F)
         .move(0.0F, 0.0F, pull * 0.2F)
         .scale(1.0F, 1.0F, 1.0F + pull * 0.2F)
         .turnY(45.0F)
         .move(-0.1875F, 1.0625F, 0.0625F)
         .turnY(-90.0F)
         .turnZ(25.0F)
         .move(-0.5F, -0.5F, -0.5F)
         .scale(1.0F, -1.0F, -1.0F)
         .at(0.0F, 0.71875F, 0.0F);
      return new float[]{side * at[0], at[1], at[2]};
   }

   public static float[] armEnd(float f) {
      return new ThrowMotion.M()
         .move(f * 0.64F, -0.6F, -0.72F)
         .turnY(f * 45.0F)
         .move(f * -1.0F, 3.6F, 3.5F)
         .turnZ(f * 120.0F)
         .turnX(200.0F)
         .turnY(f * -135.0F)
         .move(f * 5.6F, 0.0F, 0.0F)
         .at(-f * 6.0F / 16.0F, 0.75F, 0.0F);
   }

   public static float[] heaveBody(float charge, float u, float ticks) {
      float show = 1.0F;
      float held = 1.0F;
      float[] hands;
      float twist;
      float lean;
      float[] legs;
      float[] way;
      if (u < 0.0F) {
         float c = smooth(charge);
         float up = smooth((charge - 0.15F) / 0.85F);
         show = smooth(charge / 0.2F);
         if (up < 0.45F) {
            float k = smooth(up / 0.45F);
            hands = lerp3(TP_REST_HANDS, TP_LIFT_HANDS, k);
            way = nlerp3(TP_REST_WAY, TP_LIFT_WAY, k);
         } else {
            float k = smooth((up - 0.45F) / 0.55F);
            hands = lerp3(TP_LIFT_HANDS, TP_COIL_HANDS, k);
            way = nlerp3(TP_LIFT_WAY, TP_COIL_WAY, k);
         }

         float sw = sway(charge, ticks) * 0.05F;
         way = norm3(new float[]{way[0], way[1], way[2] + sw});
         twist = 25.0F * up;
         lean = 6.0F * up;
         legs = new float[]{-10.0F * c, 8.0F * c, 20.0F * c, 14.0F * c};
      } else {
         float k = smooth(u / 6.0F);
         float back = smooth((u - 6.0F) / 8.0F);
         held = k < 0.55F ? 1.0F : 0.0F;
         if (k < 0.3F) {
            float x = smooth(k / 0.3F);
            hands = lerp3(TP_COIL_HANDS, TP_MID_HANDS, x);
            way = nlerp3(TP_COIL_WAY, TP_MID_WAY, x);
         } else if (k < 0.55F) {
            float x = smooth((k - 0.3F) / 0.25F);
            hands = lerp3(TP_MID_HANDS, TP_LEAVE_HANDS, x);
            way = nlerp3(TP_MID_WAY, TP_LEAVE_WAY, x);
         } else {
            float x = smooth((k - 0.55F) / 0.45F);
            hands = lerp3(TP_LEAVE_HANDS, TP_FOLLOW_HANDS, x);
            way = nlerp3(TP_LEAVE_WAY, TP_FOLLOW_WAY, x);
         }

         twist = lerp(lerp(25.0F, -20.0F, k), 0.0F, back);
         lean = lerp(lerp(6.0F, 18.0F, k), 0.0F, back);
         legs = new float[]{
            lerp(lerp(-10.0F, 22.0F, k), 0.0F, back),
            lerp(lerp(8.0F, 24.0F, k), 0.0F, back),
            lerp(lerp(20.0F, 0.0F, k), 0.0F, back),
            lerp(lerp(14.0F, 32.0F, k), 0.0F, back)
         };
         show = 1.0F - back;
      }

      return new float[]{hands[0], hands[1], hands[2], way[0], way[1], way[2], twist, lean, legs[0], legs[1], legs[2], legs[3], show, held};
   }

   public static float[] javelinBody(float charge, float u, float ticks) {
      float held = 1.0F;
      float[] left;
      float coil;
      float follow;
      float[] legs;
      float[] right;
      if (u < 0.0F) {
         float c = smooth(charge);
         right = nlerp3(J_REST, J_COIL, c);
         left = nlerp3(J_OFF_REST, J_OFF_AIM, c);
         right = norm3(new float[]{right[0], right[1] + sway(charge, ticks) * 0.03F, right[2]});
         coil = 40.0F * c;
         follow = c;
         legs = new float[]{-18.0F * c, 8.0F * c, 24.0F * c, 6.0F * c};
      } else {
         float k = smooth(u / 4.5F);
         float back = smooth((u - 4.5F) / 8.0F);
         right = k < 0.35F
            ? nlerp3(J_COIL, J_UP, smooth(k / 0.35F))
            : (k < 0.55F ? nlerp3(J_UP, J_LEAVE, smooth((k - 0.35F) / 0.20000002F)) : nlerp3(J_LEAVE, J_FOLLOW, smooth((k - 0.55F) / 0.45F)));
         right = nlerp3(right, J_REST, back);
         left = nlerp3(nlerp3(J_OFF_AIM, J_OFF_FOLLOW, k), J_OFF_REST, back);
         coil = lerp(lerp(40.0F, -25.0F, k), 0.0F, back);
         follow = 1.0F - back;
         legs = new float[]{lerp(lerp(-18.0F, 18.0F, k), 0.0F, back), lerp(8.0F, 0.0F, back), lerp(24.0F, 8.0F, back), lerp(lerp(6.0F, 14.0F, k), 0.0F, back)};
         held = k < 0.55F ? 1.0F : 0.0F;
      }

      return new float[]{right[0], right[1], right[2], left[0], left[1], left[2], coil, follow, legs[0], legs[1], legs[2], legs[3], held};
   }

   private static float[] lerp3(float[] a, float[] b, float k) {
      return new float[]{lerp(a[0], b[0], k), lerp(a[1], b[1], k), lerp(a[2], b[2], k)};
   }

   private static final class M {
      final float[] a = new float[]{1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F};

      private ThrowMotion.M times(float[] b) {
         float[] o = new float[16];

         for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
               float sum = 0.0F;

               for (int k = 0; k < 4; k++) {
                  sum += this.a[r * 4 + k] * b[k * 4 + c];
               }

               o[r * 4 + c] = sum;
            }
         }

         System.arraycopy(o, 0, this.a, 0, 16);
         return this;
      }

      ThrowMotion.M move(float x, float y, float z) {
         return this.times(new float[]{1.0F, 0.0F, 0.0F, x, 0.0F, 1.0F, 0.0F, y, 0.0F, 0.0F, 1.0F, z, 0.0F, 0.0F, 0.0F, 1.0F});
      }

      ThrowMotion.M scale(float x, float y, float z) {
         return this.times(new float[]{x, 0.0F, 0.0F, 0.0F, 0.0F, y, 0.0F, 0.0F, 0.0F, 0.0F, z, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F});
      }

      ThrowMotion.M turnX(float deg) {
         float c = (float)Math.cos(Math.toRadians(deg));
         float s = (float)Math.sin(Math.toRadians(deg));
         return this.times(new float[]{1.0F, 0.0F, 0.0F, 0.0F, 0.0F, c, -s, 0.0F, 0.0F, s, c, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F});
      }

      ThrowMotion.M turnY(float deg) {
         float c = (float)Math.cos(Math.toRadians(deg));
         float s = (float)Math.sin(Math.toRadians(deg));
         return this.times(new float[]{c, 0.0F, s, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, -s, 0.0F, c, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F});
      }

      ThrowMotion.M turnZ(float deg) {
         float c = (float)Math.cos(Math.toRadians(deg));
         float s = (float)Math.sin(Math.toRadians(deg));
         return this.times(new float[]{c, -s, 0.0F, 0.0F, s, c, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F});
      }

      float[] at(float x, float y, float z) {
         return new float[]{
            this.a[0] * x + this.a[1] * y + this.a[2] * z + this.a[3],
            this.a[4] * x + this.a[5] * y + this.a[6] * z + this.a[7],
            this.a[8] * x + this.a[9] * y + this.a[10] * z + this.a[11]
         };
      }
   }
}
