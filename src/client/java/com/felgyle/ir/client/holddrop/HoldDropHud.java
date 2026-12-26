package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.Settings;
import com.felgyle.ir.holddrop.View;
import com.felgyle.ir.holddrop.mc.Loader;
import java.util.Arrays;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * 100% faithful HUD renderer for Hold Drop to Throw KKP:
 * - Aim guide trajectory dots + 32-point block landing ring / mob ring projected through the live camera matrix
 * - Crosshair charge arc / full circle meter (green at 100%)
 * - Lit TNT fuse arc with urgent flashing
 * - Mid-air catch & stuck-weapon pickup hints
 */
public final class HoldDropHud {
	private static float[] dots = new float[0];
	private static float[] dotDist = new float[0];
	private static float[] ring = new float[0];
	private static float mobRing;
	private static final Matrix4f VIEW_PROJ = new Matrix4f();

	private HoldDropHud() {
	}

	public static void render(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		Settings settings = Loader.clientSettings();
		if (mc.player == null || mc.level == null || !View.serverHasIt || settings == null) {
			return;
		}

		projectWorldArc(mc);

		int w = graphics.guiWidth();
		int h = graphics.guiHeight();
		if (View.charging) {
			float[] d = dots;
			float[] far = dotDist;
			int count = d.length / 2;
			for (int i = 0; i < count; i++) {
				int x = Math.round(d[i * 2] * w);
				int y = Math.round(d[i * 2 + 1] * h);
				float dist = i < far.length ? far[i] : 10.0F;
				int size = dist < 4.0F ? 3 : (dist < 10.0F ? 2 : 1);
				int alpha = Math.round(255.0F * Math.max(0.35F, 1.0F - 0.6F * i / Math.max(1, count)));
				dot(graphics, x, y, size, alpha << 24 | 0xFFFFFF, Math.round(alpha * 0.45F));
			}

			drawRing(graphics, w, h);
			if (settings.meter == 1) {
				drawMeter(graphics, crossX(w), crossY(h), View.power);
			} else if (settings.meter == 2) {
				drawCircle(graphics, crossX(w), crossY(h), View.power);
			}
			drawFuse(graphics, crossX(w), crossY(h));
		} else if (View.catchName != null) {
			String hint = Component.translatable("holddrop.hint.catch").getString().replace("{item}", View.catchName);
			int tw = mc.font.width(hint);
			graphics.text(mc.font, hint, Math.round(w / 2.0F - tw / 2.0F), Math.round(h / 2.0F + 10.0F), -1, true);
		} else if (View.stuckName != null) {
			String hint = Component.translatable("holddrop.hint.pick").getString().replace("{item}", View.stuckName);
			int tw = mc.font.width(hint);
			graphics.text(mc.font, hint, Math.round(w / 2.0F - tw / 2.0F), Math.round(h / 2.0F + 10.0F), -1, true);
		}
	}

	private static void projectWorldArc(final Minecraft mc) {
		double[] arc = View.arc;
		if (!View.charging || View.rule("aimGuide") == 0 || arc.length < 6) {
			dots = new float[0];
			dotDist = new float[0];
			ring = new float[0];
			return;
		}
		Camera cam = mc.gameRenderer.mainCamera();
		Vec3 camPos = cam.position();
		double cx = camPos.x;
		double cy = camPos.y;
		double cz = camPos.z;
		cam.getViewRotationProjectionMatrix(VIEW_PROJ);

		float[] out = new float[arc.length / 3 * 2];
		float[] dist = new float[arc.length / 3];
		int n = 0;
		int last = arc.length - 3;

		for (int i = 0; i < last; i += 3) {
			float[] at = toScreen(arc[i] - cx, arc[i + 1] - cy, arc[i + 2] - cz);
			if (at != null) {
				dist[n / 2] = (float) Math.sqrt(sq(arc[i] - cx) + sq(arc[i + 1] - cy) + sq(arc[i + 2] - cz));
				out[n++] = at[0];
				out[n++] = at[1];
			}
		}

		dots = Arrays.copyOf(out, n);
		dotDist = Arrays.copyOf(dist, n / 2);

		double ex = arc[last];
		double ey = arc[last + 1];
		double ez = arc[last + 2];
		double far = Math.sqrt(sq(ex - cx) + sq(ey - cy) + sq(ez - cz));
		int face = View.landFace;
		if (face == 3) {
			float[] at = toScreen(ex - cx, ey - cy, ez - cz);
			ring = at == null ? new float[0] : new float[]{at[0], at[1]};
			mobRing = (float) Math.max(0.012, Math.min(0.05, 0.6 / Math.max(1.0, far)));
		} else {
			double r = Math.max(0.3, Math.min(0.9, far * 0.03));
			float[] pts = new float[64];
			int m = 0;
			for (int k = 0; k < 32; k++) {
				double a = k * Math.PI * 2.0 / 32.0;
				double u = Math.cos(a) * r;
				double v = Math.sin(a) * r;
				double px = ex;
				double py = ey + (face == 0 ? 0.03 : 0.0);
				double pz = ez;
				switch (face) {
					case 1 -> {
						py += u;
						pz = ez + v;
					}
					case 2 -> {
						px = ex + u;
						py += v;
					}
					default -> {
						px = ex + u;
						pz = ez + v;
					}
				}
				float[] at = toScreen(px - cx, py - cy, pz - cz);
				if (at != null) {
					pts[m++] = at[0];
					pts[m++] = at[1];
				}
			}
			ring = Arrays.copyOf(pts, m);
		}
	}

	private static float[] toScreen(final double dx, final double dy, final double dz) {
		Vector4f clip = new Vector4f((float) dx, (float) dy, (float) dz, 1.0F).mul(VIEW_PROJ);
		if (clip.w <= 0.001F) {
			return null;
		}
		float ndcX = clip.x / clip.w;
		float ndcY = clip.y / clip.w;
		float ndcZ = clip.z / clip.w;
		if (ndcZ < -1.0F || ndcZ > 1.0F) {
			return null;
		}
		return new float[]{(ndcX + 1.0F) * 0.5F, (1.0F - ndcY) * 0.5F};
	}

	private static double sq(final double v) {
		return v * v;
	}

	private static int landColor() {
		return switch (View.landKind) {
			case 1 -> -43691;
			case 2 -> -8592533;
			default -> -1;
		};
	}

	private static void dot(final GuiGraphicsExtractor graphics, final int x, final int y, final int size, final int argb, final int edgeAlpha) {
		int a = size / 2;
		int b = size - a;
		graphics.fill(x - a - 1, y - a - 1, x + b + 1, y + b + 1, edgeAlpha << 24);
		graphics.fill(x - a, y - a, x + b, y + b, argb);
	}

	private static void drawRing(final GuiGraphicsExtractor graphics, final int w, final int h) {
		float[] r = ring;
		int color = landColor();
		if (r.length == 2) {
			int cx = Math.round(r[0] * w);
			int cy = Math.round(r[1] * h);
			int rad = Math.max(3, Math.round(mobRing * h));
			circle(graphics, cx, cy, rad, -1879048192, 2);
			circle(graphics, cx, cy, rad, color, 1);
		} else {
			for (int i = 0; i + 1 < r.length; i += 2) {
				int x = Math.round(r[i] * w);
				int y = Math.round(r[i + 1] * h);
				graphics.fill(x - 1, y - 1, x + 2, y + 2, 1879048192);
			}
			for (int i = 0; i + 1 < r.length; i += 2) {
				int x = Math.round(r[i] * w);
				int y = Math.round(r[i + 1] * h);
				graphics.fill(x, y, x + 1, y + 1, color);
			}
		}
	}

	private static void circle(final GuiGraphicsExtractor graphics, final int cx, final int cy, final int r, final int argb, final int thick) {
		int steps = Math.max(16, r * 7);
		for (int k = 0; k < steps; k++) {
			double a = k * Math.PI * 2.0 / steps;
			int x = cx + (int) Math.round(Math.cos(a) * r);
			int y = cy + (int) Math.round(Math.sin(a) * r);
			graphics.fill(x - (thick - 1), y - (thick - 1), x + thick, y + thick, argb);
		}
	}

	static int crossX(final int width) {
		return (width - 15) / 2 + 7;
	}

	static int crossY(final int height) {
		return (height - 15) / 2 + 7;
	}

	private static void drawMeter(final GuiGraphicsExtractor graphics, final int cx, final int cy, final float power) {
		double from = 2.670353755551324;
		double to = 0.47123889803846897;
		int fill = power >= 1.0F ? -8599473 : -1;
		ring(graphics, cx, cy, 6, from, -(from - to), -1946157056, 1.0F, true);
		ring(graphics, cx, cy, 6, from, -(from - to), fill, power, false);
	}

	private static void drawFuse(final GuiGraphicsExtractor graphics, final int cx, final int cy) {
		float left = View.fuse;
		if (!(left < 0.0F)) {
			double from = 3.6128315516282616;
			double sweep = Math.PI * 7.0 / 10.0;
			int fill = View.fuseBlink ? -1 : -2079430;
			ring(graphics, cx, cy, 9, from, sweep, -1946157056, 1.0F, true);
			ring(graphics, cx, cy, 9, from, sweep, fill, left, false);
		}
	}

	private static void drawCircle(final GuiGraphicsExtractor graphics, final int cx, final int cy, final float power) {
		double top = -Math.PI / 2.0;
		int fill = power >= 1.0F ? -8599473 : -1;
		ring(graphics, cx, cy, 6, top, Math.PI * 2.0, -1946157056, 1.0F, true);
		ring(graphics, cx, cy, 6, top, Math.PI * 2.0, 956301311, 1.0F, false);
		ring(graphics, cx, cy, 6, top, Math.PI * 2.0, fill, power, false);
	}

	private static void ring(
		final GuiGraphicsExtractor graphics,
		final int cx,
		final int cy,
		final int r,
		final double start,
		final double sweep,
		final int argb,
		final float part,
		final boolean edge
	) {
		int steps = Math.max(24, (int) Math.abs(sweep * r * 2.0));
		int lastX = Integer.MIN_VALUE;
		int lastY = Integer.MIN_VALUE;
		for (int k = 0; k <= steps; k++) {
			double t = (double) k / steps;
			if (t > part) {
				break;
			}
			double a = start + sweep * t;
			int x = cx + (int) Math.round(Math.cos(a) * r);
			int y = cy + (int) Math.round(Math.sin(a) * r);
			if (x != lastX || y != lastY) {
				lastX = x;
				lastY = y;
				if (edge) {
					graphics.fill(x + 1, y + 1, x + 2, y + 2, argb);
				} else {
					graphics.fill(x, y, x + 1, y + 1, argb);
				}
			}
		}
	}
}
