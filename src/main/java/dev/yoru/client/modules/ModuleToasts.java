package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.List;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small "Name · Enabled" capsule that pops up when you switch a module with its keybind. */
public class ModuleToasts extends HudModule {
	public static ModuleToasts INSTANCE;
	private record Toast(String name, String desc, boolean on, long at, boolean text) {}
	private static final List<Toast> TOASTS = new ArrayList<>();
	private final Setting.Num duration = add(new Setting.Num("Duration (s)", 2, 1, 6, 0.5));
	private final Setting.Bool showDesc = add(new Setting.Bool("Show description", true));

	public ModuleToasts() {
		super("Notifications", "A capsule at the top of the screen when you turn a module on or off with its keybind.", true, 0.5, 0.15);
		INSTANCE = this;
	}

	/** Called by Module.toggle(), i.e. only for switches the player made. */
	public static void push(Module m, boolean on) {
		if (INSTANCE == null || !INSTANCE.isEnabled() || m instanceof HudModule || m == INSTANCE) return;
		if (mc.gui.screen() instanceof dev.yoru.client.gui.ClickGui) return;
		TOASTS.removeIf(t -> t.name.equals(m.name)); // flipping the same module twice replaces its toast
		TOASTS.add(new Toast(m.name, m.description, on, System.currentTimeMillis(), false));
		if (TOASTS.size() > 4) TOASTS.remove(0);
	}

	/** One-off message in the same capsule (e.g. "Waypoint saved"). */
	public static void say(String head, String sub) {
		if (INSTANCE == null || !INSTANCE.isEnabled()) return;
		TOASTS.removeIf(t -> t.name.equals(head));
		TOASTS.add(new Toast(head, sub, true, System.currentTimeMillis(), true));
		if (TOASTS.size() > 4) TOASTS.remove(0);
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		long now = System.currentTimeMillis(), life = (long) (duration.value * 1000);
		TOASTS.removeIf(t -> now - t.at > life);
		List<Toast> list = editor ? List.of(new Toast("Free Cam", "Fly the camera around without moving.", true, now, false)) : TOASTS;
		int y = 0, maxW = 80;
		for (Toast t : list) {
			long age = now - t.at;
			float a = editor ? 1f : Math.min(1f, Math.min(age / 150f, (life - age) / 250f)); // quick fade in, slower fade out
			String head = t.text ? t.name : t.name + "  ·  " + (t.on ? "Enabled" : "Disabled");
			String sub = showDesc.value ? trim(t.desc, 46) : "";
			int w = Math.max(Hud.width(head), Hud.width(sub)) + 28, hh = sub.isEmpty() ? 18 : 28;
			maxW = Math.max(maxW, w);
			int x = -w / 2 + 40, yy = y + (int) ((1 - a) * -6);
			int al = Math.max(0, Math.min(255, (int) (a * 255)));
			Hud.pill(g, x, yy, x + w, yy + hh);
			Render.round(g, x + 8, yy + 6, x + 14, yy + 12, 3, Render.alpha(t.on ? 0xFF55E08A : 0xFFE05566, al));
			Hud.text(g, head, x + 20, yy + 5, Render.alpha(0xFFFFFFFF, al));
			if (!sub.isEmpty()) Hud.text(g, sub, x + 20, yy + 16, Render.alpha(0xFFAAAAB8, al));
			y += hh + 4;
		}
		w = 80; h = Math.max(20, y);
	}

	private static String trim(String s, int max) { return s.length() <= max ? s : s.substring(0, max - 1) + "…"; }
}
