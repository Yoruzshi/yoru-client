package dev.yoru.client.modules;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Coords extends HudModule {
	private final Setting.Bool direction = add(new Setting.Bool("Direction", true));

	public Coords() { super("Coordinates", "Your X Y Z position and the direction you face.", true, 0.5, 0.06); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		String s = "x 0  y 64  z 0";
		if (AntiLeak.INSTANCE != null && AntiLeak.INSTANCE.isEnabled()) s = "x •••  y •••  z •••";
		else if (mc.player != null) {
			s = "x " + mc.player.getBlockX() + "  y " + mc.player.getBlockY() + "  z " + mc.player.getBlockZ();
			if (direction.value) s += "  " + mc.player.getDirection().getName().toUpperCase().charAt(0);
		}
		w = Hud.width(s) + 16;
		h = 16;
		Hud.pill(g, 0, 0, w, h);
		Hud.text(g, s, 8, 4, 0xFFFFFFFF);
	}
}
