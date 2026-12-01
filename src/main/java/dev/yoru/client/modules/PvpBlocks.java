package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Opens Bauloo Styles (bundled with the client) for crystal, anchor, block and sky styles used in PvP. */
public class PvpBlocks extends Module {
	public PvpBlocks() {
		super("PvP Blocks", "Crystal, anchor, block, fire and sky styles for PvP, from the Bauloo Styles mod bundled with the client. Click to open its menu.", Category.VISUALS, false);
	}

	@Override
	public void onEnable() {
		setEnabled(false); // this is a shortcut button, not a toggle
		try {
			mc.gui.setScreen(new de.bauloo.styles.BaulooStylesConfigScreen(mc.gui.screen()));
		} catch (Throwable t) {
			dev.yoru.client.YoruClient.LOG.warn("PvP Blocks: Bauloo Styles is not loaded", t);
		}
	}
}
