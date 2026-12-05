package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.resources.Identifier;

/** Keeps vanilla's own blur post-chain (the one used behind the pause menu) active all the time for a soft, dreamy look. */
public class MotionBlur extends Module {
	private static final Identifier BLUR = Identifier.fromNamespaceAndPath("minecraft", "blur");

	public MotionBlur() { super("Motion Blur", "Applies a soft screen blur while you play, like a client-wide depth-of-field effect.", Category.WORLD, false); }

	@Override
	public void onTick() {
		var req = mc.gameRenderer.getRequestedPostEffects();
		if (!req.contains(BLUR)) req.add(BLUR);
	}

	@Override
	public void onDisable() {
		mc.gameRenderer.getRequestedPostEffects().remove(BLUR);
	}
}
