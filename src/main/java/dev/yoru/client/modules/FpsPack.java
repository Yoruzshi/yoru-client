package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** One-click toggle for a bundled FPS resource pack (found by part of its file name). */
public class FpsPack extends Module {
	private final String key;
	public FpsPack(String name, String desc, String key) {
		super(name, desc, Category.PACKS, false);
		this.key = key;
	}

	@Override public void onEnable() { PackToggle.set(PackToggle.find(key), true); }
	@Override public void onDisable() { PackToggle.set(PackToggle.find(key), false); }
}
