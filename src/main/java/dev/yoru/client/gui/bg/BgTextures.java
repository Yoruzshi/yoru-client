package dev.yoru.client.gui.bg;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureResources;

/**
 * Paints canvases off-thread and uploads them as GPU textures on the render thread.
 * 26.4 removed TextureManager's simple register(Identifier, Texture) entirely in favor of a resource-reload-bound
 * TextureProvider system, which doesn't fit "upload this one-off canvas right now" - so these are kept as our own
 * TextureResources handles and blitted directly by GPU view/sampler instead of by Identifier.
 */
public final class BgTextures {
	private static final Map<String, Entry> MAP = new HashMap<>();

	private record Entry(CompletableFuture<Map<String, Canvas>> job, Map<String, TextureResources> textures, Map<String, int[]> sizes) {}

	/** Starts painting a set of named canvases once; returns true when every texture is uploaded. */
	public static boolean ready(String set, Supplier<Map<String, Canvas>> painter) {
		Entry e = MAP.computeIfAbsent(set, k -> new Entry(CompletableFuture.supplyAsync(painter), new HashMap<>(), new HashMap<>()));
		if (!e.sizes.isEmpty()) return true;
		if (!e.job.isDone()) return false;
		Map<String, Canvas> layers = e.job.join();
		for (var l : layers.entrySet()) upload(e, set, l.getKey(), l.getValue());
		return true;
	}

	/** Uploads (or replaces) one texture right now; render thread only. */
	public static void uploadNow(String set, String layer, Canvas c) {
		Entry e = MAP.computeIfAbsent(set, k -> new Entry(CompletableFuture.completedFuture(Map.of()), new HashMap<>(), new HashMap<>()));
		upload(e, set, layer, c);
	}

	private static void upload(Entry e, String set, String layer, Canvas c) {
		NativeImage img = new NativeImage(c.w, c.h, false);
		for (int y = 0; y < c.h; y++) for (int x = 0; x < c.w; x++) img.setPixel(x, y, c.px[y * c.w + x]);
		TextureResources old = e.textures.put(layer, TextureResources.from2dImage(() -> "yoru " + set + "/" + layer, img));
		if (old != null) old.close();
		e.sizes.put(layer, new int[] {c.w, c.h});
	}

	public static boolean has(String set, String layer) { Entry e = MAP.get(set); return e != null && e.sizes.containsKey(layer); }

	/** Draws a whole layer stretched to (x, y, w, h) in GUI units. */
	public static void draw(GuiGraphicsExtractor g, String set, String layer, float x, float y, float w, float h) {
		int[] s = MAP.get(set).sizes.get(layer);
		TextureResources t = MAP.get(set).textures.get(layer);
		g.blit(t.textureView(), t.sampler(), Math.round(x), Math.round(y), Math.round(w), Math.round(h), 0, 0, s[0], s[1]);
	}

	/** Draws the texel rectangle (u, v, uw, vh) of a layer into (x, y, w, h) GUI units. */
	public static void drawRegion(GuiGraphicsExtractor g, String set, String layer, float x, float y, float w, float h, int u, int v, int uw, int vh) {
		TextureResources t = MAP.get(set).textures.get(layer);
		g.blit(t.textureView(), t.sampler(), Math.round(x), Math.round(y), Math.round(w), Math.round(h), u, v, uw, vh);
	}

	public static int[] size(String set, String layer) { return MAP.get(set).sizes.get(layer); }
}
