package dev.yoru.client.modules;

import dev.yoru.client.gui.bg.Canvas;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Custom blade finish for your held weapon: Style (pattern), Skin (color) and Blade Finish (surface look).
 * Replaces the vanilla enchant shine with a generated texture - same proven trick as the old Weapon Chams,
 * just richer. Client-side only ("only you see it"), no resourcepack involved, so it applies the instant
 * you touch a setting: no reload, no restart, no extra texture file needed.
 */
public class Knife extends Module {
	public static Knife INSTANCE;
	private static final Identifier GLINT = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png");
	private static final java.util.Map<String, Float> SKIN_HUE = java.util.Map.of(
			"Steel", 0.58f, "Crimson", 0.0f, "Void", 0.75f, "Gold", 0.12f, "Jade", 0.35f);

	private static final String[] FINISHES = {"Polished", "Damascus", "Brushed", "Carbon", "Camo", "Marble", "Lightning", "Galaxy", "Fire", "Ice", "Chrome", "Blood", "Toxic", "Gold Leaf"};

	public final Setting.Mode style = add(new Setting.Mode("Style", 0, "Katana", "Folding", "Combat", "Cleaver", "Karambit"));
	public final Setting.Mode skin = add(new Setting.Mode("Skin", 0, "Steel", "Crimson", "Void", "Gold", "Jade", "Custom"));
	public final Setting.Color customColor = add(new Setting.Color("Custom color", 0.13f, false));
	public final Setting.Mode finish = add(new Setting.Mode("Blade Finish", 0, FINISHES).tiles(this::previewFinish));
	private final Setting.Bool allItems = add(new Setting.Bool("Any held item", false));

	private float uploadedHue = -1;
	private String uploadedStyle = "", uploadedFinish = "";

	public Knife() {
		super("Knife", "Custom blade finish for your held weapon: pick a Style, Skin and Blade Finish. Only you see it, applies instantly.", Category.COSMETICS, false);
		INSTANCE = this;
	}

	/** Called from ItemStack.hasFoil: true makes the held weapon shine with the chosen finish. */
	public boolean shine(ItemStack st) {
		if (!isEnabled() || mc.player == null || st.isEmpty()) return false;
		if (st != mc.player.getMainHandItem() && st != mc.player.getOffhandItem()) return false;
		if (allItems.value) return true;
		String id = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
		return id.endsWith("_sword") || id.endsWith("_axe") || id.equals("mace") || id.equals("trident") || id.endsWith("_spear");
	}

	@Override
	public void onTick() {
		boolean rainbow = skin.is("Custom") && customColor.rainbow;
		float hue = rainbow ? (System.currentTimeMillis() % 6000L) / 6000f
				: skin.is("Custom") ? customColor.hue : SKIN_HUE.getOrDefault(skin.get(), 0.13f);
		if (rainbow || Math.abs(hue - uploadedHue) > 0.01f || !style.get().equals(uploadedStyle) || !finish.get().equals(uploadedFinish)) {
			upload(hue);
			uploadedHue = hue; uploadedStyle = style.get(); uploadedFinish = finish.get();
		}
	}

	@Override
	public void onDisable() {
		mc.getTextureManager().release(GLINT); // vanilla glint loads again from the resources
		uploadedHue = -1;
	}

	/** Paints a tileable blade-finish texture (pattern from Style+Finish, color from Skin) and replaces the vanilla glint with it. */
	private void upload(float hue) {
		int n = 64;
		Canvas c = new Canvas(n, n);
		int bands = switch (style.get()) { case "Katana" -> 4; case "Folding" -> 7; case "Cleaver" -> 2; case "Karambit" -> 9; default -> 5; };
		for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) c.px[y * n + x] = patternColor(finish.get(), hue, x, y, n, bands);
		NativeImage img = new NativeImage(n, n, false);
		for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) img.setPixel(x, y, c.px[y * n + x]);
		// 26.4 dropped TextureManager.register(Identifier, Texture); registerProvider + a one-shot TextureProvider
		// gives the vanilla glint renderer our generated image the next time it looks the Identifier up.
		mc.getTextureManager().registerProvider(GLINT, new TextureProvider<TextureContents, TextureResources>() {
			public TextureContents prepareState(net.minecraft.server.packs.resources.ResourceManager rm, Identifier id) {
				return new TextureContents(img, new TextureMetadataSection(TextureMetadataSection.DEFAULT_BLUR,
						TextureMetadataSection.DEFAULT_CLAMP, net.minecraft.client.renderer.texture.MipmapStrategy.AUTO,
						TextureMetadataSection.DEFAULT_ALPHA_CUTOFF_BIAS));
			}
			public TextureContents missingState() { return TextureContents.createMissing(); }
			public TextureResources createTexture(TextureContents c, Identifier id) { return TextureResources.from2dImage(() -> "yoru knife", c.image()); }
			public void dumpContents(Identifier id, java.nio.file.Path path, TextureResources handle) { handle.dumpContents(id, path); }
			public void releaseTexture(TextureResources handle) { handle.close(); }
		});
	}

	/** Color of one texel (x,y in a size-n tile) for a given finish name and hue. Shared by the real texture and the gallery tiles. */
	private static int patternColor(String finishName, float hue, int x, int y, int n, int bands) {
		float sat = switch (finishName) { case "Carbon" -> 0.1f; case "Chrome", "Brushed" -> 0.25f; default -> 0.85f; };
		int deep = java.awt.Color.HSBtoRGB(hue, sat, 0.8f) | 0xFF000000, bright = java.awt.Color.HSBtoRGB(hue, sat * 0.5f, 1f) | 0xFF000000;
		float d = switch (finishName) {
			case "Damascus", "Marble", "Galaxy" -> Canvas.fbm(x / 6f, y / 6f, 4, 7, 11);
			case "Brushed" -> (y % n) / (float) n;
			case "Camo" -> Canvas.fbm(x / 10f, y / 10f, 2, 3, 13);
			default -> ((x + y) % n) / (float) n;
		};
		float band = (float) Math.pow(Math.max(0, Math.sin(d * Math.PI * bands)), 6);
		float noise = Canvas.fbm(x / 8f, y / 8f, 3, 5, 8);
		return Canvas.mix(Canvas.scale(deep, 0.75f + noise * 0.5f), bright, Math.min(1, band * 1.4f));
	}

	/** Gallery tile preview for a Blade Finish option, using the currently chosen Style and Skin color. */
	private void previewFinish(net.minecraft.client.gui.GuiGraphicsExtractor g, int i, int cx, int cy, boolean selected) {
		float hue = skin.is("Custom") ? customColor.hue : SKIN_HUE.getOrDefault(skin.get(), 0.13f);
		int bands = switch (style.get()) { case "Katana" -> 4; case "Folding" -> 7; case "Cleaver" -> 2; case "Karambit" -> 9; default -> 5; };
		int cells = 6, cell = 4;
		int ox = cx - cells * cell / 2, oy = cy - cells * cell / 2;
		for (int y = 0; y < cells; y++) for (int x = 0; x < cells; x++)
			g.fill(ox + x * cell, oy + y * cell, ox + x * cell + cell, oy + y * cell + cell, patternColor(FINISHES[i], hue, x * 10, y * 10, 64, bands) | 0xFF000000);
	}
}
