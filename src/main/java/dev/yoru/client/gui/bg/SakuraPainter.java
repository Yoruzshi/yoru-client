package dev.yoru.client.gui.bg;

import java.util.Random;

/**
 * Paints the Sakura title background in layers at screen resolution: sky with scattered sunset light,
 * a soft sun, drifting clouds, misty ridges, a torii, a cherry tree in full bloom and the near hill.
 * Pure Java: the game uploads the layers as textures and animates them.
 */
public final class SakuraPainter {
	public Canvas sky, clouds, far, near, hill, tree;
	public final int w, h;
	/** Where the sun sits (fractions of the screen), used for lighting the scene. */
	public static final float SUN_X = 0.5f, SUN_Y = 0.625f, HORIZON = 0.66f;

	public SakuraPainter(int w, int h) { this.w = w; this.h = h; }

	public SakuraPainter paint() {
		sky = sky(); clouds = clouds(); far = ridge(0.66f, 0.1f, 11, 0xFFB0628E, 0.6f, 1.2f);
		near = ridge(0.72f, 0.06f, 23, 0xFF7E3C68, 0.25f, 1.0f); torii(near);
		hill = hill(); tree = tree();
		return this;
	}

	// ---------------------------------------------------------------- sky + sun
	private static final float[] SKY_POS = {0f, 0.3f, 0.5f, 0.6f, 0.66f, 1f};
	private static final int[] SKY_COL = {0xFF1A1433, 0xFF3F2560, 0xFF8E3F75, 0xFFD8697C, 0xFFF6A985, 0xFFF0B49A};

	public static int skyAt(float v) { return Canvas.ramp(v, SKY_POS, SKY_COL); }

	private Canvas sky() {
		Canvas c = new Canvas(w, h);
		float sx = SUN_X * w, sy = SUN_Y * h, sr = h * 0.06f;
		for (int y = 0; y < h; y++) {
			float v = y / (float) h;
			int base = skyAt(v);
			for (int x = 0; x < w; x++) {
				float dx = (x - sx) / h, dy = (y - sy) / h * 1.6f, d = (float) Math.sqrt(dx * dx + dy * dy);
				int col = base;
				// scattered light around the sun: tight warm core + wide soft bloom + horizon haze
				col = Canvas.add(col, 0xFFFFC890, (float) (Math.exp(-d / 0.035) * 0.7 + Math.exp(-d / 0.12) * 0.35 + Math.exp(-d / 0.4) * 0.18));
				col = Canvas.add(col, 0xFFFFB08A, (float) (Math.exp(-Math.abs(v - HORIZON) / 0.035) * 0.22 * Math.exp(-Math.abs(dx) / 0.6)));
				// faint stars high up
				if (v < 0.28f && Canvas.rand(x * 7919 + y, 5) > 0.9993f) col = Canvas.add(col, 0xFFFFFFFF, 0.5f * (1 - v / 0.28f));
				// fine dither so gradients never band
				float n = (Canvas.rand(x + y * w, 9) - 0.5f) * 0.012f;
				col = Canvas.scale(col, 1 + n);
				c.px[y * w + x] = col;
			}
		}
		// the sun: soft limb, darker warm edge, white-hot center; sinking slightly into the haze
		c.disc(sx, sy, sr, 1.6f, (nx, ny) -> {
			float r2 = nx * nx + ny * ny;
			int core = Canvas.mix(0xFFFFFDF6, 0xFFFFD9A0, (float) Math.pow(Math.min(1, r2), 1.5));
			float haze = Canvas.smooth((ny + 0.2f) / 1.2f) * 0.35f; // lower part fades into the horizon glow
			return Canvas.mix(core, 0xFFFFB98C, haze);
		});
		return c;
	}

	// ---------------------------------------------------------------- clouds (tileable in x)
	private Canvas clouds() {
		Canvas c = new Canvas(w, h);
		int period = 6;
		for (int y = (int) (h * 0.12f); y < (int) (h * 0.6f); y++) {
			float v = y / (float) h;
			float band = Canvas.smooth((v - 0.12f) / 0.12f) * Canvas.smooth((0.6f - v) / 0.18f);
			for (int x = 0; x < w; x++) {
				float u = x / (float) w;
				float n = Canvas.fbm(u * period, v * 9f, 5, 77, period);
				float streak = Canvas.fbm(u * period * 2, v * 30f, 3, 13, period * 2) * 0.35f;
				float dens = Canvas.smooth((n + streak - 0.62f) / 0.22f) * band;
				if (dens <= 0.01f) continue;
				float dx = (u - SUN_X) * w / h, dy = (v - SUN_Y);
				float near = (float) Math.exp(-Math.sqrt(dx * dx + dy * dy) / 0.35);
				int shadow = Canvas.mix(0xFF5A3168, 0xFF9C4A7E, v / 0.6f);
				int lit = Canvas.mix(shadow, 0xFFFFC7A6, near * 0.9f + (n - 0.62f) * 0.8f);
				c.blend(x, y, lit, dens * 0.85f);
			}
		}
		return c;
	}

	// ---------------------------------------------------------------- ridges with aerial perspective + mist
	private Canvas ridge(float base, float amp, int seed, int color, float mistAmount, float sharp) {
		Canvas c = new Canvas(w, h);
		for (int x = 0; x < w; x++) {
			float u = x / (float) w;
			float n = Canvas.fbm(u * 3.2f, seed * 0.37f, 6, seed, 0);
			float ridge = 1 - Math.abs(Canvas.noise(u * 7f, seed, seed + 5, 0) * 2 - 1); // sharper peaks
			int top = (int) (h * (base - (n - 0.5f) * amp * 2.2f - ridge * amp * 0.5f * sharp));
			for (int y = Math.max(0, top); y < h; y++) {
				float depth = (y - top) / (float) (h * 0.12f);
				int col = Canvas.mix(color, skyAt(base), mistAmount * 0.5f);
				col = Canvas.scale(col, 1.06f - Math.min(1, depth) * 0.12f);
				// mist pooling at the foot of the range
				float mist = Canvas.smooth(depth * 0.9f) * mistAmount;
				col = Canvas.mix(col, Canvas.add(skyAt(HORIZON), 0xFF000000, 0), mist * 0.75f);
				float edge = Math.min(1, (y - top) + 0.5f);
				c.blend(x, y, col, edge);
			}
		}
		return c;
	}

	private void torii(Canvas c) {
		float cx = w * 0.5f, by = h * 0.715f, s = h / 520f;
		int red = 0xFF8E1F2E, dark = 0xFF2B0F1C;
		Canvas.Shade sr = (nx, ny) -> Canvas.mix(red, 0xFFB8323F, Math.max(0, -nx) * 0.5f);
		box(c, cx - 36 * s, by - 64 * s, cx + 36 * s, by - 58 * s, dark);
		box(c, cx - 32 * s, by - 58 * s, cx + 32 * s, by - 53 * s, red);
		box(c, cx - 27 * s, by - 44 * s, cx + 27 * s, by - 40 * s, red);
		c.capsule(cx - 20 * s, by - 56 * s, 2.6f * s, cx - 22 * s, by, 3f * s, sr);
		c.capsule(cx + 20 * s, by - 56 * s, 2.6f * s, cx + 22 * s, by, 3f * s, sr);
	}

	private static void box(Canvas c, float x1, float y1, float x2, float y2, int col) {
		for (int y = (int) y1; y <= (int) y2; y++) for (int x = (int) x1; x <= (int) x2; x++) {
			float cov = Math.min(1, Math.min(x + 1 - x1, x2 - x)) * Math.min(1, Math.min(y + 1 - y1, y2 - y));
			c.blend(x, y, col, Math.max(0, cov));
		}
	}

	// ---------------------------------------------------------------- near hill with grass and fallen petals
	private Canvas hill() {
		Canvas c = new Canvas(w, h);
		for (int x = 0; x < w; x++) {
			float u = x / (float) w;
			int top = (int) (h * (0.87f - 0.05f * (float) Math.sin(u * 2.4 + 0.6) - (Canvas.fbm(u * 9, 2, 4, 91, 0) - 0.5f) * 0.03f));
			for (int y = Math.max(0, top); y < h; y++) {
				float d = (y - top) / (float) (h * 0.13f);
				int col = Canvas.mix(0xFF4A2340, 0xFF1E0D1B, Math.min(1, d));
				float g = Canvas.fbm(x * 0.15f, y * 0.6f, 3, 4, 0);
				col = Canvas.scale(col, 0.9f + g * 0.2f);
				c.blend(x, y, col, Math.min(1, y - top + 0.5f));
			}
			// grass blades along the crest
			if (Canvas.rand(x, 21) > 0.55f) {
				float bh = (2 + Canvas.rand(x, 22) * 6) * h / 540f;
				c.capsule(x, top + 1, 0.6f, x + (Canvas.rand(x, 23) - 0.5f) * 3, top - bh, 0.2f, (a, b) -> 0xFF3A1A33);
			}
		}
		Random r = new Random(3);
		for (int i = 0; i < w / 6; i++) {
			float x = r.nextFloat() * w, y = h * (0.89f + r.nextFloat() * 0.11f), s = (1.2f + r.nextFloat() * 1.8f) * h / 720f;
			int pc = r.nextBoolean() ? 0xFFF4A3BF : 0xFFFFD1DF;
			c.disc(x, y, s, 0.8f, (nx, ny) -> Canvas.scale(pc, 0.85f + 0.15f * -ny));
		}
		return c;
	}

	// ---------------------------------------------------------------- the cherry tree
	private Canvas tree() {
		Canvas c = new Canvas(w, h);
		float s = h / 540f;
		Random r = new Random(1337);
		java.util.List<float[]> tips = new java.util.ArrayList<>();
		branch(c, r, w * 0.985f, h * 1.02f, (float) Math.toRadians(-112), 135 * s, 14 * s, 0, tips);
		// blossom clumps: many small florets, shaded as a volume lit from the sun (left/top)
		for (int pass = 0; pass < 3; pass++) {
			for (float[] t : tips) {
				if (t[1] > h * 0.7f) continue;
				float cr = (16 + (t[2] > 3 ? 6 : 12)) * s; // clump radius
				int n = pass == 0 ? 26 : pass == 1 ? 30 : 16;
				for (int i = 0; i < n; i++) {
					double a = r.nextDouble() * Math.PI * 2; float d = (float) Math.sqrt(r.nextFloat());
					float ox = (float) Math.cos(a) * d * cr * 1.35f, oy = (float) Math.sin(a) * d * cr * 0.85f - pass * 2 * s;
					float light = Canvas.smooth(0.5f - (ox / (cr * 1.35f)) * 0.45f - (oy / cr) * 0.55f);
					float depth = pass / 2f;
					int col = Canvas.mix(0xFF9C3A68, 0xFFE58AAE, depth * 0.6f + light * 0.4f);
					col = Canvas.mix(col, 0xFFFFD6E3, Math.max(0, light - 0.55f) * 1.4f * depth);
					float fr = (2.2f + r.nextFloat() * 3.2f) * s * (pass == 2 ? 0.8f : 1);
					int base = col;
					c.disc(t[0] + ox, t[1] + oy, fr, 0.9f, (nx, ny) -> Canvas.scale(base, 0.9f + 0.18f * (-nx * 0.4f - ny * 0.6f)));
				}
			}
		}
		return c;
	}

	/** Recursive branch with bark shading; leaves blossom anchors at the thin tips. */
	private void branch(Canvas c, Random r, float x, float y, float ang, float len, float rad, int depth, java.util.List<float[]> tips) {
		ang = (float) Math.max(Math.toRadians(-172), Math.min(Math.toRadians(-25), ang)); // never droop over the stage
		float x2 = x + (float) Math.cos(ang) * len, y2 = y + (float) Math.sin(ang) * len;
		float rad2 = rad * 0.68f;
		c.capsule(x, y, rad, x2, y2, rad2, (side, t) -> {
			float light = Canvas.smooth(0.5f - side * 0.5f); // lit from the left
			int bark = Canvas.mix(0xFF2A1220, 0xFF5A3040, light * 0.8f);
			float grain = Canvas.noise(side * 3 + depth * 9, t * len * 0.15f, 3, 0);
			return Canvas.scale(bark, 0.88f + grain * 0.22f);
		});
		if (depth >= 5 || rad2 < 1.2f) { tips.add(new float[] {x2, y2, depth}); return; }
		int kids = depth == 0 ? 3 : 2 + (r.nextFloat() < 0.35f ? 1 : 0);
		for (int i = 0; i < kids; i++) {
			float spread = (float) Math.toRadians(22 + r.nextFloat() * 22) * (i - (kids - 1) / 2f) * (depth == 0 ? 1.3f : 1.1f);
			float lean = (float) Math.toRadians(-3 - depth); // the crown leans out over the scene (left)
			branch(c, r, x2, y2, ang + spread + lean * (r.nextFloat() * 0.8f + 0.2f), len * (0.62f + r.nextFloat() * 0.18f), rad2, depth + 1, tips);
		}
		if (depth >= 2) tips.add(new float[] {x2, y2, depth});
	}

	// ---------------------------------------------------------------- sprites
	/** One sakura petal: rounded teardrop with a notch at the tip, pink to pale. */
	public static Canvas petal(int size, int seed) {
		Canvas c = new Canvas(size, size);
		float cx = size / 2f, half = size / 2f - 1;
		int deep = seed % 2 == 0 ? 0xFFF08FB0 : 0xFFE8789E;
		for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
			float nx = (x + 0.5f - cx) / half, ny = (y + 0.5f - cx) / half; // ny -1 tip .. 1 base
			float width = 0.62f * (float) Math.sqrt(Math.max(0, (1 - ny) * (ny + 1))) * (1.1f - 0.25f * ny);
			float edge = width - Math.abs(nx);
			float notch = ny < -0.72f ? (0.12f - Math.abs(nx)) * 3 : -1;
			float cov = Math.min(1, edge * half + 0.5f);
			if (notch > 0) cov = Math.min(cov, 1 - Math.min(1, notch * half * 0.25f));
			if (cov <= 0) continue;
			int col = Canvas.mix(0xFFFFE8F0, deep, Canvas.smooth((ny + 1) / 2f) * 0.85f);
			col = Canvas.scale(col, 0.9f + 0.1f * (1 - Math.abs(nx) / Math.max(0.01f, width)));
			c.blend(x, y, col, cov);
		}
		return c;
	}

	/** Five-petal sakura flower for the logo. */
	public static Canvas flower(int size) {
		Canvas c = new Canvas(size, size);
		float cx = size / 2f, R = size / 2f - 1;
		for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
			float dx = x + 0.5f - cx, dy = y + 0.5f - cx, r = (float) Math.sqrt(dx * dx + dy * dy) / R;
			double a = Math.atan2(dy, dx) + Math.PI / 2;
			double petalPhase = ((a / (2 * Math.PI / 5)) % 1 + 1) % 1; // 0..1 across one petal
			float lobe = (float) Math.sin(petalPhase * Math.PI);
			float notch = (float) Math.max(0, 0.16 - Math.abs(petalPhase - 0.5)) * 1.6f;
			float limit = 0.45f + 0.55f * (float) Math.pow(lobe, 0.6) - notch;
			float cov = Math.min(1, (limit - r) * R + 0.5f);
			if (cov <= 0) continue;
			int col = Canvas.mix(0xFFFFF1F6, 0xFFF27AA5, Canvas.smooth(1 - r * 1.1f) * 0.9f);
			if (r < 0.2f) col = Canvas.mix(0xFFFFD45A, col, r / 0.2f);
			c.blend(x, y, col, cov);
		}
		return c;
	}

	/** Radial light for the stage behind the character. */
	public static Canvas spotlight(int size, int color) {
		Canvas c = new Canvas(size, size);
		float cx = size / 2f;
		for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
			float dx = (x + 0.5f - cx) / cx, dy = (y + 0.5f - cx) / cx, d = (float) Math.sqrt(dx * dx + dy * dy);
			float a = (float) Math.pow(Math.max(0, 1 - d), 2.2);
			c.px[y * size + x] = ((int) (a * 255) << 24) | (color & 0xFFFFFF);
		}
		return c;
	}

	/** Soft contact shadow, an ellipse twice as wide as tall. */
	public static Canvas shadow(int wd) {
		int ht = wd / 3;
		Canvas c = new Canvas(wd, ht);
		for (int y = 0; y < ht; y++) for (int x = 0; x < wd; x++) {
			float dx = (x + 0.5f - wd / 2f) / (wd / 2f), dy = (y + 0.5f - ht / 2f) / (ht / 2f), d = (float) Math.sqrt(dx * dx + dy * dy);
			float a = (float) Math.pow(Math.max(0, 1 - d), 1.6) * 0.75f;
			c.px[y * wd + x] = (int) (a * 255) << 24;
		}
		return c;
	}

	// ---------------------------------------------------------------- preview (not used in game)
	public static void main(String[] args) throws Exception {
		int w = 1280, h = 720;
		long t0 = System.currentTimeMillis();
		SakuraPainter p = new SakuraPainter(w, h).paint();
		System.out.println("painted in " + (System.currentTimeMillis() - t0) + " ms");
		java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		Canvas out = new Canvas(w, h);
		for (Canvas c : new Canvas[] {p.sky, p.clouds, p.far, p.near, p.hill, p.tree})
			for (int i = 0; i < w * h; i++) out.blend(i % w, i / w, c.px[i], 1);
		Canvas sp = spotlight(300, 0xFFFFE6F0), sh = shadow(160), fl = flower(64);
		draw(out, sp, (int) (w * 0.72f) - 150, (int) (h * 0.48f) - 150);
		draw(out, sh, (int) (w * 0.72f) - 80, (int) (h * 0.83f) - 26);
		draw(out, fl, 60, 160);
		Random r = new Random(1);
		for (int i = 0; i < 40; i++) draw(out, petal(10 + r.nextInt(10), i), r.nextInt(w), r.nextInt(h));
		img.setRGB(0, 0, w, h, out.px, 0, w);
		javax.imageio.ImageIO.write(img, "png", new java.io.File(args.length > 0 ? args[0] : "sakura.png"));
	}

	private static void draw(Canvas dst, Canvas src, int ox, int oy) {
		for (int y = 0; y < src.h; y++) for (int x = 0; x < src.w; x++) dst.blend(ox + x, oy + y, src.px[y * src.w + x], 1);
	}
}
