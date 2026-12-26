package dev.yoru.client.gui;

import dev.yoru.client.util.Logo;
import dev.yoru.client.util.Render;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Hoshi's loading look: a deep-indigo night with twinkling stars and a shooting star, the logo breathing in a soft glow. Used by the boot loader and the title screen's intro. */
public final class Splash {
	private Splash() {}

	/** @param progress 0..1 bar fill, or a negative number for no bar; @param ms time since it started; @param a overall opacity 0..1 */
	public static void draw(GuiGraphicsExtractor g, int w, int h, float progress, long ms, float a) {
		if (a <= 0.01f) return;
		int al = (int) (255 * a);
		g.fillGradient(0, 0, w, h, Render.alpha(0x0B0A1F, al), Render.alpha(0x24164A, al));
		float t = ms / 1000f;
		// twinkling stars, laid out by the golden ratio so they never clump or move
		for (int i = 0; i < 70; i++) {
			float x = (i * 0.6180339f) % 1f * w, y = (i * 0.7548777f + i * i * 0.013f) % 1f * h * 0.85f;
			float tw = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(t * (0.8 + i % 5 * 0.35) + i * 1.7));
			int s = i % 9 == 0 ? 2 : 1;
			g.fill((int) x, (int) y, (int) x + s, (int) y + s, Render.alpha(i % 4 == 0 ? 0xFFD9E8 : 0xE6E0FF, (int) (210 * tw * a)));
		}
		// a shooting star every few seconds
		float cyc = (t % 3.4f) / 0.8f;
		if (cyc < 1f) {
			float hx = w * (0.95f - 0.8f * cyc), hy = h * (0.05f + 0.45f * cyc);
			for (int k = 0; k < 16; k++) {
				float f = 1 - k / 16f;
				g.fill((int) (hx + k * 3.2f), (int) (hy - k * 1.7f), (int) (hx + k * 3.2f) + 2, (int) (hy - k * 1.7f) + 2, Render.alpha(0xFFFFFF, (int) (220 * f * f * a * Math.sin(cyc * Math.PI))));
			}
		}
		int lh = Math.min(h * 2 / 5, 100), cx = w / 2, cy = h / 2 - lh / 2 + 6;
		float breathe = 1f + 0.015f * (float) Math.sin(t * 1.8);
		for (int i = 4; i >= 1; i--) Render.round(g, cx - lh * i / 2 - 20, cy - lh * i / 6 - 10, cx + lh * i / 2 + 20, cy + lh + lh * i / 6, 40 + i * 10, Render.alpha(0xB9A8FF, (int) (7 * a)));
		g.pose().pushMatrix();
		g.pose().translate(cx, cy + lh / 2f + (float) Math.sin(t * 1.3) * 2);
		g.pose().scale(breathe, breathe);
		if (Logo.hasFull()) Logo.drawFull(g, -Logo.fullWidth(lh) / 2, -lh / 2, lh);
		else g.centeredText(Minecraft.getInstance().font, "HOSHI CLIENT", 0, 0, 0xFFE6E0FF);
		g.pose().popMatrix();
		if (progress < 0) return;
		int bw = Math.min(180, w / 2), bx = (w - bw) / 2, by = cy + lh + 16;
		Render.round(g, bx, by, bx + bw, by + 4, 2, Render.alpha(0xFFFFFF, (int) (40 * a)));
		int fill = Math.max(4, (int) (bw * Math.min(1f, Math.max(0f, progress))));
		Render.round(g, bx, by, bx + fill, by + 4, 2, Render.alpha(0xCDBBFF, (int) (255 * a)));
		int hx = bx + fill; // glint on the head of the bar
		g.fill(hx - 4, by + 1, hx + 4, by + 3, Render.alpha(0xFFFFFF, (int) (170 * a)));
		g.fill(hx - 1, by - 3, hx + 1, by + 7, Render.alpha(0xFFFFFF, (int) (170 * a)));
		g.centeredText(Minecraft.getInstance().font, "Starting up", cx, by + 12, Render.alpha(0xB9B4D6, (int) (200 * a)));
	}
}
