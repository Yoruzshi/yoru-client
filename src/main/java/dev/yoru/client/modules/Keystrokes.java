package dev.yoru.client.modules;

import java.util.ArrayDeque;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Render;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** WASD, space and mouse buttons with CPS. */
public class Keystrokes extends HudModule {
	private final Setting.Bool cps = add(new Setting.Bool("Show CPS", true));
	private final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
	private boolean wasLeft, wasRight;

	public Keystrokes() { super("Keystrokes", "Shows the keys and clicks you press, with your CPS.", false, 0.01, 0.4); }

	// shortcut: clicks are sampled once per tick, so >20 CPS undercounts; hook mouse input if that matters.
	@Override
	public void onTick() {
		long now = System.currentTimeMillis();
		boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
		if (l && !wasLeft) left.add(now);
		if (r && !wasRight) right.add(now);
		wasLeft = l;
		wasRight = r;
		while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
		while (!right.isEmpty() && now - right.peek() > 1000) right.poll();
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		int k = 22, gap = 2;
		w = k * 3 + gap * 2;
		h = k * 3 + gap * 2 + 14;
		key(g, mc.options.keyUp, "W", k + gap, 0, k, k);
		key(g, mc.options.keyLeft, "A", 0, k + gap, k, k);
		key(g, mc.options.keyDown, "S", k + gap, k + gap, k, k);
		key(g, mc.options.keyRight, "D", (k + gap) * 2, k + gap, k, k);
		int half = (w - gap) / 2;
		key(g, mc.options.keyAttack, cps.value ? left.size() + " CPS" : "LMB", 0, (k + gap) * 2, half, k);
		key(g, mc.options.keyUse, cps.value ? right.size() + " CPS" : "RMB", half + gap, (k + gap) * 2, half, k);
		key(g, mc.options.keyJump, "___", 0, (k + gap) * 3, w, 12);
	}

	private void key(GuiGraphicsExtractor g, KeyMapping km, String label, int x, int y, int kw, int kh) {
		boolean down = km.isDown();
		Theme t = Theme.INSTANCE;
		Render.round(g, x, y, x + kw, y + kh, 4, down ? t.accent(200, x / 100f) : t.panel());
		g.centeredText(mc.font, label, x + kw / 2, y + (kh - 8) / 2, down ? 0xFF000000 : 0xFFFFFFFF);
	}
}
