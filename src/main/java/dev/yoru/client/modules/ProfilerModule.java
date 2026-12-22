package dev.yoru.client.modules;

import dev.yoru.client.Profiler;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

public class ProfilerModule extends Module {
	public ProfilerModule() {
		super("Profiler", "Shows how much time each Yoru module costs (ms per second, top 10). Turn it on, play a bit, then turn off the ones near the top that you do not need.", Category.CLIENT, false);
	}

	@Override public void onEnable() { Profiler.on = true; }
	@Override public void onDisable() { Profiler.on = false; }
}
