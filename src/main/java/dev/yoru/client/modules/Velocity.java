package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Ignores the knockback push the server sends you (the packet is dropped). The check lives in ClientPacketListenerMixin. */
public class Velocity extends Module {
	public static Velocity INSTANCE;

	public Velocity() {
		super("Velocity", "Cancels knockback: hits and explosions push you much less. Most servers ban this - use only where it is allowed.", Category.COMBAT, false);
		INSTANCE = this;
	}
}
