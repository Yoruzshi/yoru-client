package dev.yoru.client.gui.bg;

import java.util.Map;
import java.util.Random;

/** Cozy Cabin: a violet dusk fading to a warm horizon, layered pine ridges, and a small cabin with a glowing window and a chimney. */
public final class CabinPainter {
	/** Where the cabin is, as fractions of the canvas (used by the title screen to put smoke and fireflies on it). */
	public static final float CX = 0.865f, GROUND = 0.9f, WINDOW_X = 0.855f, WINDOW_Y = 0.845f, CHIMNEY_X = 0.885f, CHIMNEY_Y = 0.672f;
	final int w, h;

	public CabinPainter(int w, int h) { this.w = w; this.h = h; }

	public Map<String, Canvas> paint() {
		NightPainter np = new NightPainter(w, h);
		return Map.of("sky", sky(),
				"far", np.ridge(0.74f, 0.10f, 7, 0xFF3A2459, 0.55f, false, 0xFFB5568F, 0xFFF2A65A),
				"near", np.ridge(0.82f, 0.06f, 19, 0xFF22143B, 0.25f, true, 0xFF7A3F7C, 0xFFE88F5A),
				"hill", np.ridge(0.94f, 0.035f, 31, 0xFF0B0718, 0f, true, 0xFF22143B, 0xFF7A3F7C), "cabin", cabin());
	}

	private static final float[] POS = {0f, 0.35f, 0.62f, 0.8f, 1f};
	private static final int[] COL = {0xFF130E31, 0xFF2D1D5A, 0xFF7B3F86, 0xFFE0728A, 0xFFF6B365};

	private Canvas sky() {
		Canvas c = new Canvas(w, h);
		float mx = 0.2f * w, my = 0.22f * h, mr = h * 0.045f;
		for (int y = 0; y < h; y++) {
			float v = y / (float) h;
			int base = Canvas.ramp(v, POS, COL);
			for (int x = 0; x < w; x++) {
				int col = base;
				float dx = (x - mx) / h, dy = (y - my) / h, d = (float) Math.sqrt(dx * dx + dy * dy);
				col = Canvas.add(col, 0xFFFFD6A8, (float) (Math.exp(-d / 0.04) * 0.30 + Math.exp(-d / 0.2) * 0.10));
				// soft clouds lit from below
				float cl = Canvas.fbm(x / (float) w * 5, v * 9, 5, 11, 0);
				col = Canvas.add(col, 0xFFFFA9A0, Math.max(0, cl - 0.52f) * 1.6f * Canvas.smooth((v - 0.25f) / 0.5f) * (1 - Canvas.smooth((v - 0.8f) / 0.2f)));
				float sr = Canvas.rand(x * 7919 + y * 31, 5);
				if (sr > 0.9972f && v < 0.55f) col = Canvas.add(col, 0xFFFFF1DC, (sr - 0.9972f) / 0.0028f * (1 - v / 0.55f));
				c.px[y * w + x] = col;
			}
		}
		c.disc(mx, my, mr, 1.2f, (nx, ny) -> {
			float z = (float) Math.sqrt(Math.max(0, 1 - nx * nx - ny * ny));
			float crater = Canvas.fbm(nx * 8, ny * 8, 3, 40, 0);
			return Canvas.scale(Canvas.mix(0xFFFFF0D8, 0xFFE8C9A0, Canvas.smooth((crater - 0.4f) / 0.3f) * 0.5f), 0.75f + 0.25f * z);
		});
		return c;
	}

	private void rect(Canvas c, float x0, float y0, float x1, float y1, int col) {
		for (int y = (int) Math.floor(y0); y < Math.ceil(y1); y++) for (int x = (int) Math.floor(x0); x < Math.ceil(x1); x++)
			c.blend(x, y, col, Math.min(1, Math.min(x + 1 - x0, x1 - x)) * Math.min(1, Math.min(y + 1 - y0, y1 - y)));
	}

	private void tri(Canvas c, float ax, float ay, float bx, float by, float cx, float cy, int col) {
		int x0 = (int) Math.floor(Math.min(ax, Math.min(bx, cx))), x1 = (int) Math.ceil(Math.max(ax, Math.max(bx, cx)));
		int y0 = (int) Math.floor(Math.min(ay, Math.min(by, cy))), y1 = (int) Math.ceil(Math.max(ay, Math.max(by, cy)));
		float d = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy);
		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
			float px = x + 0.5f, py = y + 0.5f;
			float a = ((by - cy) * (px - cx) + (cx - bx) * (py - cy)) / d, b = ((cy - ay) * (px - cx) + (ax - cx) * (py - cy)) / d, g = 1 - a - b;
			float m = Math.min(a, Math.min(b, g)) * 12; // edge falloff ~ antialiasing
			if (m > 0) c.blend(x, y, col, Math.min(1, m));
		}
	}

	private Canvas cabin() {
		Canvas c = new Canvas(w, h);
		float s = h / 540f * 1.35f, cx = CX * w, gy = GROUND * h;
		// grassy knoll the cabin sits on
		c.disc(cx, gy + 150 * s, 190 * s, 2.5f * s, (nx, ny) -> Canvas.mix(0xFF1B1233, 0xFF0A0616, Canvas.smooth(ny + 0.6f)));
		// pines behind and beside
		Random r = new Random(23);
		for (int i = 0; i < 9; i++) {
			float tx = cx + (-170 + r.nextFloat() * 300) * s, th = (34 + r.nextFloat() * 36) * s, base = gy + 4 * s + r.nextFloat() * 6 * s;
			if (Math.abs(tx - cx) < 62 * s) continue;
			for (int k = 0; k < 4; k++) { float ty = base - th * (0.12f + k * 0.2f), hw = th * (0.30f - k * 0.05f); tri(c, tx - hw, ty, tx + hw, ty, tx, ty - th * 0.34f, 0xFF0D0820); }
			rect(c, tx - s, base - th * 0.14f, tx + s, base + 2 * s, 0xFF0D0820);
		}
		// warm glow behind the window, spilling onto the grass
		float wx = WINDOW_X * w, wy = WINDOW_Y * h;
		c.disc(wx, wy + 6 * s, 80 * s, 70 * s, (a, b) -> 0x28FFB45A);
		c.disc(wx, gy + 4 * s, 70 * s, 40 * s, (a, b) -> 0x22FFB45A);
		// cabin: logs, roof, chimney, door, window
		float bw = 86 * s, bh = 52 * s, bx0 = cx - bw / 2, by0 = gy - bh;
		rect(c, bx0, by0, bx0 + bw, gy, 0xFF3A2430);
		for (int i = 1; i < 7; i++) rect(c, bx0, by0 + i * bh / 7f - 0.5f * s, bx0 + bw, by0 + i * bh / 7f + 0.5f * s, 0x66120A18);
		rect(c, bx0, by0, bx0 + 2 * s, gy, 0x44000000);
		tri(c, bx0 - 12 * s, by0 + 2 * s, bx0 + bw + 12 * s, by0 + 2 * s, cx, by0 - 36 * s, 0xFF1D1226);
		tri(c, bx0 - 12 * s, by0 + 2 * s, cx, by0 - 36 * s, cx - 3 * s, by0 - 33 * s, 0x33FFB45A); // lit roof edge
		rect(c, CHIMNEY_X * w - 5 * s, CHIMNEY_Y * h, CHIMNEY_X * w + 5 * s, by0 - 10 * s, 0xFF2A1A2E);
		rect(c, CHIMNEY_X * w - 7 * s, CHIMNEY_Y * h - 2 * s, CHIMNEY_X * w + 7 * s, CHIMNEY_Y * h + 2 * s, 0xFF1D1226);
		rect(c, bx0 + 8 * s, gy - 34 * s, bx0 + 24 * s, gy, 0xFF1A0F1C);
		rect(c, wx - 11 * s, wy - 10 * s, wx + 11 * s, wy + 10 * s, 0xFFFFC46B);
		rect(c, wx - 11 * s, wy - 10 * s, wx + 11 * s, wy - 8 * s, 0xFFFFE3A8);
		rect(c, wx - 0.7f * s, wy - 10 * s, wx + 0.7f * s, wy + 10 * s, 0xFF3A2430);
		rect(c, wx - 11 * s, wy - 0.7f * s, wx + 11 * s, wy + 0.7f * s, 0xFF3A2430);
		// lantern post
		float lx = cx - 62 * s;
		rect(c, lx - 1 * s, gy - 30 * s, lx + 1 * s, gy + 2 * s, 0xFF150C19);
		c.disc(lx, gy - 33 * s, 14 * s, 14 * s, (a, b) -> 0x30FFB45A);
		c.disc(lx, gy - 33 * s, 2.6f * s, 0.8f, (a, b) -> 0xFFFFD98A);
		return c;
	}

	public static void main(String[] a) throws Exception { Preview.save(new CabinPainter(1280, 720).paint(), new String[] {"sky", "far", "near", "hill", "cabin"}, a[0]); }
}
