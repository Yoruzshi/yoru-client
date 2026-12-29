package dev.yoru.client.gui;

import static dev.yoru.client.Fonts.BIG;
import static dev.yoru.client.Fonts.BOLD;
import static dev.yoru.client.Fonts.TITLE;
import static dev.yoru.client.Fonts.UI;
import java.util.Random;

import dev.yoru.client.Config;
import dev.yoru.client.YoruClient;
import dev.yoru.client.gui.bg.BgTextures;
import dev.yoru.client.gui.bg.CabinPainter;
import dev.yoru.client.gui.bg.Canvas;
import dev.yoru.client.gui.bg.NightPainter;
import dev.yoru.client.gui.bg.ScenePainters;
import dev.yoru.client.gui.bg.SakuraPainter;
import dev.yoru.client.modules.MainMenu;
import dev.yoru.client.modules.Theme;
import dev.yoru.client.util.Logo;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Yoru title screen: an intro the first time the game opens, animated backgrounds (picked from the bottom-left)
 * with mouse parallax, the MINECRAFT title, and a Skins button.
 */
public class YoruTitleScreen extends Screen {
	private static final String[] LABELS = {"Singleplayer", "Multiplayer", "Options", "Quit"};
	private static final int BW = 190, BH = 22;

	/** The intro plays once per game launch. */
	private static boolean introDone;
	private static long introStart, introExit;

	private final float[][] stars = new float[110][3];
	private final float[][] petals = new float[70][5];
	private final float[][] snow = new float[90][3];
	private final Random rnd = new Random();
	private long start;
	private boolean picker;
	private int pickScroll; // horizontal offset in the background picker row, in px - lets you scroll back once there are more backgrounds than fit on screen
	private float px, py; // smoothed parallax

	private static Style style(String n) { return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(YoruClient.ID, n))); }

	public YoruTitleScreen() {
		super(Component.literal("Minecraft"));
		for (float[] s : stars) { s[0] = rnd.nextFloat(); s[1] = rnd.nextFloat() * 0.7f; s[2] = rnd.nextFloat() * 6.28f; }
		for (float[] p : petals) resetPetal(p, true, false);
		for (float[] s : snow) { s[0] = rnd.nextFloat(); s[1] = rnd.nextFloat(); s[2] = 0.3f + rnd.nextFloat(); }
	}


	@Override
	protected void init() {
		if (start == 0) start = System.currentTimeMillis();
		if (!introDone && introStart == 0) introStart = System.currentTimeMillis();
		if (MainMenu.INSTANCE.intro.is("None")) introDone = true;
		addSkin();
	}

	@Override public boolean shouldCloseOnEsc() { return false; }

	private int bg() { return MainMenu.INSTANCE.background.index; }

	// ---------------------------------------------------------------- backgrounds
	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY();
		long now = System.currentTimeMillis();
		boolean par = MainMenu.INSTANCE.parallax.value;
		float ts = now / 1000f, swayOn = par && MainMenu.INSTANCE.sway.value ? 1 : 0;
		px += ((par ? (mx - width / 2f) / width : 0) + swayOn * 0.07f * (float) Math.sin(ts * 0.35) - px) * 0.08f;
		py += ((par ? (my - height / 2f) / height : 0) + swayOn * 0.05f * (float) Math.cos(ts * 0.27) - py) * 0.08f;
		switch (bg()) {
			case 1 -> sakura(g, now);
			case 2 -> aurora(g, now);
			case 3 -> ocean(g, now);
			case 4 -> mist(g, now);
			case 5 -> cabin(g, now);
			default -> night(g, now);
		}
		if (MainMenu.INSTANCE.particles.value) bokeh(g, ts);
		// shade behind the menu so the text reads on bright scenes too
		int shade = bg() == 4 ? 200 : 60, sw = (int) (width * (bg() == 4 ? 0.6f : 0.5f));
		for (int x = 0; x < sw; x += 2) {
			float f = 1 - x / (float) sw;
			g.fill(x, 0, x + 2, height, (int) (shade * f * f) << 24);
		}
		// soft vignette so the buttons always read
		for (int i = 0; i < 24; i++) {
			int a = (int) (5 * (24 - i) / 24f * 2);
			g.fill(0, i * height / 48, width, i * height / 48 + height / 48, a << 24);
			g.fill(0, height - (i + 1) * height / 48, width, height - i * height / 48, (a + 2) << 24);
		}
	}

	/** Big out-of-focus lights drifting in front of the scene, moving more than anything else: the closest layer. */
	private void bokeh(GuiGraphicsExtractor g, float t) {
		for (int i = 0; i < 12; i++) {
			float u = (i * 0.6180339f) % 1f, v = (i * 0.7548777f + 0.13f) % 1f, r = (12 + (i * 7 % 5) * 7) * height / 480f;
			float x = u * (width + 120) - 60 + px * 40 * D() * 1.9f + (float) Math.sin(t * 0.18 + i * 2.3) * 24;
			float y = ((v - t * 0.004f * (1 + i % 3)) % 1f + 1f) % 1f * (height + 80) - 40 + py * 9 * D() * 1.9f;
			int a = (int) (9 + 9 * Math.sin(t * 0.5 + i * 1.7) * Math.sin(t * 0.5 + i * 1.7));
			Render.round(g, (int) (x - r), (int) (y - r), (int) (x + r), (int) (y + r), (int) r, Render.alpha(haze() | 0x606060, a));
		}
	}

	private void gradient(GuiGraphicsExtractor g, int top, int bottom, int y1, int y2) {
		for (int y = y1; y < y2; y++) g.fill(0, y, width, y + 1, Render.lerp(top, bottom, (y - y1) / (float) Math.max(1, y2 - y1)));
	}

	private void disc(GuiGraphicsExtractor g, float cx, float cy, float r, int color) {
		for (int y = (int) -r; y <= r; y++) {
			int half = (int) Math.sqrt(Math.max(0, r * r - y * y));
			g.fill((int) cx - half, (int) cy + y, (int) cx + half, (int) cy + y + 1, color);
		}
	}

	/** Starts painting a scene at screen resolution; false (with a plain gradient drawn) until its textures are ready. */
	private boolean painted(GuiGraphicsExtractor g, String set, java.util.function.BiFunction<Integer, Integer, java.util.Map<String, Canvas>> painter, int top, int bottom) {
		var win = minecraft.getWindow();
		float k = Math.min(1f, 1600f / Math.max(1, win.getWidth()));
		// sizes rounded up to a multiple of 64 (odd widths showed as vertical stripes on some GPUs)
		int pw = (Math.max(320, (int) (win.getWidth() * k)) + 63) / 64 * 64, ph = (Math.max(180, (int) (win.getHeight() * k)) + 63) / 64 * 64;
		if (BgTextures.ready(set, () -> painter.apply(pw, ph))) return true;
		gradient(g, top, bottom, 0, height);
		return false;
	}

	private float D() { return MainMenu.INSTANCE.depth.f(); }
	private float M() { return width * 0.045f; }

	/** Hazy colour each scene fades into with distance (aerial perspective): every layer is drawn over a faint veil, so the far ones sink back. */
	private int haze() { return switch (bg()) { case 1 -> 0xF2B7A0; case 2 -> 0x2B6F7A; case 3 -> 0x3A4E86; case 4 -> 0xC9D0D6; case 5 -> 0xC27A9A; default -> 0x31407A; }; }
	private float W() { return width + 2 * M(); }
	private float H() { return height + 2 * M() * height / width; }

	/** Draws one full-screen layer with parallax depth d (0 = sky, 1 = foreground) and an extra x shift. */
	private void layer(GuiGraphicsExtractor g, String set, String name, float depth, float shift) {
		float H = H();
		if (depth > 0.15f && depth < 0.95f && shift == 0) g.fill(0, 0, width, height, Render.alpha(haze(), (int) (30 * (1 - depth) * (1 - depth) + 4)));
		BgTextures.draw(g, set, name, -M() + px * 40 * D() * depth + shift, py * 9 * D() * depth - (H - height) / 2, W(), H);
	}

	/** A tileable layer drifting to the left. */
	private void drift(GuiGraphicsExtractor g, String set, String name, float depth, float speed, long now) {
		float d = (((now - start) / 1000f * width * speed) % W() + W()) % W();
		layer(g, set, name, depth, -d);
		layer(g, set, name, depth, W() - d);
	}

	/** Cozy Cabin (see CabinPainter): dusk, pine ridges, a cabin whose window flickers, chimney smoke and fireflies. */
	private void cabin(GuiGraphicsExtractor g, long now) {
		if (!painted(g, "cabin", (w, h) -> new CabinPainter(w, h).paint(), 0xFF130E31, 0xFFE0728A)) return;
		layer(g, "cabin", "sky", 0.1f, 0);
		layer(g, "cabin", "far", 0.3f, 0);
		layer(g, "cabin", "near", 0.55f, 0);
		layer(g, "cabin", "hill", 0.75f, 0);
		layer(g, "cabin", "cabin", 0.85f, 0);
		float H = H(), t = (now - start) / 1000f;
		float ox = -M() + px * 40 * D() * 0.85f, oy = py * 9 * D() * 0.85f - (H - height) / 2;
		// window flicker: a faint warm wash that breathes like a candle
		float wx = ox + CabinPainter.WINDOW_X * W(), wy = oy + CabinPainter.WINDOW_Y * H, k = height / 540f * 1.35f;
		int fl = (int) (22 + 14 * Math.sin(t * 7.3) * Math.sin(t * 2.1 + 1) + 8 * Math.sin(t * 13.7));
		g.fill((int) (wx - 11 * k), (int) (wy - 10 * k), (int) (wx + 11 * k), (int) (wy + 10 * k), Render.alpha(0xFFE08A, Math.max(0, fl)));
		// chimney smoke: soft grey puffs rising, drifting and fading
		if (MainMenu.INSTANCE.particles.value) {
			float cxs = ox + CabinPainter.CHIMNEY_X * W(), cys = oy + CabinPainter.CHIMNEY_Y * H;
			for (int i = 0; i < 9; i++) {
				float f = ((t * 0.16f + i / 9f) % 1f), r = (3 + f * 13) * k;
				float x = cxs + (float) Math.sin(t * 0.7 + i * 2.1) * 6 * f * k + f * f * 30 * k, y = cys - f * 90 * k;
				Render.round(g, (int) (x - r), (int) (y - r), (int) (x + r), (int) (y + r), (int) r, Render.alpha(0xCFC6D8, (int) (46 * (1 - f) * Math.min(1, f * 6))));
			}
			// fireflies: slow warm dots wandering low over the hills
			for (int i = 0; i < 26; i++) {
				float u = (i * 0.6180339f) % 1f, v = 0.62f + ((i * 0.3819660f) % 1f) * 0.33f;
				float x = u * width + (float) Math.sin(t * 0.4 + i * 3.7) * 22 + px * 25, y = v * height + (float) Math.cos(t * 0.5 + i * 1.9) * 14;
				float glow = 0.5f + 0.5f * (float) Math.sin(t * 1.6 + i * 2.3);
				if (glow < 0.15f) continue;
				g.fill((int) x - 2, (int) y - 2, (int) x + 3, (int) y + 3, Render.alpha(0xFFE08A, (int) (26 * glow)));
				g.fill((int) x, (int) y, (int) x + 1, (int) y + 1, Render.alpha(0xFFF4C0, (int) (230 * glow)));
			}
		}
	}

	private void night(GuiGraphicsExtractor g, long now) {
		if (painted(g, "night", (w, h) -> new NightPainter(w, h).paint(), 0xFF03050D, 0xFF2A3A68)) {
			layer(g, "night", "sky", 0.1f, 0);
			layer(g, "night", "far", 0.3f, 0);
			layer(g, "night", "near", 0.55f, 0);
			layer(g, "night", "hill", 0.8f, 0);
		}
		if (MainMenu.INSTANCE.particles.value) for (float[] s : snow) {
			s[1] += 0.0009f * s[2];
			s[0] += (float) Math.sin(now / 1500.0 + s[2] * 5) * 0.0003f;
			if (s[1] > 1) { s[1] = 0; s[0] = rnd.nextFloat(); }
			int x = (int) (s[0] * width + px * 30 * s[2]), y = (int) (s[1] * height), sz = s[2] > 1 ? 2 : 1;
			g.fill(x, y, x + sz, y + sz, Render.alpha(0xFFFFFF, (int) (90 + 100 * (s[2] - 0.3f))));
		}
	}

	/** Japanese evening, painted per pixel (see SakuraPainter): layers move with parallax, clouds drift, the tree sways. */
	private void sakura(GuiGraphicsExtractor g, long now) {
		if (!painted(g, "sakura", (w, h) -> {
			SakuraPainter sp = new SakuraPainter(w, h).paint();
			return java.util.Map.of("sky", sp.sky, "clouds", sp.clouds, "far", sp.far, "near", sp.near, "hill", sp.hill, "tree", sp.tree);
		}, 0xFF1A1433, 0xFFF6A985)) return;
		float t = (now - start) / 1000f;
		layer(g, "sakura", "sky", 0.1f, 0);
		drift(g, "sakura", "clouds", 0.2f, 0.006f, now);
		layer(g, "sakura", "far", 0.3f, 0);
		layer(g, "sakura", "near", 0.5f, 0);
		layer(g, "sakura", "hill", 0.8f, 0);
		// tree sways around its trunk base
		float bx = -M() + px * 40 * D() + W() * 0.985f, by = py * 9 * D() + height + (H() - height) / 2 + H() * 0.02f;
		g.pose().pushMatrix();
		g.pose().translate(bx, by);
		g.pose().rotate((float) (Math.sin(t * 0.7) * 0.006 + Math.sin(t * 1.9) * 0.0015));
		g.pose().translate(-bx, -by);
		layer(g, "sakura", "tree", 1f, 0);
		g.pose().popMatrix();
		if (MainMenu.INSTANCE.particles.value) petals(g, now);
	}

	/** Small sprites shared by the screen: petals, the flower logo, the stage light and shadow. */
	private static boolean sprites() {
		return BgTextures.ready("sprites", () -> java.util.Map.of("petal0", SakuraPainter.petal(32, 0), "petal1", SakuraPainter.petal(32, 1),
				"flower", SakuraPainter.flower(96), "spot", SakuraPainter.spotlight(256, 0xFFFFE4EE), "shadow", SakuraPainter.shadow(192)));
	}

	private void resetPetal(float[] p, boolean anywhere, boolean fromTree) {
		if (fromTree) { // drop from the canopy (top right)
			p[0] = 0.62f + rnd.nextFloat() * 0.38f;
			p[1] = 0.22f + rnd.nextFloat() * 0.35f;
		} else {
			p[0] = anywhere ? rnd.nextFloat() : 1.05f;
			p[1] = anywhere ? rnd.nextFloat() : rnd.nextFloat() * 0.6f;
		}
		p[2] = 0.5f + rnd.nextFloat();
		p[3] = rnd.nextFloat() * 6.28f;
		p[4] = rnd.nextFloat();
	}

	/** Petals ride the wind to the left, tumbling and swaying as they fall. */
	private void petals(GuiGraphicsExtractor g, long now) {
		for (float[] p : petals) {
			p[0] -= 0.0011f * p[2];
			p[1] += 0.0008f * p[2] + (float) Math.sin(now / 900.0 + p[3]) * 0.0004f;
			p[3] += 0.03f * p[2];
			if (p[0] < -0.05f || p[1] > 1.02f) resetPetal(p, false, rnd.nextFloat() < 0.75f);
			float x = p[0] * width + px * 50 * p[2], y = p[1] * height;
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().rotate(p[3]);
			g.pose().scale(p[2], p[2] * (float) Math.abs(Math.cos(p[3] * 0.7)) + 0.15f);
			if (sprites()) BgTextures.draw(g, "sprites", p[4] > 0.5f ? "petal0" : "petal1", -3.5f, -3.5f, 7, 7);
			else g.fill(-2, -2, 2, 2, 0xFFFFB7CF);
			g.pose().popMatrix();
		}
	}

	/** Foggy pine valley: fog banks drift between the ridges. */
	private void mist(GuiGraphicsExtractor g, long now) {
		if (!painted(g, "mist", ScenePainters::mist, 0xFF6E7681, 0xFFB7BEC6)) return;
		layer(g, "mist", "sky", 0.05f, 0);
		layer(g, "mist", "l1", 0.2f, 0);
		drift(g, "mist", "fog", 0.3f, 0.004f, now);
		layer(g, "mist", "l2", 0.4f, 0);
		layer(g, "mist", "l3", 0.6f, 0);
		drift(g, "mist", "fog", 0.7f, 0.009f, now + 40000);
		layer(g, "mist", "l4", 0.9f, 0);
	}

	/** Aurora curtains drifting over a frozen lake that mirrors them. */
	private void aurora(GuiGraphicsExtractor g, long now) {
		if (!painted(g, "aurora", ScenePainters::aurora, 0xFF02060F, 0xFF0B2032)) return;
		layer(g, "aurora", "sky", 0.05f, 0);
		drift(g, "aurora", "aurora", 0.15f, 0.003f, now);
		drift(g, "aurora", "aurora", 0.15f, -0.002f, now + 90000); // a second sheet moving the other way makes the rays shimmer
		// reflection in the ice: the curtains mirrored below the shoreline
		int lakeTop = (int) (py * 9 * D() * 0.6f - (H() - height) / 2 + H() * 0.7f);
		g.enableScissor(0, lakeTop, width, height);
		g.pose().pushMatrix();
		g.pose().translate(0, lakeTop * 2);
		g.pose().scale(1, -1);
		drift(g, "aurora", "aurora", 0.15f, 0.003f, now);
		g.pose().popMatrix();
		g.disableScissor();
		layer(g, "aurora", "far", 0.35f, 0);
		layer(g, "aurora", "lake", 0.6f, 0);
		layer(g, "aurora", "shore", 0.85f, 0);
	}

	/** Moonlit sea with a shimmering path of light. */
	private void ocean(GuiGraphicsExtractor g, long now) {
		if (!painted(g, "ocean", ScenePainters::ocean, 0xFF040818, 0xFF34477A)) return;
		double t = (now - start) / 1000.0;
		layer(g, "ocean", "sky", 0.1f, 0);
		layer(g, "ocean", "island", 0.3f, 0);
		float H = H(), sea = py * 9 * D() * 0.3f - (H - height) / 2 + H * ScenePainters.SEA;
		float cx = -M() + px * 40 * D() * 0.1f + W() * ScenePainters.OMX;
		for (int i = 0; i < 2; i++) { // two layers of glints sliding against each other
			float jx = (float) Math.sin(t * (0.9 + i * 0.6) + i * 2) * width * 0.006f;
			BgTextures.draw(g, "ocean", "glitter", cx - W() / 2 + jx, sea + (float) Math.sin(t * 1.3 + i) * 0.6f, W(), H / 3);
		}
		layer(g, "ocean", "cliff", 0.9f, 0);
	}

	/** Draws a texture region cropped (never squished) to exactly fill (x, y, w, h). */
	private void cover(GuiGraphicsExtractor g, Identifier id, int iw, int ih, int x, int y, int w, int h) {
		int[] uv = coverUv(iw, ih, w, h);
		g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, id, x, y, uv[0], uv[1], w, h, uv[2], uv[3], iw, ih);
	}

	/** Same crop-to-fill as cover(), for one of our own uploaded (not resourcepack-registered) textures. */
	private void cover(GuiGraphicsExtractor g, net.minecraft.client.renderer.texture.TextureResources tex, int iw, int ih, int x, int y, int w, int h) {
		int[] uv = coverUv(iw, ih, w, h);
		Render.tex(g, tex, x, y, w, h, uv[0], uv[1], uv[2], uv[3], iw, ih);
	}

	private static int[] coverUv(int iw, int ih, int w, int h) {
		float boxAspect = w / (float) h, imgAspect = iw / (float) ih;
		int u, v, uw, vh;
		if (imgAspect > boxAspect) { vh = ih; uw = (int) (ih * boxAspect); u = (iw - uw) / 2; v = 0; }
		else { uw = iw; vh = (int) (iw / boxAspect); u = 0; v = (ih - vh) / 2; }
		return new int[] {u, v, uw, vh};
	}

	// ---------------------------------------------------------------- menu
	private static final String[] ITEMS = {"Singleplayer", "Multiplayer", "Mods", "Client", "Settings", "Quit Game"};
	private net.minecraft.client.gui.components.PlayerSkinWidget skin;
	private final float[] hover = new float[ITEMS.length];

	private static final String[] SUBS = {"Your worlds", "Servers & LAN", "Installed mods", "Modules & skins", "Options", "Exit game"};

	/** Menu column: logo, four wide rows, then Settings and Quit side by side, centred between the screen edge and the character (mirrored with it). */
	private int colCx() { return (int) (width * (MainMenu.INSTANCE.charRight.value ? 0.40f : 0.60f)); }
	private int colW() { return Math.min(230, (int) (width * 0.38f)); }
	private int step() { return Math.max(22, Math.min(38, (height - 95) / 5)); }
	private int small() { return Math.max(18, step() - 8); }
	private int logoH() { return Math.max(36, Math.min(80, height * 6 / 25)); }
	private int top() { return Math.max(6, (height - (logoH() + 16 + 4 * step() + 4 + small())) / 2); }
	private int itemY(int i) { return top() + logoH() + 16 + (i < 4 ? i * step() : 4 * step() + 4); }
	private int itemH(int i) { return i < 4 ? step() - 4 : small(); }
	private int itemX1(int i) { return i < 4 ? itemX() : i == 4 ? itemX() : itemX() + colW() / 2 + 3; }
	private int itemX2(int i) { return i < 4 ? itemX() + colW() : i == 4 ? itemX() + colW() / 2 - 3 : itemX() + colW(); }
	private int itemX() { return colCx() - colW() / 2; }

	/** Tiny flat icons drawn from shapes, so they stay crisp at any GUI scale. */
	private void icon(GuiGraphicsExtractor g, int i, int cx, int cy, int s, int c, long now) {
		switch (i) {
			case 0 -> { for (int k = -s; k <= s; k++) g.fill(cx - s / 2 + (s - Math.abs(k)) / 2 - 1, cy + k, cx - s / 2 + (s - Math.abs(k)) + 1, cy + k + 1, c); } // play
			case 1 -> { Render.round(g, cx - s, cy - s / 2, cx - 1, cy + s / 2 + 1, s / 2, c); Render.round(g, cx + 1, cy - s / 2, cx + s, cy + s / 2 + 1, s / 2, Render.alpha(c, (c >>> 24) * 2 / 3)); } // two people
			case 2 -> { int q = Math.max(2, s / 2 - 1); for (int k = 0; k < 4; k++) { int x = cx - q - 1 + (k % 2) * (q + 2), y = cy - q - 1 + (k / 2) * (q + 2); g.fill(x, y, x + q, y + q, c); } } // blocks
			case 3 -> star(g, cx, cy, s * 2.4f, now, c >>> 24);
			case 4 -> { Render.outline(g, cx - s, cy - s, cx + s, cy + s, s, c); Render.round(g, cx - 2, cy - 2, cx + 2, cy + 2, 2, c); } // dial
			default -> { Render.outline(g, cx - s, cy - s + 1, cx + s, cy + s + 1, s, c); g.fill(cx, cy - s - 1, cx + 1, cy - 1, c); } // power
		}
	}

	private void addSkin() {
		int h = (int) (height * 0.62f), w = h / 2;
		skin = addRenderableWidget(new net.minecraft.client.gui.components.PlayerSkinWidget(w, h, minecraft.getEntityModels(),
				capeOn(minecraft.getSkinManager().createLookup(minecraft.getGameProfile(), false))));
		float side = MainMenu.INSTANCE.charRight.value ? 0.72f : 0.28f;
		skin.setPosition((int) (width * side) - w / 2, (int) (height * 0.2f));
	}

	/** The menu model wears the selected Yoru cape too. */
	private static java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> capeOn(java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> s) {
		return () -> dev.yoru.client.modules.Capes.INSTANCE.apply(s.get());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY();
		long now = System.currentTimeMillis();
		float in = Math.min(1f, (now - Math.max(start, introExit)) / 900f);
		float ease = 1 - (1 - in) * (1 - in) * (1 - in);
		// glow under the character, then the widget itself (drawn by super)
		if (skin != null) {
			float cx = skin.getX() + skin.getWidth() / 2f, fy = skin.getY() + skin.getHeight() - 4;
			if (sprites()) { // soft stage light behind the character and a contact shadow at the feet
				float pulse = 1 + 0.03f * (float) Math.sin(now / 1400.0), sr = skin.getHeight() * 0.95f * pulse;
				float cy = skin.getY() + skin.getHeight() * 0.45f;
				BgTextures.draw(g, "sprites", "spot", cx - sr, cy - sr, sr * 2, sr * 2);
				BgTextures.draw(g, "sprites", "spot", cx - sr * 0.45f, fy - sr * 0.12f, sr * 0.9f, sr * 0.24f);
				BgTextures.draw(g, "sprites", "shadow", cx - skin.getWidth() * 0.55f, fy - skin.getWidth() * 0.1f, skin.getWidth() * 1.1f, skin.getWidth() * 0.3f);
			}
		}
		super.extractRenderState(g);
		floaters(g, now, ease);

		// logo, version, then the glass buttons
		int cx = colCx() + (int) ((1 - ease) * -20), lh = logoH();
		if (Logo.hasFull()) { if (ease > 0.5f) interactiveLogo(g, cx, lh, mx, my, now); }
		else g.centeredText(font, Component.literal("Hoshi Client").withStyle(BIG), cx, top() + lh / 2 - 4, Render.alpha(0xFFFFFF, Math.max(5, (int) (255 * ease))));
		g.centeredText(font, Component.literal("Minecraft 26.4").withStyle(UI), cx, top() + lh + 2, Render.alpha(0xC8C6D2, Math.max(5, (int) (200 * ease))));

		for (int i = 0; i < ITEMS.length; i++) {
			float d = Math.max(0, Math.min(1, (in * 900 - 120 - i * 70) / 450f));
			int bh = itemH(i), iy = itemY(i), x1 = itemX1(i) + (cx - colCx()) + (int) ((1 - d) * -24), x2 = x1 + itemX2(i) - itemX1(i);
			boolean hov = Render.hover(mx, my, x1, iy, x2, iy + bh), big = i < 4, quit = i == 5;
			hover[i] += ((hov ? 1 : 0) - hover[i]) * 0.22f;
			float hv = hover[i];
			int a1 = Math.max(5, (int) (255 * d)), r = Math.min(bh / 2, 14);
			int tint = quit ? 0xF87171 : Theme.INSTANCE.accent(255, i * 0.1f) & 0xFFFFFF;
			Render.round(g, x1 - 1, iy + 2, x2 + 1, iy + bh + 3, r + 1, Render.alpha(0x000000, (int) ((46 + 30 * hv) * d))); // soft shadow
			Render.round(g, x1, iy, x2, iy + bh, r, Render.alpha(Render.lerp(0xFF14121C, 0xFF262233, hv), (int) (170 * d)));
			if (hv > 0.02f) Render.round(g, x1, iy, x2, iy + bh, r, Render.alpha(tint, (int) (46 * hv * d))); // colour wash on hover
			g.fillGradient(x1 + r, iy + 1, x2 - r, iy + bh / 2, Render.alpha(0xFFFFFF, (int) (16 * d)), Render.alpha(0xFFFFFF, 0)); // top sheen
			Render.outline(g, x1, iy, x2, iy + bh, r, Render.alpha(Render.lerp(0xFFFFFFFF, 0xFF000000 | tint, hv), (int) ((30 + 90 * hv) * d)));
			int slide = (int) (hv * 3), bb = Math.max(12, bh - (big ? 12 : 8)), icx = x1 + (big ? 10 + bb / 2 : 10 + bb / 2) + slide, icy = iy + bh / 2;
			if (big) {
				Render.round(g, icx - bb / 2, icy - bb / 2, icx + bb / 2, icy + bb / 2, bb / 2, Render.alpha(tint, (int) ((40 + 60 * hv) * d)));
				icon(g, i, icx, icy, Math.max(3, bb / 5), Render.alpha(Render.lerp(0xFFE6E4EE, 0xFFFFFFFF, hv), a1), now);
				int tx = icx + bb / 2 + 9;
				boolean sub = bh >= 25;
				g.text(font, Component.literal(ITEMS[i]).withStyle(BOLD), tx, sub ? iy + 4 : iy + (bh - 9) / 2, Render.alpha(Render.lerp(0xFFEDEBF4, 0xFFFFFFFF, hv), a1), false);
				if (sub) g.text(font, Component.literal(SUBS[i]).withStyle(UI), tx, iy + 15, Render.alpha(0xB4B2C0, (int) (190 * d)), false);
				int ax = x2 - 16 + (int) (hv * 3), ay = iy + bh / 2; // chevron
				int ca = Render.alpha(Render.lerp(0xFF8E8CA0, 0xFFFFFFFF, hv), (int) (200 * d));
				for (int k = 0; k < 4; k++) { g.fill(ax + k, ay - 4 + k, ax + k + 1, ay - 3 + k, ca); g.fill(ax + k, ay + 3 - k, ax + k + 1, ay + 4 - k, ca); }
			} else {
				int tw = font.width(Component.literal(ITEMS[i]).withStyle(BOLD)), total = tw + bb / 2 + 14, sx = (x1 + x2) / 2 - total / 2;
				icon(g, i, sx + bb / 4, icy, Math.max(3, bb / 4), Render.alpha(Render.lerp(0xFFB9B7C8, 0xFF000000 | tint, hv), a1), now);
				g.text(font, Component.literal(ITEMS[i]).withStyle(BOLD), sx + bb / 2 + 12, iy + (bh - 9) / 2, Render.alpha(Render.lerp(0xFFE6E4EE, 0xFFFFFFFF, hv), a1), false);
			}
		}

		int pby = height - 26;
		String bgLabel = "\u25d0  " + MainMenu.INSTANCE.background.get();
		int pw = font.width(Component.literal(bgLabel).withStyle(UI)) + 18;
		boolean ph = Render.hover(mx, my, 8, pby, 8 + pw, pby + 18);
		Render.round(g, 8, pby, 8 + pw, pby + 18, 8, ph || picker ? Render.alpha(0xFFFFFF, 46) : Render.alpha(0x0E0C14, 120));
		Render.outline(g, 8, pby, 8 + pw, pby + 18, 8, Render.alpha(0xFFFFFF, 40));
		g.text(font, Component.literal(bgLabel).withStyle(UI), 17, pby + 6, 0xFFFFFFFF, false);
		if (picker) pickerRow(g, mx, my, pby);

		String sk = "\u2727  Skins";
		int sw = font.width(Component.literal(sk).withStyle(UI)) + 18, sx = width - 8 - sw;
		boolean sh = Render.hover(mx, my, sx, pby, sx + sw, pby + 18);
		Render.round(g, sx, pby, sx + sw, pby + 18, 8, sh ? Theme.INSTANCE.accent(230, 0) : Render.alpha(0x0E0C14, 120));
		Render.outline(g, sx, pby, sx + sw, pby + 18, 8, Render.alpha(0xFFFFFF, 40));
		g.text(font, Component.literal(sk).withStyle(UI), sx + 9, pby + 6, sh ? 0xFF16141C : 0xFFFFFFFF, false);
		if (skin != null) g.centeredText(font, Component.literal("Drag to turn").withStyle(UI), skin.getX() + skin.getWidth() / 2, skin.getY() + skin.getHeight() + 6, 0x70FFFFFF);

		if (!introDone) loadingFade(g, now);
	}

	// ---- interactive logo: it leans toward the mouse, glows and sparkles when hovered, and bursts into stars when clicked
	private final java.util.List<float[]> burst = new java.util.ArrayList<>(); // x, y, vx, vy, born(ms)
	private float logoHover; // eased 0..1

	private boolean overLogo(double mx, double my) {
		int lh = logoH(), lw = Logo.fullWidth(lh), cx = colCx();
		return Render.hover(mx, my, cx - lw / 2, top(), cx + lw / 2, top() + lh);
	}

	private void interactiveLogo(GuiGraphicsExtractor g, int cx, int lh, int mx, int my, long now) {
		boolean hov = overLogo(mx, my);
		logoHover += ((hov ? 1 : 0) - logoHover) * 0.18f;
		float lean = Math.max(-1, Math.min(1, (mx - cx) / (width * 0.5f))), lift = Math.max(-1, Math.min(1, (my - top()) / (height * 0.5f)));
		float k = 1 + 0.05f * logoHover, bob = (float) Math.sin(now / 1100.0) * 1.2f, ly = top() + lh / 2f;
		if (logoHover > 0.02f) // soft halo behind the logo
			for (int i = 3; i >= 1; i--) Render.round(g, cx - Logo.fullWidth(lh) / 2 - i * 4, top() - i * 3, cx + Logo.fullWidth(lh) / 2 + i * 4, top() + lh + i * 3, 18 + i * 4, Render.alpha(0xB9A8FF, (int) (14 * logoHover)));
		g.pose().pushMatrix();
		g.pose().translate(cx + lean * 4, ly + bob + lift * 2);
		g.pose().rotate(lean * 0.025f);
		g.pose().scale(k, k);
		Logo.drawFull(g, -Logo.fullWidth(lh) / 2, -lh / 2, lh);
		g.pose().popMatrix();
		if (logoHover > 0.05f) // sparkles orbit the logo while hovered
			for (int i = 0; i < 5; i++) {
				double ang = now / 1400.0 + i * Math.PI * 2 / 5;
				star(g, cx + (float) Math.cos(ang) * Logo.fullWidth(lh) * 0.5f, ly + (float) Math.sin(ang * 1.3) * lh * 0.55f, 2.5f + i % 2, now + i * 300L, (int) (230 * logoHover));
			}
		burst.removeIf(b -> now - b[4] > 1400);
		for (float[] b : burst) {
			float age = (now - b[4]) / 1000f, x = b[0] + b[2] * age * 60, y = b[1] + b[3] * age * 60 + 90 * age * age;
			star(g, x, y, 3 + (int) (b[4] % 3), now, (int) (255 * Math.max(0, 1 - age / 1.4f)));
		}
	}

	private void logoBurst(long now) {
		int cx = colCx(), lh = logoH();
		for (int i = 0; i < 16; i++) {
			double a = Math.PI * 2 * i / 16 + Math.random() * 0.3, sp = 0.6 + Math.random() * 1.1;
			burst.add(new float[] {cx, top() + lh / 2f, (float) Math.cos(a) * (float) sp, (float) Math.sin(a) * (float) sp - 0.5f, now + i});
		}
	}

	/** Little four-point stars drifting up around the character. */
	private void floaters(GuiGraphicsExtractor g, long now, float ease) {
		if (!MainMenu.INSTANCE.particles.value || skin == null) return;
		float cx = skin.getX() + skin.getWidth() / 2f;
		for (int i = 0; i < 9; i++) {
			double t = now / 1000.0 + i * 1.37;
			float life = (float) ((t * 0.12 + i * 0.11) % 1.0);
			float x = cx + (float) Math.sin(i * 2.3 + t * 0.4) * skin.getWidth() * (0.9f + 0.2f * (i % 3));
			float y = skin.getY() + skin.getHeight() * (1 - life);
			int a = (int) (Math.sin(life * Math.PI) * 200 * ease);
			star(g, x, y, 3 + i % 3, now + i * 400L, a);
		}
	}

	/** Four-point star logo made of tapered bars, gently turning. */
	private void star(GuiGraphicsExtractor g, float cx, float cy, float r, long now, int alpha) {
		if (alpha <= 4) return;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate((float) (now / 4000.0));
		float k = r / 13f;
		g.pose().scale(k);
		int acc = Theme.INSTANCE.accent(alpha, 0), white = Render.alpha(0xFFFFFF, alpha);
		for (int q = 0; q < 4; q++) {
			g.pose().pushMatrix();
			g.pose().rotate((float) (Math.PI / 2 * q));
			for (int i = 0; i < 13; i++) g.fill(-(13 - i) / 4 - 1, -i - 2, (13 - i) / 4 + 1, -i - 1, i > 9 ? acc : white);
			g.pose().popMatrix();
		}
		g.pose().popMatrix();
	}

	/** The Starlight splash fading away by itself, revealing the menu. */
	private void loadingFade(GuiGraphicsExtractor g, long now) {
		float t = (now - introStart) / 1000f, dur = 1.8f;
		if (t > dur) { finishIntro(); return; }
		float a = Math.max(0, Math.min(1, 1 - (t - dur * 0.35f) / (dur * 0.65f)));
		Splash.draw(g, width, height, -1, now - introStart, a);
	}

	private static final int THUMB_W = 50, THUMB_H = 28;

	private void pickerRow(GuiGraphicsExtractor g, int mx, int my, int pby) {
		int y = pby - THUMB_H - 22;
		int[][] cols = {{0xFF05060C, 0xFF161B30}, {0xFF2A1B3D, 0xFFE9809A}, {0xFF020812, 0xFF3CFFB0}, {0xFF070B1E, 0xFF2B3566}, {0xFF2A2D33, 0xFF5D626B}, {0xFF2D1D5A, 0xFFE0728A}};
		String[] names = MainMenu.INSTANCE.background.modes;
		int maxScroll = Math.max(0, names.length * (THUMB_W + 6) - (width - 16));
		pickScroll = Math.max(0, Math.min(pickScroll, maxScroll));
		for (int i = 0; i < names.length; i++) {
			int x = 8 + i * (THUMB_W + 6) - pickScroll;
			if (x + THUMB_W < 0 || x > width) continue; // off-screen, skip drawing it
			boolean sel = i == bg(), hov = Render.hover(mx, my, x, y, x + THUMB_W, y + THUMB_H + 12);
			Render.round(g, x - 2, y - 2, x + THUMB_W + 2, y + THUMB_H + 14, 7, Render.alpha(0x0E0C14, 200));
			for (int r = 0; r < THUMB_H; r++) g.fill(x, y + r, x + THUMB_W, y + r + 1, Render.lerp(cols[i][0], cols[i][1], r / (float) THUMB_H));
			if (i == 1) disc(g, x + THUMB_W / 2f, y + THUMB_H * 0.6f, 7, 0xFFFFE3C8);
			if (i == 3) disc(g, x + THUMB_W / 2f, y + THUMB_H * 0.35f, 4, 0xFFEFF4FF);
			Render.outline(g, x - 2, y - 2, x + THUMB_W + 2, y + THUMB_H + 14, 7, sel ? Theme.INSTANCE.accent(255, 0) : hov ? 0x80FFFFFF : 0x30FFFFFF);
			g.centeredText(font, Component.literal(names[i]).withStyle(UI), x + THUMB_W / 2, y + THUMB_H + 3, 0xFFFFFFFF);
		}
	}

	/** For tests and for skipping from elsewhere. */
	public static void skipIntro() { introDone = true; introExit = System.currentTimeMillis() - 2000; }

	public void openPicker() { picker = true; }

	private void finishIntro() {
		introDone = true;
		introExit = System.currentTimeMillis();
	}

	// ---------------------------------------------------------------- input
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (!introDone) { finishIntro(); return true; }
		int pby = height - 26;
		if (picker) {
			int y = pby - THUMB_H - 22;
			String[] names = MainMenu.INSTANCE.background.modes;
			for (int i = 0; i < names.length; i++) {
				int x = 8 + i * (THUMB_W + 6) - pickScroll;
				if (Render.hover(e.x(), e.y(), x, y, x + THUMB_W, y + THUMB_H + 12)) {
					MainMenu.INSTANCE.background.index = i;
					Config.save();
					return true;
				}
			}
		}
		String bgLabel = "\u25d0  " + MainMenu.INSTANCE.background.get();
		int pw = font.width(Component.literal(bgLabel).withStyle(UI)) + 18;
		if (Render.hover(e.x(), e.y(), 8, pby, 8 + pw, pby + 18)) { picker = !picker; return true; }
		int sw = font.width(Component.literal("\u2727  Skins").withStyle(UI)) + 18, sx = width - 8 - sw;
		if (Render.hover(e.x(), e.y(), sx, pby, sx + sw, pby + 18)) { minecraft.gui.setScreen(new ClickGui().tab(1).parent(this)); return true; }
		picker = false;
		if (overLogo(e.x(), e.y())) { logoBurst(System.currentTimeMillis()); return true; }

		for (int i = 0; i < ITEMS.length; i++) {
			int iy = itemY(i);
			if (!Render.hover(e.x(), e.y(), itemX1(i), iy, itemX2(i), iy + itemH(i))) continue;
			switch (i) {
				case 0 -> minecraft.gui.setScreen(new SelectWorldScreen(this));
				case 1 -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
				case 4 -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options));
				case 3 -> minecraft.gui.setScreen(new ClickGui().parent(this));
				case 2 -> {
					try { minecraft.gui.setScreen((Screen) Class.forName("com.terraformersmc.modmenu.gui.ModsScreen").getConstructor(Screen.class).newInstance(this)); }
					catch (Exception ex) { YoruClient.LOG.warn("Mod Menu screen unavailable", ex); }
				}
				default -> minecraft.stop();
			}
			return true;
		}
		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		if (picker) { pickScroll -= (int) (v * 40); return true; }
		return super.mouseScrolled(mx, my, h, v);
	}
}
