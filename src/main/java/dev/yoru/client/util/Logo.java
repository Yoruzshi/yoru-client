package dev.yoru.client.util;

import com.mojang.blaze3d.platform.NativeImage;

import dev.yoru.client.YoruClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * The client logos, read once from assets/yoru/textures/gui: logo.png (the small star, used instead of the "Y" box) and
 * logo_full.png (star + "Hoshi Client" text, for the main screen). A missing file draws nothing (returns false).
 */
public final class Logo {
	private record Img(TextureResources tex, int w, int h) {}
	private static final java.util.Map<String, Img> cache = new java.util.HashMap<>();

	private Logo() {}

	private static Img load(String file) {
		return cache.computeIfAbsent(file, f -> {
			try (var in = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/gui/" + f)).orElseThrow().open()) {
				NativeImage img = NativeImage.read(in);
				return new Img(TextureResources.from2dImage(() -> "yoru " + f, img), img.getWidth(), img.getHeight());
			} catch (Exception e) { return null; }
		});
	}

	/** The small star in a size x size square. */
	public static boolean draw(GuiGraphicsExtractor g, int x, int y, int size) {
		Img i = load("logo.png");
		if (i == null) return false;
		g.blit(i.tex().textureView(), i.tex().sampler(), x, y, x + size, y + size, 0f, 1f, 0f, 1f);
		return true;
	}

	public static int fullWidth(int h) {
		Img i = load("logo_full.png");
		return i == null ? 0 : h * i.w() / i.h();
	}

	public static boolean hasFull() { return load("logo_full.png") != null; }

	/** The full logo with its left edge at x, height h, keeping its proportions. Returns its width, or 0 when the file is missing. */
	public static int drawFull(GuiGraphicsExtractor g, int x, int y, int h) {
		Img i = load("logo_full.png");
		if (i == null) return 0;
		int w = h * i.w() / i.h();
		g.blit(i.tex().textureView(), i.tex().sampler(), x, y, x + w, y + h, 0f, 1f, 0f, 1f);
		return w;
	}
}
