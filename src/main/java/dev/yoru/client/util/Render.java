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
		for (int k = 0; k < s; k++) outlinePx(g, x1 * s + k, y1 * s + k, x2 * s - k, y2 * s - k, Math.max(0, r * s - k), color);
		g.pose().popMatrix();
	}

	/** Filled rounded rectangle: strips plus anti-aliased corners (edge pixels get partial alpha so circles read as circles). */
	private static void roundPx(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color) {
		r = Math.max(0, Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
		g.fill(x1, y1 + r, x2, y2 - r, color);
		int a0 = color >>> 24;
		for (int i = 0; i < r; i++) {
			// average the corner's horizontal inset over 4 sub-rows of this pixel row
			double inset = 0;
			for (int k = 0; k < 4; k++) { double dy = r - i - 0.125 - 0.25 * k; inset += r - Math.sqrt(Math.max(0, r * r - dy * dy)); }
			inset /= 4;
			int full = (int) Math.ceil(inset);
			int edge = Math.min(255, Math.round(a0 * (float) (full - inset)));
			g.fill(x1 + full, y1 + i, x2 - full, y1 + i + 1, color);
			g.fill(x1 + full, y2 - i - 1, x2 - full, y2 - i, color);
			if (edge > 0 && full > 0) {
				int ec = (edge << 24) | (color & 0xFFFFFF);
				g.fill(x1 + full - 1, y1 + i, x1 + full, y1 + i + 1, ec);
				g.fill(x2 - full, y1 + i, x2 - full + 1, y1 + i + 1, ec);
				g.fill(x1 + full - 1, y2 - i - 1, x1 + full, y2 - i, ec);
				g.fill(x2 - full, y2 - i - 1, x2 - full + 1, y2 - i, ec);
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
		// anti-aliased corner ring: coverage of each pixel between radius r-1 and r (3x3 samples)
		for (int i = 0; i < r; i++) for (int j = 0; j < r; j++) {
			double d = Math.hypot(r - j - 0.5, r - i - 0.5);
			if (d < r - 1.8 || d > r + 0.8) continue;
			int hit = 0;
			for (int sy = 0; sy < 3; sy++) for (int sx = 0; sx < 3; sx++) {
				double dd = Math.hypot(r - j - (sx + 0.5) / 3, r - i - (sy + 0.5) / 3);
				if (dd <= r && dd > r - 1) hit++;
			}
			if (hit == 0) continue;
			int c = ((a0 * hit / 9) << 24) | (color & 0xFFFFFF);
			g.fill(x1 + j, y1 + i, x1 + j + 1, y1 + i + 1, c);
			g.fill(x2 - j - 1, y1 + i, x2 - j, y1 + i + 1, c);
			g.fill(x1 + j, y2 - i - 1, x1 + j + 1, y2 - i, c);
			g.fill(x2 - j - 1, y2 - i - 1, x2 - j, y2 - i, c);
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
