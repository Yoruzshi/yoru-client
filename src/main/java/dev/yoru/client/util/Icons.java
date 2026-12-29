package dev.yoru.client.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small flat vector icons built from rounded shapes (anti-aliased), so the menu never shows pixel-font glyphs. s = half size in GUI px. */
public final class Icons {
	private Icons() {}

	private static void bar(GuiGraphicsExtractor g, int cx, int cy, int len, int th, double ang, int c) {
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate((float) ang);
		Render.round(g, -len / 2, -th / 2, len - len / 2, th - th / 2, th / 2, c);
		g.pose().popMatrix();
	}

	private static void ring(GuiGraphicsExtractor g, int cx, int cy, int r, int c) { Render.outline(g, cx - r, cy - r, cx + r, cy + r, r, c); }
	private static void dot(GuiGraphicsExtractor g, int cx, int cy, int r, int c) { Render.round(g, cx - r, cy - r, cx + r, cy + r, r, c); }

	public static void draw(GuiGraphicsExtractor g, String key, int cx, int cy, int s, int c) {
		int t = Math.max(2, s / 3);
		switch (key) {
			case "home" -> { bar(g, cx - s / 2, cy - s / 3, s + 1, t, -0.75, c); bar(g, cx + s / 2, cy - s / 3, s + 1, t, 0.75, c); Render.round(g, cx - s + 2, cy - 1, cx + s - 2, cy + s, 2, c); }
			case "visuals" -> { Render.outline(g, cx - s, cy - s / 2 - 1, cx + s, cy + s / 2 + 2, s / 2 + 1, c); dot(g, cx, cy + 1, Math.max(1, s / 3), c); }
			case "world" -> { ring(g, cx, cy, s, c); Render.outline(g, cx - s / 2, cy - s, cx + s / 2, cy + s, s / 2, c); g.fill(cx - s, cy, cx + s, cy + 1, c); }
			case "sky" -> { dot(g, cx - 2, cy + 1, 2, c); dot(g, cx + 1, cy - 1, 3, c); Render.round(g, cx - s, cy + 1, cx + s, cy + 4, 1, c); }
			case "cosmetics" -> { g.pose().pushMatrix(); g.pose().translate(cx, cy); g.pose().rotate((float) (Math.PI / 4)); int q = s * 7 / 10 + 1; Render.round(g, -q, -q, q, q, 2, c); g.pose().popMatrix(); }
			case "hud" -> { int q = Math.max(2, s - 1); Render.round(g, cx - s, cy - s, cx - 1, cy - 1, 2, c); Render.round(g, cx + 1, cy - s, cx + s, cy - 1, 2, Render.alpha(c, (c >>> 24) * 2 / 3)); Render.round(g, cx - s, cy + 1, cx - 1, cy + s, 2, Render.alpha(c, (c >>> 24) * 2 / 3)); Render.round(g, cx + 1, cy + 1, cx + s, cy + s, 2, c); }
			case "combat" -> { bar(g, cx, cy, s * 2 + 3, t, Math.PI / 4, c); bar(g, cx, cy, s * 2 + 3, t, -Math.PI / 4, c); }
			case "client" -> { bar(g, cx, cy, s * 2 + 2, t, 0, c); bar(g, cx, cy, s * 2 + 2, t, Math.PI / 2, c); dot(g, cx, cy, t, c); }
			case "packs" -> { Render.round(g, cx - s, cy - s, cx + s, cy - s / 3, 2, c); Render.round(g, cx - s, cy - s / 3 + 1, cx + s, cy + s / 3 + 1, 2, Render.alpha(c, (c >>> 24) * 3 / 4)); Render.round(g, cx - s, cy + s / 3 + 2, cx + s, cy + s + 1, 2, Render.alpha(c, (c >>> 24) / 2)); }
			case "skins" -> { dot(g, cx, cy - s / 2, s / 2 + 1, c); Render.round(g, cx - s, cy + 1, cx + s, cy + s + 2, s / 2 + 1, c); }
			case "hudeditor" -> { Render.outline(g, cx - s, cy - s, cx + s, cy + s, 3, c); Render.round(g, cx - s / 2, cy - s / 2, cx + 1, cy + 1, 1, c); }
			case "configs" -> { bar(g, cx, cy - s / 2 - 1, s * 2, t, 0, c); bar(g, cx - s / 4, cy, s * 2 - s / 2, t, 0, c); bar(g, cx - s / 2, cy + s / 2 + 1, s, t, 0, c); }
			case "knives" -> { bar(g, cx, cy - 1, s * 2 + 2, t, -Math.PI / 4, c); bar(g, cx - s / 2 - 1, cy + s / 2 + 1, s, t + 1, Math.PI / 4, c); }
			case "reset" -> { // open ring (clockwise arrow): arc of short bars + arrowhead at the end
				int r = Math.max(3, s);
				double a0 = Math.toRadians(-30), a1 = Math.toRadians(250);
				int n = 14;
				for (int k = 0; k <= n; k++) {
					double a = a0 + (a1 - a0) * k / n;
					bar(g, cx + (int) Math.round(r * Math.cos(a)), cy + (int) Math.round(r * Math.sin(a)), 3, Math.max(1, t - 1), a + Math.PI / 2, c);
				}
				double tx = -Math.sin(a1), ty = Math.cos(a1); // direction of travel at the end
				int hx = cx + (int) Math.round(r * Math.cos(a1) + tx * 2), hy = cy + (int) Math.round(r * Math.sin(a1) + ty * 2);
				for (int sgn = -1; sgn <= 1; sgn += 2) {
					double bx = Math.cos(Math.atan2(ty, tx) + Math.PI + sgn * 0.8), by = Math.sin(Math.atan2(ty, tx) + Math.PI + sgn * 0.8);
					bar(g, hx + (int) Math.round(bx * 2), hy + (int) Math.round(by * 2), 4, Math.max(1, t - 1), Math.atan2(by, bx), c);
				}
			}
			case "fonts" -> { bar(g, cx, cy - s / 2, s * 2, t, 0, c); bar(g, cx, cy + 1, s * 2 - 1, t, Math.PI / 2, c); }
			case "settings" -> { g.fill(cx - s, cy - s / 2, cx + s + 1, cy - s / 2 + 1, c); g.fill(cx - s, cy + s / 2, cx + s + 1, cy + s / 2 + 1, c); dot(g, cx - s / 2, cy - s / 2, 2, c); dot(g, cx + s / 2, cy + s / 2, 2, c); }
			case "search" -> { ring(g, cx - 1, cy - 1, s - 1, c); bar(g, cx + s - 2, cy + s - 2, s - 1, t, Math.PI / 4, c); }
			default -> dot(g, cx, cy, s / 2, c);
		}
	}
}
