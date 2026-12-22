package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Replaces the vanilla crosshair. Styles are picked from preview tiles in the menu. */
public class Crosshair extends Module {
	public static Crosshair INSTANCE;
	private static final String[] STYLES = {"Default", "Dot", "Cross", "Circle", "Corners", "X", "Cross + Dot", "T", "PvP 2"};
	private final Setting.Mode style = add(new Setting.Mode("Style", 2, STYLES).tiles(this::preview));
	private final Setting.Color color = add(new Setting.Color("Color", 0.92f, false));
	private final Setting.Mode preset = add(new Setting.Mode("Size", 1, "Small", "Medium", "Large", "Custom").segments());
	private final Setting.Num size = add(new Setting.Num("Length", 10, 2, 40, 1));
	private final Setting.Num gap = add(new Setting.Num("Gap", 4, 0, 30, 1));
	private final Setting.Num thick = add(new Setting.Num("Thickness", 2, 1, 10, 1));
	private final Setting.Bool outline = add(new Setting.Bool("Outline", true));
	private final Setting.Bool dynamic = add(new Setting.Bool("Dynamic gap", true));
	private static final String[] PVP2 = {"", "", "", ".......#", "....##.#.##", "....#..#..#", "", "...###.#.###", "", "....#..#..#", "....##.#.##", ".......#"};
	private static final int[][] PRESETS = {{5, 2, 1}, {10, 4, 2}, {16, 6, 3}};
	private float spread;
	private int lastPreset = -1;
	private final double[] applied = new double[3];

	public Crosshair() {
		super("Crosshair", "Your own crosshair, drawn in real pixels so it stays sharp. Pick a style tile, a color and a size.", Category.HUD, false);
		INSTANCE = this;
	}

	/** Size presets write the sliders; moving a slider by hand switches the preset to Custom. */
	private void syncPreset() {
		int p = preset.index;
		if (p != lastPreset && p < 3) { size.value = PRESETS[p][0]; gap.value = PRESETS[p][1]; thick.value = PRESETS[p][2]; }
		else if (p < 3 && (size.value != applied[0] || gap.value != applied[1] || thick.value != applied[2])) preset.index = 3;
		lastPreset = preset.index;
		applied[0] = size.value; applied[1] = gap.value; applied[2] = thick.value;
	}

	public void draw(GuiGraphicsExtractor g) {
		syncPreset();
		if (!mc.options.getCameraType().isFirstPerson()) return;
		// draw in real screen pixels so it stays sharp on any GUI scale
		float gs = g.guiWidth() > 0 ? (float) mc.getWindow().getWidth() / g.guiWidth() : 1f;
		g.pose().pushMatrix();
		g.pose().scale(1 / gs);
		int cx = Math.round(g.guiWidth() * gs / 2), cy = Math.round(g.guiHeight() * gs / 2);
		float target = dynamic.value && mc.player != null ? (float) Math.min(8, mc.player.getDeltaMovement().horizontalDistance() * 24) : 0;
		spread += (target - spread) * 0.2f;
		paint(g, style.get(), cx, cy, size.i(), gap.i() + Math.round(spread), thick.i(), color.rgb(255, 0), outline.value);
		g.pose().popMatrix();
	}

	/** Menu tile: the style at a fixed small size in the chosen color. */
	private void preview(GuiGraphicsExtractor g, int i, int cx, int cy, boolean selected) {
		syncPreset();
		paint(g, STYLES[i], cx, cy, 4, 2, 1, selected ? color.rgb(255, 0) : 0xFFE6E4EE, false);
	}

	public static void paint(GuiGraphicsExtractor g, String st, int cx, int cy, int s, int gp, int t, int c, boolean outline) {
		int h0 = t / 2;
		switch (st) {
			case "Default" -> { // the vanilla look: a thin plus with no gap
				bar(g, cx - 4, cy, cx + 5, cy + 1, c, outline);
				bar(g, cx, cy - 4, cx + 1, cy + 5, c, outline);
			}
			case "Dot" -> dot(g, cx, cy, Math.max(2, t + 1), c, outline);
			case "Cross", "Cross + Dot", "T" -> {
				bar(g, cx - gp - s, cy - h0, cx - gp, cy - h0 + t, c, outline);
				bar(g, cx + gp + 1, cy - h0, cx + gp + 1 + s, cy - h0 + t, c, outline);
				if (!st.equals("T")) bar(g, cx - h0, cy - gp - s, cx - h0 + t, cy - gp, c, outline);
				bar(g, cx - h0, cy + gp + 1, cx - h0 + t, cy + gp + 1 + s, c, outline);
				if (st.equals("Cross + Dot")) dot(g, cx, cy, Math.max(2, t), c, outline);
			}
			case "Corners" -> { // four brackets around the centre
				int r = gp + s;
				for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
					int x = cx + sx * r, y = cy + sy * r, l = Math.max(2, s * 2 / 3);
					bar(g, Math.min(x, x - sx * l), sy < 0 ? y : y - t + 1, Math.max(x, x - sx * l) + 1, sy < 0 ? y + t : y + 1, c, outline);
					bar(g, sx < 0 ? x : x - t + 1, Math.min(y, y - sy * l), sx < 0 ? x + t : x + 1, Math.max(y, y - sy * l) + 1, c, outline);
				}
			}
			case "PvP 2" -> { // pixel crosshair "PvP Crosshair 2" by Bonso08 (pixel layout from the pack the user supplied), scaled by Thickness
				int k = Math.max(1, t);
				for (int row = 0; row < PVP2.length; row++) {
					String line = PVP2[row];
					for (int col = 0; col < line.length(); col++) {
						if (line.charAt(col) != '#') continue;
						int end = col; while (end + 1 < line.length() && line.charAt(end + 1) == '#') end++;
						int x1 = cx + (col - 7) * k - k / 2, y1 = cy + (row - 7) * k - k / 2;
						bar(g, x1, y1, x1 + (end - col + 1) * k, y1 + k, c, outline);
						col = end;
					}
				}
			}
			case "X" -> {
				for (int i = gp; i < gp + s; i++) {
					bar(g, cx + i, cy + i, cx + i + t, cy + i + t, c, false); bar(g, cx - i - t, cy + i, cx - i, cy + i + t, c, false);
					bar(g, cx + i, cy - i - t, cx + i + t, cy - i, c, false); bar(g, cx - i - t, cy - i - t, cx - i, cy - i, c, false);
				}
			}
			case "Circle" -> {
				int r = gp + s / 2 + 1, n = Math.max(32, r * 10);
				for (int i = 0; i < n; i++) {
					double a = Math.PI * 2 * i / n;
					int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
					g.fill(x, y, x + t, y + t, c);
				}
			}
			default -> {}
		}
	}

	private static void dot(GuiGraphicsExtractor g, int cx, int cy, int d, int c, boolean outline) {
		bar(g, cx - d / 2, cy - d / 2, cx - d / 2 + d, cy - d / 2 + d, c, outline);
	}

	private static void bar(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int c, boolean outline) {
		if (outline) g.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xC0000000);
		g.fill(x1, y1, x2, y2, c);
	}
}
