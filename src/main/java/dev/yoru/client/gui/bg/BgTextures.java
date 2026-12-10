package dev.yoru.client.gui.bg;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.NativeImage;

import dev.yoru.client.YoruClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Paints canvases off-thread and uploads them as textures on the render thread. */
public final class BgTextures {
	private static final Map<String, Entry> MAP = new HashMap<>();

	private record Entry(CompletableFuture<Map<String, Canvas>> job, Map<String, int[]> sizes) {}

	/** Starts painting a set of named canvases once; returns true when every texture is uploaded. */
	public static boolean ready(String set, Supplier<Map<String, Canvas>> painter) {
		Entry e = MAP.computeIfAbsent(set, k -> new Entry(CompletableFuture.supplyAsync(painter), new HashMap<>()));
		if (!e.sizes.isEmpty()) return true;
		if (!e.job.isDone()) return false;
		Map<String, Canvas> layers = e.job.join();
		for (var l : layers.entrySet()) {
			Canvas c = l.getValue();
			NativeImage img = new NativeImage(c.w, c.h, false);
			for (int y = 0; y < c.h; y++) for (int x = 0; x < c.w; x++) img.setPixel(x, y, c.px[y * c.w + x]);
			Minecraft.getInstance().getTextureManager().register(id(set, l.getKey()), new DynamicTexture(() -> "yoru " + set, img));
			e.sizes.put(l.getKey(), new int[] {c.w, c.h});
		}
		return true;
	}

	/** Uploads (or replaces) one texture right now; render thread only. */
	public static void uploadNow(String set, String layer, Canvas c) {
		NativeImage img = new NativeImage(c.w, c.h, false);
		for (int y = 0; y < c.h; y++) for (int x = 0; x < c.w; x++) img.setPixel(x, y, c.px[y * c.w + x]);
		Minecraft.getInstance().getTextureManager().register(id(set, layer), new DynamicTexture(() -> "yoru " + set, img));
		MAP.computeIfAbsent(set, k -> new Entry(CompletableFuture.completedFuture(Map.of()), new HashMap<>())).sizes.put(layer, new int[] {c.w, c.h});
	}

	public static boolean has(String set, String layer) { Entry e = MAP.get(set); return e != null && e.sizes.containsKey(layer); }

	public static Identifier id(String set, String layer) { return Identifier.fromNamespaceAndPath(YoruClient.ID, "bg/" + set + "/" + layer); }

	/** Draws a whole layer stretched to (x, y, w, h) in GUI units. */
	public static void draw(GuiGraphicsExtractor g, String set, String layer, float x, float y, float w, float h) {
		int[] s = MAP.get(set).sizes.get(layer);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(w / s[0], h / s[1]);
		g.blit(RenderPipelines.GUI_TEXTURED, id(set, layer), 0, 0, 0, 0, s[0], s[1], s[0], s[1], s[0], s[1]);
		g.pose().popMatrix();
	}

	/** Draws the texel rectangle (u, v, uw, vh) of a layer into (x, y, w, h) GUI units. */
	public static void drawRegion(GuiGraphicsExtractor g, String set, String layer, float x, float y, float w, float h, int u, int v, int uw, int vh) {
		int[] s = MAP.get(set).sizes.get(layer);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(w / uw, h / vh);
		g.blit(RenderPipelines.GUI_TEXTURED, id(set, layer), 0, 0, u, v, uw, vh, uw, vh, s[0], s[1]);
		g.pose().popMatrix();
	}

	public static int[] size(String set, String layer) { return MAP.get(set).sizes.get(layer); }
}
