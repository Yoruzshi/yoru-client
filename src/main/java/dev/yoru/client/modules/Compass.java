package dev.yoru.client.modules;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Which way you are facing: N / NE / E ... plus the exact degrees. */
public class Compass extends HudModule {
	private static final String[] DIR = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

	public Compass() { super("Compass", "Shows the direction you are facing and the heading in degrees.", false, 0.5, 0.06); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		float heading = editor || mc.player == null ? 45f : ((mc.player.getYRot() + 180f) % 360f + 360f) % 360f; // 0 = north, 90 = east
		String s = DIR[Math.round(heading / 45f) % 8] + "  " + Math.round(heading) % 360 + "\u00B0";
		w = Hud.width(s) + 16;
		h = 16;
		Hud.pill(g, 0, 0, w, h);
		Hud.text(g, s, 8, 4, 0xFFFFFFFF);
	}
}
