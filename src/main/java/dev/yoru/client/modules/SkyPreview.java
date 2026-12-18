package dev.yoru.client.modules;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;

import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureResources;

/**
 * "Live" sky preview for the Sky picker: the hovered pack's own sun, moon and clouds drift over a day/night cycle, so you
 * can see a sky before applying it (nothing is applied or reloaded until you click a tile). OptiFine-style skies show their
 * own sky image, slowly panning.
 */
public final class SkyPreview {
	private record Img(TextureResources tex, int w, int h) {}
	private record Layers(Img sun, Img moon, Img clouds, Img box) {}

	private static final Map<String, Layers> CACHE = new HashMap<>();
	private static final float DAY_MS = 30000f;

	private SkyPreview() {}

	private static Img load(byte[] bytes) {
		if (bytes == null) return null;
		try (NativeImage src = NativeImage.read(bytes)) {
			int w = src.getWidth(), h = src.getHeight(), k = Math.max(1, (Math.max(w, h) + 255) / 256); // keep previews small
			int nw = Math.max(1, w / k), nh = Math.max(1, h / k);
			NativeImage out = new NativeImage(nw, nh, false);
			for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) out.setPixel(x, y, src.getPixel(x * k, y * k));
			return new Img(TextureResources.from2dImage(() -> "yoru sky preview", out), nw, nh);
		} catch (Exception e) { return null; }
	}

	private static byte[] bytes(String pack, String rel) {
		return pack.equals("Vanilla") ? PvpPacks.readVanilla(rel) : PvpPacks.readAsset(PvpPacks.packsDir().resolve(pack), rel);
	}

	private static Layers layers(String pack) {
		return CACHE.computeIfAbsent(pack, p -> {
			String m = "assets/minecraft/textures/environment/";
			Img box = null;
			if (!p.equals("Vanilla")) box = load(PvpPacks.firstFileBytes(PvpPacks.packsDir().resolve(p), PvpPacks.OPTIFINE_SKY_DIR));
			// a pack that ships a full custom sky shows that sky; otherwise sun, moon and clouds go over a gradient
			boolean custom = box != null && bytes(p, m + "sun.png") == null;
			return new Layers(load(bytes(p, m + "sun.png")), load(bytes(p, m + "moon_phases.png")), load(bytes(p, m + "clouds.png")), custom ? box : null);
		});
	}

	private static float smooth(float a, float b, float x) { float t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

	public static void paint(GuiGraphicsExtractor g, String pack, int x1, int y1, int x2, int y2) {
		Layers l = layers(pack);
		int w = x2 - x1, h = y2 - y1;
		long now = System.currentTimeMillis();
		// three quarters of the cycle is day (sun crossing), the rest night (moon crossing), so a preview is rarely dark
		float p = (now % (long) DAY_MS) / DAY_MS, q = p < 0.75f ? p / 0.75f : -1f, nq = p >= 0.75f ? (p - 0.75f) / 0.25f : -1f;
		float s = q >= 0 ? (float) Math.sin(q * Math.PI) : -(float) Math.sin(nq * Math.PI);
		float day = smooth(0.0f, 0.25f, s), dusk = q >= 0 ? 1f - smooth(0.05f, 0.35f, s) : 0f;
		g.enableScissor(x1, y1, x2, y2);
		if (l.box() != null) {
			int off = (int) ((now / 60) % w); // slow pan: two copies side by side
			for (int k = 0; k < 2; k++) Render.tex(g, l.box().tex(), x1 - off + k * w, y1, w, h, 0, 0, l.box().w(), l.box().h(), l.box().w(), l.box().h());
		} else {
			int top = Render.lerp(0xFF060A22, 0xFF2E6FD8, day), bot = Render.lerp(0xFF161C40, 0xFF9CCBFF, day);
			bot = Render.lerp(bot, 0xFFF0905E, dusk * 0.55f);
			g.fillGradient(x1, y1, x2, y2, top, bot);
			if (l.sun() != null && q >= 0) {
				int sz = 28, sx = x1 + (int) (w * (0.08f + 0.84f * q)) - sz / 2, sy = y2 - 8 - (int) ((h - 22) * Math.max(0, s)) - sz / 2;
				Render.tex(g, l.sun().tex(), sx, sy, sz, sz, 0, 0, l.sun().w(), l.sun().h(), l.sun().w(), l.sun().h());
			}
			if (l.moon() != null && nq >= 0) {
				int sz = 24, sx = x1 + (int) (w * (0.08f + 0.84f * nq)) - sz / 2, sy = y2 - 8 - (int) ((h - 22) * Math.max(0, -s)) - sz / 2;
				int cw = l.moon().w() / 4, ch = l.moon().h() / 2;
				Render.tex(g, l.moon().tex(), sx, sy, sz, sz, 0, 0, cw, ch, l.moon().w(), l.moon().h());
			}
			if (l.clouds() != null) {
				// keep the texture's proportions: a band of cloud pattern tiled and drifting sideways
				Img c = l.clouds();
				int bandH = h * 2 / 5, ch = Math.min(c.h(), Math.max(8, c.h() / 4)), tileW = Math.max(16, bandH * c.w() / ch), off = (int) ((now / 70) % tileW);
				for (int x = x1 - off; x < x2; x += tileW) Render.tex(g, c.tex(), x, y1 + 8, tileW, bandH, 0, 0, c.w(), ch, c.w(), c.h());
			}
			if (day < 1f) g.fill(x1, y1, x2, y2, Render.alpha(0x02030C, (int) ((1f - day) * 70)));
		}
		g.disableScissor();
	}
}
