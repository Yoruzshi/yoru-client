package dev.yoru.client.gui.bg;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import dev.yoru.client.util.Render;
import net.minecraft.client.Minecraft;

/** A plain (non-parallax) Night Sky backdrop, reused on vanilla screens we skin without rewriting (server list). */
public final class Backdrop {
	private Backdrop() {}

	public static void nightSky(GuiGraphicsExtractor g, int width, int height, Minecraft mc) {
		var win = mc.getWindow();
		float k = Math.min(1f, 1600f / Math.max(1, win.getWidth()));
		// shortcut: sizes rounded up to a multiple of 64 - odd widths were turning into vertical stripes on some GPUs; confirm on your machine.
		int pw = (Math.max(320, (int) (win.getWidth() * k)) + 63) / 64 * 64, ph = (Math.max(180, (int) (win.getHeight() * k)) + 63) / 64 * 64;
		if (BgTextures.ready("night", () -> new NightPainter(pw, ph).paint())) {
			BgTextures.draw(g, "night", "sky", 0, 0, width, height);
			BgTextures.draw(g, "night", "far", 0, 0, width, height);
			BgTextures.draw(g, "night", "near", 0, 0, width, height);
			BgTextures.draw(g, "night", "hill", 0, 0, width, height);
		} else {
			for (int y = 0; y < height; y++) g.fill(0, y, width, y + 1, Render.lerp(0xFF03050D, 0xFF2A3A68, y / (float) Math.max(1, height)));
		}
	}
}
