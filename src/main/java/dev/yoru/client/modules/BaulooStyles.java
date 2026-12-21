package dev.yoru.client.modules;

import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.client.gui.screens.Screen;

/** Opens the menu of the bundled Bauloo Styles mod (by bauloo, separate from Yoru's own content). Turn on = open, then it flips back off. */
public class BaulooStyles extends Module {
	public BaulooStyles() {
		super("Bauloo Styles", "Crystal, anchor, armor, tool, fire and sky styles plus cosmetics, in the menu of the Bauloo Styles mod. Made by bauloo - discord.gg/bauloo. Turn on to open it.", Category.PACKS, false);
	}

	@Override
	public void onEnable() {
		mc.execute(() -> {
			try {
				Class<?> c = Class.forName("de.bauloo.styles.BaulooStylesConfigScreen");
				mc.gui.setScreen((Screen) c.getConstructor(Screen.class).newInstance(mc.gui.screen()));
			} catch (Throwable t) {
				YoruClient.LOG.warn("Bauloo Styles menu not available", t);
			}
			setEnabled(false);
		});
	}
}
