package dev.yoru.client.modules;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

/**
 * Rewrites one item sprite inside the already-stitched item atlas on the GPU: a texture swap with no resource reload.
 * Only the sprite's own pixels change (same size, mip levels rebuilt), so it must be re-applied after any real reload
 * (callers compare {@link #atlasToken()}). Call from the client tick, never while a render pass is open.
 * shortcut: padding pixels around the sprite keep the old colors, a faint fringe at far mip levels; upgrade by rewriting them too.
 */
public final class SpritePatch {
	private SpritePatch() {}

	/** Changes whenever the atlas is re-stitched (a resource reload), so patches know to re-apply. */
	static Object atlasToken() {
		try { atlas().getTexture().texture(); return atlas().missingSprite(); } catch (Throwable t) { return null; } // the GPU texture can survive a re-stitch (same size), the sprite objects never do // not stitched yet (mid-reload)
	}

	private static TextureAtlas atlas() { return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.ITEMS); }

	/** True when png is the same square size as the stitched sprite, so nothing is resampled or loses animation frames. */
	public static boolean fits(String sprite, byte[] png) {
		try {
			TextureAtlas atlas = atlas();
			var s = atlas.getSprite(Identifier.withDefaultNamespace(sprite));
			if (s == null || s == atlas.missingSprite() || png.length < 24) return false;
			int w = ((png[16] & 255) << 24) | ((png[17] & 255) << 16) | ((png[18] & 255) << 8) | (png[19] & 255); // PNG IHDR
			int h = ((png[20] & 255) << 24) | ((png[21] & 255) << 16) | ((png[22] & 255) << 8) | (png[23] & 255);
			return w == h && w == s.contents().width() && h == s.contents().height();
		} catch (Throwable t) { return false; }
	}

	/** Writes png over the item sprite (e.g. "item/netherite_pickaxe"); false when the sprite or atlas isn't available. */
	public static boolean item(String sprite, byte[] png) { return patch(atlas(), sprite, png); }

	private static TextureAtlas blocks() { return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS); }

	/** Same for a block sprite (e.g. "block/obsidian") on the block atlas. */
	public static boolean block(String sprite, byte[] png) { return patch(blocks(), sprite, png); }

	/** Identity of the block atlas' stitch (changes on a real reload); null while it can't be reached. */
	static Object blockToken() {
		try { blocks().getTexture().texture(); return blocks().missingSprite(); } catch (Throwable t) { return null; }
	}

	private static boolean patch(TextureAtlas atlas, String sprite, byte[] png) {
		try (NativeImage src = NativeImage.read(png)) {
			var s = atlas.getSprite(Identifier.withDefaultNamespace(sprite));
			if (s == null || s == atlas.missingSprite()) return false;
			var tex = atlas.getTexture().texture();
			int w = s.contents().width(), h = s.contents().height(), sw = src.getWidth(), sh = Math.min(src.getHeight(), sw); // first frame only
			NativeImage cur = new NativeImage(w, h, false);
			for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) cur.setPixel(x, y, src.getPixel(x * sw / w, y * sh / h));
			writeMips(tex, cur, s.getX(), s.getY());
			((dev.yoru.client.mixin.GuiRendererAccessor) ((dev.yoru.client.mixin.GameRendererAccessor) Minecraft.getInstance().gameRenderer).yoru$guiRenderer()).yoru$invalidateItemAtlas();
			return true;
		} catch (Throwable e) { dev.yoru.client.YoruClient.LOG.warn("sprite patch {} failed", sprite, e); return false; }
	}

	private static void writeMips(com.mojang.renderpearl.api.textures.GpuTexture tex, NativeImage cur, int ox, int oy) {
		var enc = RenderSystem.getDevice().createCommandEncoder();
		int levels = Math.max(1, tex.getMipLevels());
		for (int l = 0; l < levels; l++) {
			cur.writeToGpuTexture(enc, tex, l, 0, ox >> l, oy >> l);
			int nw = Math.max(1, cur.getWidth() / 2), nh = Math.max(1, cur.getHeight() / 2);
			if (l + 1 >= levels || (cur.getWidth() < 2 && cur.getHeight() < 2)) { cur.close(); return; }
			NativeImage next = new NativeImage(nw, nh, false);
			for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) next.setPixel(x, y, avg(cur, x * 2, y * 2));
			cur.close(); cur = next;
		}
		cur.close();
	}

	private static com.mojang.renderpearl.api.textures.GpuTexture entityTex(String path) {
		return Minecraft.getInstance().getTextureManager().getTexture(Identifier.withDefaultNamespace(path)).textureView().texture();
	}

	/** Identity of a standalone (non-atlas) texture; changes on a real reload. Null while it can't be reached. */
	static Object entityToken(String path) {
		try { return entityTex(path); } catch (Throwable t) { return null; }
	}

	/** Writes png over a standalone texture (e.g. "textures/entity/end_crystal/end_crystal.png") when it has exactly the same size. */
	public static boolean entity(String path, byte[] png) {
		try (NativeImage src = NativeImage.read(png)) {
			var tex = entityTex(path);
			if (src.getWidth() != tex.getWidth(0) || src.getHeight() != tex.getHeight(0)) return false;
			NativeImage cur = new NativeImage(src.getWidth(), src.getHeight(), false);
			for (int y = 0; y < cur.getHeight(); y++) for (int x = 0; x < cur.getWidth(); x++) cur.setPixel(x, y, src.getPixel(x, y));
			writeMips(tex, cur, 0, 0);
			return true;
		} catch (Throwable e) { dev.yoru.client.YoruClient.LOG.warn("entity patch {} failed", path, e); return false; }
	}

	private static int avg(NativeImage i, int x, int y) {
		int a = 0, r = 0, g = 0, b = 0;
		for (int k = 0; k < 4; k++) {
			int c = i.getPixel(Math.min(i.getWidth() - 1, x + (k & 1)), Math.min(i.getHeight() - 1, y + (k >> 1)));
			a += c >>> 24; r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255;
		}
		return ((a / 4) << 24) | ((r / 4) << 16) | ((g / 4) << 8) | (b / 4);
	}
}
