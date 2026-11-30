package dev.yoru.client.gui.bg;

import java.util.Random;

/** Paints HD capes in the vanilla cape layout (64x32 units, here 8 px per unit). Pure Java. */
public final class CapePainter {
	public static final String[] NAMES = {"Yoru", "Sakura", "Aurora", "Ember", "Galaxy", "Ocean", "Frost"};
	static final int S = 8;

	private CapePainter() {}

	public static Canvas paint(int design) {
		Canvas c = new Canvas(64 * S, 32 * S);
		int[] pal = PALETTES[design];
		// outer face (seen from behind): the artwork
		face(c, 1, 1, design);
		// inner face, sides, top and bottom: the lining color with a soft gradient
		fillUnits(c, 12, 1, 10, 16, (u, v) -> Canvas.mix(pal[1], pal[0], v * 0.6f));
		fillUnits(c, 0, 1, 1, 16, (u, v) -> pal[2]);
		fillUnits(c, 11, 1, 1, 16, (u, v) -> pal[2]);
		fillUnits(c, 1, 0, 10, 1, (u, v) -> pal[2]);
		fillUnits(c, 11, 0, 10, 1, (u, v) -> pal[2]);
		// elytra wings use the area right of the cape
		fillUnits(c, 22, 0, 24, 22, (u, v) -> Canvas.scale(base(design, (u * 2.4f) % 1, v, (int) (u * 999), (int) (v * 999)), 0.9f) | 0xFF000000);
		return c;
	}

	// {lining dark, lining light, trim}
	private static final int[][] PALETTES = {
			{0xFF0B0A1C, 0xFF24204A, 0xFFE8C77A}, {0xFF5A1E3C, 0xFFB24A78, 0xFFFFE4EE}, {0xFF03121A, 0xFF0D3A3A, 0xFF7FFFC4},
			{0xFF1A0705, 0xFF4A1408, 0xFFFFB347}, {0xFF0A0418, 0xFF2A0F4A, 0xFFC9A8FF}, {0xFF04122A, 0xFF0F3566, 0xFFBDE6FF},
			{0xFF16304A, 0xFF4A7EA8, 0xFFFFFFFF}};

	private static void fillUnits(Canvas c, int ux, int uy, int uw, int uh, Canvas.Shade sh) {
		for (int y = 0; y < uh * S; y++) for (int x = 0; x < uw * S; x++)
			c.px[(uy * S + y) * c.w + ux * S + x] = sh.at((x + 0.5f) / (uw * S), (y + 0.5f) / (uh * S));
	}

	private static void face(Canvas c, int ux, int uy, int design) {
		int fw = 10 * S, fh = 16 * S, ox = ux * S, oy = uy * S;
		Canvas f = new Canvas(fw, fh);
		Random r = new Random(design * 31 + 7);
		for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
			float u = (x + 0.5f) / fw, v = (y + 0.5f) / fh;
			f.px[y * fw + x] = base(design, u, v, x, y);
		}
		switch (design) {
			case 0 -> { // Yoru: crescent moon and drifting petals over the night
				f.disc(fw * 0.62f, fh * 0.26f, fw * 0.17f, 1, (a, b) -> 0xFFFFF4D6);
				f.disc(fw * 0.69f, fh * 0.23f, fw * 0.15f, 1, (a, b) -> 0xFF15123A);
				for (int i = 0; i < 9; i++) petal(f, r.nextFloat() * fw, fh * (0.45f + r.nextFloat() * 0.5f), 2.5f + r.nextFloat() * 2, r);
			}
			case 1 -> { // Sakura: a branch across the cape with blossoms
				f.capsule(-4, fh * 0.2f, 3, fw * 0.55f, fh * 0.42f, 1.6f, (s, t) -> Canvas.mix(0xFF3A1A26, 0xFF6A3A48, 0.5f - s * 0.5f));
				f.capsule(fw * 0.4f, fh * 0.38f, 1.6f, fw * 0.9f, fh * 0.3f, 0.8f, (s, t) -> 0xFF4A2432);
				for (int i = 0; i < 14; i++) {
					float t = r.nextFloat();
					flower(f, fw * (0.05f + t * 0.85f) + (r.nextFloat() - 0.5f) * 10, fh * (0.24f + t * 0.14f) + (r.nextFloat() - 0.5f) * 14, 5 + r.nextFloat() * 3);
				}
				for (int i = 0; i < 7; i++) petal(f, r.nextFloat() * fw, fh * (0.5f + r.nextFloat() * 0.45f), 2.5f, r);
			}
			case 3 -> { // Ember: rising sparks
				for (int i = 0; i < 26; i++) f.disc(r.nextFloat() * fw, fh * (0.2f + r.nextFloat() * 0.6f), 0.6f + r.nextFloat(), 0.8f, (a, b) -> 0xFFFFE08A);
			}
			case 4 -> {
				for (int i = 0; i < 40; i++) f.disc(r.nextFloat() * fw, r.nextFloat() * fh, 0.4f + r.nextFloat() * 0.8f, 0.6f, (a, b) -> 0xFFFFFFFF);
			}
			case 6 -> { // Frost: snowflakes
				for (int i = 0; i < 6; i++) snowflake(f, r.nextFloat() * fw, r.nextFloat() * fh, 5 + r.nextFloat() * 6);
			}
			default -> {}
		}
		// trim along the edges and a darker fold shading at the sides
		int trim = PALETTES[design][2];
		for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
			float u = (x + 0.5f) / fw;
			int col = Canvas.scale(f.px[y * fw + x], 0.82f + 0.18f * (float) Math.sin(u * Math.PI));
			boolean edge = x < 3 || x >= fw - 3 || y >= fh - 3;
			if (edge) col = Canvas.mix(col, trim, 0.85f);
			c.px[(oy + y) * c.w + ox + x] = col | 0xFF000000;
		}
	}

	private static int base(int design, float u, float v, int x, int y) {
		switch (design) {
			case 0: {
				int col = Canvas.mix(0xFF15123A, 0xFF4A2A6A, v);
				if (Canvas.rand(x * 131 + y, 3) > 0.985f && v < 0.6f) col = 0xFFFFFFFF;
				return col;
			}
			case 1: return Canvas.mix(0xFFFFD6E3, 0xFFE07FA3, v * 0.9f);
			case 2: {
				int col = Canvas.mix(0xFF020A14, 0xFF0B2032, v);
				float rays = 0.4f + 0.6f * Canvas.fbm(u * 18, 1, 3, 5, 0);
				float edge = 0.55f + 0.12f * (float) Math.sin(u * 7);
				float a = v < edge ? (float) Math.exp(-(edge - v) / 0.25f) * rays : Math.max(0, 1 - (v - edge) / 0.05f) * rays;
				return Canvas.add(col, Canvas.ramp(Math.max(0, edge - v) / 0.4f, new float[] {0, 0.4f, 1}, new int[] {0xFF8BFFC4, 0xFF39F2A0, 0xFF8A4FD0}), a);
			}
			case 3: {
				float n = Canvas.fbm(u * 4, v * 3 - 0.5f, 5, 9, 0);
				float heat = Canvas.smooth((v - 0.25f) / 0.75f + (n - 0.5f) * 0.9f);
				return Canvas.ramp(heat, new float[] {0, 0.35f, 0.6f, 0.85f, 1}, new int[] {0xFF120402, 0xFF5A1206, 0xFFD8400E, 0xFFFF9A2A, 0xFFFFE6A0});
			}
			case 4: {
				float n = Canvas.fbm(u * 3, v * 3, 5, 21, 0), m = Canvas.fbm(u * 5 + 3, v * 5, 4, 22, 0);
				int col = Canvas.mix(0xFF0A0418, 0xFF5A1E8A, Canvas.smooth((n - 0.4f) / 0.35f));
				return Canvas.add(col, 0xFFFF6FB0, Canvas.smooth((m - 0.55f) / 0.25f) * 0.5f);
			}
			case 5: {
				float wave = (float) Math.sin(u * 9 + Math.sin(v * 14) * 1.5 + v * 22);
				int col = Canvas.mix(0xFF2E8BC9, 0xFF06204A, v);
				return Canvas.add(col, 0xFFBDE6FF, Math.max(0, wave - 0.75f) * 1.2f * (1 - v * 0.6f));
			}
			default: {
				float n = Canvas.fbm(u * 6, v * 6, 4, 33, 0);
				return Canvas.mix(0xFFDFF3FF, 0xFF6FA6D0, v * 0.7f + (n - 0.5f) * 0.4f);
			}
		}
	}

	private static void petal(Canvas f, float x, float y, float s, Random r) {
		float a = r.nextFloat() * 6.28f, dx = (float) Math.cos(a) * s, dy = (float) Math.sin(a) * s;
		f.capsule(x - dx, y - dy, s * 0.35f, x + dx, y + dy, s * 0.6f, (q, t) -> Canvas.mix(0xFFFFE3EC, 0xFFF08FB0, t));
	}

	private static void flower(Canvas f, float cx, float cy, float r) {
		for (int k = 0; k < 5; k++) {
			double a = k * Math.PI * 2 / 5;
			f.disc(cx + (float) Math.cos(a) * r * 0.55f, cy + (float) Math.sin(a) * r * 0.55f, r * 0.5f, 0.8f, (nx, ny) -> Canvas.mix(0xFFFFF1F6, 0xFFE0558A, 0.35f + 0.5f * (nx * nx + ny * ny)));
		}
		f.disc(cx, cy, r * 0.22f, 0.6f, (a, b) -> 0xFFFFD45A);
	}

	private static void snowflake(Canvas f, float cx, float cy, float r) {
		for (int k = 0; k < 6; k++) {
			double a = k * Math.PI / 3;
			float ex = cx + (float) Math.cos(a) * r, ey = cy + (float) Math.sin(a) * r;
			f.capsule(cx, cy, 0.7f, ex, ey, 0.5f, (s, t) -> 0xFFFFFFFF);
			float mx = cx + (float) Math.cos(a) * r * 0.6f, my = cy + (float) Math.sin(a) * r * 0.6f;
			for (int sgn = -1; sgn <= 1; sgn += 2) {
				double b = a + sgn * 0.7;
				f.capsule(mx, my, 0.5f, mx + (float) Math.cos(b) * r * 0.3f, my + (float) Math.sin(b) * r * 0.3f, 0.4f, (s, t) -> 0xFFFFFFFF);
			}
		}
	}

	public static void main(String[] a) throws Exception {
		// contact sheet of every outer face, scaled 3x
		int fw = 10 * S, fh = 16 * S, n = NAMES.length;
		Canvas sheet = new Canvas(n * (fw + 8), fh);
		for (int i = 0; i < n; i++) {
			Canvas c = paint(i);
			for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) sheet.px[y * sheet.w + i * (fw + 8) + x] = c.px[(S + y) * c.w + S + x];
		}
		Preview.save(java.util.Map.of("s", sheet), new String[] {"s"}, a[0]);
	}
}
