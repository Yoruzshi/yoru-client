package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** One-click toggle for the bundled "Low Shield" pack: shrinks the shield so it blocks less of your view. */
public class LowShield extends Module {
	public LowShield() {
		super("Low Shield", "Shrinks the held shield so it blocks less of your screen.", Category.COMBAT, false);
	}

	@Override public void onEnable() { PackToggle.set(PackToggle.find("shield"), true); }
	@Override public void onDisable() { PackToggle.set(PackToggle.find("shield"), false); }
}
