package dev.yoru.client.util;

import com.mojang.blaze3d.platform.NativeImage;

import dev.yoru.client.YoruClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * The client logos, read once from assets/yoru/textures/gui: logo.png (the small star, used instead of the "Y" box) and
 * logo_full.png (star + "Yoru Client" text, for the main screen). A missing file draws nothing (returns false).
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

	/** The full logo centred on cx, height h, keeping its proportions. */
	public static boolean drawFull(GuiGraphicsExtractor g, int cx, int y, int h) {
		Img i = load("logo_full.png");
		if (i == null) return false;
		int w = h * i.w() / i.h();
		g.blit(i.tex().textureView(), i.tex().sampler(), cx - w / 2, y, cx + w / 2, y + h, 0f, 1f, 0f, 1f);
		return true;
	}
}
