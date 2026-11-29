package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Replaces the vanilla crosshair. */
public class Crosshair extends Module {
	public static Crosshair INSTANCE;
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Cross", "Dot", "Circle", "Cross + Dot", "T", "X"));
	private final Setting.Color color = add(new Setting.Color("Color", 0.92f, false));
	private final Setting.Num size = add(new Setting.Num("Size", 5, 1, 15, 1));
	private final Setting.Num gap = add(new Setting.Num("Gap", 2, 0, 10, 1));
	private final Setting.Num thick = add(new Setting.Num("Thickness", 1, 1, 4, 1));
	private final Setting.Bool outline = add(new Setting.Bool("Outline", true));
	private final Setting.Bool dynamic = add(new Setting.Bool("Dynamic gap", true));
	private float spread;

	public Crosshair() {
		super("Crosshair", "Your own crosshair: style, size, gap, color.", Category.HUD, false);
		INSTANCE = this;
	}

	public void draw(GuiGraphicsExtractor g) {
		if (!mc.options.getCameraType().isFirstPerson()) return;
		int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
		float target = dynamic.value && mc.player != null ? (float) Math.min(4, mc.player.getDeltaMovement().horizontalDistance() * 12) : 0;
		spread += (target - spread) * 0.2f;
		int c = color.rgb(255, 0), s = size.i(), gp = gap.i() + Math.round(spread), t = thick.i();
		String st = style.get();
		if (st.equals("Dot") || st.equals("Cross + Dot")) bar(g, cx - t / 2, cy - t / 2, cx - t / 2 + Math.max(2, t), cy - t / 2 + Math.max(2, t), c);
		if (st.equals("Cross") || st.equals("Cross + Dot") || st.equals("T")) {
			int h0 = t / 2;
			bar(g, cx - gp - s, cy - h0, cx - gp, cy - h0 + t, c);
			bar(g, cx + gp + 1, cy - h0, cx + gp + 1 + s, cy - h0 + t, c);
			if (!st.equals("T")) bar(g, cx - h0, cy - gp - s, cx - h0 + t, cy - gp, c);
			bar(g, cx - h0, cy + gp + 1, cx - h0 + t, cy + gp + 1 + s, c);
		}
		if (st.equals("X")) for (int i = gp; i < gp + s; i++) {
			bar(g, cx + i, cy + i, cx + i + t, cy + i + t, c); bar(g, cx - i - t, cy + i, cx - i, cy + i + t, c);
			bar(g, cx + i, cy - i - t, cx + i + t, cy - i, c); bar(g, cx - i - t, cy - i - t, cx - i, cy - i, c);
		}
		if (st.equals("Circle")) {
			int r = gp + s / 2 + 1, n = Math.max(16, r * 8);
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n;
				int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
				g.fill(x, y, x + t, y + t, c);
			}
		}
	}

	private void bar(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int c) {
		if (outline.value) g.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xC0000000);
		g.fill(x1, y1, x2, y2, c);
	}
}
