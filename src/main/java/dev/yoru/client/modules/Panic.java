package dev.yoru.client.modules;

import dev.yoru.client.Config;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;

/** One key (End by default) that switches every other module off at once - the look of the client stays. */
public class Panic extends Module {
	public Panic() {
		super("Panic", "Press its key (End by default) to turn every module off instantly, e.g. before a screenshot or a server check.", Category.CLIENT, false);
		keyBind = 269; // GLFW_KEY_END
	}

	@Override
	public void onEnable() {
		for (Module m : ModuleManager.MODULES) if (m != this && !(m instanceof Theme) && !(m instanceof HudTheme) && !(m instanceof MainMenu)) m.setEnabled(false);
		setEnabled(false);
		Config.save();
	}
}
