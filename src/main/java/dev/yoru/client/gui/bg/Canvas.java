package dev.yoru.client.gui.bg;

/** ARGB pixel canvas with anti-aliased painting helpers. Pure Java so scenes can be previewed outside the game. */
public final class Canvas {
	public final int w, h;
	public final int[] px;

	public Canvas(int w, int h) { this.w = w; this.h = h; this.px = new int[w * h]; }

	// ---------------------------------------------------------------- color math
	public static int argb(float a, float r, float g, float b) {
		return (clamp255(a) << 24) | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
	}

	private static int clamp255(float v) { return Math.max(0, Math.min(255, (int) (v * 255 + 0.5f))); }

	public static int mix(int c1, int c2, float t) {
		t = Math.max(0, Math.min(1, t));
		int a = (int) (((c1 >>> 24) & 255) * (1 - t) + ((c2 >>> 24) & 255) * t);
		int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
		int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
		int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
		return a << 24 | r << 16 | g << 8 | b;
	}

	/** Multi-stop gradient: stops are pairs of (position, color). */
	public static int ramp(float t, float[] pos, int[] cols) {
		if (t <= pos[0]) return cols[0];
		for (int i = 1; i < pos.length; i++) if (t <= pos[i]) return mix(cols[i - 1], cols[i], smooth((t - pos[i - 1]) / (pos[i] - pos[i - 1])));
		return cols[cols.length - 1];
	}

	public static float smooth(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

	public static int scale(int c, float m) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * m)), g = Math.min(255, (int) (((c >> 8) & 255) * m)), b = Math.min(255, (int) ((c & 255) * m));
		return (c & 0xFF000000) | r << 16 | g << 8 | b;
	}

	/** Adds light (screen-like additive, clamped). */
	public static int add(int c, int light, float k) {
		int r = Math.min(255, ((c >> 16) & 255) + (int) (((light >> 16) & 255) * k));
		int g = Math.min(255, ((c >> 8) & 255) + (int) (((light >> 8) & 255) * k));
		int b = Math.min(255, (c & 255) + (int) ((light & 255) * k));
		return (c & 0xFF000000) | r << 16 | g << 8 | b;
	}

	// ---------------------------------------------------------------- pixels
	public void set(int x, int y, int c) { if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = c; }

	public int get(int x, int y) { return px[Math.max(0, Math.min(h - 1, y)) * w + Math.max(0, Math.min(w - 1, x))]; }

	/** Source-over blend of color c with extra coverage a (0..1). */
	public void blend(int x, int y, int c, float a) {
		if (x < 0 || y < 0 || x >= w || y >= h || a <= 0) return;
		float sa = ((c >>> 24) / 255f) * Math.min(1, a);
		if (sa <= 0) return;
		int i = y * w + x, d = px[i];
		float da = (d >>> 24) / 255f, oa = sa + da * (1 - sa);
		if (oa <= 0) return;
		float r = (((c >> 16) & 255) * sa + ((d >> 16) & 255) * da * (1 - sa)) / oa;
		float g = (((c >> 8) & 255) * sa + ((d >> 8) & 255) * da * (1 - sa)) / oa;
		float b = ((c & 255) * sa + (d & 255) * da * (1 - sa)) / oa;
		px[i] = ((int) (oa * 255 + 0.5f) << 24) | ((int) r << 16) | ((int) g << 8) | (int) b;
	}

	// ---------------------------------------------------------------- shapes
	public interface Shade { int at(float nx, float ny); }

	/** Soft disc; shade gets the normalized offset (-1..1) inside the disc for lighting. */
	public void disc(float cx, float cy, float r, float soft, Shade shade) {
		int x0 = (int) (cx - r - soft - 1), x1 = (int) (cx + r + soft + 1), y0 = (int) (cy - r - soft - 1), y1 = (int) (cy + r + soft + 1);
		for (int y = Math.max(0, y0); y <= Math.min(h - 1, y1); y++) {
			for (int x = Math.max(0, x0); x <= Math.min(w - 1, x1); x++) {
				float dx = x + 0.5f - cx, dy = y + 0.5f - cy, d = (float) Math.sqrt(dx * dx + dy * dy);
				float cov = Math.max(0, Math.min(1, (r - d) / Math.max(0.6f, soft) + 0.5f));
				if (cov > 0) blend(x, y, shade.at(dx / r, dy / r), cov);
			}
		}
	}

	/** Tapered capsule from (x1,y1,r1) to (x2,y2,r2) with anti-aliased edges. */
	public void capsule(float x1, float y1, float r1, float x2, float y2, float r2, Shade shade) {
		float minX = Math.min(x1 - r1, x2 - r2) - 2, maxX = Math.max(x1 + r1, x2 + r2) + 2, minY = Math.min(y1 - r1, y2 - r2) - 2, maxY = Math.max(y1 + r1, y2 + r2) + 2;
		float dx = x2 - x1, dy = y2 - y1, len2 = dx * dx + dy * dy;
		for (int y = (int) Math.max(0, minY); y <= Math.min(h - 1, maxY); y++) {
			for (int x = (int) Math.max(0, minX); x <= Math.min(w - 1, maxX); x++) {
				float pxx = x + 0.5f - x1, pyy = y + 0.5f - y1;
				float t = len2 == 0 ? 0 : Math.max(0, Math.min(1, (pxx * dx + pyy * dy) / len2));
				float qx = pxx - dx * t, qy = pyy - dy * t, d = (float) Math.sqrt(qx * qx + qy * qy), r = r1 + (r2 - r1) * t;
				float cov = Math.max(0, Math.min(1, r - d + 0.5f));
				if (cov <= 0) continue;
				// side = -1..1 across the limb, used for round shading
				float nx = -dy, ny = dx, nl = (float) Math.sqrt(nx * nx + ny * ny);
				float side = nl == 0 ? 0 : (pxx * nx + pyy * ny) / nl / Math.max(0.5f, r);
				blend(x, y, shade.at(side, t), cov);
			}
		}
	}

	// ---------------------------------------------------------------- noise
	private static float hash(int x, int y, int seed) {
		int h = x * 374761393 + y * 668265263 + seed * 2147483647;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h ^ (h >>> 16)) & 0xFFFFFF) / (float) 0xFFFFFF;
	}

	/** Smooth value noise, optionally periodic in x (period > 0). */
	public static float noise(float x, float y, int seed, int period) {
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
		float fx = x - xi, fy = y - yi;
		int x0 = period > 0 ? Math.floorMod(xi, period) : xi, x1 = period > 0 ? Math.floorMod(xi + 1, period) : xi + 1;
		float a = hash(x0, yi, seed), b = hash(x1, yi, seed), c = hash(x0, yi + 1, seed), d = hash(x1, yi + 1, seed);
		float u = fx * fx * (3 - 2 * fx), v = fy * fy * (3 - 2 * fy);
		return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
	}

	public static float fbm(float x, float y, int octaves, int seed, int period) {
		float sum = 0, amp = 0.5f, f = 1, norm = 0;
		for (int i = 0; i < octaves; i++) {
			sum += noise(x * f, y * f, seed + i * 31, period > 0 ? period * (int) f : 0) * amp;
			norm += amp;
			amp *= 0.5f;
			f *= 2;
		}
		return sum / norm;
	}

	/** Deterministic random 0..1 for scattering details. */
	public static float rand(int i, int seed) { return hash(i, i * 7 + 3, seed); }
}
