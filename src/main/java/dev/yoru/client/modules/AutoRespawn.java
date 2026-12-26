package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Skips the death screen: you respawn the tick you die. */
public class AutoRespawn extends Module {
	public AutoRespawn() {
		super("Auto Respawn", "Respawns instantly when you die, no death screen click needed.", Category.CLIENT, false);
	}

	@Override
	public void onTick() {
		if (mc.player != null && mc.player.isDeadOrDying()) mc.player.respawn();
	}
}
