package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Forces real client-side weather (vanilla rain/thunder system - real droplets, sound, fog tint), ignoring what the server sends. */
public class Weather extends Module {
	public final Setting.Mode type = add(new Setting.Mode("Type", 0, "Clear", "Rain", "Thunder"));

	public Weather() { super("Weather", "Force real rain, thunder or clear skies client-side, no matter what the server has set.", Category.SKY, false); }

	@Override
	public void onTick() {
		if (mc.level == null) return;
		mc.level.setRainLevel(type.is("Clear") ? 0f : 1f);
		mc.level.setThunderLevel(type.is("Thunder") ? 1f : 0f);
	}

	@Override
	public void onDisable() {
		// otherwise the forced level sticks around after turning the module off - the server doesn't keep pushing
		// weather updates on its own, so nothing else resets it.
		if (mc.level != null) { mc.level.setRainLevel(0f); mc.level.setThunderLevel(0f); }
	}
}
