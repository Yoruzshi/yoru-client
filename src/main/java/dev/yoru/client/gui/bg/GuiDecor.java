package dev.yoru.client.gui.bg;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Soft scenery behind and around the Click GUI: drifting clouds, wind streaks, floating roses and a rose growing out of a corner.
 * Everything is a handful of pre-painted sprites (painted once, at the screen's real pixel density), so it costs ~25 quads a frame
 * and exists only while the menu is open.
 */
public final class GuiDecor {
	private GuiDecor() {}

	private static final int ROSE = 22, CORNER = 70, CLOUD_W = 100, CLOUD_H = 46, STREAK_W = 90, STREAK_H = 5;

	private static int sc() { return Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale())); }
	private static String set() { return "guidecor" + sc(); }

	private static boolean ready() {
		int k = sc();
		return BgTextures.ready(set(), () -> {
			Map<String, Canvas> m = new HashMap<>();
			m.put("rose", rose(ROSE * k));
			m.put("corner", cornerRose(CORNER * k));
			m.put("cloud", cloud(CLOUD_W * k, CLOUD_H * k));
			m.put("streak", streak(STREAK_W * k, STREAK_H * k));
			return m;
		});
	}

	// ---------------------------------------------------------------- painters
	private static float edge(float d, float px) { return Math.max(0, Math.min(1, d / px + 0.5f)); }

	/** A flat, stylised rose seen from above: petals wind inward, a darker line between them, light from the top left. */
	private static void roseFace(Canvas c, float cx, float cy, float R) {
		int x0 = (int) (cx - R - 2), x1 = (int) (cx + R + 2), y0 = (int) (cy - R - 2), y1 = (int) (cy + R + 2);
		for (int y = Math.max(0, y0); y <= Math.min(c.h - 1, y1); y++) for (int x = Math.max(0, x0); x <= Math.min(c.w - 1, x1); x++) {
			float nx = (x + 0.5f - cx) / R, ny = (y + 0.5f - cy) / R, r = (float) Math.hypot(nx, ny), a = (float) Math.atan2(ny, nx);
			float bound = 0.94f + 0.045f * (float) Math.cos(5 * a + 0.6f);
			float cov = edge((bound - r) * R, 1f);
			if (cov <= 0) continue;
			float u = (float) ((a / (2 * Math.PI) * 2.0 + r * 3.1) % 1.0); // two petals winding inward
			if (u < 0) u += 1;
			float line = Math.min(u, 1 - u) * 3.1f / 3.1f; // distance to a petal boundary (0 at the seam)
			float seam = 1 - Canvas.smooth(line / 0.09f);
			float light = 0.5f - 0.5f * (nx + ny) * 0.7f;
			int base = Canvas.mix(0xFFB8184A, 0xFFF0587F, Canvas.smooth(r * 0.9f) * 0.8f + light * 0.25f);
			int col = Canvas.mix(base, 0xFF6A0A2B, seam * 0.75f);
			col = Canvas.mix(col, 0xFFFFC0D2, Math.max(0, light - 0.55f) * 0.9f * (r > 0.25f ? 1 : 0.2f));
			c.blend(x, y, col, cov);
		}
	}

	private static Canvas rose(int size) {
		Canvas c = new Canvas(size, size);
		roseFace(c, size / 2f, size / 2f, size / 2f - 2);
		return c;
	}

	private static Canvas cornerRose(int size) {
		Canvas c = new Canvas(size, size);
		float s = size;
		// stem: a gentle curve from the bottom left towards the bloom
		for (int i = 0; i <= 160; i++) {
			float t = i / 160f, x = s * (0.10f + 0.50f * t), y = s * (0.96f - 0.62f * t - 0.10f * (float) Math.sin(t * 3.0));
			c.disc(x, y, Math.max(1.4f, s * 0.018f), 1f, (nx, ny) -> 0xFF2F7A4E);
		}
		leaf(c, s * 0.30f, s * 0.72f, s * 0.20f, -0.35f);
		leaf(c, s * 0.46f, s * 0.60f, s * 0.17f, -1.15f);
		roseFace(c, s * 0.68f, s * 0.32f, s * 0.27f);
		return c;
	}

	private static void leaf(Canvas c, float cx, float cy, float len, float ang) {
		float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
		int r = (int) (len + 3);
		for (int y = (int) cy - r; y <= cy + r; y++) for (int x = (int) cx - r; x <= cx + r; x++) {
			float dx = x + 0.5f - cx, dy = y + 0.5f - cy, u = dx * ca + dy * sa, v = -dx * sa + dy * ca;
			float t = u / len; // -1..1 along the leaf
			if (Math.abs(t) > 1) continue;
			float half = len * 0.36f * (1 - t * t);
			float cov = edge(half - Math.abs(v), 1f);
			if (cov > 0) c.blend(x, y, Canvas.mix(0xFF3E9A63, 0xFF236B45, Canvas.smooth((v / Math.max(1f, half) + 1) / 2)), cov);
		}
	}

	private static Canvas cloud(int w, int h) {
		Canvas c = new Canvas(w, h);
		float[][] puffs = {{.22f, .66f, .20f}, {.40f, .50f, .27f}, {.62f, .46f, .30f}, {.80f, .62f, .21f}, {.52f, .70f, .22f}};
		for (float[] p : puffs) c.disc(p[0] * w, p[1] * h, p[2] * h, Math.max(2f, h * 0.10f), (nx, ny) -> Canvas.mix(0xB8FFFFFF, 0x9CD9D4F0, Canvas.smooth((ny + 1) / 2)));
		return c;
	}

	private static Canvas streak(int w, int h) {
		Canvas c = new Canvas(w, h);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			float u = (x + 0.5f) / w, v = Math.abs((y + 0.5f) / h - 0.5f) * 2;
			float a = (float) Math.pow(Math.sin(Math.PI * u), 1.6) * (1 - v) * (1 - v) * 0.55f;
			if (a > 0.01f) c.px[y * w + x] = Canvas.argb(a, 1, 1, 1);
		}
		return c;
	}

	// ---------------------------------------------------------------- drawing
	private static float frac(float v) { return v - (float) Math.floor(v); }

	private static void sprite(GuiGraphicsExtractor g, String name, float x, float y, float w, float h, float rot) {
		if (rot == 0) { BgTextures.draw(g, set(), name, x, y, w, h); return; }
		g.pose().pushMatrix();
		g.pose().translate(x + w / 2, y + h / 2);
		g.pose().rotate(rot);
		BgTextures.draw(g, set(), name, -w / 2, -h / 2, w, h);
		g.pose().popMatrix();
	}

	/** Behind the window. sw/sh = the screen in GUI units, t = seconds, mode = Theme "Decoration". */
	public static void back(GuiGraphicsExtractor g, int sw, int sh, float t, String mode, float parallaxX) {
		boolean clouds = mode.equals("Clouds") || mode.equals("Garden"), wind = mode.equals("Wind") || mode.equals("Garden"), roses = mode.equals("Roses") || mode.equals("Garden");
		if (!(clouds || wind || roses) || !ready()) return;
		if (clouds) for (int i = 0; i < 5; i++) {
			float k = 0.7f + (i % 3) * 0.3f, w = CLOUD_W * k, h = CLOUD_H * k;
			float x = frac(t * (0.006f + 0.002f * (i % 3)) + i * 0.21f) * (sw + w * 2) - w + parallaxX * 10 * k;
			float y = sh * (0.06f + ((i * 0.37f) % 0.8f)) + (float) Math.sin(t * 0.2 + i) * 4;
			sprite(g, "cloud", x, y, w, h, 0);
		}
		if (wind) for (int i = 0; i < 9; i++) {
			float k = 0.6f + (i % 4) * 0.3f, w = STREAK_W * k * 1.6f, h = STREAK_H * k;
			float x = frac(t * (0.05f + 0.02f * (i % 3)) + i * 0.137f) * (sw + w * 2) - w;
			float y = sh * ((i * 0.6180339f) % 1f) + (float) Math.sin(t * 0.9 + i * 2) * 5;
			sprite(g, "streak", x, y, w, h, 0);
		}
		if (roses) for (int i = 0; i < 6; i++) {
			float k = 0.8f + (i % 3) * 0.25f, s = ROSE * k;
			float f = frac(t * (0.012f + 0.003f * (i % 3)) + i * 0.167f);
			float x = ((i * 0.7548777f) % 1f) * sw + (float) Math.sin(t * 0.5 + i * 1.9) * 18 + parallaxX * 22 * k;
			float y = sh + s - f * (sh + 2 * s); // rises slowly, drifting side to side
			sprite(g, "rose", x - s / 2, y - s / 2, s, s, (float) Math.sin(t * 0.6 + i) * 0.5f);
		}
		if (roses) { // a rose growing out of the bottom right corner of the screen, swaying a little
			g.pose().pushMatrix();
			g.pose().translate(sw - CORNER * 0.45f, sh - 4);
			g.pose().rotate((float) Math.sin(t * 0.7) * 0.03f);
			BgTextures.draw(g, set(), "corner", -CORNER * 0.55f, -CORNER, CORNER, CORNER);
			g.pose().popMatrix();
		}
	}
}
