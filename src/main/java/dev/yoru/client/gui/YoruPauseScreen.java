package dev.yoru.client.gui;

import dev.yoru.client.modules.Theme;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** In-world Esc menu: centred logo and a stacked column of buttons, replacing the vanilla pause screen. */
public class YoruPauseScreen extends Screen {
	private static final String[] ITEMS = {"Back to game", "Yoru settings", "Options", "Disconnect"};
	private static final int BW = 160, BH = 22, GAP = 6;
	private final float[] hover = new float[ITEMS.length];

	public YoruPauseScreen() { super(Component.literal("Game menu")); }

	@Override public boolean isPauseScreen() { return true; }

	private int top() { return height / 2 - (ITEMS.length * (BH + GAP)) / 2 + 12; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY();
		g.fill(0, 0, width, height, 0xB0070610);
		int cx = width / 2, t = top();
		g.centeredText(font, Component.literal("YORU CLIENT").withStyle(dev.yoru.client.Fonts.BIG), cx, t - 34, 0xFFFFFFFF);
		for (int i = 0; i < ITEMS.length; i++) {
			int x1 = cx - BW / 2, y1 = t + i * (BH + GAP);
			boolean hov = Render.hover(mx, my, x1, y1, x1 + BW, y1 + BH);
			hover[i] += ((hov ? 1 : 0) - hover[i]) * 0.25f;
			Render.round(g, x1, y1, x1 + BW, y1 + BH, 3, Render.lerp(0xCC12101C, 0xCC2A2540, hover[i]));
			if (hover[i] > 0.02f) g.fill(x1, y1 + 3, x1 + 2, y1 + BH - 3, Theme.INSTANCE.accent((int) (255 * hover[i]), i * 0.08f));
			g.centeredText(font, Component.literal(ITEMS[i]).withStyle(dev.yoru.client.Fonts.BOLD), cx, y1 + 7, 0xFFFFFFFF);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		int cx = width / 2, t = top();
		for (int i = 0; i < ITEMS.length; i++) {
			int x1 = cx - BW / 2, y1 = t + i * (BH + GAP);
			if (!Render.hover(e.x(), e.y(), x1, y1, x1 + BW, y1 + BH)) continue;
			switch (i) {
				case 0 -> onClose();
				case 1 -> minecraft.gui.setScreen(new ClickGui().parent(this));
				case 2 -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options));
				default -> {
					if (minecraft.isMultiplayerServer()) { minecraft.disconnectFromWorld(Component.translatable("menu.disconnect")); minecraft.gui.setScreen(new TitleScreen()); }
					else minecraft.disconnectWithSavingScreen();
				}
			}
			return true;
		}
		return super.mouseClicked(e, doubleClick);
	}
}
