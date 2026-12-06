package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Render;

/** Palette for the title screen and ClickGUI only. In-game HUD has its own independent palette. */
public class Theme extends Module {
	public static Theme INSTANCE;

	public final Setting.Color accent = add(new Setting.Color("Accent", 0.67f, false));
	public final Setting.Mode style = add(new Setting.Mode("Style", 0, "Glass", "Solid", "Gradient", "RGB", "Transparent", "Neon", "Pastel", "Midnight", "Aurora", "Minimal"));
	public final Setting.Num opacity = add(new Setting.Num("Panel opacity", 0.62, 0.2, 1, 0.05));
	public final Setting.Num uiScale = add(new Setting.Num("GUI scale", 1.0, 0.75, 1.25, 0.05));
	public final Setting.Num cornerRadius = add(new Setting.Num("Corner radius", 8, 0, 16, 1));
	public final Setting.Color textColor = add(new Setting.Color("Text color", 0f, false));
	public final Setting.Bool clickSounds = add(new Setting.Bool("Click sounds", true));
	public final Setting.Num clickVolume = add(new Setting.Num("Click volume", 0.65, 0, 1, 0.05));

	public Theme() {
		super("Themes", "The title screen and ClickGUI appearance: accent color, glass style and panel opacity.", Category.CLIENT, true);
		INSTANCE = this;
	}

	@Override
	public void setEnabled(boolean on) { super.setEnabled(true); }

	/** Accent color, animated when style is Gradient/RGB. offset shifts the animation per element. */
	public int accent(int a, float offset) {
		if (style.is("RGB")) return Render.alpha(java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000f + offset, 0.7f, 1f), a);
		float sat = style.is("Neon") ? 1f : style.is("Pastel") ? 0.22f : 0.5f;
		int base = accent.rainbow ? accent.rgb(a, offset) : Render.alpha(java.awt.Color.HSBtoRGB(accent.hue, sat, 0.97f), a); // soft lavender-style accent
		if (style.is("Gradient")) {
			float t = (float) (Math.sin(System.currentTimeMillis() / 600.0 + offset * 6.28) * 0.5 + 0.5);
			return Render.lerp(base, Render.alpha(java.awt.Color.HSBtoRGB(accent.hue + 0.12f, 0.6f, 1f), a), t);
		}
		return base;
	}

	/** "Glass" is a look (clean edges, soft sheen), not literal see-through glass - it stays opaque like Solid. */
	public int panel() {
		int a = style.is("Transparent") ? 55 : style.is("Glass") || style.is("Solid") ? 245 : (int) (opacity.value * 255);
		return Render.alpha(style.is("Neon") || style.is("Midnight") ? 0x05060C : style.is("Pastel") ? 0x1C1A22 : style.is("Aurora") ? 0x101B22 : style.is("Minimal") ? 0x15151A : 0x0C0D14, a);
	}

	public int card() {
		if (style.is("Glass") || style.is("Solid") || style.is("Midnight") || style.is("Minimal")) return 0xF01A1A22;
		return Render.alpha(0xFFFFFF, style.is("Transparent") ? 10 : style.is("Neon") ? 22 : style.is("Pastel") ? 20 : 16);
	}
}
