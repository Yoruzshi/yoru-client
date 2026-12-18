package dev.yoru.client.util;

import dev.yoru.client.modules.HudTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared look for HUD pills. */
public final class Hud {
	private Hud() {}

	public static void pill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) {
		HudTheme t = HudTheme.INSTANCE;
		if (t == null) { Render.round(g, x1, y1, x2, y2, 5, 0xA010131B); return; }
		Render.round(g, x1, y1, x2, y2, 5, t.panel());
		Render.outline(g, x1, y1, x2, y2, 5, t.accent((int) (t.outlineOpacity.value * 255), x1 / 300f));
	}

	public static int text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
		var c = net.minecraft.network.chat.Component.literal(s).withStyle(dev.yoru.client.Fonts.UI);
		g.text(Minecraft.getInstance().font, c, x, y, color);
		return Minecraft.getInstance().font.width(c);
	}

	public static int width(String s) { return Minecraft.getInstance().font.width(net.minecraft.network.chat.Component.literal(s).withStyle(dev.yoru.client.Fonts.UI)); }
}
