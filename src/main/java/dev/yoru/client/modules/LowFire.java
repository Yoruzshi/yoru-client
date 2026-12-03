package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** One-click toggle for the bundled "Low on Fire" pack: shrinks the fire overlay. Separate from PvP Packs' sword/pickaxe/totem/crystal pickers. */
public class LowFire extends Module {
	public LowFire() {
		super("Low Fire", "Shrinks the fire overlay that covers your screen while burning.", Category.COMBAT, false);
	}

	@Override public void onEnable() { PackToggle.set(PackToggle.find("fire"), true); }
	@Override public void onDisable() { PackToggle.set(PackToggle.find("fire"), false); }
}
