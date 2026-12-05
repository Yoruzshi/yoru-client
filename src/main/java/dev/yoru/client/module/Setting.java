package dev.yoru.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public abstract class Setting {
	public final String name;
	public boolean hidden;

	protected Setting(String name) { this.name = name; }

	public abstract JsonElement save();
	public abstract void load(JsonElement e);
	public abstract void reset();

	public static class Bool extends Setting {
		public final boolean def;
		public boolean value;
		public Bool(String name, boolean def) { super(name); this.def = def; this.value = def; }
		public JsonElement save() { return new JsonPrimitive(value); }
		public void load(JsonElement e) { value = e.getAsBoolean(); }
		public void reset() { value = def; }
	}

	public static class Num extends Setting {
		public final double min, max, step, def;
		public double value;
		public Num(String name, double def, double min, double max, double step) {
			super(name); this.def = def; this.value = def; this.min = min; this.max = max; this.step = step;
		}
		public void set(double v) { value = Math.max(min, Math.min(max, Math.round(v / step) * step)); }
		public int i() { return (int) Math.round(value); }
		public float f() { return (float) value; }
		public JsonElement save() { return new JsonPrimitive(value); }
		public void load(JsonElement e) { set(e.getAsDouble()); }
		public void reset() { value = def; }
	}

	public static class Mode extends Setting {
		public String[] modes;
		public final int def;
		private String wanted; // saved choice not in the list yet (lists filled at runtime)
		public int index;
		/** How the menu shows it: a ‹ › pill (default), a row of segments, or a grid of preview tiles. */
		public enum Look { PILL, SEGMENTS, TILES }
		public Look look = Look.PILL;
		/** Paints the preview of option i centred at (cx, cy) for the tile look. */
		public interface Preview { void paint(net.minecraft.client.gui.GuiGraphicsExtractor g, int i, int cx, int cy, boolean selected); }
		public Preview preview;
		public Mode(String name, int def, String... modes) { super(name); this.modes = modes; this.def = def; this.index = def; }
		public Mode segments() { look = Look.SEGMENTS; return this; }
		public Mode tiles(Preview p) { look = Look.TILES; preview = p; return this; }
		public String get() { return modes[index]; }
		public boolean is(String m) { return get().equals(m); }
		public void cycle(int dir) { wanted = null; index = Math.floorMod(index + dir, modes.length); }
		public JsonElement save() { return new JsonPrimitive(wanted != null ? wanted : get()); }
		public void load(JsonElement e) {
			String s = e.getAsString();
			wanted = s;
			for (int i = 0; i < modes.length; i++) if (modes[i].equals(s)) { index = i; wanted = null; }
		}
		/** Replaces the options (e.g. files found on disk), keeping the current or saved choice when it is still there. */
		public void setModes(String... m) {
			String cur = wanted != null ? wanted : get();
			modes = m; index = 0; wanted = cur;
			for (int i = 0; i < m.length; i++) if (m[i].equals(cur)) { index = i; wanted = null; }
		}
		public void pick(int i) { wanted = null; index = i; }
		public void reset() { index = def; wanted = null; }
	}

	/** Color stored as hue (0-1) + "rainbow" flag; alpha handled by callers. */
	public static class Color extends Setting {
		public final float defHue;
		public final boolean defRainbow;
		public float hue;
		public boolean rainbow;
		public float sat = 0.75f; // 0 = white/gray regardless of hue
		public float brightness = 1f; // 0 = black, 1 = full brightness, lets the picker reach white
		public Color(String name, float hue, boolean rainbow) { super(name); defHue = hue; defRainbow = rainbow; this.hue = hue; this.rainbow = rainbow; }
		public int rgb(int alpha, float offset) {
			float h = rainbow ? (System.currentTimeMillis() % 4000L) / 4000f + offset : hue;
			return (alpha << 24) | (java.awt.Color.HSBtoRGB(h, sat, brightness) & 0xFFFFFF);
		}
		public JsonElement save() { return new JsonPrimitive(hue + (rainbow ? ":rgb" : "") + ":s=" + sat + ":v=" + brightness); }
		public void load(JsonElement e) {
			String s = e.getAsString();
			rainbow = s.contains(":rgb");
			int si = s.indexOf(":s=");
			int vi = s.indexOf(":v=");
			sat = si >= 0 ? Float.parseFloat(s.substring(si + 3, vi >= 0 ? vi : s.length())) : 0.75f;
			brightness = vi >= 0 ? Float.parseFloat(s.substring(vi + 3)) : 1f;
			hue = Float.parseFloat(s.replace(":rgb", "").split(":s=")[0]);
		}
		public void reset() { hue = defHue; rainbow = defRainbow; sat = 0.75f; brightness = 1f; }
	}
}
