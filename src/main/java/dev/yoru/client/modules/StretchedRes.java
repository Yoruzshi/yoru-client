package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Stretched resolution: renders the world as if the window had another aspect ratio, so it fills the whole screen (no black bars). */
public class StretchedRes extends Module {
	public static StretchedRes INSTANCE;
	private static final float[] RATIOS = {4f / 3f, 5f / 4f, 3f / 2f, 16f / 10f, 1f};
	public final Setting.Mode aspect = add(new Setting.Mode("Aspect", 0, "4:3", "5:4", "3:2", "16:10", "1:1"));

	public StretchedRes() { super("Stretched Res", "Stretches the game view like a 4:3 resolution would, filling the screen with no black bars.", Category.VISUALS, false); INSTANCE = this; }

	public float ratio() { return RATIOS[Math.max(0, Math.min(aspect.index, RATIOS.length - 1))]; }
}
