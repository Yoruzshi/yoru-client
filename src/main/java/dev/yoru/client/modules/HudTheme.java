package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Render;

/** The in-game HUD's own accent color - kept separate from the title screen/ClickGUI Theme on purpose. */
public class HudTheme extends Module {
	public static HudTheme INSTANCE;

	public final Setting.Color accent = add(new Setting.Color("Accent", 0.55f, false));

	public HudTheme() {
		super("HUD Theme", "The accent color used by in-game HUD elements (Keystrokes, Totem Pops, etc), independent of the menu theme.", Category.HUD, true);
		INSTANCE = this;
	}

	public int accent(int a, float offset) { return accent.rgb(a, offset); }
}
