package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.List;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small "Name · Enabled" capsule that pops up when you switch a module with its keybind. */
public class ModuleToasts extends HudModule {
	public static ModuleToasts INSTANCE;
	private record Toast(String name, String desc, boolean on, long at, boolean text) {}
	private static final List<Toast> TOASTS = new ArrayList<>();
	private final Setting.Num duration = add(new Setting.Num("Time on screen (s)", 5, 1, 10, 0.5));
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

	private static int fa(int c, float a) { return Render.alpha(c, (int) ((c >>> 24) * Math.max(0f, Math.min(1f, a)))); }

	private static int tw(String s, net.minecraft.network.chat.Style st) { return mc.font.width(net.minecraft.network.chat.Component.literal(s).withStyle(st)); }

	private static void txt(GuiGraphicsExtractor g, String s, net.minecraft.network.chat.Style st, int x, int y, int c) {
		g.text(mc.font, net.minecraft.network.chat.Component.literal(s).withStyle(st), x, y, c);
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		long now = System.currentTimeMillis(), life = (long) (duration.value * 1000);
		TOASTS.removeIf(t -> now - t.at > life);
		List<Toast> list = editor ? List.of(new Toast("Waypoint saved", "Place 1  ·  120, 64, -300", true, now, true)) : TOASTS;
		int y = 0, maxW = 80;
		for (Toast t : list) {
			long age = now - t.at;
			float a = editor ? 1f : Math.min(1f, Math.min(age / 220f, (life - age) / 300f));
			float left = editor ? .7f : 1f - age / (float) life; // the line at the bottom empties until the toast goes
			String head = t.text ? t.name : t.name + "  ·  " + (t.on ? "On" : "Off");
			String sub = showDesc.value ? trim(t.desc, 52) : "";
			int h = sub.isEmpty() ? 26 : 38, r = h / 2;
			int w = Math.max(tw(head, dev.yoru.client.Fonts.BOLD), tw(sub, dev.yoru.client.Fonts.UI)) + 52;
			maxW = Math.max(maxW, w);
			int x = -w / 2 + 40, yy = y + (int) ((1 - a) * -8);
			int good = t.on ? 0xFF4ADE80 : 0xFFF87171;
			Render.round(g, x - 2, yy, x + w + 2, yy + h + 4, r + 2, fa(0x30000000, a)); // soft shadow
			Render.round(g, x, yy, x + w, yy + h, r, fa(0xEB0F1117, a));
			Render.outline(g, x, yy, x + w, yy + h, r, fa(0x2EFFFFFF, a));
			int cx = x + r, cy = yy + (sub.isEmpty() ? h / 2 : h / 2 - 3), br = 9;
			Render.round(g, cx - br, cy - br, cx + br, cy + br, br, fa(good & 0x00FFFFFF | 0x33000000, a));
			Render.round(g, cx - 6, cy - 6, cx + 6, cy + 6, 6, fa(good, a));
			int ink = fa(0xFF0F1117, a);
			if (t.on) for (int i = 0; i < 3; i++) { g.fill(cx - 3 + i, cy + i - 1, cx - 2 + i, cy + i + 1, ink); } // check: short stroke
			if (t.on) for (int i = 0; i < 5; i++) { g.fill(cx + i, cy + 1 - i, cx + i + 1, cy + 3 - i, ink); }
			if (!t.on) for (int i = -2; i <= 2; i++) { g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, ink); g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, ink); }
			int tx = x + r + br + 8;
			txt(g, head, dev.yoru.client.Fonts.BOLD, tx, yy + (sub.isEmpty() ? h / 2 - 4 : 7), fa(0xFFFFFFFF, a));
			if (!sub.isEmpty()) txt(g, sub, dev.yoru.client.Fonts.UI, tx, yy + 19, fa(0xFFA4A9B8, a));
			int lx1 = x + r, lx2 = x + w - r, ly = yy + h - 4;
			g.fill(lx1, ly, lx2, ly + 2, fa(0x22FFFFFF, a));
			g.fill(lx1, ly, lx1 + (int) ((lx2 - lx1) * Math.max(0f, left)), ly + 2, fa(good, a));
			y += h + 8;
		}
		w = 80; h = Math.max(20, y);
	}

	private static String trim(String s, int max) { return s.length() <= max ? s : s.substring(0, max - 1) + "…"; }
}
