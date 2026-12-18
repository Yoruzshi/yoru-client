package dev.yoru.client.util;

import com.mojang.blaze3d.platform.NativeImage;

import dev.yoru.client.YoruClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/** The client logo, read once from assets/yoru/textures/gui/logo.png. Draws nothing (returns false) when the file is not there. */
public final class Logo {
	private static TextureResources tex;
	private static boolean tried;

	private Logo() {}

	public static boolean draw(GuiGraphicsExtractor g, int x, int y, int size) {
		if (!tried) {
			tried = true;
			try (var in = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/gui/logo.png")).orElseThrow().open()) {
				tex = TextureResources.from2dImage(() -> "yoru logo", NativeImage.read(in));
			} catch (Exception e) { tex = null; }
		}
		if (tex == null) return false;
		g.blit(tex.textureView(), tex.sampler(), x, y, x + size, y + size, 0f, 1f, 0f, 1f);
		return true;
	}
}
