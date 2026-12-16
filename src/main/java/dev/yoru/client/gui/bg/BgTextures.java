package dev.yoru.client.gui.bg;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.NativeImage;

import dev.yoru.client.YoruClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * Paints canvases off-thread and uploads them as GPU textures on the render thread.
 * 26.4 removed TextureManager's simple register(Identifier, Texture); we keep our own TextureResources handles for
 * direct blit (draw/drawRegion), and also registerProvider the same handle under an Identifier for the rare case
 * (Capes' PlayerSkin) where vanilla code needs to resolve it by Identifier instead of us blitting it ourselves.
 */
public final class BgTextures {
	private static final Map<String, Entry> MAP = new HashMap<>();

	private record Entry(CompletableFuture<Map<String, Canvas>> job, Map<String, TextureResources> textures, Map<String, int[]> sizes) {}

	private record Handle(TextureResources t) implements TextureProvider.IntermediaryResources {
		public void close() {} // the 'textures' map in Entry owns the real lifecycle, not this wrapper
	}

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
		// shortcut: reverted the linear-filter sampler - it was corrupting these textures after a resource-pack
		// reload (blank/black backgrounds, color-striped glitches), almost certainly because the shared
		// SamplerCache gets reset on reload and our upload held on to its old, now-invalid GpuSampler. Back to
		// the default (nearest) sampler until there's a safe way to get a linear one that survives a reload.
		TextureResources t = TextureResources.from2dImage(() -> "yoru " + set + "/" + layer, img);
		TextureResources old = e.textures.put(layer, t);
		if (old != null) old.close();
		e.sizes.put(layer, new int[] {c.w, c.h});
		Minecraft.getInstance().getTextureManager().registerProvider(id(set, layer), new TextureProvider<Handle, TextureResources>() {
			public Handle prepareState(net.minecraft.server.packs.resources.ResourceManager rm, Identifier id) { return new Handle(t); }
			public Handle missingState() { return new Handle(t); }
			public TextureResources createTexture(Handle h, Identifier id) { return h.t(); }
			public void dumpContents(Identifier id, java.nio.file.Path path, TextureResources handle) { handle.dumpContents(id, path); }
			public void releaseTexture(TextureResources handle) {} // the 'textures' map above owns the real lifecycle
		});
	}

	public static Identifier id(String set, String layer) { return Identifier.fromNamespaceAndPath(YoruClient.ID, "bg/" + set + "/" + layer); }

	public static boolean has(String set, String layer) { Entry e = MAP.get(set); return e != null && e.sizes.containsKey(layer); }

	/** Draws a whole layer stretched to (x, y, w, h) in GUI units. */
	public static void draw(GuiGraphicsExtractor g, String set, String layer, float x, float y, float w, float h) {
		int[] s = MAP.get(set).sizes.get(layer);
		TextureResources t = MAP.get(set).textures.get(layer);
		dev.yoru.client.util.Render.tex(g, t, Math.round(x), Math.round(y), Math.round(w), Math.round(h), 0, 0, s[0], s[1], s[0], s[1]);
	}

	/** Draws the texel rectangle (u, v, uw, vh) of a layer into (x, y, w, h) GUI units. */
	public static void drawRegion(GuiGraphicsExtractor g, String set, String layer, float x, float y, float w, float h, int u, int v, int uw, int vh) {
		TextureResources t = MAP.get(set).textures.get(layer);
		int[] s = MAP.get(set).sizes.get(layer);
		dev.yoru.client.util.Render.tex(g, t, Math.round(x), Math.round(y), Math.round(w), Math.round(h), u, v, uw, vh, s[0], s[1]);
	}

	public static int[] size(String set, String layer) { return MAP.get(set).sizes.get(layer); }
}
