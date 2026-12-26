package com.felgyle.ir.holddrop;

public final class LitTnt {
	private static final float[] KEY_T = new float[]{0.0F, 3.75F, 7.5F, 12.0F, 15.75F, 19.5F, 23.25F};
	private static final float[] KEY_SPEED = new float[]{0.0F, 0.45F, 1.0F, 0.0F, 1.0F, 0.45F, 0.0F};
	private static final float UP = 12.0F;
	private static final float TAKE_AT = 3.75F;
	private static final float PUT_AT = 19.5F;
	public static final float TOUCH = 4.0F;
	private static final float BACK = 3.75F;
	public static final float MIN_LIGHT = 12.0F;
	private static final float WIND_MIN = 6.0F;
	public static final float[] OFF_SHOULDER = new float[]{-0.3717F, -0.9485F, -0.5421F};
	private static final float REACH = 0.5F;
	private static final float[] REST_GRIP = new float[]{-0.63F, -0.58F, -0.76F};
	private static final float[] TOUCH_GRIP = new float[]{-0.2176F, -0.5257F, -0.76F};
	private static final float[] HOVER_GRIP = new float[]{-0.2716F, -0.5097F, -0.76F};
	private static final float[] DIR_DOWN = norm(new float[]{-0.05F, -0.35F, -0.94F});
	private static final float[] DIR_REST = toward(REST_GRIP);
	private static final float[] DIR_HOVER = toward(HOVER_GRIP);
	private static final float[] DIR_TOUCH = toward(TOUCH_GRIP);
	private static final float[][] KEY_WAY = new float[][]{DIR_DOWN, DIR_REST, DIR_HOVER, DIR_TOUCH, DIR_HOVER, DIR_REST, DIR_DOWN};
	private static final float[] CHEST = new float[]{-0.34F, 0.1F, 0.0F};
	private static final float STRIKE_TICKS = 3.0F;
	public static final float STRIKE_TURN = 35.0F;
	private static final float STRIKE_DIP = 1.2F;
	private static final float ARM_UP = 7.5F;
	private static final float ARM_DOWN = 9.0F;
	private static final float[] TNT_IN_HAND = new float[]{-1.0F, 10.0F, -4.5F};
	private static final float[] TIP_IN_HAND = new float[]{1.0F, 9.0F, -6.0F};
	private static final float[] FACE = new float[]{4.2F, -1.2F, 0.0F};
	private static final float[] HOVER = new float[]{5.7F, -1.5F, 0.5F};

	private LitTnt() {
	}

	public static float lightTicks(final int tenths) {
		return Math.max(MIN_LIGHT, Rules.clamp("tntLightTenths", tenths) * 2.0F);
	}

	public static int fuseTicks(final int tenths) {
		return Rules.clamp("tntFuseTenths", tenths) * 2;
	}

	private static float touchStart(final float light) {
		return light - 2.0F;
	}

	public static float touchEnd(final float light) {
		return light + 2.0F;
	}

	private static float upStart(final float light) {
		return Math.max(0.0F, light - UP);
	}

	public static boolean offRunning(final float s, final float leave) {
		return s < leave + KEY_T[KEY_T.length - 1] - 14.0F;
	}

	public static float strike(final float s, final float light) {
		float u = (s - (light - 0.5F - 1.5F)) / STRIKE_TICKS;
		return !(u <= 0.0F) && !(u >= 1.0F) ? (float) Math.sin(Math.PI * u) : 0.0F;
	}

	public static float press(final float s, final float light) {
		float u = (s - touchStart(light)) / TOUCH;
		return !(u <= 0.0F) && !(u >= 1.0F) ? (float) Math.sin(Math.PI * u) : 0.0F;
	}

	public static float[] offHand(final float s, final float light, final float leave) {
		float up = upStart(light);
		float t = s - up;
		float left = leave - up;
		float[] way;
		boolean held;
		if (!(left >= 13.999F) && !(t < left)) {
			if (left < 0.0F) {
				way = null;
				held = false;
			} else {
				float[] at = curve(left);
				float[] speed = speedOf(left);
				boolean had = left >= TAKE_AT;
				float u = t - left;
				if (!had) {
					way = u >= BACK ? null : hermite(at, scale(speed, BACK), DIR_DOWN, new float[3], u / BACK);
					held = false;
				} else if (u < BACK) {
					way = hermite(at, scale(speed, BACK), DIR_REST, new float[3], u / BACK);
					held = true;
				} else {
					way = u >= 7.5F ? null : hermite(DIR_REST, new float[3], DIR_DOWN, new float[3], (u - BACK) / BACK);
					held = false;
				}
			}
		} else {
			way = !(t < 0.0F) && !(t >= KEY_T[KEY_T.length - 1]) ? curve(t) : null;
			held = t >= TAKE_AT && t < PUT_AT;
		}

		return way == null
			? new float[]{REST_GRIP[0], REST_GRIP[1], REST_GRIP[2], 0.0F, 0.0F}
			: new float[]{OFF_SHOULDER[0] + way[0] * REACH, OFF_SHOULDER[1] + way[1] * REACH, OFF_SHOULDER[2] + way[2] * REACH, 1.0F, held ? 1.0F : 0.0F};
	}

	private static float[] curve(final float t) {
		int i = 0;
		while (i < KEY_T.length - 2 && t >= KEY_T[i + 1]) {
			i++;
		}
		float h = KEY_T[i + 1] - KEY_T[i];
		return hermite(KEY_WAY[i], scale(tangent(i), h), KEY_WAY[i + 1], scale(tangent(i + 1), h), ThrowMotion.clamp01((t - KEY_T[i]) / h));
	}

	private static float[] speedOf(final float t) {
		float[] a = curve(Math.max(0.0F, t - 0.05F));
		float[] b = curve(t);
		float d = t - Math.max(0.0F, t - 0.05F);
		return d <= 0.0F ? new float[3] : scale(new float[]{b[0] - a[0], b[1] - a[1], b[2] - a[2]}, 1.0F / d);
	}

	private static float[] tangent(final int i) {
		if (i != 0 && i != KEY_T.length - 1) {
			float[] a = KEY_WAY[i - 1];
			float[] b = KEY_WAY[i + 1];
			float k = KEY_SPEED[i] / (KEY_T[i + 1] - KEY_T[i - 1]);
			return new float[]{(b[0] - a[0]) * k, (b[1] - a[1]) * k, (b[2] - a[2]) * k};
		}
		return new float[3];
	}

	private static float[] hermite(final float[] a, final float[] ma, final float[] b, final float[] mb, final float u) {
		float u2 = u * u;
		float u3 = u2 * u;
		float h00 = 2.0F * u3 - 3.0F * u2 + 1.0F;
		float h10 = u3 - 2.0F * u2 + u;
		float h01 = -2.0F * u3 + 3.0F * u2;
		float h11 = u3 - u2;
		float[] v = new float[3];
		for (int k = 0; k < 3; k++) {
			v[k] = a[k] * h00 + ma[k] * h10 + b[k] * h01 + mb[k] * h11;
		}
		float[] n = norm(v);
		return n == null ? a : n;
	}

	private static float[] scale(final float[] v, final float k) {
		return new float[]{v[0] * k, v[1] * k, v[2] * k};
	}

	public static float raised(final float s, final float light, final float leave) {
		float up = upStart(light);
		float k = smoother((Math.min(s, leave) - up) / ARM_UP);
		if (s >= leave) {
			k *= 1.0F - smoother((s - leave) / ARM_DOWN);
		}
		return k;
	}

	public static float[] thirdPerson(
		final float s,
		final float light,
		final float leave,
		final float hold,
		final float[] mainPivot,
		final float[] mainTurn,
		final float[] offPivot,
		final float[] offTurn,
		final float[] warm,
		final boolean strikes
	) {
		float up = upStart(light);
		float in = smoother((s - up) / 5.0F) * hold;
		float mx = mainTurn[0] + (-0.61086524F - mainTurn[0]) * in;
		float my = mainTurn[1] + -0.43633232F * in;
		float k = raised(s, light, leave);
		if (k <= 0.0F) {
			warm[0] = offTurn[0];
			warm[1] = offTurn[1];
			return new float[]{mx, my, offTurn[0], offTurn[1]};
		}
		float[] c = at(mainPivot, mx, my, mainTurn[2], TNT_IN_HAND);
		float[] rest = at(offPivot, offTurn[0], offTurn[1], offTurn[2], TIP_IN_HAND);
		float p = press(Math.min(s, leave), light);
		float[] goal = new float[3];
		for (int i = 0; i < 3; i++) {
			float hover = c[i] + HOVER[i];
			float side = hover + (c[i] + FACE[i] - hover) * p;
			goal[i] = rest[i] + (side - rest[i]) * k;
		}
		if (strikes) {
			goal[1] += STRIKE_DIP * strike(s, light) * k;
		}
		solve(offPivot, offTurn[2], goal, warm);
		return new float[]{mx, my, warm[0], warm[1]};
	}

	private static float[] at(final float[] pivot, final float x, final float y, final float z, final float[] v) {
		float cx = (float) Math.cos(x);
		float sx = (float) Math.sin(x);
		float b = v[1] * cx - v[2] * sx;
		float c = v[1] * sx + v[2] * cx;
		float cy = (float) Math.cos(y);
		float sy = (float) Math.sin(y);
		float a = v[0] * cy + c * sy;
		float c2 = -v[0] * sy + c * cy;
		float cz = (float) Math.cos(z);
		float sz = (float) Math.sin(z);
		return new float[]{pivot[0] + a * cz - b * sz, pivot[1] + a * sz + b * cz, pivot[2] + c2};
	}

	private static void solve(final float[] pivot, final float z, final float[] goal, final float[] warm) {
		float x = warm[0];
		float y = warm[1];
		float e = 0.001F;
		for (int it = 0; it < 12; it++) {
			float[] p = at(pivot, x, y, z, TIP_IN_HAND);
			float[] px = at(pivot, x + e, y, z, TIP_IN_HAND);
			float[] py = at(pivot, x, y + e, z, TIP_IN_HAND);
			float a = 1.0E-4F;
			float b = 0.0F;
			float d = 1.0E-4F;
			float g1 = 0.0F;
			float g2 = 0.0F;
			for (int i = 0; i < 3; i++) {
				float jx = (px[i] - p[i]) / e;
				float jy = (py[i] - p[i]) / e;
				float r = p[i] - goal[i];
				a += jx * jx;
				b += jx * jy;
				d += jy * jy;
				g1 += jx * r;
				g2 += jy * r;
			}
			float det = a * d - b * b;
			if (Math.abs(det) < 1.0E-9F) {
				break;
			}
			x = Math.max(-2.9670596F, Math.min((float) (Math.PI / 6.0), x - (d * g1 - b * g2) / det));
			y = Math.max((float) (-Math.PI / 3.0), Math.min((float) (Math.PI * 5.0 / 9.0), y - (a * g2 - b * g1) / det));
		}
		warm[0] = x;
		warm[1] = y;
	}

	public static float wind(final float s, final float light, final float full) {
		float from = touchEnd(light);
		float to = Math.max(from + WIND_MIN, full);
		return ThrowMotion.clamp01((s - from) / (to - from));
	}

	public static float[] chest(final float s, final float light, final float full) {
		float up = upStart(light);
		float in = ThrowMotion.smooth((s - up) / (touchStart(light) - up));
		float k = in * (1.0F - ThrowMotion.smooth(wind(s, light, full)));
		return new float[]{CHEST[0] * k, CHEST[1] * k, CHEST[2] * k};
	}

	public static float fuseLeft(final float sinceLight, final int fuseTicks) {
		return fuseTicks <= 0 ? 0.0F : ThrowMotion.clamp01(1.0F - sinceLight / fuseTicks);
	}

	public static boolean fuseBlink(final float sinceLight, final int fuseTicks, final float ticks) {
		float left = fuseTicks - sinceLight;
		return left < 20.0F && (int) (ticks / 2.0F) % 2 == 0;
	}

	public static boolean white(final float sinceLight, final int fuseTicks) {
		if (!(sinceLight < 0.0F) && !(sinceLight >= fuseTicks)) {
			int left = fuseTicks - (int) sinceLight;
			return left / 5 % 2 == 0;
		}
		return false;
	}

	private static float smoother(final float x) {
		float t = ThrowMotion.clamp01(x);
		return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
	}

	private static float[] toward(final float[] p) {
		return norm(new float[]{p[0] - OFF_SHOULDER[0], p[1] - OFF_SHOULDER[1], p[2] - OFF_SHOULDER[2]});
	}

	private static float[] norm(final float[] v) {
		float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
		return l < 1.0E-6F ? null : new float[]{v[0] / l, v[1] / l, v[2] / l};
	}
}
