package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Client-side time of day. The ClientClockInstance mixin asks {@link #override} for the clock reading. */
public class TimeChanger extends Module {
	public static TimeChanger INSTANCE;
	private static final int[] TICKS = { 1000, 6000, 12500, 13000, 18000, 18000, 23000 };
	public final Setting.Mode time = add(new Setting.Mode("Time", 1, "Morning", "Noon", "Sunset", "Dusk", "Midnight", "Midnight (dark)", "Sunrise", "Custom"));
	public final Setting.Num custom = add(new Setting.Num("Custom (0-24000)", 6000, 0, 24000, 250));
	public final Setting.Bool cycle = add(new Setting.Bool("Let time pass", false));
	private long spent;

	public TimeChanger() { super("Time Changer", "Pick the time of day you see (sun, moon, sky colour), whatever the server's clock says. Only you see it.", Category.SKY, false); INSTANCE = this; }

	@Override public void onTick() { if (cycle.value) spent++; }

	/** Clock ticks to show, or -1 when this module should leave the real clock alone. */
	public static long override(long real) {
		var m = INSTANCE;
		if (m == null || !m.isEnabled()) return -1;
		int idx = m.time.index;
		long t = idx >= TICKS.length ? (long) m.custom.value : TICKS[idx];
		return Math.floorDiv(real, 24000L) * 24000L + Math.floorMod(t + m.spent, 24000L);
	}
}
