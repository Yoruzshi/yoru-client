package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Render;

/** Palette for the title screen and ClickGUI only. In-game HUD has its own independent palette. */
public class Theme extends Module {
	public static Theme INSTANCE;

	public final Setting.Color accent = add(new Setting.Color("Accent", 0.67f, false));
	public final Setting.Mode style = add(new Setting.Mode("Style", 11, "Glass", "Solid", "Gradient", "RGB", "Transparent", "Neon", "Pastel", "Midnight", "Crimson", "Mono", "Hacker", "Cozy", "Liquid Glass"));
	public final Setting.Mode decor = add(new Setting.Mode("Decoration", 4, "Off", "Roses", "Clouds", "Wind", "Garden"));
	public final Setting.Num opacity = add(new Setting.Num("Opacity", 0.95, 0, 1, 0.05));
	public final Setting.Num radius = add(new Setting.Num("Corner radius", 12, 0, 20, 1));
	/** How many module cards per row in the menu: 2, 3 or 4. */
	public final Setting.Mode columns = add(new Setting.Mode("Module columns", 0, "2", "3", "4"));
	public final Setting.Bool clickSound = add(new Setting.Bool("Click sound", true));
	public final Setting.Num clickVolume = add(new Setting.Num("Click volume", 0.4, 0, 1, 0.05));
	public final Setting.Mode soundStyle = add(new Setting.Mode("Sound style", 0, "Default", "Soft", "Crisp", "Pop", "Chime"));

	public Theme() {
		super("Themes", "The title screen and ClickGUI appearance: accent color, style, panel opacity, corner radius and click sound.", Category.CLIENT, true);
		INSTANCE = this;
	}

	public int radius() { return (int) radius.value; }

	/** Plays the UI click sound at the configured volume - once per handled ClickGUI click. kind: 0 plain click, 1 a module was switched on, 2 switched off. */
	public void clickSound(int kind) {
		if (!clickSound.value || clickVolume.value <= 0) return;
		var click = net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK;
		var hat = net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT;
		var pling = net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING;
		var orb = net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP);
		var ame = net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME);
		var chime = net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME;
		var bell = net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL;
		net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> ev; float pitch;
		switch (soundStyle.index) {
			case 1 -> { ev = kind == 0 ? hat : ame; pitch = kind == 0 ? 1f : kind == 1 ? 1.2f : 0.7f; }
			case 2 -> { ev = kind == 0 ? hat : pling; pitch = kind == 0 ? 1.6f : kind == 1 ? 1.5f : 0.8f; }
			case 3 -> { ev = orb; pitch = kind == 0 ? 1.4f : kind == 1 ? 1.7f : 0.9f; }
			case 4 -> { ev = kind == 0 ? chime : bell; pitch = kind == 0 ? 1f : kind == 1 ? 1.3f : 0.8f; }
			default -> { ev = click; pitch = kind == 0 ? 1f : kind == 1 ? 1.25f : 0.8f; }
		}
		mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(ev, pitch, (float) clickVolume.value));
	}

	public void clickSound() { clickSound(0); }

	@Override
	public void setEnabled(boolean on) { super.setEnabled(true); }

	/** Accent color, animated when style is Gradient/RGB. offset shifts the animation per element. */
	public int accent(int a, float offset) {
		if (style.is("RGB")) return Render.alpha(java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000f + offset, 0.7f, 1f), a);
		if (style.is("Crimson")) return Render.alpha(java.awt.Color.HSBtoRGB(0.98f, 0.85f, 0.95f), a);
		if (style.is("Hacker")) return Render.alpha(java.awt.Color.HSBtoRGB(0.33f, 0.9f, 0.9f), a);
		if (style.is("Mono")) return Render.alpha(0xFFE8E8E8, a);
		if (style.is("Cozy")) return Render.alpha(0xFFF3B8D4, a); // soft pink
		if (style.is("Liquid Glass")) return Render.alpha(0xFFDCEBFF, a); // icy white-blue
		float sat = style.is("Neon") ? 1f : style.is("Pastel") ? 0.22f : style.is("Midnight") ? 0.65f : 0.5f;
		int base = accent.rainbow ? accent.rgb(a, offset) : Render.alpha(java.awt.Color.HSBtoRGB(accent.hue, sat * accent.satMul(), 0.97f), a); // soft lavender-style accent
		if (style.is("Gradient")) {
			float t = (float) (Math.sin(System.currentTimeMillis() / 600.0 + offset * 6.28) * 0.5 + 0.5);
			return Render.lerp(base, Render.alpha(java.awt.Color.HSBtoRGB(accent.hue + 0.12f, 0.6f, 1f), a), t);
		}
		return base;
	}

	/** "Glass" is a look (clean edges, soft sheen), not literal see-through glass - it stays opaque like Solid. */
	public int panel() {
		int a = (int) (opacity.value * 255 * (style.is("Transparent") ? 0.12 : style.is("Liquid Glass") ? 0.42 : 1)); // the slider drives every style (it only affected a few before)
		int bg = style.is("Neon") ? 0x05060C : style.is("Pastel") ? 0x1C1A22 : style.is("Midnight") ? 0x05070F
				: style.is("Cozy") ? 0x211822 : style.is("Liquid Glass") ? 0x8FA6D0 : style.is("Crimson") ? 0x140508 : style.is("Mono") ? 0x121212 : style.is("Hacker") ? 0x000400 : 0x0C0D14;
		return Render.alpha(bg, a);
	}

	public int card() {
		if (style.is("Glass") || style.is("Solid")) return 0xF01A1A22;
		if (style.is("Liquid Glass")) return Render.alpha(0xFFFFFF, 34);
		int a = style.is("Transparent") ? 10 : style.is("Neon") || style.is("Hacker") ? 22 : style.is("Pastel") || style.is("Cozy") ? 20
				: style.is("Crimson") ? 18 : style.is("Mono") ? 14 : 16;
		return Render.alpha(0xFFFFFF, a);
	}
}
