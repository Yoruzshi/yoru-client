package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Press-to-toggle sneak and sprint instead of hold-to-keep, using vanilla's own accessibility options. */
public class ToggleKeys extends Module {
	private final Setting.Bool sneak = add(new Setting.Bool("Toggle sneak", true));
	private final Setting.Bool sprint = add(new Setting.Bool("Toggle sprint", true));
	private boolean savedSneak, savedSprint;

	public ToggleKeys() { super("Toggle Keys", "Tap shift/sprint to toggle them on, instead of holding the key down.", Category.CLIENT, false); }

	@Override
	public void onEnable() {
		savedSneak = mc.options.toggleCrouch().get();
		savedSprint = mc.options.toggleSprint().get();
		apply();
	}

	@Override
	public void onDisable() {
		mc.options.toggleCrouch().set(savedSneak);
		mc.options.toggleSprint().set(savedSprint);
	}

	@Override public void onTick() { apply(); }

	private void apply() {
		mc.options.toggleCrouch().set(sneak.value);
		mc.options.toggleSprint().set(sprint.value);
	}
}
