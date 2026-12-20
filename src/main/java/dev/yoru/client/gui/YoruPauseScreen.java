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
	private static final boolean MODMENU = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("modmenu");
	private static final String[] ITEMS = MODMENU ? new String[] {"Back to game", "Yoru settings", "Options", "Mods", "Disconnect"} : new String[] {"Back to game", "Yoru settings", "Options", "Disconnect"};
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
		int lh = Math.min(64, Math.max(30, t - 14));
		if (dev.yoru.client.util.Logo.hasFull()) dev.yoru.client.util.Logo.drawFull(g, cx - dev.yoru.client.util.Logo.fullWidth(lh) / 2, t - lh - 8, lh);
		else g.centeredText(font, Component.literal("YORU CLIENT").withStyle(dev.yoru.client.Fonts.BIG), cx, t - 34, 0xFFFFFFFF);
		for (int i = 0; i < ITEMS.length; i++) {
			int x1 = cx - BW / 2, y1 = t + i * (BH + GAP);
			boolean hov = Render.hover(mx, my, x1, y1, x1 + BW, y1 + BH);
			hover[i] += ((hov ? 1 : 0) - hover[i]) * 0.25f;
			Render.round(g, x1, y1 + 1, x1 + BW, y1 + BH + 1, BH / 2, Render.alpha(0x000000, 50));
			Render.round(g, x1, y1, x1 + BW, y1 + BH, BH / 2, Render.alpha(Render.lerp(0xFF1E1822, 0xFFFFFFFF, hover[i] * 0.2f), 190));
			Render.outline(g, x1, y1, x1 + BW, y1 + BH, BH / 2, Render.alpha(0xFFFFFF, (int) (45 + 65 * hover[i])));
			g.centeredText(font, Component.literal(ITEMS[i]).withStyle(dev.yoru.client.Fonts.BOLD), cx, y1 + 7, 0xFFFFFFFF);
		}
	}

	/** Mod Menu normally adds its own button to the vanilla pause screen, which we replace; open its list directly (no compile-time dependency). */
	private void openMods() {
		try {
			minecraft.gui.setScreen((Screen) Class.forName("com.terraformersmc.modmenu.gui.ModsScreen").getConstructor(Screen.class).newInstance(this));
		} catch (ReflectiveOperationException | RuntimeException ex) {
			dev.yoru.client.YoruClient.LOG.warn("Could not open Mod Menu", ex);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		int cx = width / 2, t = top();
		for (int i = 0; i < ITEMS.length; i++) {
			int x1 = cx - BW / 2, y1 = t + i * (BH + GAP);
			if (!Render.hover(e.x(), e.y(), x1, y1, x1 + BW, y1 + BH)) continue;
			switch (ITEMS[i]) {
				case "Back to game" -> onClose();
				case "Yoru settings" -> minecraft.gui.setScreen(new ClickGui().parent(this));
				case "Options" -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options));
				case "Mods" -> openMods();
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
