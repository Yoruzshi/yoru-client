package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** One-click toggle for the Modrinth "Clean Deepslate" pack (the one with a space in its file name). */
public class CleanDeepslate extends Module {
	public CleanDeepslate() {
		super("Clean Deepslate", "Cleaner, calmer deepslate textures, on or off with one click.", Category.WORLD, false);
	}

	@Override public void onEnable() { PackToggle.set(PackToggle.find("clean deepslate"), true); }
	@Override public void onDisable() { PackToggle.set(PackToggle.find("clean deepslate"), false); }
}
