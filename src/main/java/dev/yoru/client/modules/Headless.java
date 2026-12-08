package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Fully hides your head model (not an overlay - the actual model part isn't rendered), only for your own view. */
public class Headless extends Module {
	public static Headless INSTANCE;

	public Headless() {
		super("Headless", "Removes your head entirely, just the body - only you see it.", Category.COSMETICS, false);
		INSTANCE = this;
	}
}
