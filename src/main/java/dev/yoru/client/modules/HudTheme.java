package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Render;

/** Independent palette for in-game HUD widgets; never follows the menu/ClickGUI theme. */
public class HudTheme extends Module {
	public static HudTheme INSTANCE;
	public final Setting.Color accent = add(new Setting.Color("HUD accent", 0.56f, false));
	public final Setting.Mode style = add(new Setting.Mode("HUD style", 0, "Glass", "Solid", "Gradient", "RGB", "Transparent"));
	public final Setting.Num opacity = add(new Setting.Num("HUD opacity", 0.62, 0.15, 1, 0.05));
	public final Setting.Num outlineOpacity = add(new Setting.Num("HUD outline opacity", 0.65, 0, 1, 0.05));

	public HudTheme() {
		super("HUD Theme", "Independent colors and panel style for in-game HUD widgets.", Category.HUD, true);
		INSTANCE = this;
	}
	@Override public void setEnabled(boolean on) { super.setEnabled(true); }
	public int accent(int alpha, float offset) {
		if (style.is("RGB")) return Render.alpha(java.awt.Color.HSBtoRGB((System.currentTimeMillis()%5000L)/5000f+offset, .78f, 1f), alpha);
		int base = accent.rainbow ? accent.rgb(alpha, offset) : Render.alpha(java.awt.Color.HSBtoRGB(accent.hue, .72f, .96f), alpha);
		if (style.is("Gradient")) return Render.lerp(base, Render.alpha(java.awt.Color.HSBtoRGB(accent.hue+.16f,.65f,1f),alpha), (float)(.5+.5*Math.sin(System.currentTimeMillis()/700.0+offset*6.28)));
		return base;
	}
	public int panel() {
		int a = style.is("Transparent") ? 48 : style.is("Glass") ? 105 : style.is("Solid") ? 238 : (int)(opacity.value*255);
		return Render.alpha(0x10131B,a);
	}
}