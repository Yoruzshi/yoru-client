package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A pulsing red edge flash when your health drops below the threshold. */
public class LowHealthWarning extends Module {
	public static LowHealthWarning INSTANCE;
	private final Setting.Num threshold = add(new Setting.Num("Threshold (hearts)", 6, 1, 20, 1));
	private final Setting.Num speed = add(new Setting.Num("Pulse speed", 3, 0.5, 8, 0.5));

	public LowHealthWarning() {
		super("Low Health Warning", "Flashes the screen edges red when your health drops below the threshold.", Category.CLIENT, false);
		INSTANCE = this;
	}

	public void draw(GuiGraphicsExtractor g) {
		if (!isEnabled() || mc.player == null || mc.player.getHealth() > threshold.value) return;
		float t = (float) (0.35 + 0.35 * Math.sin(System.currentTimeMillis() / 1000.0 * speed.value));
		int w = g.guiWidth(), h = g.guiHeight(), edge = Math.max(24, h / 6);
		for (int i = 0; i < edge; i++) {
			int a = (int) (t * 255 * (1 - i / (float) edge));
			int c = (a << 24) | 0xFF2222;
			g.fill(0, i, w, i + 1, c);
			g.fill(0, h - i - 1, w, h - i, c);
			g.fill(i, 0, i + 1, h, c);
			g.fill(w - i - 1, 0, w - i, h, c);
		}
	}
}
