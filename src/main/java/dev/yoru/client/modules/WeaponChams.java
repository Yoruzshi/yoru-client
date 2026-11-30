package dev.yoru.client.modules;

import dev.yoru.client.gui.bg.Canvas;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Your weapon glows in your color: the enchant shine is forced on held weapons and recolored. Only you see it. */
public class WeaponChams extends Module {
	public static WeaponChams INSTANCE;
	private static final Identifier GLINT = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png");
	private final Setting.Color color = add(new Setting.Color("Color", 0.13f, false));
	private final Setting.Bool allItems = add(new Setting.Bool("Any held item", false));
	private float uploadedHue = -1; private boolean uploadedRainbow;

	public WeaponChams() {
		super("Weapon Chams", "Your sword, axe, mace, bow or trident glows in your color with a moving shine. Only you see it.", Category.VISUALS, false);
		INSTANCE = this;
	}

	/** Called from ItemStack.hasFoil: true makes the held weapon shine. */
	public boolean shine(ItemStack st) {
		if (!isEnabled() || mc.player == null || st.isEmpty()) return false;
		if (st != mc.player.getMainHandItem() && st != mc.player.getOffhandItem()) return false;
		if (allItems.value) return true;
		String id = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
		return id.endsWith("_sword") || id.endsWith("_axe") || id.equals("mace") || id.equals("trident") || id.equals("bow") || id.equals("crossbow") || id.endsWith("_spear");
	}

	@Override
	public void onTick() {
		float hue = color.rainbow ? (System.currentTimeMillis() % 6000L) / 6000f : color.hue;
		if (Math.abs(hue - uploadedHue) > 0.01f || color.rainbow != uploadedRainbow) upload(hue);
	}

	@Override
	public void onDisable() {
		mc.getTextureManager().release(GLINT); // vanilla glint loads again from the resources
		uploadedHue = -1;
	}

	/** Paints a tileable shine texture in the chosen hue and replaces the vanilla glint with it. */
	private void upload(float hue) {
		int n = 64;
		Canvas c = new Canvas(n, n);
		int deep = java.awt.Color.HSBtoRGB(hue, 0.85f, 0.8f) | 0xFF000000, bright = java.awt.Color.HSBtoRGB(hue, 0.45f, 1f) | 0xFF000000;
		for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
			float d = ((x + y) % n) / (float) n; // diagonal bands that tile
			float band = (float) Math.pow(Math.max(0, Math.sin(d * Math.PI * 4)), 6);
			float noise = Canvas.fbm(x / 8f, y / 8f, 3, 5, 8);
			c.px[y * n + x] = Canvas.mix(Canvas.scale(deep, 0.75f + noise * 0.5f), bright, Math.min(1, band * 1.4f));
		}
		NativeImage img = new NativeImage(n, n, false);
		for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) img.setPixel(x, y, c.px[y * n + x]);
		mc.getTextureManager().register(GLINT, new DynamicTexture(() -> "yoru glint", img));
		uploadedHue = hue; uploadedRainbow = color.rainbow;
	}
}
