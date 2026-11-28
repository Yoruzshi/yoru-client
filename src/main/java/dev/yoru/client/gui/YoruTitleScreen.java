package dev.yoru.client.gui;

import java.util.Random;

import dev.yoru.client.YoruClient;
import dev.yoru.client.modules.MainMenu;
import dev.yoru.client.modules.Theme;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Sober-style title screen that still says MINECRAFT. */
public class YoruTitleScreen extends Screen {
	public static final Style TITLE_STYLE = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(YoruClient.ID, "title")));
	private static final String[] LABELS = {"Singleplayer", "Multiplayer", "Options", "Quit"};
	private static final int BW = 200, BH = 22;

	private final float[][] snow = new float[90][3];
	private final float[][] stars = new float[70][3];
	private long start;

	public YoruTitleScreen() {
		super(Component.literal("Minecraft"));
		Random r = new Random();
		for (float[] s : snow) { s[0] = r.nextFloat(); s[1] = r.nextFloat(); s[2] = 0.3f + r.nextFloat(); }
		for (float[] s : stars) { s[0] = r.nextFloat(); s[1] = r.nextFloat() * 0.6f; s[2] = r.nextFloat() * 6.28f; }
	}

	@Override
	protected void init() { if (start == 0) start = System.currentTimeMillis(); }

	@Override
	public boolean shouldCloseOnEsc() { return false; }

	private float intro() { return Math.min(1f, (System.currentTimeMillis() - start) / 900f); }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
		Theme t = Theme.INSTANCE;
		long now = System.currentTimeMillis();
		// night gradient, 1px rows so there is no banding
		for (int y = 0; y < height; y++) g.fill(0, y, width, y + 1, Render.lerp(0xFF05060C, 0xFF14182A, y / (float) height));
		// soft radial accent glow: stacked low-alpha ellipses built from rows
		float glow = (float) (Math.sin(now / 2500.0) * 0.5 + 0.5);
		int cx = width / 2, cy = height / 3, ga = (int) (3 + glow * 3);
		for (int k = 1; k <= 8; k++) {
			float rx = width * 0.07f * k, ry = height * 0.045f * k;
			for (int y = (int) -ry; y <= ry; y++) {
				int half = (int) (rx * Math.sqrt(1 - (y / ry) * (y / ry)));
				g.fill(cx - half, cy + y, cx + half, cy + y + 1, t.accent(ga, 0));
			}
		}
		if (MainMenu.INSTANCE.stars.value) {
			for (float[] s : stars) {
				int a = (int) (120 + 120 * Math.sin(now / 700.0 + s[2]));
				int x = (int) (s[0] * width), y = (int) (s[1] * height);
				g.fill(x, y, x + 1, y + 1, Render.alpha(0xFFFFFF, a));
			}
		}
		if (MainMenu.INSTANCE.snow.value) {
			for (float[] s : snow) {
				s[1] += 0.0009f * s[2];
				s[0] += (float) Math.sin(now / 1500.0 + s[2] * 5) * 0.0003f;
				if (s[1] > 1) { s[1] = 0; s[0] = (float) Math.random(); }
				int x = (int) (s[0] * width), y = (int) (s[1] * height), sz = s[2] > 1 ? 2 : 1;
				g.fill(x, y, x + sz, y + sz, Render.alpha(0xFFFFFF, (int) (90 + 100 * (s[2] - 0.3f))));
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		float in = intro();
		int fade = (int) (255 * in);
		int cy = height / 2 - 70 + (int) ((1 - in) * 20);

		// big MINECRAFT title
		Component title = Component.literal("MINECRAFT").withStyle(TITLE_STYLE);
		float sc = Math.min(4.5f, width / 180f);
		g.pose().pushMatrix();
		g.pose().translate(width / 2f, cy);
		g.pose().scale(sc);
		g.centeredText(font, title, 0, 0, Render.alpha(0xFFFFFF, Math.max(5, fade)));
		g.pose().popMatrix();

		String welcome = "Welcome back, " + minecraft.getUser().getName();
		g.centeredText(font, welcome, width / 2, cy + (int) (10 * sc) + 6, Render.alpha(0xB8B8C0, Math.max(5, fade)));

		int by = cy + (int) (10 * sc) + 26;
		for (int i = 0; i < LABELS.length; i++) {
			int x1 = width / 2 - BW / 2, y1 = by + i * (BH + 6);
			boolean hov = Render.hover(mx, my, x1, y1, x1 + BW, y1 + BH);
			Render.round(g, x1, y1, x1 + BW, y1 + BH, BH / 2, hov ? Render.alpha(0xFFFFFF, 40) : Render.alpha(0x000000, (int) (110 * in)));
			Render.outline(g, x1, y1, x1 + BW, y1 + BH, BH / 2, hov ? Theme.INSTANCE.accent(230, i * 0.1f) : Render.alpha(0xFFFFFF, (int) (70 * in)));
			g.centeredText(font, LABELS[i], width / 2, y1 + 7, Render.alpha(0xFFFFFF, Math.max(5, fade)));
		}

		g.text(font, "Yoru Client  ·  Minecraft 26.3", 6, height - 12, 0x80FFFFFF);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		float sc = Math.min(4.5f, width / 180f);
		int by = height / 2 - 70 + (int) (10 * sc) + 26;
		for (int i = 0; i < LABELS.length; i++) {
			int x1 = width / 2 - BW / 2, y1 = by + i * (BH + 6);
			if (!Render.hover(e.x(), e.y(), x1, y1, x1 + BW, y1 + BH)) continue;
			switch (i) {
				case 0 -> minecraft.gui.setScreen(new SelectWorldScreen(this));
				case 1 -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
				case 2 -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options));
				default -> minecraft.stop();
			}
			return true;
		}
		return super.mouseClicked(e, doubleClick);
	}
}
