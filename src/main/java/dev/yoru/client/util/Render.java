package dev.yoru.client.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Render {
	private Render() {}

	/** Physical pixels per GUI pixel. Rounded shapes are drawn at this finer grid so their anti-aliasing is real, not blocky. */
	private static int scale() {
		try { return Math.max(1, (int) Math.round(net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale())); } catch (Throwable t) { return 1; }
	}

	/** Filled rounded rectangle with smooth, anti-aliased corners (drawn at physical-pixel resolution). */
	public static void round(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color) {
		int s = scale();
		if (s <= 1) { roundPx(g, x1, y1, x2, y2, r, color); return; }
		r = Math.max(0, Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		roundPx(g, x1 * s, y1 * s, x2 * s, y2 * s, r * s, color);
		g.pose().popMatrix();
	}

	/** Rounded outline, 1 GUI pixel thick, with smooth corners. */
	public static void outline(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color) {
		int s = scale();
		if (s <= 1) { outlinePx(g, x1, y1, x2, y2, r, color); return; }
		r = Math.max(0, Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
		g.pose().pushMatrix();
		g.pose().scale(1f / s, 1f / s);
		// thickness of one GUI pixel = s physical pixels: ring between two filled rounded shapes would need alpha holes, so stack s thin outlines
		for (int k = 0; k < s; k += s > 2 ? 2 : 1) outlinePx(g, x1 * s + k, y1 * s + k, x2 * s - k, y2 * s - k, Math.max(0, r * s - k), color); // every other ring from GUI scale 3: half the draw calls, line still looks solid
		g.pose().popMatrix();
	}

	/** Per-radius corner shape, computed once: rows with the same inset are merged so a rounded rect costs a handful of fills instead of ~6 per row. */
	private record Fill(int i0, int i1, int full, int q) {}
	private record Ring(int j0, int j1, int i, int hit) {}
	private static final java.util.Map<Integer, Fill[]> FILLS = new java.util.concurrent.ConcurrentHashMap<>();
	private static final java.util.Map<Integer, Ring[]> RINGS = new java.util.concurrent.ConcurrentHashMap<>();

	private static Fill[] fills(int r) {
		return FILLS.computeIfAbsent(r, rr -> {
			java.util.List<Fill> out = new java.util.ArrayList<>();
			for (int i = 0; i < rr; i++) {
				// average the corner's horizontal inset over 4 sub-rows of this pixel row
				double inset = 0;
				for (int k = 0; k < 4; k++) { double dy = rr - i - 0.125 - 0.25 * k; inset += rr - Math.sqrt(Math.max(0, rr * rr - dy * dy)); }
				inset /= 4;
				int full = (int) Math.ceil(inset), q = Math.round(255 * (float) (full - inset));
				Fill last = out.isEmpty() ? null : out.get(out.size() - 1);
				if (last != null && last.full == full && last.q == q) out.set(out.size() - 1, new Fill(last.i0, i + 1, full, q));
				else out.add(new Fill(i, i + 1, full, q));
			}
			return out.toArray(new Fill[0]);
		});
	}

	private static Ring[] ring(int r) {
		return RINGS.computeIfAbsent(r, rr -> {
			java.util.List<Ring> out = new java.util.ArrayList<>();
			for (int i = 0; i < rr; i++) for (int j = 0; j < rr; j++) {
				double d = Math.hypot(rr - j - 0.5, rr - i - 0.5);
				if (d < rr - 1.8 || d > rr + 0.8) continue;
				int hit = 0;
				for (int sy = 0; sy < 3; sy++) for (int sx = 0; sx < 3; sx++) {
					double dd = Math.hypot(rr - j - (sx + 0.5) / 3, rr - i - (sy + 0.5) / 3);
					if (dd <= rr && dd > rr - 1) hit++;
				}
				if (hit == 0) continue;
				Ring last = out.isEmpty() ? null : out.get(out.size() - 1);
				if (last != null && last.i == i && last.j1 == j && last.hit == hit) out.set(out.size() - 1, new Ring(last.j0, j + 1, i, hit));
				else out.add(new Ring(j, j + 1, i, hit));
			}
			return out.toArray(new Ring[0]);
		});
	}

	/** Filled rounded rectangle: strips plus anti-aliased corners (edge pixels get partial alpha so circles read as circles). */
	private static void roundPx(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color) {
		r = Math.max(0, Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
		g.fill(x1, y1 + r, x2, y2 - r, color);
		int a0 = color >>> 24;
		for (Fill f : fills(r)) {
			g.fill(x1 + f.full, y1 + f.i0, x2 - f.full, y1 + f.i1, color);
			g.fill(x1 + f.full, y2 - f.i1, x2 - f.full, y2 - f.i0, color);
			int edge = Math.min(255, a0 * f.q / 255);
			if (edge > 0 && f.full > 0) {
				int ec = (edge << 24) | (color & 0xFFFFFF);
				g.fill(x1 + f.full - 1, y1 + f.i0, x1 + f.full, y1 + f.i1, ec);
				g.fill(x2 - f.full, y1 + f.i0, x2 - f.full + 1, y1 + f.i1, ec);
				g.fill(x1 + f.full - 1, y2 - f.i1, x1 + f.full, y2 - f.i0, ec);
				g.fill(x2 - f.full, y2 - f.i1, x2 - f.full + 1, y2 - f.i0, ec);
			}
		}
	}

	/** 1px rounded outline. */
	private static void outlinePx(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color) {
		r = Math.max(0, Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
		g.fill(x1 + r, y1, x2 - r, y1 + 1, color);
		g.fill(x1 + r, y2 - 1, x2 - r, y2, color);
		g.fill(x1, y1 + r, x1 + 1, y2 - r, color);
		g.fill(x2 - 1, y1 + r, x2, y2 - r, color);
		int a0 = color >>> 24;
		for (Ring p : ring(r)) {
			int c = ((a0 * p.hit / 9) << 24) | (color & 0xFFFFFF);
			g.fill(x1 + p.j0, y1 + p.i, x1 + p.j1, y1 + p.i + 1, c);
			g.fill(x2 - p.j1, y1 + p.i, x2 - p.j0, y1 + p.i + 1, c);
			g.fill(x1 + p.j0, y2 - p.i - 1, x1 + p.j1, y2 - p.i, c);
			g.fill(x2 - p.j1, y2 - p.i - 1, x2 - p.j0, y2 - p.i, c);
		}
	}

	/** Draws a texel rectangle of one of our own uploaded textures into (x, y, w, h). The GpuTextureView blit wants corner coordinates and 0..1 UVs. */
	public static void tex(GuiGraphicsExtractor g, net.minecraft.client.renderer.texture.TextureResources t, int x, int y, int w, int h, int u, int v, int uw, int vh, int tw, int th) {
		g.blit(t.textureView(), t.sampler(), x, y, x + w, y + h, u / (float) tw, (u + uw) / (float) tw, v / (float) th, (v + vh) / (float) th);
	}

	public static int alpha(int color, int a) { return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF); }

	public static int lerp(int c1, int c2, float t) {
		int a = (int) (((c1 >>> 24) & 255) * (1 - t) + ((c2 >>> 24) & 255) * t);
		int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
		int gg = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
		int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
		return a << 24 | r << 16 | gg << 8 | b;
	}

	public static boolean hover(double mx, double my, int x1, int y1, int x2, int y2) {
		return mx >= x1 && mx < x2 && my >= y1 && my < y2;
	}
}
