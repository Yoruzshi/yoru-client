package dev.yoru.client.gui.bg;

import java.util.Map;
import java.util.Random;

/** Night Sky: deep blue sky, milky way band, a detailed moon, pine-covered ridges and low fog. */
public final class NightPainter {
	final int w, h;

	public NightPainter(int w, int h) { this.w = w; this.h = h; }

	public Map<String, Canvas> paint() {
		return Map.of("sky", sky(), "far", ridge(0.7f, 0.13f, 5, 0xFF1A2342, 0.5f, false),
				"near", ridge(0.8f, 0.07f, 17, 0xFF0D1226, 0.15f, true), "hill", ridge(0.9f, 0.035f, 29, 0xFF05070F, 0f, true));
	}

	private static final float[] POS = {0f, 0.45f, 0.75f, 1f};
	private static final int[] COL = {0xFF03050D, 0xFF0B1430, 0xFF1C2A55, 0xFF2A3A68};
	static final float MX = 0.3f, MY = 0.24f;

	private Canvas sky() {
		Canvas c = new Canvas(w, h);
		float mx = MX * w, my = MY * h, mr = h * 0.055f;
		for (int y = 0; y < h; y++) {
			float v = y / (float) h;
			int base = Canvas.ramp(v, POS, COL);
			for (int x = 0; x < w; x++) {
				float u = x / (float) w;
				int col = base;
				// milky way: a diagonal band of dusty light with dark lanes
				float band = (v - (0.75f - u * 0.6f)) / 0.12f;
				float mw = (float) Math.exp(-band * band);
				float dust = Canvas.fbm(u * 8, v * 8, 5, 3, 0), lane = Canvas.fbm(u * 14, v * 14, 4, 8, 0);
				col = Canvas.add(col, 0xFF8A93C8, mw * Math.max(0, dust - 0.35f) * 0.9f * (1 - Math.max(0, lane - 0.55f) * 2.5f));
				// moon glow
				float dx = (x - mx) / h, dy = (y - my) / h, d = (float) Math.sqrt(dx * dx + dy * dy);
				col = Canvas.add(col, 0xFF9FB4E6, (float) (Math.exp(-d / 0.05) * 0.35 + Math.exp(-d / 0.25) * 0.15));
				// stars: many faint, few bright, denser in the milky way
				float sr = Canvas.rand(x * 7919 + y * 31, 2);
				float thr = 0.9975f - mw * 0.004f;
				if (sr > thr) col = Canvas.add(col, Canvas.rand(x + y, 4) > 0.7f ? 0xFFFFE2C4 : 0xFFDDE6FF, (sr - thr) / (1 - thr) * (1 - v));
				col = Canvas.scale(col, 1 + (Canvas.rand(x + y * w, 9) - 0.5f) * 0.02f);
				c.px[y * w + x] = col;
			}
		}
		// bright stars with a soft halo
		Random r = new Random(4);
		for (int i = 0; i < 26; i++) {
			float x = r.nextFloat() * w, y = r.nextFloat() * h * 0.6f, s = (0.8f + r.nextFloat() * 1.2f) * h / 720f;
			c.disc(x, y, s * 3, s * 3, (a, b) -> 0x30DDE6FF);
			c.disc(x, y, s, 0.7f, (a, b) -> 0xFFFFFFFF);
		}
		// the moon: lit sphere with maria and craters
		c.disc(mx, my, mr, 1.2f, (nx, ny) -> {
			float z = (float) Math.sqrt(Math.max(0, 1 - nx * nx - ny * ny));
			float light = 0.55f + 0.45f * (z * 0.6f - nx * 0.4f - ny * 0.2f);
			float maria = Canvas.fbm(nx * 2.2f + 5, ny * 2.2f + 5, 4, 12, 0);
			float crater = Canvas.fbm(nx * 9, ny * 9, 3, 40, 0);
			int col = Canvas.mix(0xFFF1F0E6, 0xFF9C9EA8, Canvas.smooth((maria - 0.45f) / 0.2f) * 0.6f);
			col = Canvas.scale(col, light * (0.9f + crater * 0.18f));
			return col;
		});
		return c;
	}

	Canvas ridge(float base, float amp, int seed, int color, float mist, boolean pines) { return ridge(base, amp, seed, color, mist, pines, 0xFF2A3A68, 0xFF3A4E80); }

	Canvas ridge(float base, float amp, int seed, int color, float mist, boolean pines, int fog, int rim) {
		Canvas c = new Canvas(w, h);
		float s = h / 540f;
		int[] tops = new int[w];
		for (int x = 0; x < w; x++) {
			float u = x / (float) w;
			float n = Canvas.fbm(u * 3f, seed * 0.37f, 6, seed, 0);
			tops[x] = (int) (h * (base - (n - 0.5f) * amp * 2.4f));
			for (int y = Math.max(0, tops[x]); y < h; y++) {
				float d = (y - tops[x]) / (float) (h * 0.15f);
				int col = Canvas.mix(color, fog, mist * Canvas.smooth(d) * 0.8f);
				// moonlight on the crest
				col = Canvas.add(col, rim, Math.max(0, 1 - (y - tops[x]) / (3 * s)) * 0.25f * (1 - mist));
				c.blend(x, y, col, Math.min(1, y - tops[x] + 0.5f));
			}
		}
		if (pines) {
			Random r = new Random(seed);
			for (int i = 0; i < w / (6 * s); i++) {
				int x = r.nextInt(w);
				float th = (10 + r.nextFloat() * 18) * s * (amp > 0.05f ? 1 : 1.4f), tw = th * 0.32f, by = tops[x] + 2 * s;
				// layered conifer: stacked triangles
				for (int k = 0; k < 4; k++) {
					float ty = by - th * (0.25f + k * 0.22f), wk = tw * (1 - k * 0.2f);
					for (int yy = 0; yy < th * 0.4f; yy++) {
						float f = yy / (th * 0.4f), half = wk * f;
						int y = (int) (ty + yy - th * 0.3f);
						for (int xx = (int) (x - half - 1); xx <= x + half + 1; xx++) {
							float cov = Math.min(1, half - Math.abs(xx + 0.5f - x) + 0.5f);
							c.blend(xx, y, color, cov);
						}
					}
				}
				c.capsule(x, by, 0.8f * s, x, by - th * 0.2f, 0.6f * s, (a, b) -> color);
			}
		}
		return c;
	}

	public static void main(String[] a) throws Exception { Preview.save(new NightPainter(1280, 720).paint(), new String[] {"sky", "far", "near", "hill"}, a[0]); }
}
