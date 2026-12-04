package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Turns off the screen-edge darkening vignette. Restores your setting when disabled. */
public class NoVignette extends Module {
	private boolean saved;

	public NoVignette() { super("No Vignette", "Removes the dark screen-edge vignette.", Category.CLIENT, false); }

	@Override public void onEnable() { saved = mc.options.vignette().get(); mc.options.vignette().set(false); }
	@Override public void onDisable() { mc.options.vignette().set(saved); }
}
