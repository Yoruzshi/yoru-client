package dev.yoru.client.gui;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import dev.yoru.client.Config;
import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import dev.yoru.client.module.Setting;
import dev.yoru.client.modules.Theme;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The Yoru menu (Right Shift). Tabs on top, categories on the left, modules as cards. */
public class ClickGui extends Screen {
	private static final String[] TABS = {"Modules", "Skins", "PvP Skins", "HUD", "Configs", "Settings"};
	private static final int W = 440, H = 270, SIDE = 92, TOP = 26;

	private int tab = 0;
	private Category category = Category.VISUALS;
	private String search = "";
	private double scroll;
	private float open;

	// active drags
	private Setting.Num dragNum;
	private Setting.Color dragHue;
	private int dragX1, dragX2;
	private HudModule dragHud;
	private double dragOffX, dragOffY;

	/** clickable areas rebuilt every frame */
	private final List<Area> areas = new ArrayList<>();

	private record Area(int x1, int y1, int x2, int y2, Click action) {}

	private interface Click { void run(int button, double mx, double my); }

	public ClickGui() { super(Component.literal("Yoru")); }

	/** Opens straight on a category and optionally a module's settings page. */
	public ClickGui(Category category, Module page) {
		this();
		this.category = category;
		this.page = page;
	}

	@Override
	public boolean isPauseScreen() { return false; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
		if (tab == 3) return;
		if (minecraft.level != null) super.extractBackground(g, mx, my, delta); // vanilla blur behind the glass
		else g.fill(0, 0, width, height, 0x99000000);
		g.fill(0, 0, width, height, 0x22000000);
	}

	/** UI scale so the panel always fits, even on big GUI scales / small windows. */
	private float s = 1;
	private float fit() { return Math.min(1f, Math.min((width - 12) / (float) W, (height - 12) / (float) H)); }
	private int x0() { return (int) ((width / s - W) / 2); }
	private int y0() { return (int) ((height / s - H) / 2); }
	/** Mouse to panel space (the HUD editor works in real screen space). */
	private double v(double c) { return tab == 3 ? c : c / s; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		open = Math.min(1f, open + delta * 0.15f);
		areas.clear();
		if (tab == 3) { hudEditor(g, mx, my); return; }
		s = fit();
		mx = (int) (mx / s);
		my = (int) (my / s);
		g.pose().pushMatrix();
		g.pose().scale(s);
		panel(g, mx, my);
		g.pose().popMatrix();
	}

	private void panel(GuiGraphicsExtractor g, int mx, int my) {
		Theme t = Theme.INSTANCE;
		int x0 = x0(), y0 = y0() + (int) ((1 - open) * 12);
		Render.round(g, x0, y0, x0 + W, y0 + H, 10, t.panel());
		Render.round(g, x0 + 1, y0 + 1, x0 + W - 1, y0 + TOP, 9, 0x0CFFFFFF); // glass sheen on the header
		if (tab == 0) g.fill(x0 + 1, y0 + TOP, x0 + SIDE, y0 + H - 1, 0x10000000); // darker sidebar
		Render.outline(g, x0, y0, x0 + W, y0 + H, 10, 0x2AFFFFFF);

		// logo + tabs
		g.text(font, Component.literal("YORU").withStyle(YoruTitleScreen.TITLE_STYLE), x0 + 10, y0 + 9, 0xFFFFFFFF);
		int tx = x0 + 60;
		for (int i = 0; i < TABS.length; i++) {
			int tw = font.width(TABS[i]) + 14;
			boolean sel = i == tab;
			if (sel) Render.round(g, tx, y0 + 6, tx + tw, y0 + 20, 7, t.accent(230, i * 0.1f));
			else if (Render.hover(mx, my, tx, y0 + 6, tx + tw, y0 + 20)) Render.round(g, tx, y0 + 6, tx + tw, y0 + 20, 7, 0x22FFFFFF);
			g.text(font, TABS[i], tx + 7, y0 + 9, sel ? 0xFF101010 : 0xFFB8B8C0);
			final int idx = i;
			areas.add(new Area(tx, y0 + 6, tx + tw, y0 + 20, (b, x, y) -> { tab = idx; scroll = 0; page = null; }));
			tx += tw + 4;
		}
		int cx = x0 + W - 18;
		g.text(font, "x", cx + 3, y0 + 9, 0xFF888890);
		areas.add(new Area(cx, y0 + 5, cx + 12, y0 + 19, (b, x, y) -> onClose()));
		g.fill(x0 + 1, y0 + TOP, x0 + W - 1, y0 + TOP + 1, 0x18FFFFFF);

		switch (tab) {
			case 0 -> modulesTab(g, mx, my, x0, y0);
			case 1 -> skinsTab(g, mx, my, x0, y0);
			case 4 -> configsTab(g, mx, my, x0, y0);
			case 5 -> settingsTab(g, mx, my, x0, y0);
			default -> comingSoon(g, x0, y0);
		}

		// footer hints
		if (tab == 0) g.text(font, page == null ? "Click: toggle    \u2699 / Right click: settings    Type to search" : "Esc: back", x0 + SIDE + 10, y0 + H - 12, 0xFF60606A);
	}

	private void sidebar(GuiGraphicsExtractor g, int mx, int my, int x0, int y0) {
		Theme t = Theme.INSTANCE;
		g.text(font, "CATEGORIES", x0 + 10, y0 + TOP + 8, 0xFF60606A);
		int y = y0 + TOP + 20;
		for (Category c : Category.values()) {
			List<Module> ms = ModuleManager.in(c);
			long on = ms.stream().filter(Module::isEnabled).count();
			boolean sel = c == category && search.isEmpty();
			if (sel) {
				Render.round(g, x0 + 6, y, x0 + SIDE - 6, y + 18, 6, Render.alpha(t.accent(255, 0), 50));
				Render.outline(g, x0 + 6, y, x0 + SIDE - 6, y + 18, 6, t.accent(200, 0));
			} else if (Render.hover(mx, my, x0 + 6, y, x0 + SIDE - 6, y + 18)) {
				Render.round(g, x0 + 6, y, x0 + SIDE - 6, y + 18, 6, 0x14FFFFFF);
			}
			g.text(font, c.icon, x0 + 11, y + 5, sel ? t.accent(255, 0) : 0xFF7A7A86);
			g.text(font, c.title, x0 + 23, y + 5, sel ? 0xFFFFFFFF : 0xFFB0B0B8);
			String n = String.valueOf(ms.size());
			g.text(font, n, x0 + SIDE - 12 - font.width(n), y + 5, 0xFF70707A);
			if (on > 0) g.fill(x0 + SIDE - 18 - font.width(n), y + 8, x0 + SIDE - 16 - font.width(n), y + 10, t.accent(255, 0));
			areas.add(new Area(x0 + 6, y, x0 + SIDE - 6, y + 18, (b, xx, yy) -> { category = c; search = ""; scroll = 0; page = null; }));
			y += 20;
		}
		// profile card
		int py = y0 + H - 34;
		Render.round(g, x0 + 6, py, x0 + SIDE - 6, py + 26, 6, t.card());
		String name = minecraft.getUser().getName();
		g.text(font, name.length() > 11 ? name.substring(0, 11) : name, x0 + 12, py + 4, 0xFFFFFFFF);
		long on = ModuleManager.MODULES.stream().filter(Module::isEnabled).count();
		g.text(font, on + " modules on", x0 + 12, py + 15, t.accent(255, 0.3f));
	}

	private static final int COLS = 3, CARD_H = 50;
	private Module page; // module whose settings page is open

	private void modulesTab(GuiGraphicsExtractor g, int mx, int my, int x0, int y0) {
		sidebar(g, mx, my, x0, y0);
		if (page != null) { settingsPage(g, mx, my, x0, y0); return; }
		Theme t = Theme.INSTANCE;
		int lx = x0 + SIDE + 4, rx = x0 + W - 10, top = y0 + TOP + 6;

		List<Module> list = search.isEmpty() ? ModuleManager.in(category)
				: ModuleManager.MODULES.stream().filter(m -> (m.name + " " + m.description).toLowerCase().contains(search.toLowerCase())).toList();
		String title = search.isEmpty() ? category.title : "Search";
		g.text(font, title, lx + 4, top + 4, 0xFFFFFFFF);
		long on = list.stream().filter(Module::isEnabled).count();
		g.text(font, on + "/" + list.size() + " on", lx + 10 + font.width(title), top + 4, 0xFF80808C);

		// search box
		int sx = rx - 110;
		Render.round(g, sx, top, rx, top + 15, 7, 0x1EFFFFFF);
		Render.outline(g, sx, top, rx, top + 15, 7, search.isEmpty() ? 0x14FFFFFF : t.accent(160, 0));
		g.text(font, search.isEmpty() ? "\u2315 Search" : search + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), sx + 7, top + 4, search.isEmpty() ? 0xFF70707C : 0xFFFFFFFF);

		int listTop = top + 22, listBottom = y0 + H - 18;
		if (category == Category.COMBAT && search.isEmpty()) {
			Render.round(g, lx, listTop, rx, listTop + 14, 5, 0x30FF4A5A);
			g.text(font, "\u26a0 Singleplayer only: these turn off by themselves on servers.", lx + 6, listTop + 3, 0xFFFF9AA4);
			listTop += 18;
		}
		g.enableScissor(lx, listTop, rx + 2, listBottom);
		int cw = (rx - lx - (COLS - 1) * 5) / COLS;
		int y = listTop - (int) scroll;
		if (list.isEmpty()) g.text(font, "More modules coming in the next updates.", lx + 4, y + 6, 0xFF70707A);
		for (int i = 0; i < list.size(); i++) {
			Module m = list.get(i);
			int cx = lx + (i % COLS) * (cw + 5), cy = y + (i / COLS) * (CARD_H + 5);
			card(g, mx, my, m, cx, cy, cx + cw, cy + CARD_H, listTop, listBottom);
		}
		g.disableScissor();
		int rows = (list.size() + COLS - 1) / COLS;
		int total = rows * (CARD_H + 5);
		scroll = Math.max(0, Math.min(scroll, Math.max(0, total - (listBottom - listTop))));
	}

	private void card(GuiGraphicsExtractor g, int mx, int my, Module m, int x1, int y1, int x2, int y2, int clipTop, int clipBottom) {
		Theme t = Theme.INSTANCE;
		boolean vis = y2 > clipTop && y1 < clipBottom;
		boolean hov = vis && Render.hover(mx, my, x1, Math.max(y1, clipTop), x2, Math.min(y2, clipBottom));
		int bg = m.isEnabled() ? Render.alpha(t.accent(255, 0), hov ? 52 : 38) : (hov ? 0x26FFFFFF : t.card());
		Render.round(g, x1, y1, x2, y2, 7, bg);
		Render.outline(g, x1, y1, x2, y2, 7, m.isEnabled() ? t.accent(200, y1 / 400f) : 0x16FFFFFF);
		var icon = Icons.of(m);
		if (!icon.isEmpty()) {
			g.pose().pushMatrix();
			g.pose().translate(x1 + 5, y1 + 3);
			g.pose().scale(0.75f);
			g.item(icon, 0, 0);
			g.pose().popMatrix();
		}
		int nx = icon.isEmpty() ? x1 + 7 : x1 + 20;
		g.text(font, trim(m.name, x2 - nx - 6), nx, y1 + 6, 0xFFFFFFFF);
		List<String> lines = wrap(m.description, x2 - x1 - 14, 2);
		for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x1 + 7, y1 + 18 + i * 9, 0xFF8A8A96);
		// bottom row: settings gear + toggle
		boolean hasSettings = m.settings.stream().anyMatch(st -> !st.hidden);
		int gx = x1 + 6, gy = y2 - 13;
		if (hasSettings) {
			boolean gh = Render.hover(mx, my, gx - 1, gy - 1, gx + 11, gy + 10);
			g.text(font, "\u2699", gx + 1, gy + 1, gh ? t.accent(255, 0) : 0xFF8A8A96);
		}
		toggle(g, x2 - 24, y2 - 14, m.isEnabled());
		if (!vis) return;
		int cy1 = Math.max(y1, clipTop), cy2 = Math.min(y2, clipBottom);
		areas.add(new Area(x1, cy1, x2, cy2, (b, xx, yy) -> {
			if (b == 1 && hasSettings) openPage(m);
			else m.toggle();
		}));
		if (hasSettings && gy >= clipTop && gy + 10 <= clipBottom) areas.add(new Area(gx - 2, gy - 2, gx + 12, gy + 11, (b, xx, yy) -> openPage(m)));
	}

	private void openPage(Module m) { page = m; scroll = 0; }

	private void settingsPage(GuiGraphicsExtractor g, int mx, int my, int x0, int y0) {
		Theme t = Theme.INSTANCE;
		Module m = page;
		int lx = x0 + SIDE + 4, rx = x0 + W - 10, top = y0 + TOP + 6;
		boolean bh = Render.hover(mx, my, lx, top, lx + 40, top + 15);
		Render.round(g, lx, top, lx + 40, top + 15, 7, bh ? 0x30FFFFFF : 0x1AFFFFFF);
		g.text(font, "\u2039 Back", lx + 6, top + 4, 0xFFFFFFFF);
		areas.add(new Area(lx, top, lx + 40, top + 15, (b, xx, yy) -> { page = null; scroll = 0; }));
		g.text(font, m.name, lx + 48, top + 4, 0xFFFFFFFF);
		toggle(g, rx - 20, top + 2, m.isEnabled());
		areas.add(new Area(rx - 22, top, rx, top + 15, (b, xx, yy) -> m.toggle()));

		int bodyTop = top + 22, bodyBottom = y0 + H - 18;
		Render.round(g, lx, bodyTop, rx, bodyBottom, 7, t.card());
		var icon = Icons.of(m);
		int tx0 = lx + 8;
		if (!icon.isEmpty()) { g.item(icon, lx + 8, bodyTop + 6); tx0 = lx + 30; }
		List<String> story = wrap(m.description, rx - tx0 - 10, 3);
		for (int i = 0; i < story.size(); i++) g.text(font, story.get(i), tx0, bodyTop + 6 + i * 9, 0xFF9A9AA6);
		int sep = bodyTop + 9 + Math.max(2, story.size()) * 9;
		g.fill(lx + 8, sep, rx - 8, sep + 1, 0x14FFFFFF);
		int clipTop = sep + 3, clipBottom = bodyBottom - 4;
		g.enableScissor(lx, clipTop, rx, clipBottom);
		drawSettings(g, mx, my, m, lx + 10, rx - 10, clipTop + 2 - (int) scroll, clipTop, clipBottom);
		g.disableScissor();
		scroll = Math.max(0, Math.min(scroll, Math.max(0, settingsHeight(m) - (clipBottom - clipTop))));
	}

	private List<String> wrap(String text, int w, int maxLines) {
		List<String> out = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String test = line.isEmpty() ? word : line + " " + word;
			if (font.width(test) > w && !line.isEmpty()) {
				out.add(line.toString());
				line = new StringBuilder(word);
				if (out.size() == maxLines) break;
			} else line = new StringBuilder(test);
		}
		if (out.size() < maxLines && !line.isEmpty()) out.add(line.toString());
		else if (out.size() == maxLines) out.set(maxLines - 1, trim(out.get(maxLines - 1) + " " + line, w));
		return out;
	}

	private int settingsHeight(Module m) {
		int n = 0;
		for (Setting s : m.settings) if (!s.hidden) n++;
		return n * 16 + 26;
	}

	private void drawSettings(GuiGraphicsExtractor g, int mx, int my, Module m, int x1, int x2, int y, int clipTop, int clipBottom) {
		Theme t = Theme.INSTANCE;
		for (Setting s : m.settings) {
			if (s.hidden) continue;
			boolean visible = y + 14 > clipTop && y < clipBottom;
			g.text(font, s.name, x1, y + 3, 0xFFC8C8D0);
			int cx1 = x2 - Math.min(120, (x2 - x1) / 2), cx2 = x2;
			if (s instanceof Setting.Bool b) {
				toggle(g, x2 - 18, y + 1, b.value);
				if (visible) areas.add(new Area(x2 - 18, y, x2, y + 12, (btn, xx, yy) -> b.value = !b.value));
			} else if (s instanceof Setting.Num n) {
				double pct = (n.value - n.min) / (n.max - n.min);
				g.fill(cx1, y + 6, cx2 - 34, y + 8, 0x33FFFFFF);
				g.fill(cx1, y + 6, cx1 + (int) ((cx2 - 34 - cx1) * pct), y + 8, t.accent(255, 0));
				int kx = cx1 + (int) ((cx2 - 34 - cx1) * pct);
				Render.round(g, kx - 3, y + 4, kx + 3, y + 10, 3, 0xFFFFFFFF);
				String v = n.step >= 1 ? String.valueOf(n.i()) : String.format("%.2f", n.value);
				g.text(font, v, cx2 - 30, y + 3, 0xFF9A9AA4);
				final int a = cx1, bb = cx2 - 34;
				if (visible) areas.add(new Area(cx1 - 3, y, cx2 - 34 + 3, y + 14, (btn, xx, yy) -> { dragNum = n; dragX1 = a; dragX2 = bb; dragTo(xx); }));
			} else if (s instanceof Setting.Mode md) {
				String v = "< " + md.get() + " >";
				int vw = font.width(v) + 10;
				Render.round(g, x2 - vw, y, x2, y + 13, 6, 0x22FFFFFF);
				g.text(font, v, x2 - vw + 5, y + 3, 0xFFFFFFFF);
				final int mid = x2 - vw / 2;
				if (visible) areas.add(new Area(x2 - vw, y, x2, y + 13, (btn, xx, yy) -> md.cycle(btn == 1 || xx < mid ? -1 : 1)));
			} else if (s instanceof Setting.Color c) {
				int hx1 = cx1, hx2 = cx2 - 34;
				for (int i = hx1; i < hx2; i++) g.fill(i, y + 4, i + 1, y + 10, java.awt.Color.HSBtoRGB((i - hx1) / (float) (hx2 - hx1), 0.75f, 1f) | 0xFF000000);
				int kx = hx1 + (int) ((hx2 - hx1) * c.hue);
				g.fill(kx - 1, y + 2, kx + 1, y + 12, 0xFFFFFFFF);
				Render.round(g, cx2 - 30, y + 1, cx2, y + 12, 5, c.rainbow ? t.accent(255, 0) : 0x22FFFFFF);
				g.text(font, "RGB", cx2 - 24, y + 3, c.rainbow ? 0xFF101010 : 0xFFFFFFFF);
				if (visible) {
					areas.add(new Area(hx1, y, hx2, y + 14, (btn, xx, yy) -> { dragHue = c; dragX1 = hx1; dragX2 = hx2; dragTo(xx); }));
					areas.add(new Area(cx2 - 30, y, cx2, y + 13, (btn, xx, yy) -> c.rainbow = !c.rainbow));
				}
			}
			y += 16;
		}
		// Default: back to how the client ships it
		y += 4;
		int dw = font.width("\u21ba Default") + 14;
		boolean dh = Render.hover(mx, my, x1, y, x1 + dw, y + 14);
		Render.round(g, x1, y, x1 + dw, y + 14, 7, dh ? 0x38FFFFFF : 0x1EFFFFFF);
		g.text(font, "\u21ba Default", x1 + 7, y + 3, 0xFFFFFFFF);
		if (y + 14 > clipTop && y < clipBottom) areas.add(new Area(x1, y, x1 + dw, y + 14, (btn, xx, yy) -> m.resetSettings()));
	}

	private void dragTo(double mx) {
		double pct = Math.max(0, Math.min(1, (mx - dragX1) / (double) (dragX2 - dragX1)));
		if (dragNum != null) dragNum.set(dragNum.min + pct * (dragNum.max - dragNum.min));
		if (dragHue != null) dragHue.hue = (float) pct;
	}

	private void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
		Render.round(g, x, y, x + 18, y + 10, 5, on ? Theme.INSTANCE.accent(255, 0) : 0x40FFFFFF);
		int k = on ? x + 9 : x + 1;
		Render.round(g, k, y + 1, k + 8, y + 9, 4, 0xFFFFFFFF);
	}

	private void configsTab(GuiGraphicsExtractor g, int mx, int my, int x0, int y0) {
		int x = x0 + 16, y = y0 + TOP + 14;
		g.text(font, "Configs", x, y, 0xFFFFFFFF);
		g.text(font, "Your settings save automatically to config/yoru/config.json.", x, y + 14, 0xFF8A8A94);
		button(g, mx, my, x, y + 34, "Save now", Config::save);
		button(g, mx, my, x + 90, y + 34, "Reload", Config::load);
	}

	private void settingsTab(GuiGraphicsExtractor g, int mx, int my, int x0, int y0) {
		int x = x0 + 16, y = y0 + TOP + 14;
		g.text(font, "Settings", x, y, 0xFFFFFFFF);
		g.text(font, "Menu key: " + YoruClient.menuKey.getTranslatedKeyMessage().getString() + "   Zoom key: " + YoruClient.zoomKey.getTranslatedKeyMessage().getString()
				+ "  (change them in Options > Controls)", x, y + 14, 0xFF8A8A94);
		g.text(font, "Vanilla: turns every Yoru visual off and resets all settings.", x, y + 34, 0xFF8A8A94);
		button(g, mx, my, x, y + 48, "Vanilla", () -> { ModuleManager.vanilla(); Config.save(); });
		g.text(font, "Theme colors are in Modules > Client > Themes.", x, y + 76, 0xFF8A8A94);
	}

	// ---------------- Skins tab ----------------
	private Cosmetic selectedCos;
	private boolean autoRotate = true;

	public ClickGui tab(int t) { tab = t; return this; }

	private void skinsTab(GuiGraphicsExtractor g, int mx, int my, int x0, int y0) {
		Theme t = Theme.INSTANCE;
		int top = y0 + TOP + 8, bottom = y0 + H - 8;

		// left: Skins 4D
		int l1 = x0 + 8, l2 = x0 + 126;
		g.text(font, "Skins 4D", l1 + 2, top, 0xFFFFFFFF);
		int cy = top + 14;
		boolean figura = FabricLoader.getInstance().isModLoaded("figura");
		Render.round(g, l1, cy, l2, cy + 52, 7, t.card());
		Render.outline(g, l1, cy, l2, cy + 52, 7, figura ? t.accent(180, 0) : 0x16FFFFFF);
		g.text(font, "Figura", l1 + 7, cy + 6, 0xFFFFFFFF);
		int sc = figura ? 0xFF6CFF7A : 0xFFFFB13B;
		g.text(font, figura ? "\u25cf Installed" : "\u25cf Waiting for 26.3", l1 + 7, cy + 18, sc);
		List<String> fl = wrap(figura ? "Open it from the pause menu to pick 4D avatars." : "4D models load here as soon as Figura updates.", l2 - l1 - 14, 2);
		for (int i = 0; i < fl.size(); i++) g.text(font, fl.get(i), l1 + 7, cy + 30 + i * 9, 0xFF8A8A96);
		cy += 58;
		java.nio.file.Path dir = FabricLoader.getInstance().getConfigDir().resolve("yoru/models");
		int count = 0;
		try { java.nio.file.Files.createDirectories(dir); try (var st = java.nio.file.Files.list(dir)) { count = (int) st.count(); } } catch (java.io.IOException ignored) {}
		Render.round(g, l1, cy, l2, cy + 52, 7, t.card());
		g.text(font, "Your models", l1 + 7, cy + 6, 0xFFFFFFFF);
		g.text(font, count + " file" + (count == 1 ? "" : "s"), l1 + 7, cy + 18, t.accent(255, 0));
		List<String> ml = List.of("Put models in:", "config/yoru/models");
		for (int i = 0; i < ml.size(); i++) g.text(font, ml.get(i), l1 + 7, cy + 30 + i * 9, 0xFF8A8A96);

		// middle: your skin preview
		int m1 = x0 + 132, m2 = x0 + 252;
		g.text(font, "Skin", m1 + 2, top, 0xFFFFFFFF);
		int py1 = top + 14, py2 = bottom - 22;
		Render.round(g, m1, py1, m2, py2, 8, 0x14FFFFFF);
		Render.round(g, m1 + 20, py2 - 18, m2 - 20, py2 - 8, 5, Render.alpha(t.accent(255, 0), 40)); // pedestal glow
		if (minecraft.player != null) {
			float fakeX = (m1 + m2) / 2f + (autoRotate ? (float) Math.sin(System.currentTimeMillis() / 1400.0) * 70 : mx - (m1 + m2) / 2f);
			float fakeY = autoRotate ? py1 + 50 : my;
			// the entity preview works in real screen pixels, so undo our menu scale around it
			g.pose().pushMatrix();
			g.pose().scale(1 / s);
			InventoryScreen.extractEntityInInventoryFollowsMouse(g, (int) ((m1 + 4) * s), (int) ((py1 + 4) * s), (int) ((m2 - 4) * s), (int) ((py2 - 6) * s),
					(int) (64 * s), 0.0625f, fakeX * s, fakeY * s, minecraft.player);
			g.pose().popMatrix();
		} else {
			g.centeredText(font, "Join a world", (m1 + m2) / 2, (py1 + py2) / 2 - 8, 0xFF8A8A96);
			g.centeredText(font, "to see your skin", (m1 + m2) / 2, (py1 + py2) / 2 + 2, 0xFF8A8A96);
		}
		int ax = m1, ay = bottom - 16;
		Render.round(g, ax, ay, m2, ay + 15, 7, autoRotate ? Render.alpha(t.accent(255, 0), 60) : 0x1AFFFFFF);
		g.centeredText(font, autoRotate ? "\u21bb Auto rotate" : "\u21bb Follow mouse", (m1 + m2) / 2, ay + 4, 0xFFFFFFFF);
		areas.add(new Area(ax, ay, m2, ay + 15, (b, xx, yy) -> autoRotate = !autoRotate));

		// right: cosmetics
		int r1 = x0 + 258, r2 = x0 + W - 8;
		List<Cosmetic> cos = ModuleManager.MODULES.stream().filter(m -> m instanceof Cosmetic).map(m -> (Cosmetic) m).toList();
		if (selectedCos == null && !cos.isEmpty()) selectedCos = cos.get(0);
		long on = cos.stream().filter(Module::isEnabled).count();
		g.text(font, "Cosmetics", r1 + 2, top, 0xFFFFFFFF);
		g.text(font, on + " on", r2 - font.width(on + " on"), top, 0xFF80808C);
		int cw = (r2 - r1 - 4) / 2, gy = top + 14;
		for (int i = 0; i < cos.size(); i++) {
			Cosmetic c = cos.get(i);
			int cx = r1 + (i % 2) * (cw + 4), yy = gy + (i / 2) * 19;
			boolean sel = c == selectedCos;
			Render.round(g, cx, yy, cx + cw, yy + 16, 6, c.isEnabled() ? Render.alpha(t.accent(255, 0), 45) : t.card());
			if (sel) Render.outline(g, cx, yy, cx + cw, yy + 16, 6, 0xC0FFFFFF);
			g.fill(cx + 6, yy + 6, cx + 10, yy + 10, c.isEnabled() ? t.accent(255, i * 0.1f) : 0x40FFFFFF);
			g.text(font, trim(c.name, cw - 18), cx + 14, yy + 4, 0xFFFFFFFF);
			areas.add(new Area(cx, yy, cx + cw, yy + 16, (b, xx, y2) -> { if (selectedCos == c || b == 1) c.toggle(); selectedCos = c; scroll = 0; }));
		}
		int sy = gy + ((cos.size() + 1) / 2) * 19 + 4;
		if (selectedCos == null) return;
		Render.round(g, r1, sy, r2, bottom, 7, t.card());
		g.text(font, selectedCos.name, r1 + 7, sy + 6, 0xFFFFFFFF);
		g.text(font, "Show in game", r2 - 30 - font.width("Show in game"), sy + 6, 0xFF8A8A96);
		toggle(g, r2 - 24, sy + 5, selectedCos.isEnabled());
		Cosmetic sc2 = selectedCos;
		areas.add(new Area(r2 - 26, sy + 3, r2 - 4, sy + 17, (b, xx, yy) -> sc2.toggle()));
		int clipTop = sy + 20, clipBottom = bottom - 3;
		g.enableScissor(r1, clipTop, r2, clipBottom);
		drawSettings(g, mx, my, selectedCos, r1 + 7, r2 - 7, clipTop + 2 - (int) scroll, clipTop, clipBottom);
		g.disableScissor();
		scroll = Math.max(0, Math.min(scroll, Math.max(0, settingsHeight(selectedCos) - (clipBottom - clipTop))));
	}

	private void comingSoon(GuiGraphicsExtractor g, int x0, int y0) {
		g.centeredText(font, TABS[tab] + " — coming in the next update", x0 + W / 2, y0 + H / 2 - 4, 0xFF8A8A94);
	}

	private void button(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, Runnable r) {
		int w = font.width(label) + 20;
		boolean hov = Render.hover(mx, my, x, y, x + w, y + 16);
		Render.round(g, x, y, x + w, y + 16, 8, hov ? Theme.INSTANCE.accent(255, 0) : 0x26FFFFFF);
		g.text(font, label, x + 10, y + 4, hov ? 0xFF101010 : 0xFFFFFFFF);
		areas.add(new Area(x, y, x + w, y + 16, (b, xx, yy) -> r.run()));
	}

	private void hudEditor(GuiGraphicsExtractor g, int mx, int my) {
		g.fill(0, 0, width, height, 0x40000000);
		for (Module m : ModuleManager.MODULES) {
			if (!(m instanceof HudModule h) || !h.isEnabled()) continue;
			h.extract(g, true);
			int x = h.px(width), y = h.py(height);
			int x2 = x + (int) (h.w * h.scale.value), y2 = y + (int) (h.h * h.scale.value);
			Render.outline(g, x - 2, y - 2, x2 + 2, y2 + 2, 3, h == dragHud ? 0xFFFFFFFF : 0x80FFFFFF);
			areas.add(new Area(x, y, x2, y2, (b, xx, yy) -> { dragHud = h; dragOffX = xx - x; dragOffY = yy - y; }));
		}
		g.centeredText(font, "Drag HUD elements. Press ESC or click here to go back.", width / 2, height - 30, 0xFFFFFFFF);
		areas.add(new Area(width / 2 - 140, height - 34, width / 2 + 140, height - 20, (b, xx, yy) -> tab = 0));
	}

	private String trim(String s, int w) {
		if (font.width(s) <= w) return s;
		while (s.length() > 1 && font.width(s + "...") > w) s = s.substring(0, s.length() - 1);
		return s + "...";
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		for (int i = areas.size() - 1; i >= 0; i--) {
			Area a = areas.get(i);
			if (Render.hover(v(e.x()), v(e.y()), a.x1, a.y1, a.x2, a.y2)) {
				a.action.run(e.button(), v(e.x()), v(e.y()));
				return true;
			}
		}
		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragNum != null || dragHue != null) { dragTo(v(e.x())); return true; }
		if (dragHud != null) {
			double fw = Math.max(1, width - dragHud.w * dragHud.scale.value), fh = Math.max(1, height - dragHud.h * dragHud.scale.value);
			dragHud.x.set((e.x() - dragOffX) / fw);
			dragHud.y.set((e.y() - dragOffY) / fh);
			return true;
		}
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		dragNum = null;
		dragHue = null;
		dragHud = null;
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		scroll -= v * 20;
		if (scroll < 0) scroll = 0;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.key() == InputConstants.KEY_ESCAPE && tab == 3) { tab = 0; return true; }
		if (e.key() == InputConstants.KEY_ESCAPE && page != null) { page = null; scroll = 0; return true; }
		if (e.key() == InputConstants.KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
		if (YoruClient.menuKey.matches(e) && search.isEmpty()) { onClose(); return true; }
		return super.keyPressed(e);
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		if (tab == 0 && page == null && search.length() < 24) { search += e.codepointAsString(); scroll = 0; return true; }
		return super.charTyped(e);
	}

	@Override
	public void removed() { Config.save(); }
}
