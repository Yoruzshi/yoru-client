package dev.yoru.client.gui.bg;

import java.util.Map;
import java.util.Random;

/** Aurora, Ocean Moon and Mist scenes. Animated layers (aurora, glitter, fog) are tileable in x so they can scroll. */
public final class ScenePainters {
	private ScenePainters() {}

	// ---------------------------------------------------------------- Aurora over a frozen lake
	public static Map<String, Canvas> aurora(int w, int h) {
		NightPainter n = new NightPainter(w, h);
		Canvas sky = new Canvas(w, h);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			float v = y / (float) h;
			int col = Canvas.mix(0xFF02060F, 0xFF0B2032, Canvas.smooth(v / 0.7f));
			float sr = Canvas.rand(x * 7919 + y * 31, 6);
			if (sr > 0.998f && v < 0.68f) col = Canvas.add(col, 0xFFE8F0FF, (sr - 0.998f) / 0.002f);
			sky.px[y * w + x] = Canvas.scale(col, 1 + (Canvas.rand(x + y * w, 9) - 0.5f) * 0.02f);
		}
		// curtains: vertical rays hanging from a wavy lower edge, green at the bottom fading to violet at the top
		Canvas aur = new Canvas(w, h);
		for (int x = 0; x < w; x++) {
			float u = x / (float) w;
			float edge = 0.33f + 0.08f * (Canvas.fbm(u * 3, 1, 4, 5, 3) - 0.5f) * 2 + 0.05f * (float) Math.sin(u * Math.PI * 4);
			float rays = 0.45f + 0.55f * Canvas.fbm(u * 60, 2, 3, 9, 60);
			float strength = Canvas.fbm(u * 4, 7, 3, 11, 4);
			for (int y = 0; y < (int) (h * 0.68f); y++) {
				float v = y / (float) h, d = edge - v;
				if (d < -0.02f) continue;
				float a = d < 0 ? (1 + d / 0.02f) : (float) Math.exp(-d / 0.16f);
				a *= rays * Canvas.smooth((strength - 0.25f) / 0.4f);
				int col = Canvas.ramp(Math.max(0, d) / 0.3f, new float[] {0, 0.25f, 0.7f, 1}, new int[] {0xFF8BFFC4, 0xFF39F2A0, 0xFF2A9FB0, 0xFF8A4FD0});
				aur.blend(x, y, col, Math.min(1, a) * 0.85f);
			}
		}
		Canvas far = n.ridge(0.72f, 0.06f, 41, 0xFF0A1622, 0.3f, true, 0xFF10303A, 0xFF2E6A5E);
		// frozen lake: reflections are drawn by the game, this layer is the icy surface and shore
		Canvas lake = new Canvas(w, h);
		for (int y = (int) (h * 0.7f); y < h; y++) for (int x = 0; x < w; x++) {
			float v = (y - h * 0.7f) / (h * 0.3f);
			float crack = Math.abs(Canvas.fbm(x * 0.01f, y * 0.04f, 4, 3, 0) - 0.5f) < 0.004f ? 0.15f : 0;
			int col = Canvas.mix(0xFF0F2A33, 0xFF07131A, v);
			col = Canvas.add(col, 0xFF7FD6C8, crack * (1 - v));
			lake.blend(x, y, col, 0.55f + v * 0.4f);
		}
		Canvas shore = n.ridge(0.93f, 0.03f, 57, 0xFF03080C, 0f, true, 0xFF03080C, 0xFF1A3A36);
		return Map.of("sky", sky, "aurora", aur, "far", far, "lake", lake, "shore", shore);
	}

	// ---------------------------------------------------------------- moon over the ocean
	public static final float OMX = 0.62f, OMY = 0.3f, SEA = 0.66f;

	public static Map<String, Canvas> ocean(int w, int h) {
		Canvas sky = new Canvas(w, h);
		float mx = OMX * w, my = OMY * h, mr = h * 0.045f;
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			float v = y / (float) h;
			int col = Canvas.ramp(v, new float[] {0, 0.5f, SEA}, new int[] {0xFF040818, 0xFF13224A, 0xFF34477A});
			float dx = (x - mx) / h, dy = (y - my) / h, d = (float) Math.sqrt(dx * dx + dy * dy);
			col = Canvas.add(col, 0xFFB8C8F0, (float) (Math.exp(-d / 0.04) * 0.45 + Math.exp(-d / 0.3) * 0.18));
			float sr = Canvas.rand(x * 7919 + y * 31, 7);
			if (sr > 0.9982f && v < 0.55f) col = Canvas.add(col, 0xFFFFFFFF, (sr - 0.9982f) / 0.0018f * (1 - v));
			if (v >= SEA) { // sea: darker, ripples catch the sky
				float k = (v - SEA) / (1 - SEA);
				col = Canvas.mix(0xFF1B2A52, 0xFF050914, k);
				float rip = Canvas.fbm(x * 0.02f / (0.2f + k), y * 0.35f, 4, 2, 0);
				col = Canvas.add(col, 0xFF3A5490, Math.max(0, rip - 0.5f) * 0.6f * (1 - k));
			}
			sky.px[y * w + x] = Canvas.scale(col, 1 + (Canvas.rand(x + y * w, 9) - 0.5f) * 0.02f);
		}
		// soft clouds lit by the moon
		for (int y = (int) (h * 0.1f); y < (int) (h * 0.55f); y++) for (int x = 0; x < w; x++) {
			float u = x / (float) w, v = y / (float) h;
			float c = Canvas.fbm(u * 5, v * 12, 5, 21, 0);
			float dens = Canvas.smooth((c - 0.58f) / 0.2f) * Canvas.smooth((0.55f - v) / 0.2f);
			if (dens <= 0.01f) continue;
			float dx = (x - mx) / h, dy = (y - my) / h;
			float lit = (float) Math.exp(-Math.sqrt(dx * dx + dy * dy) / 0.25);
			sky.blend(x, y, Canvas.mix(0xFF1E2A50, 0xFFC9D4F2, lit * 0.8f + (c - 0.58f)), dens * 0.8f);
		}
		sky.disc(mx, my, mr, 1.2f, (nx, ny) -> {
			float maria = Canvas.fbm(nx * 2.2f + 9, ny * 2.2f + 9, 4, 12, 0);
			return Canvas.scale(Canvas.mix(0xFFF6F4EA, 0xFFB0B2BC, Canvas.smooth((maria - 0.45f) / 0.2f) * 0.5f), 1 - (nx * nx + ny * ny) * 0.12f);
		});
		// distant island and a lighthouse-free cliff on the left
		NightPainter n = new NightPainter(w, h);
		Canvas island = new Canvas(w, h);
		for (int x = 0; x < w; x++) {
			float u = x / (float) w;
			float bump = (float) Math.exp(-Math.pow((u - 0.18f) / 0.12f, 2)) * 0.07f + (float) Math.exp(-Math.pow((u - 0.9f) / 0.06f, 2)) * 0.03f;
			if (bump < 0.002f) continue;
			int top = (int) (h * (SEA - bump * (0.8f + 0.4f * Canvas.fbm(u * 20, 3, 3, 4, 0))));
			for (int y = top; y < (int) (h * SEA) + 1; y++) island.blend(x, y, 0xFF0A1024, Math.min(1, y - top + 0.5f));
		}
		Canvas glitter = new Canvas(w, h / 3); // moon path, tileable in x, scrolled by the game for shimmer
		Random r = new Random(5);
		for (int i = 0; i < w; i++) {
			float k = r.nextFloat();
			float y = k * glitter.h, spread = (0.02f + k * 0.12f) * w;
			float x = (float) (r.nextGaussian() * spread * 0.5f) + w / 2f;
			float len = (2 + k * 9) * h / 720f, a = 0.35f + r.nextFloat() * 0.65f;
			int gc = ((int) (a * (90 + 110 * (1 - k))) << 24) | 0xE8EEFF; // brighter near the horizon, fading towards the viewer
			glitter.capsule(x - len, y, 0.35f + k * 0.35f, x + len, y, 0.35f + k * 0.35f, (s, t) -> gc);
		}
		Canvas cliff = n.ridge(0.95f, 0.05f, 63, 0xFF03050C, 0f, false, 0xFF03050C, 0xFF2A3A68);
		return Map.of("sky", sky, "island", island, "glitter", glitter, "cliff", cliff);
	}

	// ---------------------------------------------------------------- Mist: foggy morning in the pines
	public static Map<String, Canvas> mist(int w, int h) {
		NightPainter n = new NightPainter(w, h);
		Canvas sky = new Canvas(w, h);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			float v = y / (float) h, dx = (x / (float) w - 0.7f) * w / h, dy = v - 0.25f;
			int col = Canvas.mix(0xFF6E7681, 0xFFB7BEC6, Canvas.smooth(v / 0.75f));
			col = Canvas.add(col, 0xFFFFF4E0, (float) Math.exp(-Math.sqrt(dx * dx + dy * dy) / 0.3) * 0.25f);
			sky.px[y * w + x] = Canvas.scale(col, 1 + (Canvas.rand(x + y * w, 9) - 0.5f) * 0.015f);
		}
		Canvas l1 = n.ridge(0.55f, 0.12f, 71, 0xFF8C949E, 0.6f, true, 0xFFB7BEC6, 0xFF9AA2AC);
		Canvas l2 = n.ridge(0.68f, 0.1f, 73, 0xFF5F6773, 0.55f, true, 0xFFA9B0B9, 0xFF6E7681);
		Canvas l3 = n.ridge(0.82f, 0.08f, 79, 0xFF333A44, 0.4f, true, 0xFF8E959E, 0xFF3E4652);
		Canvas l4 = n.ridge(0.95f, 0.05f, 83, 0xFF171B22, 0.1f, true, 0xFF4A515B, 0xFF1E232B);
		Canvas fog = new Canvas(w, h); // tileable drifting fog banks
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			float u = x / (float) w, v = y / (float) h;
			float f = Canvas.fbm(u * 4, v * 6, 5, 91, 4);
			float band = (float) (Math.exp(-Math.pow((v - 0.62f) / 0.08f, 2)) + Math.exp(-Math.pow((v - 0.8f) / 0.06f, 2)) * 0.8f);
			fog.blend(x, y, 0xFFD4D9DE, Canvas.smooth((f - 0.4f) / 0.3f) * band * 0.75f);
		}
		return Map.of("sky", sky, "l1", l1, "l2", l2, "l3", l3, "l4", l4, "fog", fog);
	}

	public static void main(String[] a) throws Exception {
		Preview.save(aurora(1280, 720), new String[] {"sky", "aurora", "far", "lake", "shore"}, a[0] + "/aurora.png");
		Preview.save(ocean(1280, 720), new String[] {"sky", "island", "cliff"}, a[0] + "/ocean.png");
		Preview.save(mist(1280, 720), new String[] {"sky", "l1", "l2", "fog", "l3", "l4"}, a[0] + "/mist.png");
	}
}
