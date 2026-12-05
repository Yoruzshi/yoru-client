package dev.yoru.client.gui;

import java.util.Random;

import dev.yoru.client.Config;
import dev.yoru.client.YoruClient;
import dev.yoru.client.gui.bg.BgTextures;
import dev.yoru.client.gui.bg.Canvas;
import dev.yoru.client.gui.bg.NightPainter;
import dev.yoru.client.gui.bg.ScenePainters;
import dev.yoru.client.gui.bg.SakuraPainter;
import dev.yoru.client.modules.MainMenu;
import dev.yoru.client.modules.Theme;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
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
	public static final Style TITLE_STYLE = style("title"), UI = style("ui"), BOLD = style("ui_bold");
	private static final String[] LABELS = {"Singleplayer", "Multiplayer", "Options", "Quit"};
	private static final String[] BG_NAMES = {"Night Sky", "Sakura", "Aurora", "Ocean Moon", "Mist",
			"Photo 1", "Photo 2", "Photo 3", "Photo 4", "Video 1", "Geass Eclipse"};
	private static final String[] PHOTO_RES = {"photo1", "photo2", "photo3", "photo4"};
	private static final int[][] PHOTO_SIZE = {{1434, 736}, {1136, 640}, {1307, 736}, {1308, 736}};
	private static final int VIDEO_W = 736, VIDEO_H = 414, VIDEO_FRAMES = 96, VIDEO_FPS = 12;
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
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
		long now = System.currentTimeMillis();
		boolean par = MainMenu.INSTANCE.parallax.value;
		px += ((par ? (mx - width / 2f) / width : 0) - px) * 0.08f;
		py += ((par ? (my - height / 2f) / height : 0) - py) * 0.08f;
		switch (bg()) {
			case 1 -> sakura(g, now);
			case 2 -> aurora(g, now);
			case 3 -> ocean(g, now);
			case 4 -> mist(g, now);
			case 10 -> geassEclipse(g, now);
			default -> {
				if (bg() == 9) video(g, now);
				else if (bg() >= 5) photo(g, bg() - 5);
				else night(g, now);
			}
		}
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
		int pw = Math.max(320, (int) (win.getWidth() * k)), ph = Math.max(180, (int) (win.getHeight() * k));
		if (BgTextures.ready(set, () -> painter.apply(pw, ph))) return true;
		gradient(g, top, bottom, 0, height);
		return false;
	}

	private float M() { return width * 0.03f; }
	private float W() { return width + 2 * M(); }
	private float H() { return height + 2 * M() * height / width; }

	/** Draws one full-screen layer with parallax depth d (0 = sky, 1 = foreground) and an extra x shift. */
	private void layer(GuiGraphicsExtractor g, String set, String name, float depth, float shift) {
		float H = H();
		BgTextures.draw(g, set, name, -M() + px * 40 * depth + shift, py * 9 * depth - (H - height) / 2, W(), H);
	}

	/** A tileable layer drifting to the left. */
	private void drift(GuiGraphicsExtractor g, String set, String name, float depth, float speed, long now) {
		float d = (((now - start) / 1000f * width * speed) % W() + W()) % W();
		layer(g, set, name, depth, -d);
		layer(g, set, name, depth, W() - d);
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
		float bx = -M() + px * 40 + W() * 0.985f, by = py * 9 + height + (H() - height) / 2 + H() * 0.02f;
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

	/** Geass Eclipse: a moving crimson-violet celestial eye above a dark Minecraft-like horizon. */
	private void geassEclipse(GuiGraphicsExtractor g, long now) {
		float t = (now - start) / 1000f;
		gradient(g, 0xFF080313, 0xFF4A0730, 0, height);
		float cx = width * .5f, cy = height * .34f, r = Math.min(width * .19f, height * .27f);
		// Nebula rays and the eye's circular aura.
		for (int i = 0; i < 44; i++) {
			float a = (float)(i * Math.PI * 2 / 44.0 + t * .018);
			float len = r * (1.35f + .08f * (float)Math.sin(t * 1.3 + i));
			line(g, cx + (float)Math.cos(a) * r * .48f, cy + (float)Math.sin(a) * r * .48f,
				cx + (float)Math.cos(a) * len, cy + (float)Math.sin(a) * len, 1.2f,
				Render.alpha(i % 2 == 0 ? 0xFFFF174F : 0xFF9D27D5, 70));
		}
		for (int ring = 0; ring < 3; ring++) {
			float rr = r * (1.08f + ring * .11f) + (float)Math.sin(t * 1.5 + ring) * 3;
			for (int i = 0; i < 100; i++) {
				if (i % (ring + 4) == 0) continue;
				float a = (float)(i * Math.PI * 2 / 100.0);
				g.fill((int)(cx + Math.cos(a) * rr), (int)(cy + Math.sin(a) * rr),
					(int)(cx + Math.cos(a) * rr) + 2, (int)(cy + Math.sin(a) * rr) + 2,
					Render.alpha(0xFFFF245B, 80 - ring * 15));
			}
		}
		// Animated cloud bands.
		for (int row = 0; row < 34; row++) {
			float y = height * (.48f + row * .012f);
			int alpha = 18 + (int)(22 * (.5 + .5 * Math.sin(t * .7 + row)));
			for (int x = 0; x < width; x += 4) {
				float wave = (float)Math.sin(x * .012 + t * (.35 + row * .004) + row * .7) * (5 + row * .35f);
				int yy = (int)(y + wave);
				g.fill(x, yy, x + 5, yy + 2, Render.alpha(row % 3 == 0 ? 0xFFFF174F : 0xFF9D28C8, alpha));
			}
		}
		// Dark eclipse core with the glowing Geass crest.
		disc(g, cx, cy, r * .48f, 0xE9080311);
		geassMark(g, cx, cy + r * .03f, r * .68f, now, .98f);
		// Silhouette and red horizon glow.
		for (int x = 0; x < width; x += 3) {
			float ridge = height * .79f + (float)Math.sin(x * .009 + t * .08) * height * .025f
				+ (float)Math.sin(x * .027) * height * .012f;
			g.fill(x, (int)ridge, x + 4, height, 0xFF090711);
		}
		g.fill(0, (int)(height * .79f), width, (int)(height * .795f), Render.alpha(0xFFFF174F, 120));
		if (MainMenu.INSTANCE.particles.value) {
			for (int i = 0; i < 55; i++) {
				float x = (float)((i * 173L + (long)(t * (12 + i % 9) * 13)) % Math.max(1, width));
				float y = height * (.45f + (i * .071f % .48f)) - (t * (7 + i % 8) % (height * .5f));
				g.fill((int)x, (int)y, (int)x + 2, (int)y + 2, Render.alpha(i % 2 == 0 ? 0xFFFF315F : 0xFFCE54FF, 130));
			}
		}
	}

	/** Renders the recognizable Geass crest silhouette; the pulsing glow is separate from its outline. */
	private void geassMark(GuiGraphicsExtractor g, float cx, float cy, float r, long now, float alpha) {
		if (alpha <= .01f) return;
		float pulse = 1f + .018f * (float)Math.sin(now / 420.0);
		float w = r * pulse;
		int a = Math.max(0, Math.min(255, (int)(255 * alpha)));
		// The crest is a single continuous horned-U silhouette, not an eye or iris.
		float[][] shape = {
			{-0.94f,-0.65f}, {-0.31f,-0.29f}, {-0.22f,-0.22f}, {-0.20f,-0.13f},
			{-0.23f,-0.03f}, {-0.22f,0.10f}, {-0.17f,0.21f}, {-0.08f,0.28f},
			{0.00f,0.32f}, {0.08f,0.28f}, {0.17f,0.21f}, {0.22f,0.10f},
			{0.23f,-0.03f}, {0.20f,-0.13f}, {0.22f,-0.22f}, {0.31f,-0.29f},
			{0.94f,-0.65f}, {0.43f,-0.27f}, {0.36f,-0.18f}, {0.37f,-0.06f},
			{0.34f,0.12f}, {0.23f,0.27f}, {0.10f,0.37f}, {0.00f,0.65f},
			{-0.10f,0.37f}, {-0.23f,0.27f}, {-0.34f,0.12f}, {-0.37f,-0.06f},
			{-0.36f,-0.18f}, {-0.43f,-0.27f}
		};
		fillGeassPolygon(g, cx, cy, w * 1.055f, shape, Render.alpha(0xFFFF174F, (int)(a * .16f)));
		fillGeassPolygon(g, cx, cy, w, shape, Render.alpha(0xFFFF245D, a));
		// A restrained inner highlight follows the lower curve without changing the crest silhouette.
		line(g, cx - w * .13f, cy + w * .34f, cx, cy + w * .53f, Math.max(1.5f, w * .035f), Render.alpha(0xFFFFB0C7, (int)(a * .7f)));
		line(g, cx, cy + w * .53f, cx + w * .13f, cy + w * .34f, Math.max(1.5f, w * .035f), Render.alpha(0xFFFFB0C7, (int)(a * .7f)));
	}

	/** Scanline-fill a normalized polygon so the crest remains crisp at every GUI scale. */
	private void fillGeassPolygon(GuiGraphicsExtractor g, float cx, float cy, float scale, float[][] points, int color) {
		for (int y = -((int)(scale * .66f)); y <= (int)(scale * .66f); y++) {
			float py = y / scale;
			float[] hits = new float[points.length];
			int count = 0;
			for (int i = 0; i < points.length; i++) {
				float[] p1 = points[i], p2 = points[(i + 1) % points.length];
				if ((p1[1] <= py && p2[1] > py) || (p2[1] <= py && p1[1] > py)) {
					hits[count++] = p1[0] + (py - p1[1]) * (p2[0] - p1[0]) / (p2[1] - p1[1]);
				}
			}
			java.util.Arrays.sort(hits, 0, count);
			for (int i = 0; i + 1 < count; i += 2) {
				int x1 = (int)Math.floor(cx + hits[i] * scale);
				int x2 = (int)Math.ceil(cx + hits[i + 1] * scale);
				g.fill(x1, (int)cy + y, Math.max(x1 + 1, x2), (int)cy + y + 1, color);
			}
		}
	}

	private void line(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, float thickness, int color) {
		float dx = x2 - x1, dy = y2 - y1, len = (float)Math.sqrt(dx * dx + dy * dy);
		g.pose().pushMatrix();
		g.pose().translate((x1 + x2) * .5f, (y1 + y2) * .5f);
		g.pose().rotate((float)Math.atan2(dy, dx));
		g.fill((int)(-len * .5f), (int)(-thickness * .5f), (int)(len * .5f), (int)(thickness * .5f), color);
		g.pose().popMatrix();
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
		int lakeTop = (int) (py * 9 * 0.6f - (H() - height) / 2 + H() * 0.7f);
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
		float H = H(), sea = py * 9 * 0.3f - (H - height) / 2 + H * ScenePainters.SEA;
		float cx = -M() + px * 40 * 0.1f + W() * ScenePainters.OMX;
		for (int i = 0; i < 2; i++) { // two layers of glints sliding against each other
			float jx = (float) Math.sin(t * (0.9 + i * 0.6) + i * 2) * width * 0.006f;
			BgTextures.draw(g, "ocean", "glitter", cx - W() / 2 + jx, sea + (float) Math.sin(t * 1.3 + i) * 0.6f, W(), H / 3);
		}
		layer(g, "ocean", "cliff", 0.9f, 0);
	}

	/** A bundled piece of art, cropped (not squished) to fill the screen. */
	private void photo(GuiGraphicsExtractor g, int idx) {
		cover(g, Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/gui/bg/" + PHOTO_RES[idx] + ".png"),
				PHOTO_SIZE[idx][0], PHOTO_SIZE[idx][1], 0, 0, width, height);
	}

	/** A looping bundled video clip, cropped (not squished) to fill the screen. Frames were pre-extracted (same quality as the source, just thinned to 12fps to keep the pack small). */
	private void video(GuiGraphicsExtractor g, long now) {
		int frame = 1 + (int) ((now - start) / 1000f * VIDEO_FPS) % VIDEO_FRAMES;
		Identifier id = Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/gui/bg/video1/f" + String.format("%03d", frame) + ".png");
		cover(g, id, VIDEO_W, VIDEO_H, 0, 0, width, height);
	}

	/** Draws a texture region cropped (never squished) to exactly fill (x, y, w, h). */
	private void cover(GuiGraphicsExtractor g, Identifier id, int iw, int ih, int x, int y, int w, int h) {
		float boxAspect = w / (float) h, imgAspect = iw / (float) ih;
		int u, v, uw, vh;
		if (imgAspect > boxAspect) { vh = ih; uw = (int) (ih * boxAspect); u = (iw - uw) / 2; v = 0; }
		else { uw = iw; vh = (int) (iw / boxAspect); u = 0; v = (ih - vh) / 2; }
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, uw, vh, iw, ih);
	}

	// ---------------------------------------------------------------- menu
	private static final String[] ITEMS = {"Singleplayer", "Multiplayer", "Minecraft Settings", "Client", "Quit Game"};
	private static final Style BIG = style("ui_big");
	private net.minecraft.client.gui.components.PlayerSkinWidget skin;
	private final float[] hover = new float[ITEMS.length];

	private int menuX() { return Math.max(24, (int) (width * 0.09f)); }
	private int itemY(int i) { return height / 2 - 18 + i * 22; }

	private void addSkin() {
		int h = (int) (height * 0.62f), w = h / 2;
		skin = addRenderableWidget(new net.minecraft.client.gui.components.PlayerSkinWidget(w, h, minecraft.getEntityModels(),
				capeOn(minecraft.getSkinManager().createLookup(minecraft.getGameProfile(), false))));
		setSkinPosition();
	}

	private void setSkinPosition() {
		if (skin == null) return;
		float side = MainMenu.INSTANCE.characterSide.is("Left") ? 0.28f : 0.72f;
		skin.setPosition((int) (width * side) - skin.getWidth() / 2, (int) (height * 0.2f));
	}

	/** The menu model wears the selected Yoru cape too. */
	private static java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> capeOn(java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> s) {
		return () -> dev.yoru.client.modules.Capes.INSTANCE.apply(s.get());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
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
		super.extractRenderState(g, mx, my, delta);
		floaters(g, now, ease);

		// logo + name
		int x = menuX() + (int) ((1 - ease) * -20), ly = itemY(0) - 46;
		geassMark(g, x + 19, ly + 15, 19, now, ease);
		g.text(font, Component.literal("Yoru Client").withStyle(BIG), x + 48, ly + 3, Render.alpha(0xFFFFFF, Math.max(5, (int) (255 * ease))), false);
		g.text(font, Component.literal("Minecraft 26.3 \u00b7 Welcome back, " + minecraft.getUser().getName()).withStyle(UI), x + 49, ly + 20, Render.alpha(0xC8C6D2, Math.max(5, (int) (220 * ease))), false);

		for (int i = 0; i < ITEMS.length; i++) {
			float d = Math.max(0, Math.min(1, (in * 900 - 120 - i * 70) / 450f));
			int iy = itemY(i);
			Component label = Component.literal(ITEMS[i]).withStyle(BOLD);
			int lw = font.width(label);
			boolean hov = Render.hover(mx, my, x - 6, iy - 4, x + lw + 14, iy + 13);
			hover[i] += ((hov ? 1 : 0) - hover[i]) * 0.25f;
			int ix = x + (int) ((1 - d) * -24) + (int) (hover[i] * 6);
			if (hover[i] > 0.02f) g.fill(x - 4, iy - 1, x - 2, iy + 9, Theme.INSTANCE.accent((int) (255 * hover[i]), i * 0.08f));
			int c = Render.lerp(0xFFD9D7E2, 0xFFFFFFFF, hover[i]);
			g.text(font, label, ix, iy, Render.alpha(c, Math.max(5, (int) (255 * d))), false);
		}

		int pby = height - 26;
		String bgLabel = "\u25d0  " + BG_NAMES[bg()];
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

	private void ellipse(GuiGraphicsExtractor g, float cx, float cy, float rx, float ry, int color) {
		for (int y = (int) -ry; y <= ry; y++) {
			int half = (int) (rx * Math.sqrt(Math.max(0, 1 - (y / ry) * (y / ry))));
			g.fill((int) cx - half, (int) cy + y, (int) cx + half, (int) cy + y + 1, color);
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

	/** Yoru's 🌑 moon mark: a dark full moon with a softly animated accent rim and crater details. */
	private void flower(GuiGraphicsExtractor g, float cx, float cy, float r, long now, float alpha) {
		if (alpha < 0.05f) return;
		int a = Math.max(0, Math.min(255, (int) (255 * alpha)));
		float pulse = 1f + 0.035f * (float) Math.sin(now / 900.0);
		int outer = (int) (r * pulse);
		disc(g, cx, cy, outer, Theme.INSTANCE.accent(a, 0));
		disc(g, cx, cy, Math.max(1, outer - 2), Render.alpha(0x090B14, a));
		ellipse(g, cx - r * .27f, cy - r * .22f, r * .16f, r * .11f, Render.alpha(0x343747, (int) (a * .62f)));
		ellipse(g, cx + r * .25f, cy + r * .18f, r * .10f, r * .08f, Render.alpha(0x343747, (int) (a * .48f)));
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

	/** Our loading screen fading away by itself, revealing the menu. */
	private void loadingFade(GuiGraphicsExtractor g, long now) {
		String mode = MainMenu.INSTANCE.intro.get();
		float t = (now - introStart) / 1000f, dur = mode.equals("Sakura bloom") ? 2.4f : 1.3f;
		if (t > dur) { finishIntro(); return; }
		float a = Math.max(0, Math.min(1, 1 - (t - dur * 0.35f) / (dur * 0.65f)));
		g.fill(0, 0, width, height, Render.alpha(0x07060C, (int) (255 * a)));
		if (mode.equals("Sakura bloom")) petals(g, now);
		geassMark(g, width / 2f, height / 2f - 10, 23 + 8 * (1 - a), now, a);
		g.centeredText(font, Component.literal("YORU").withStyle(BOLD), width / 2, height / 2 + 16, Render.alpha(0xFFFFFF, (int) (255 * a)));
	}

	private static final int THUMB_W = 50, THUMB_H = 28;

	/** Cropped thumbnail of a bundled photo background, for the picker row. */
	private void thumbPhoto(GuiGraphicsExtractor g, int idx, int x, int y) {
		cover(g, Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/gui/bg/" + PHOTO_RES[idx] + ".png"),
				PHOTO_SIZE[idx][0], PHOTO_SIZE[idx][1], x, y, THUMB_W, THUMB_H);
	}

	/** Thumbnail for the video background: first frame, cropped the same way. */
	private void thumbVideo(GuiGraphicsExtractor g, int x, int y) {
		cover(g, Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/gui/bg/video1/f001.png"), VIDEO_W, VIDEO_H, x, y, THUMB_W, THUMB_H);
	}

	private void pickerRow(GuiGraphicsExtractor g, int mx, int my, int pby) {
		int y = pby - THUMB_H - 22;
		int[][] cols = {{0xFF05060C, 0xFF161B30}, {0xFF2A1B3D, 0xFFE9809A}, {0xFF020812, 0xFF3CFFB0}, {0xFF070B1E, 0xFF2B3566}, {0xFF2A2D33, 0xFF5D626B}};
		for (int i = 0; i < BG_NAMES.length; i++) {
			int x = 8 + i * (THUMB_W + 6);
			boolean sel = i == bg(), hov = Render.hover(mx, my, x, y, x + THUMB_W, y + THUMB_H + 12);
			Render.round(g, x - 2, y - 2, x + THUMB_W + 2, y + THUMB_H + 14, 7, Render.alpha(0x0E0C14, 200));
			if (i == 10) { g.fill(x, y, x + THUMB_W, y + THUMB_H, 0xFF18051C); geassMark(g, x + THUMB_W / 2f, y + THUMB_H / 2f, 8, System.currentTimeMillis(), 1); }
			else if (i == 9) thumbVideo(g, x, y);
			else if (i >= 5) thumbPhoto(g, i - 5, x, y);
			else for (int r = 0; r < THUMB_H; r++) g.fill(x, y + r, x + THUMB_W, y + r + 1, Render.lerp(cols[i][0], cols[i][1], r / (float) THUMB_H));
			if (i == 1) disc(g, x + THUMB_W / 2f, y + THUMB_H * 0.6f, 7, 0xFFFFE3C8);
			if (i == 3) disc(g, x + THUMB_W / 2f, y + THUMB_H * 0.35f, 4, 0xFFEFF4FF);
			Render.outline(g, x - 2, y - 2, x + THUMB_W + 2, y + THUMB_H + 14, 7, sel ? Theme.INSTANCE.accent(255, 0) : hov ? 0x80FFFFFF : 0x30FFFFFF);
			g.centeredText(font, Component.literal(BG_NAMES[i]).withStyle(UI), x + THUMB_W / 2, y + THUMB_H + 3, 0xFFFFFFFF);
		}
		// Character placement controls live inside the background picker.
		// Keep the side selector on its own row so the picker fits narrow windows.
		int controlX = 8;
		int controlY = y + THUMB_H + 17;
		g.text(font, Component.literal("Character position").withStyle(UI), controlX, controlY, 0xFFFFFFFF, false);
		String[] sides = {"Left", "Right"};
		for (int i = 0; i < sides.length; i++) {
			int bx = controlX + 112 + i * 58, by = controlY - 3;
			boolean selected = MainMenu.INSTANCE.characterSide.is(sides[i]);
			boolean hovered = Render.hover(mx, my, bx, by, bx + 52, by + 20);
			Render.round(g, bx, by, bx + 52, by + 20, 6, selected ? Theme.INSTANCE.accent(220, 0) : Render.alpha(0xFFFFFF, hovered ? 45 : 22));
			Render.outline(g, bx, by, bx + 52, by + 20, 6, selected ? Theme.INSTANCE.accent(255, 0) : Render.alpha(0xFFFFFF, 55));
			g.centeredText(font, Component.literal(sides[i]).withStyle(UI), bx + 26, by + 6, 0xFFFFFFFF);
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
			int y = pby - THUMB_H - 58;
			int controlX = 8 + 112;
			int controlY = y + THUMB_H + 14;
			for (int i = 0; i < 2; i++) {
				int bx = controlX + i * 58, by = controlY - 3;
				if (Render.hover(e.x(), e.y(), bx, by, bx + 52, by + 20)) {
					MainMenu.INSTANCE.characterSide.index = i;
					setSkinPosition();
					Config.save();
					return true;
				}
			}
			for (int i = 0; i < BG_NAMES.length; i++) {
				int x = 8 + i * (THUMB_W + 6);
				if (Render.hover(e.x(), e.y(), x, y, x + THUMB_W, y + THUMB_H + 12)) {
					MainMenu.INSTANCE.background.index = i;
					Config.save();
					return true;
				}
			}
		}
		String bgLabel = "\u25d0  " + BG_NAMES[bg()];
		int pw = font.width(Component.literal(bgLabel).withStyle(UI)) + 18;
		if (Render.hover(e.x(), e.y(), 8, pby, 8 + pw, pby + 18)) { picker = !picker; return true; }
		int sw = font.width(Component.literal("\u2727  Skins").withStyle(UI)) + 18, sx = width - 8 - sw;
		if (Render.hover(e.x(), e.y(), sx, pby, sx + sw, pby + 18)) { minecraft.gui.setScreen(new ClickGui().tab(1).parent(this)); return true; }
		picker = false;

		int x = menuX();
		for (int i = 0; i < ITEMS.length; i++) {
			int iy = itemY(i), lw = font.width(Component.literal(ITEMS[i]).withStyle(BOLD));
			if (!Render.hover(e.x(), e.y(), x - 6, iy - 4, x + lw + 14, iy + 13)) continue;
			switch (i) {
				case 0 -> minecraft.gui.setScreen(new SelectWorldScreen(this));
				case 1 -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
				case 2 -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options));
				case 3 -> minecraft.gui.setScreen(new ClickGui().parent(this));
				default -> minecraft.stop();
			}
			return true;
		}
		return super.mouseClicked(e, doubleClick);
	}
}
