package dev.yoru.client.modules;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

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
	/** box = the pack's own OptiFine sky (bottom row of its 3x2 cube image, a 3-face horizon strip), filled in once the background load finishes. */
	private static final class Layers {
		final Img sun, moon, clouds;
		Img box;
		boolean loading;
		Layers(Img sun, Img moon, Img clouds) { this.sun = sun; this.moon = moon; this.clouds = clouds; }
	}

	private static final Map<String, Layers> CACHE = new HashMap<>();
	private static final float DAY_MS = 30000f;

	private SkyPreview() {}

	private static Img load(byte[] bytes, int cap) {
		if (bytes == null) return null;
		try (NativeImage src = NativeImage.read(bytes)) {
			int w = src.getWidth(), h = src.getHeight(), k = Math.max(1, (Math.max(w, h) + cap - 1) / cap); // keep previews small
			int nw = Math.max(1, w / k), nh = Math.max(1, h / k);
			NativeImage out = new NativeImage(nw, nh, false);
			for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) out.setPixel(x, y, src.getPixel(x * k, y * k));
			return new Img(TextureResources.from2dImage(() -> "yoru sky preview", out), nw, nh);
		} catch (Exception e) { return null; }
	}

	private static byte[] bytes(String pack, String rel) {
		return pack.equals("Vanilla") ? PvpPacks.readVanilla(rel) : PvpPacks.readAsset(PvpPacks.packsDir().resolve(pack), rel);
	}

	private static final Map<String, byte[]> READY = new ConcurrentHashMap<>();
	private static final Set<String> STARTED = ConcurrentHashMap.newKeySet();

	/** Builds the disk-cached strips of every full-custom sky in the background at startup, so the live preview is already there when the menu opens. */
	public static void preload(String[] packs) {
		Thread t = new Thread(() -> {
			for (String p : packs) {
				if (p.equals("Vanilla") || STARTED.contains(p)) continue;
				try { if (bytes(p, "assets/minecraft/textures/environment/sun.png") == null) loadBoxAsync(p); } catch (Throwable ignored) {}
			}
		}, "yoru-sky-preload");
		t.setDaemon(true);
		t.start();
	}

	/** Packs ship their sky as a huge image (some are 9600x6400), so decode it off the render thread, sub-sampled, and hand back a small PNG. */
	private static void loadBoxAsync(String pack) {
		if (!STARTED.add(pack)) return;
		Thread t = new Thread(() -> {
			byte[] out = new byte[0];
			try {
				// decoding a 9600x6400 PNG takes seconds, so the small strip is kept on disk and only rebuilt when the pack file changes
				java.nio.file.Path cache = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("yoru/skycache/" + pack + ".png");
				java.nio.file.Path zip = PvpPacks.packsDir().resolve(pack);
				if (java.nio.file.Files.isRegularFile(cache) && java.nio.file.Files.getLastModifiedTime(cache).compareTo(java.nio.file.Files.getLastModifiedTime(zip)) > 0) out = java.nio.file.Files.readAllBytes(cache);
				else {
					byte[] src = PvpPacks.firstFileBytes(zip, PvpPacks.OPTIFINE_SKY_DIR);
					if (src != null) {
						out = strip(src);
						if (out.length > 0) { java.nio.file.Files.createDirectories(cache.getParent()); java.nio.file.Files.write(cache, out); }
					}
				}
			} catch (Throwable ignored) { }
			READY.put(pack, out);
		}, "yoru-sky-preview");
		t.setDaemon(true);
		t.start();
	}

	private static byte[] strip(byte[] src) throws Exception {
		var in = javax.imageio.ImageIO.createImageInputStream(new ByteArrayInputStream(src));
		var readers = javax.imageio.ImageIO.getImageReadersByFormatName("png");
		if (!readers.hasNext()) return new byte[0];
		var r = readers.next();
		try {
			r.setInput(in, true, true);
			int w = r.getWidth(0), h = r.getHeight(0), k = Math.max(1, w / 1536);
			var par = r.getDefaultReadParam();
			if (Math.abs(h * 3 - w * 2) <= w / 40) par.setSourceRegion(new java.awt.Rectangle(0, h / 2, w, h - h / 2)); // 3x2 cube: the bottom row is the three side faces
			par.setSourceSubsampling(k, k, 0, 0);
			var img = r.read(0, par);
			var bo = new ByteArrayOutputStream();
			javax.imageio.ImageIO.write(img, "png", bo);
			return bo.toByteArray();
		} finally { r.dispose(); in.close(); }
	}

	private static Layers layers(String pack) {
		Layers l = CACHE.computeIfAbsent(pack, p -> {
			String m = "assets/minecraft/textures/environment/";
			Layers n = new Layers(load(bytes(p, m + "sun.png"), 256), load(bytes(p, m + "moon_phases.png"), 256), load(bytes(p, m + "clouds.png"), 256));
			// a pack with no sun of its own is a full custom (OptiFine) sky: show that sky instead
			if (!p.equals("Vanilla") && n.sun == null) { n.loading = true; loadBoxAsync(p); }
			return n;
		});
		if (l.loading) {
			byte[] b = READY.remove(pack);
			if (b != null) { l.loading = false; if (b.length > 0) l.box = load(b, 1024); }
		}
		return l;
	}

	private static float smooth(float a, float b, float x) { float t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

	/** Returns true while the pack's sky image is still loading. */
	public static boolean paint(GuiGraphicsExtractor g, String pack, int x1, int y1, int x2, int y2) {
		Layers l = layers(pack);
		int w = x2 - x1, h = y2 - y1;
		long now = 10000L; // frozen frame (midday, strip centred): a still preview, not an animation
		// three quarters of the cycle is day (sun crossing), the rest night (moon crossing), so a preview is rarely dark
		float p = (now % (long) DAY_MS) / DAY_MS, q = p < 0.75f ? p / 0.75f : -1f, nq = p >= 0.75f ? (p - 0.75f) / 0.25f : -1f;
		float s = q >= 0 ? (float) Math.sin(q * Math.PI) : -(float) Math.sin(nq * Math.PI);
		float day = smooth(0.0f, 0.25f, s), dusk = q >= 0 ? 1f - smooth(0.05f, 0.35f, s) : 0f;
		g.enableScissor(x1, y1, x2, y2);
		if (l.box != null) {
			// pan slowly across the pack's horizon strip (back and forth, the strip does not tile)
			Img b = l.box;
			int dw = Math.max(w * 5 / 4, h * b.w() / b.h()), dh = dw * b.h() / b.w();
			if (dh < h) { dh = h; dw = h * b.w() / b.h(); }
			float ph = (now % 40000L) / 40000f, pp = ph < 0.5f ? ph * 2 : 2 - ph * 2;
			Render.tex(g, b.tex(), x1 - (int) ((dw - w) * pp), y1 - (int) ((dh - h) * 0.55f), dw, dh, 0, 0, b.w(), b.h(), b.w(), b.h());
		} else {
			int top = Render.lerp(0xFF060A22, 0xFF2E6FD8, day), bot = Render.lerp(0xFF161C40, 0xFF9CCBFF, day);
			bot = Render.lerp(bot, 0xFFF0905E, dusk * 0.55f);
			g.fillGradient(x1, y1, x2, y2, top, bot);
			if (l.sun != null && q >= 0) {
				int sz = 28, sx = x1 + (int) (w * (0.08f + 0.84f * q)) - sz / 2, sy = y2 - 8 - (int) ((h - 22) * Math.max(0, s)) - sz / 2;
				Render.tex(g, l.sun.tex(), sx, sy, sz, sz, 0, 0, l.sun.w(), l.sun.h(), l.sun.w(), l.sun.h());
			}
			if (l.moon != null && nq >= 0) {
				int sz = 24, sx = x1 + (int) (w * (0.08f + 0.84f * nq)) - sz / 2, sy = y2 - 8 - (int) ((h - 22) * Math.max(0, -s)) - sz / 2;
				int cw = l.moon.w() / 4, ch = l.moon.h() / 2;
				Render.tex(g, l.moon.tex(), sx, sy, sz, sz, 0, 0, cw, ch, l.moon.w(), l.moon.h());
			}
			if (l.clouds != null) {
				// keep the texture's proportions: a band of cloud pattern tiled and drifting sideways
				Img c = l.clouds;
				int bandH = h * 2 / 5, ch = Math.min(c.h(), Math.max(8, c.h() / 4)), tileW = Math.max(16, bandH * c.w() / ch), off = (int) ((now / 70) % tileW);
				for (int x = x1 - off; x < x2; x += tileW) Render.tex(g, c.tex(), x, y1 + 8, tileW, bandH, 0, 0, c.w(), ch, c.w(), c.h());
			}
			if (day < 1f) g.fill(x1, y1, x2, y2, Render.alpha(0x02030C, (int) ((1f - day) * 70)));
		}
		g.disableScissor();
		return l.loading;
	}
}
