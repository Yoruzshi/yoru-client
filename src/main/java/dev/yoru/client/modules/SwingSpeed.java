package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Changes how fast your hand swing animation plays (visual only). */
public class SwingSpeed extends Module {
	public static SwingSpeed INSTANCE;
	public final Setting.Num speed = add(new Setting.Num("Speed", 0.7, 0.2, 3, 0.05));

	public SwingSpeed() {
		super("Swing Speed", "Change how fast your hand swings. Slow it down for smooth cinematic hits or speed it up for snappy ones.", Category.VISUALS, false);
		INSTANCE = this;
	}

	public int apply(int duration) { return Math.max(1, Math.round(duration / speed.f())); }
}
