package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Hold W and you sprint - no need to double-tap or hold the sprint key. */
public class ToggleSprint extends Module {
	public ToggleSprint() {
		super("Toggle Sprint", "Sprints for you while you walk forward. Stops when you sneak or stand still.", Category.CLIENT, false);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.gui.screen() != null) return;
		if (mc.options.keyUp.isDown() && !mc.options.keyShift.isDown()) mc.options.keySprint.setDown(true);
	}
}
