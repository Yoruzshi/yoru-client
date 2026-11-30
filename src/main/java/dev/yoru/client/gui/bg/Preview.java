package dev.yoru.client.gui.bg;

import java.util.Map;

/** Dev helper: flattens painted layers into a PNG (never used in game). */
final class Preview {
	static void save(Map<String, Canvas> layers, String[] order, String file) throws Exception {
		Canvas first = layers.get(order[0]), out = new Canvas(first.w, first.h);
		for (String n : order) { Canvas c = layers.get(n); for (int i = 0; i < c.px.length; i++) out.blend(i % c.w, i / c.w, c.px[i], 1); }
		var img = new java.awt.image.BufferedImage(out.w, out.h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, out.w, out.h, out.px, 0, out.w);
		javax.imageio.ImageIO.write(img, "png", new java.io.File(file));
	}
}
