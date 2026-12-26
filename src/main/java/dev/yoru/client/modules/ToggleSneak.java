package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Turn it on with its key and you keep sneaking hands-free until you turn it off. */
public class ToggleSneak extends Module {
	public ToggleSneak() {
		super("Toggle Sneak", "Keeps you sneaking without holding the key. Bind it in the menu and tap it to switch.", Category.CLIENT, false);
	}

	@Override
	public void onTick() {
		if (mc.player != null && mc.gui.screen() == null) mc.options.keyShift.setDown(true);
	}

	@Override
	public void onDisable() {
		if (mc.options != null) mc.options.keyShift.setDown(false);
	}
}
