package dev.yoru.client.modules;

import java.awt.image.BufferedImage;
import java.util.List;

import dev.yoru.client.gui.bg.BgTextures;
import dev.yoru.client.gui.bg.Canvas;
import dev.yoru.client.media.Lyrics;
import dev.yoru.client.media.MediaBridge;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Now playing (Spotify or any Windows player): cover, progress, controls and synced lyrics. Open chat to click the controls. */
public class MediaWidget extends HudModule {
	public static MediaWidget INSTANCE;
	private final Setting.Bool controls = add(new Setting.Bool("Controls", true));
	private final Setting.Mode lyrics = add(new Setting.Mode("Lyrics", 1, "Off", "Lines", "Karaoke").segments());
	private final Setting.Mode lyricStyle = add(new Setting.Mode("Lyrics style", 0, "Classic", "Glow", "Bubble").segments());
	private final Setting.Mode lyricPlace = add(new Setting.Mode("Lyrics place", 0, "Under widget", "Above hotbar"));
	private static final int W = 200, CARD = 62;
	private static final int[][] BUTTONS = {{92, 47, 14, 12}, {112, 47, 14, 12}, {132, 47, 14, 12}, {162, 47, 14, 12}, {180, 47, 14, 12}};
	private static final String[] COMMANDS = {"prev", "play", "next", "voldown", "volup"};
	private long flash; private int flashIdx = -1;

	public MediaWidget() {
		super("Media", "What's playing on Spotify (or any player on Windows): cover, progress, controls and synced lyrics with styles. Open chat to click the controls. No login needed.", false, 0.99, 0.14);
		INSTANCE = this;
	}

	@Override public void onTick() { MediaBridge.start(); Lyrics.update(MediaBridge.track); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		MediaBridge.Track t = MediaBridge.track;
		if (t == null && editor) t = new MediaBridge.Track(true, "Song title", "Artist", "", 62000, 214000, System.currentTimeMillis());
		if (MediaBridge.coverChanged) loadCover();
		boolean under = !lyrics.is("Off") && lyricPlace.index == 0;
		w = W;
		h = CARD + (under ? 30 : 0);
		Hud.pill(g, 0, 0, W, CARD);
		if (t == null) {
			Hud.text(g, MediaBridge.SUPPORTED ? "Nothing playing" : "Media needs Windows", 10, CARD / 2 - 4, 0xFFB8B6C4);
			return;
		}
		// cover
		Render.round(g, 6, 6, 50, 50, 4, 0xFF2A2833);
		if (MediaBridge.track != null && BgTextures.has("media", "cover")) BgTextures.draw(g, "media", "cover", 7, 7, 42, 42);
		else Hud.text(g, "♪", 24, 24, Theme.INSTANCE.accent(255, 0));
		// title and artist
		Hud.text(g, fit(t.title(), W - 64), 56, 8, 0xFFFFFFFF);
		Hud.text(g, fit(t.artist(), W - 64), 56, 19, 0xFFA9A7B6);
		// progress
		long pos = t.position();
		float pct = t.dur() > 0 ? pos / (float) t.dur() : 0;
		g.fill(56, 32, W - 6, 34, 0xFF3A3846);
		g.fill(56, 32, 56 + (int) ((W - 62) * pct), 34, Theme.INSTANCE.accent(255, 0));
		if (!controls.value) {
			Hud.text(g, time(pos), 56, 38, 0xFF8E8C9A);
			String d = time(t.dur());
			Hud.text(g, d, W - 6 - Hud.width(d), 38, 0xFF8E8C9A);
		} else {
			Hud.text(g, time(pos), 56, 49, 0xFF8E8C9A);
			for (int i = 0; i < BUTTONS.length; i++) button(g, i, t.playing());
		}
		if (!lyrics.is("Off")) {
			if (under) drawLyrics(g, t, W / 2, CARD + 6);
			else { // screen space, centered above the hotbar
				g.pose().pushMatrix();
				g.pose().scale(1 / scale.f());
				g.pose().translate(-px(g.guiWidth()), -py(g.guiHeight()));
				drawLyrics(g, t, g.guiWidth() / 2, g.guiHeight() - 78);
				g.pose().popMatrix();
			}
		}
	}

	private void drawLyrics(GuiGraphicsExtractor g, MediaBridge.Track t, int cx, int y) {
		List<Lyrics.Line> ls = Lyrics.lines;
		if (ls.isEmpty()) return;
		long pos = t.position();
		int i = Lyrics.at(ls, pos);
		String cur = i >= 0 ? ls.get(i).text() : "♪", next = i + 1 < ls.size() ? ls.get(i + 1).text() : "";
		if (cur.isBlank()) cur = "♪";
		int accent = Theme.INSTANCE.accent(255, 0), cw = Hud.width(cur), x = cx - cw / 2;
		switch (lyricStyle.get()) {
			case "Bubble" -> Render.round(g, x - 8, y - 4, x + cw + 8, y + 12, 7, 0xC0141318);
			case "Glow" -> { for (int[] o : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) g.text(mc.font, Component.literal(cur), x + o[0], y + o[1], Render.alpha(accent, 90), false); }
			default -> {}
		}
		if (lyrics.is("Karaoke") && i >= 0) { // the sung part fills with the accent color
			long start = ls.get(i).time(), end = i + 1 < ls.size() ? ls.get(i + 1).time() : start + 4000;
			float f = Math.max(0, Math.min(1, (pos - start) / (float) Math.max(1, end - start)));
			g.text(mc.font, Component.literal(cur), x, y, 0xFF8E8C9A, true);
			int sx = (int) (x + cw * f);
			g.enableScissor(x - 1, y - 2, sx, y + 10);
			g.text(mc.font, Component.literal(cur), x, y, accent, true);
			g.disableScissor();
		} else g.text(mc.font, Component.literal(cur), x, y, lyricStyle.is("Glow") ? 0xFFFFFFFF : 0xFFF2F0F8, true);
		if (!next.isBlank()) g.text(mc.font, Component.literal(next), cx - Hud.width(next) / 2, y + 13, 0x90B8B6C4, true);
	}

	private void button(GuiGraphicsExtractor g, int i, boolean playing) {
		int[] b = BUTTONS[i];
		boolean hot = flashIdx == i && System.currentTimeMillis() - flash < 180;
		Render.round(g, b[0], b[1], b[0] + b[2], b[1] + b[3], 3, hot ? Theme.INSTANCE.accent(255, 0) : 0x22FFFFFF);
		int cx = b[0] + b[2] / 2, cy = b[1] + b[3] / 2, c = 0xFFFFFFFF;
		switch (i) {
			case 0 -> { g.fill(cx - 3, cy - 3, cx - 2, cy + 3, c); tri(g, cx + 2, cy, -1, c); }
			case 1 -> { if (playing) { g.fill(cx - 2, cy - 3, cx - 1, cy + 3, c); g.fill(cx + 1, cy - 3, cx + 2, cy + 3, c); } else tri(g, cx - 1, cy, 1, c); }
			case 2 -> { tri(g, cx - 2, cy, 1, c); g.fill(cx + 2, cy - 3, cx + 3, cy + 3, c); }
			default -> { // speaker with - or +
				g.fill(cx - 4, cy - 1, cx - 2, cy + 1, c); tri(g, cx - 2, cy, -1, c);
				g.fill(cx + 1, cy, cx + 4, cy + 1, c);
				if (i == 4) g.fill(cx + 2, cy - 1, cx + 3, cy + 2, c);
			}
		}
	}

	/** Small triangle pointing right (dir 1) or left (-1), tip at x. */
	private static void tri(GuiGraphicsExtractor g, int x, int cy, int dir, int c) {
		for (int k = 0; k < 4; k++) {
			int x1 = dir > 0 ? x + k : x - k - 1;
			g.fill(x1, cy - 3 + k, x1 + 1, cy + 3 - k, c);
		}
	}

	/** Called on a left click while chat is open; true if it hit a control. */
	public boolean click(double gx, double gy, int screenW, int screenH) {
		if (!isEnabled() || !controls.value || MediaBridge.track == null) return false;
		double lx = (gx - px(screenW)) / scale.value, ly = (gy - py(screenH)) / scale.value;
		for (int i = 0; i < BUTTONS.length; i++) {
			int[] b = BUTTONS[i];
			if (lx >= b[0] && lx < b[0] + b[2] && ly >= b[1] && ly < b[1] + b[3]) {
				MediaBridge.send(COMMANDS[i]);
				flash = System.currentTimeMillis(); flashIdx = i;
				return true;
			}
		}
		return false;
	}

	private void loadCover() {
		MediaBridge.coverChanged = false;
		try {
			BufferedImage img = javax.imageio.ImageIO.read(MediaBridge.cover.toFile());
			if (img == null) return;
			int n = 128; // downscale to a small square (center crop)
			int side = Math.min(img.getWidth(), img.getHeight()), ox = (img.getWidth() - side) / 2, oy = (img.getHeight() - side) / 2;
			Canvas c = new Canvas(n, n);
			for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) c.px[y * n + x] = img.getRGB(ox + x * side / n, oy + y * side / n) | 0xFF000000;
			BgTextures.uploadNow("media", "cover", c);
		} catch (Exception ignored) {}
	}

	private String fit(String s, int max) {
		if (Hud.width(s) <= max) return s;
		while (s.length() > 1 && Hud.width(s + "…") > max) s = s.substring(0, s.length() - 1);
		return s + "…";
	}

	private static String time(long ms) { long s = ms / 1000; return s / 60 + ":" + String.format("%02d", s % 60); }
}
