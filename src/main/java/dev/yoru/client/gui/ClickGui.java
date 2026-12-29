package dev.yoru.client.gui;

import static dev.yoru.client.Fonts.BIG;
import static dev.yoru.client.Fonts.BOLD;
import static dev.yoru.client.Fonts.UI;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import dev.yoru.client.Config;
import dev.yoru.client.Fonts;
import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import dev.yoru.client.module.Setting;
import dev.yoru.client.modules.Theme;
import dev.yoru.client.modules.PvpPacks;
import dev.yoru.client.modules.JumpCircles;
import dev.yoru.client.gui.bg.GuiDecor;
import dev.yoru.client.util.Icons;
import dev.yoru.client.util.Render;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * The Yoru menu (Right Shift): a dark dashboard. Sidebar with Home, the module categories and client pages;
 * module cards open in place to show their settings.
 */
public class ClickGui extends Screen {
	private enum View { HOME, CATEGORY, SKINS, PVP, CONFIGS, SETTINGS, FONTS, SPACE, KNIVES }

	private static final int W = 520, H = 326, SIDE = 118;
	// palette
	private static final int LINE = 0x14FFFFFF, TEXT = 0xFFECECF1, SUB = 0xFF8D8B98, DIM = 0xFF5C5A68;

	// Read the active client theme at draw time so Glass/Solid/Gradient/Transparent changes apply immediately.
	private static int bgColor() { return Theme.INSTANCE.panel(); }
	private static int sidebarColor() { return Render.alpha(Theme.INSTANCE.style.is("Liquid Glass") ? 0xFFFFFF : 0x000000, Theme.INSTANCE.style.is("Transparent") ? 28 : Theme.INSTANCE.style.is("Solid") ? 150 : Theme.INSTANCE.style.is("Liquid Glass") ? 30 : 72); }
	private static int cardColor() { return Render.lerp(Theme.INSTANCE.panel(), Theme.INSTANCE.style.is("Cozy") ? 0xFF4A3646 : 0xFF393743, Theme.INSTANCE.style.is("Transparent") || Theme.INSTANCE.style.is("Liquid Glass") ? 0.18f : 0.34f); }
	private static int cardHover() { return Render.lerp(cardColor(), accent(255), 0.16f); }
	private static final float[] DOTS = {0.92f, 0.78f, 0.67f, 0.58f, 0.36f, 0.12f, 0.0f};

	private View view = View.HOME;
	private boolean hudEditor;
	private Category category = Category.VISUALS;
	private Module expanded;
	private Module capturingKeyFor;
	private final List<Integer> capKeys = new ArrayList<>();
	private String search = "";
	private boolean searchFocus, charSeen;
	private char fallbackChar;
	private double scroll;
	private float open;

	private Setting.Num dragNum;
	private int dragX1, dragX2;
	private HudModule dragHud;
	private double dragOffX, dragOffY;

	private final List<Area> areas = new ArrayList<>();
	private record Area(int x1, int y1, int x2, int y2, Click action) {}
	private interface Click { void run(int button, double mx, double my); }

	// session + fps graph
	private static final long SESSION_START = System.currentTimeMillis();
	private static final float[] FPS = new float[48];
	private static long lastSample;

	private static Style font(String name) { return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(YoruClient.ID, name))); }

	// last page shown, so reopening the menu lands where you left (e.g. on Sky) instead of Home
	private static View lastView = View.HOME;
	private static Category lastCategory = Category.VISUALS;

	public ClickGui() {
		super(Component.literal("Hoshi"));
		view = lastView;
		category = lastCategory;
		if (dev.yoru.client.modules.SkyPacks.INSTANCE != null) dev.yoru.client.modules.SkyPacks.INSTANCE.rescan();
		if (dev.yoru.client.modules.PvpPacks.INSTANCE != null) dev.yoru.client.modules.PvpPacks.INSTANCE.refresh();
	}

	/** Opens straight on a category, optionally with a module's settings expanded. */
	public ClickGui(Category category, Module expand) {
		this();
		this.category = category;
		this.view = View.CATEGORY;
		this.expanded = expand;
	}

	/** Legacy tab ids: 0 modules, 1 skins, 2 pvp skins, 3 hud editor, 4 configs, 5 settings. */
	public ClickGui tab(int t) {
		switch (t) {
			case 1 -> view = View.SKINS;
			case 2 -> { category = Category.PACKS; expanded = PvpPacks.INSTANCE; view = View.CATEGORY; }
			case 3 -> hudEditor = true;
			case 4 -> view = View.CONFIGS;
			case 5 -> view = View.SETTINGS;
			case 6 -> view = View.FONTS;
			case 7 -> { category = Category.SKY; expanded = dev.yoru.client.modules.SkyPacks.INSTANCE; view = View.CATEGORY; }
			case 8 -> view = View.SPACE;
			case 9 -> view = View.KNIVES;
			default -> view = View.HOME;
		}
		return this;
	}

	private Screen parent;

	/** Screen to go back to when closed (the title screen when opened from there). */
	public ClickGui parent(Screen p) { parent = p; return this; }

	@Override
	public void onClose() {
		if (parent != null) minecraft.gui.setScreen(parent);
		else super.onClose();
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		if (hudEditor) return;
		// "Transparent" means it, so skip our own dim here - only the panels themselves get the low alpha.
		boolean clear = Theme.INSTANCE != null && (Theme.INSTANCE.style.is("Transparent") || Theme.INSTANCE.style.is("Liquid Glass"));
		if (minecraft.level != null) super.extractBackground(g);
		else if (!clear) g.fill(0, 0, width, height, 0xB0000000);
		if (!clear) g.fill(0, 0, width, height, 0x30000000);
	}

	private float s = 1;
	private static final int PANEL = 112; // character preview to the left of the window
	private static final long T0 = System.currentTimeMillis();
	public static float shrink = 1f; // gametest only: leaves room around the window so the scenery can be seen
	private float fit() { return shrink * Math.min(1.25f, Math.min((width - 16) / (float) (W + PANEL + 8), (height - 16) / (float) H)); }
	private int x0() { return (int) ((width / s - W - PANEL - 8) / 2) + PANEL + 8; }
	private int y0() { return (int) ((height / s - H) / 2); }
	private double v(double c) { return hudEditor ? c : c / s; }

	// ---------------------------------------------------------------- text helpers
	private void t(GuiGraphicsExtractor g, String str, int x, int y, int c) { g.text(font, Component.literal(str).withStyle(UI), x, y, c, false); }
	private void tb(GuiGraphicsExtractor g, String str, int x, int y, int c) { g.text(font, Component.literal(str).withStyle(BOLD), x, y, c, false); }
	private void tbig(GuiGraphicsExtractor g, String str, int x, int y, int c) { g.text(font, Component.literal(str).withStyle(BIG), x, y, c, false); }
	private int w(String str) { return font.width(Component.literal(str).withStyle(UI)); }
	private int wb(String str) { return font.width(Component.literal(str).withStyle(BOLD)); }
	private int wbig(String str) { return font.width(Component.literal(str).withStyle(BIG)); }
	private void tr(GuiGraphicsExtractor g, String str, int xRight, int y, int c) { t(g, str, xRight - w(str), y, c); }

	private String trim(String str, int max) {
		if (w(str) <= max) return str;
		while (str.length() > 1 && w(str + "…") > max) str = str.substring(0, str.length() - 1);
		return str + "…";
	}

	private List<String> wrap(String text, int max, int lines) {
		List<String> out = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String test = line.isEmpty() ? word : line + " " + word;
			if (w(test) > max && !line.isEmpty()) {
				out.add(line.toString());
				line = new StringBuilder(word);
				if (out.size() == lines) break;
			} else line = new StringBuilder(test);
		}
		if (out.size() < lines && !line.isEmpty()) out.add(line.toString());
		else if (out.size() == lines) out.set(lines - 1, trim(out.get(lines - 1) + " " + line, max));
		return out;
	}

	private static int accent(int a) { return Theme.INSTANCE.accent(a, 0); }

	// ---------------------------------------------------------------- frame
	private float frameDelta = 1f;
	private final java.util.Map<Module, Float> expandAnim = new java.util.HashMap<>();

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		// safety net: if the key-release event never reaches the screen, finish the bind once none of the keys is held any more
		if (capturingKeyFor != null && !capKeys.isEmpty() && capKeys.stream().noneMatch(InputConstants::isKeyDown)) commitCapture();
		// some keyboards/IMEs deliver the key but no character event: type the letter from the key press if no character arrived by this frame
		if (fallbackChar != 0 && !charSeen && capturingKeyFor == null && (view == View.HOME || view == View.CATEGORY) && search.length() < 24) { search += fallbackChar; scroll = 0; }
		fallbackChar = 0;
		int mx = g.mouseX(), my = g.mouseY();
		float delta = g.partialTicks();
		open = Math.min(1f, open + delta * 0.15f);
		frameDelta = delta;
		areas.clear();
		sampleFps();
		if (hudEditor) { hudEditor(g, mx, my); return; }
		s = fit();
		mx = (int) (mx / s);
		my = (int) (my / s);
		g.pose().pushMatrix();
		g.pose().scale(s);
		int x0 = x0(), y0 = y0() + (int) ((1 - open) * 10);
		int rad = Theme.INSTANCE.radius();
		float tsec = (System.currentTimeMillis() - T0) / 1000f; // not the raw epoch: a float cannot hold epoch seconds with any fraction
		GuiDecor.back(g, (int) (width / s), (int) (height / s), tsec, Theme.INSTANCE.decor.get(), (mx - width / s / 2f) / (width / s));
		for (int i = 4; i >= 1; i--) Render.round(g, x0 - i, y0 - i, x0 + W + i, y0 + H + i, rad + i, accent(10)); // soft halo
		Render.round(g, x0, y0, x0 + W, y0 + H, rad, bgColor());
		Render.outline(g, x0, y0, x0 + W, y0 + H, rad, accent(60));
		if (Theme.INSTANCE.style.is("Liquid Glass")) { // bright rim + a soft sheen across the top, like light catching a glass edge
			Render.outline(g, x0, y0, x0 + W, y0 + H, rad, Render.alpha(0xFFFFFF, 110));
			g.fillGradient(x0 + rad, y0 + 1, x0 + W - rad, y0 + H / 5, Render.alpha(0xFFFFFF, 44), Render.alpha(0xFFFFFF, 0));
		}
		g.fill(x0 + SIDE, y0 + 1, x0 + SIDE + 1, y0 + H - 1, LINE);
		sidebar(g, mx, my, x0, y0);
		if (view != View.SKINS && view != View.SPACE && view != View.KNIVES) previewPanel(g, mx, x0 - PANEL - 8, y0 + 14, x0 - 8, y0 + H - 14); // those pages have their own
		int mx1 = x0 + SIDE + 14, mx2 = x0 + W - 14;
		// page switch: content slides up a few px while fading in (the sidebar stays put)
		int pageKey = view.ordinal() * 100 + (view == View.CATEGORY ? category.ordinal() : 0);
		lastView = view; lastCategory = category;
		if (pageKey != lastPageKey) { lastPageKey = pageKey; pageStart = System.currentTimeMillis(); }
		float pt = Math.min(1f, (System.currentTimeMillis() - pageStart) / 260f);
		pt = 1f - (1f - pt) * (1f - pt) * (1f - pt);
		g.pose().pushMatrix();
		g.pose().translate(0, (1f - pt) * 8f);
		// one broken setting/pack/icon must never crash the whole menu (or the game) - fall back to Home instead.
		try {
			switch (view) {
				case HOME -> home(g, mx, my, x0, y0, mx1, mx2);
				case CATEGORY -> category(g, mx, my, x0, y0, mx1, mx2);
				case SKINS -> skins(g, mx, my, x0, y0, mx1, mx2);
				case CONFIGS -> configs(g, mx, my, y0, mx1, mx2);
				case SETTINGS -> settings(g, mx, my, y0, mx1, mx2);
				case FONTS -> fonts(g, mx, my, y0, mx1, mx2);
				case SPACE -> space(g, mx, my, y0, mx1, mx2);
				case KNIVES -> knives(g, mx, my, y0, mx1, mx2);
				case PVP -> { category = Category.PACKS; expanded = PvpPacks.INSTANCE; category(g, mx, my, x0, y0, mx1, mx2); }
			}
		} catch (Throwable t) {
			YoruClient.LOG.warn("Yoru menu: tab render failed, going back to Home", t);
			view = View.HOME; expanded = null; scroll = 0;
			try { home(g, mx, my, x0, y0, mx1, mx2); } catch (Throwable ignored) {}
		}
		g.pose().popMatrix();
		if (pt < 1f) g.fill(x0 + SIDE + 1, y0 + 4, x0 + W - 4, y0 + H - 4, Render.alpha(bgColor(), (int) ((1f - pt) * 255)));
		g.pose().popMatrix();
	}

	// ---------------------------------------------------------------- knives
	private String knifeView; // the knife shown in the big preview (clicked), not necessarily the equipped one

	private void knives(GuiGraphicsExtractor g, int mx, int my, int y0, int x1, int x2) {
		var pp = PvpPacks.INSTANCE;
		List<String> all = new ArrayList<>();
		all.add("Vanilla");
		all.addAll(PvpPacks.knives());
		String on = pp != null && pp.isEnabled() ? pp.equippedKnife() : "Vanilla";
		if (knifeView == null || !all.contains(knifeView)) knifeView = all.contains(on) ? on : "Vanilla";
		int top = header(g, mx, my, y0, x1, x2, "Knives", all.size() > 1 ? "Pick a knife and press Equip. Applies to every sword." : "No knife pack found in your resourcepacks folder.", false);
		int bottom = y0 + H - 6;

		// preview card (fixed, right)
		int pw = 138, px1 = x2 - pw;
		card(g, px1, top, x2, bottom - 2);
		int cx = (px1 + x2) / 2, pcy = top + 62;
		g.fillGradient(px1 + 8, top + 8, x2 - 8, top + 116, Render.alpha(accent(255), 30), Render.alpha(accent(255), 4));
		Render.outline(g, px1 + 8, top + 8, x2 - 8, top + 116, 10, Render.alpha(accent(255), 70));
		var big = knifeView.equals("Vanilla") ? null : PvpPacks.knifeTex(knifeView, 96);
		float bob = (float) Math.sin((System.currentTimeMillis() % 4000L) / 4000.0 * Math.PI * 2) * 2.5f;
		if (big != null) Render.tex(g, big, cx - 48, (int) (pcy - 48 + bob), 96, 96, 0, 0, 96, 96, 96, 96);
		else if (knifeView.equals("Vanilla")) { g.pose().pushMatrix(); g.pose().translate(cx - 24, pcy - 24 + bob); g.pose().scale(3f, 3f); g.item(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD), 0, 0); g.pose().popMatrix(); }
		else { String wait = "Loading..."; t(g, wait, cx - w(wait) / 2, pcy - 4, DIM); }
		String label = knifeView.equals("Vanilla") ? "Vanilla sword" : knifeView.replaceAll("(?i)\\.zip$", "");
		int ty = top + 124;
		for (String line : wrap(label, pw - 20, 2)) { tb(g, line, cx - wb(line) / 2, ty, TEXT); ty += 11; }
		t(g, knifeView.equals("Vanilla") ? "No knife" : "Hoshi Knives pack", cx - w(knifeView.equals("Vanilla") ? "No knife" : "Hoshi Knives pack") / 2, ty + 1, SUB);
		boolean equipped = knifeView.equals(on);
		String bl = equipped ? "Equipped" : "Equip";
		int bw = pw - 28, bx = px1 + 14, by = bottom - 2 - 28;
		boolean hov = !equipped && Render.hover(mx, my, bx, by, bx + bw, by + 18);
		Render.round(g, bx, by + 1, bx + bw, by + 19, 9, 0x28000000);
		Render.round(g, bx, by, bx + bw, by + 18, 9, equipped ? Render.alpha(accent(255), 60) : hov ? Render.lerp(accent(255), 0xFFFFFFFF, 0.2f) : accent(255));
		tb(g, bl, cx - wb(bl) / 2, by + 5, equipped ? accent(255) : 0xFF16141C);
		if (!equipped && pp != null) { String k = knifeView; areas.add(new Area(bx, by, bx + bw, by + 18, (b, xx, yy) -> pp.equipKnife(k))); }

		// tile grid (scrolls, left)
		int gx2 = px1 - 10, tile = 42, gap = 6;
		int cols = Math.max(1, (gx2 - x1 + gap) / (tile + gap));
		g.enableScissor(x1 - 2, top, gx2 + 2, bottom);
		int gy = top - (int) scroll;
		for (int i = 0; i < all.size(); i++) {
			String k = all.get(i);
			int tx = x1 + (i % cols) * (tile + gap), ty2 = gy + (i / cols) * (tile + gap);
			boolean sel = k.equals(knifeView), eq = k.equals(on), th = Render.hover(mx, my, tx, Math.max(ty2, top), tx + tile, Math.min(ty2 + tile, bottom)) && Render.hover(mx, my, tx, ty2, tx + tile, ty2 + tile);
			Render.round(g, tx, ty2, tx + tile, ty2 + tile, 10, sel ? Render.lerp(cardColor(), accent(255), 0.25f) : th ? cardHover() : cardColor());
			Render.outline(g, tx, ty2, tx + tile, ty2 + tile, 10, sel ? accent(255) : LINE);
			if (k.equals("Vanilla")) { g.pose().pushMatrix(); g.pose().translate(tx + tile / 2 - 8, ty2 + tile / 2 - 8); g.item(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD), 0, 0); g.pose().popMatrix(); }
			else {
				var tex = PvpPacks.knifeTex(k, 24);
				if (tex != null) Render.tex(g, tex, tx + (tile - 32) / 2, ty2 + (tile - 32) / 2, 32, 32, 0, 0, 24, 24, 24, 24);
			}
			if (eq) { g.fill(tx + tile - 9, ty2 + 5, tx + tile - 5, ty2 + 9, accent(255)); }
			if (ty2 + tile > top && ty2 < bottom) areas.add(new Area(tx, Math.max(ty2, top), tx + tile, Math.min(ty2 + tile, bottom), (b, xx, yy) -> knifeView = k));
		}
		g.disableScissor();
		int content = ((all.size() + cols - 1) / cols) * (tile + gap);
		scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
	}

	private int lastPageKey = -1;
	private long pageStart;

	private void sampleFps() {
		long now = System.currentTimeMillis();
		if (now - lastSample < 250) return;
		lastSample = now;
		System.arraycopy(FPS, 1, FPS, 0, FPS.length - 1);
		FPS[FPS.length - 1] = minecraft.getFps();
	}

	// ---------------------------------------------------------------- sidebar
	private void sidebar(GuiGraphicsExtractor g, int mx, int my, int x0, int y0) {
		Render.round(g, x0 + 1, y0 + 1, x0 + SIDE, y0 + H - 1, 11, sidebarColor());
		// logo
		int lx = x0 + 12, ly = y0 + 12;
		if (!dev.yoru.client.util.Logo.draw(g, lx - 1, ly - 1, 20)) {
			Render.round(g, lx, ly, lx + 18, ly + 18, 5, accent(255));
			tb(g, "Y", lx + 6, ly + 5, 0xFF16141C);
		}
		tb(g, "Hoshi Client", lx + 24, ly + 1, TEXT);
		t(g, "Version " + version(), lx + 24, ly + 11, DIM);

		int y = y0 + 38;
		y = nav(g, mx, my, x0, y, "home", "Home", view == View.HOME && search.isEmpty(), 0, () -> go(View.HOME));
		t(g, "MODULES", x0 + 12, y + 3, DIM);
		y += 12;
		for (Category c : Category.values()) {
			if (c == Category.CLIENT) continue; // lives under CLIENT below
			long on = ModuleManager.in(c).stream().filter(Module::isEnabled).count();
			y = nav(g, mx, my, x0, y, c.name().toLowerCase(), c.title, view == View.CATEGORY && category == c && search.isEmpty(), (int) on, () -> { category = c; expanded = null; go(View.CATEGORY); });
		}
		t(g, "CLIENT", x0 + 12, y + 3, DIM);
		y += 12;
		long clientOn = ModuleManager.in(Category.CLIENT).stream().filter(Module::isEnabled).count();
		y = nav(g, mx, my, x0, y, "client", Category.CLIENT.title, view == View.CATEGORY && category == Category.CLIENT && search.isEmpty(), (int) clientOn, () -> { category = Category.CLIENT; expanded = null; go(View.CATEGORY); });
		y = nav(g, mx, my, x0, y, "skins", "Skins", view == View.SKINS, 0, () -> go(View.SKINS));
		y = nav(g, mx, my, x0, y, "knives", "Knives", view == View.KNIVES, 0, () -> go(View.KNIVES));
		y = nav(g, mx, my, x0, y, "hudeditor", "HUD Editor", false, 0, () -> hudEditor = true);
		y = nav(g, mx, my, x0, y, "configs", "Configs", view == View.CONFIGS, 0, () -> go(View.CONFIGS));
		y = nav(g, mx, my, x0, y, "fonts", "Fonts", view == View.FONTS, 0, () -> go(View.FONTS));
		nav(g, mx, my, x0, y, "settings", "Settings", view == View.SETTINGS, 0, () -> go(View.SETTINGS));

		// profile
		int py = Math.max(y0 + H - 32, y + 10); // never let the profile row collide with the last nav item
		g.fill(x0 + 10, py - 4, x0 + SIDE - 10, py - 3, LINE);
		avatar(g, x0 + 12, py + 2, 20);
		String name = minecraft.getUser().getName();
		tb(g, trim(name, SIDE - 46), x0 + 38, py + 3, TEXT);
		t(g, "Hoshi Space", x0 + 38, py + 13, DIM);
		areas.add(new Area(x0 + 8, py, x0 + SIDE - 8, py + 24, (b, xx, yy) -> go(View.SPACE)));
	}

	private int nav(GuiGraphicsExtractor g, int mx, int my, int x0, int y, String icon, String label, boolean sel, int count, Runnable r) {
		int x1 = x0 + 7, x2 = x0 + SIDE - 7, h = 14;
		boolean hov = Render.hover(mx, my, x1, y, x2, y + h);
		if (sel) Render.round(g, x1, y, x2, y + h, h / 2, accent(48));
		else if (hov) Render.round(g, x1, y, x2, y + h, h / 2, 0x10FFFFFF);
		Icons.draw(g, icon, x1 + 10, y + h / 2, 4, sel ? accent(255) : hov ? TEXT : SUB);
		t(g, label, x1 + 21, y + 4, sel ? TEXT : 0xFFB9B7C4);
		if (count > 0) {
			String cs = String.valueOf(count);
			int bw = Math.max(12, w(cs) + 7);
			Render.round(g, x2 - bw - 2, y + 1, x2 - 2, y + h - 1, 6, accent(sel ? 220 : 90));
			t(g, cs, x2 - bw - 2 + (bw - w(cs)) / 2, y + 3, sel ? 0xFF16141C : 0xFFF5F5F8);
		}
		areas.add(new Area(x1, y, x2, y + h, (b, xx, yy) -> r.run()));
		return y + h + 1;
	}

	private void go(View v) { view = v; scroll = 0; search = ""; searchFocus = false; }

	private String version() {
		return FabricLoader.getInstance().getModContainer(YoruClient.ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
	}

	/** Round avatar with the player's initial (a skin face replaces it once wired). */
	private void avatar(GuiGraphicsExtractor g, int x, int y, int size) {
		Render.round(g, x, y, x + size, y + size, size / 2, accent(255));
		Render.round(g, x + 1, y + 1, x + size - 1, y + size - 1, size / 2 - 1, 0xFF2A2833);
		String n = minecraft.getUser().getName();
		String ini = n.isEmpty() ? "?" : n.substring(0, 1).toUpperCase(Locale.ROOT);
		tb(g, ini, x + (size - wb(ini)) / 2, y + (size - 7) / 2, TEXT);
	}

	// ---------------------------------------------------------------- shared header + search
	private int header(GuiGraphicsExtractor g, int mx, int my, int y0, int x1, int x2, String title, String sub, boolean searchBox) {
		tbig(g, title, x1, y0 + 12, TEXT);
		t(g, sub, x1, y0 + 30, SUB);
		if (searchBox) {
			int sx = x2 - 132, sy = y0 + 12;
			Render.round(g, sx, sy, x2, sy + 18, 9, cardColor());
			Render.outline(g, sx, sy, x2, sy + 18, 9, search.isEmpty() && !searchFocus ? LINE : accent(150));
			areas.add(new Area(sx, sy, x2, sy + 18, (b, xx, yy) -> searchFocus = true)); // click = focus; typing also works without it
			Icons.draw(g, "search", sx + 10, sy + 9, 4, SUB);
			String caret = System.currentTimeMillis() / 500 % 2 == 0 ? "|" : "";
			t(g, search.isEmpty() && !searchFocus ? "Search for a module" : search + caret, sx + 18, sy + 5, search.isEmpty() && !searchFocus ? DIM : TEXT);
		}
		return y0 + 46;
	}

	private void card(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) {
		Render.round(g, x1, y1, x2, y2, 12, cardColor());
		if (y2 - y1 > 40) g.fillGradient(x1 + 12, y1 + 1, x2 - 12, y1 + Math.min(36, (y2 - y1) / 3), Render.alpha(0xFFFFFF, 12), Render.alpha(0xFFFFFF, 0)); // soft top sheen
		Render.outline(g, x1, y1, x2, y2, 12, LINE);
	}

	// ---------------------------------------------------------------- home
	private void home(GuiGraphicsExtractor g, int mx, int my, int x0, int y0, int x1, int x2) {
		if (!search.isEmpty()) { category(g, mx, my, x0, y0, x1, x2); return; }
		int hour = LocalDateTime.now().getHour();
		String greet = hour < 5 ? "Good night" : hour < 12 ? "Good morning" : hour < 19 ? "Good afternoon" : "Good evening";
		int y = header(g, mx, my, y0, x1, x2, greet + ", " + minecraft.getUser().getName(), "Everything at a glance", true);

		// profile banner
		int by2 = y + 50;
		Render.round(g, x1, y, x2, by2, 9, Render.lerp(cardColor(), accent(255), 0.22f));
		Render.outline(g, x1, y, x2, by2, 9, accent(90));
		avatar(g, x1 + 10, y + 10, 30);
		tb(g, minecraft.getUser().getName(), x1 + 48, y + 9, TEXT);
		String where = minecraft.level == null ? "In the menus" : minecraft.hasSingleplayerServer() ? "Playing singleplayer" : "Playing multiplayer";
		t(g, where + " · " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)), x1 + 48, y + 20, SUB);
		long mins = (System.currentTimeMillis() - SESSION_START) / 60000;
		int cx = chip(g, x1 + 48, y + 32, "⏱ Session " + (mins < 60 ? mins + "m" : mins / 60 + "h " + mins % 60 + "m"));
		long on = ModuleManager.MODULES.stream().filter(Module::isEnabled).count();
		chip(g, cx + 4, y + 32, "✦ " + on + " modules on");
		// fps + sparkline
		String fps = String.valueOf(minecraft.getFps());
		tbig(g, fps, x2 - 34 - wbig(fps), y + 9, TEXT);
		t(g, "FPS", x2 - 30, y + 14, SUB);
		spark(g, x2 - 110, y + 30, x2 - 10, y + 44);

		// modules ring + categories
		int ry = by2 + 8, ry2 = ry + 104, split = x1 + (int) ((x2 - x1) * 0.6);
		card(g, x1, ry, split - 4, ry2);
		t(g, "MODULES", x1 + 10, ry + 8, DIM);
		int total = ModuleManager.MODULES.size();
		ring(g, x1 + 44, ry + 58, 30, total == 0 ? 0 : on / (float) total);
		String n = String.valueOf(on);
		tbig(g, n, x1 + 44 - wbig(n) / 2, ry + 49, TEXT);
		String of = "of " + total + " active";
		t(g, of, x1 + 44 - w(of) / 2, ry + 64, SUB);
		Category[] cats = Category.values();
		int gx = x1 + 90, colW = (split - 4 - gx - 8) / 2;
		for (int i = 0; i < cats.length; i++) {
			Category c = cats[i];
			int cxx = gx + (i % 2) * colW, cyy = ry + 18 + (i / 2) * 21;
			List<Module> ms = ModuleManager.in(c);
			long con = ms.stream().filter(Module::isEnabled).count();
			Render.round(g, cxx, cyy, cxx + 15, cyy + 15, 7, 0x14FFFFFF);
			Icons.draw(g, c.name().toLowerCase(), cxx + 7, cyy + 7, 4, SUB);
			t(g, c.title, cxx + 19, cyy + 1, TEXT);
			int bx = cxx + 19, bw = colW - 46;
			g.fill(bx, cyy + 12, bx + bw, cyy + 13, 0x18FFFFFF);
			if (!ms.isEmpty()) g.fill(bx, cyy + 12, bx + (int) (bw * con / (float) ms.size()), cyy + 13, accent(255));
			tr(g, con + "/" + ms.size(), cxx + colW - 6, cyy + 8, DIM);
			areas.add(new Area(cxx, cyy, cxx + colW - 4, cyy + 16, (b, xx, yy) -> { category = c; expanded = null; go(View.CATEGORY); }));
		}

		// active list
		card(g, split + 4, ry, x2, ry2);
		List<Module> active = ModuleManager.MODULES.stream().filter(Module::isEnabled).filter(m -> !(m instanceof Theme)).toList();
		t(g, "ACTIVE", split + 14, ry + 8, DIM);
		tr(g, String.valueOf(active.size()), x2 - 10, ry + 8, DIM);
		int ay = ry + 22, rows = Math.min(active.size(), 5);
		for (int i = 0; i < rows; i++) {
			Module m = active.get(i);
			Icons.draw(g, m.category.name().toLowerCase(), split + 18, ay + 7, 4, accent(220));
			t(g, trim(m.name, x2 - split - 60), split + 30, ay + 3, TEXT);
			toggle(g, x2 - 30, ay + 1, true);
			areas.add(new Area(x2 - 32, ay, x2 - 8, ay + 14, (b, xx, yy) -> m.toggle()));
			ay += 16;
		}
		if (active.size() > rows) t(g, "+" + (active.size() - rows) + " more", split + 14, ay + 2, DIM);

		// bottom cards
		int cy = ry2 + 8, cy2 = y0 + H - 12, cw = (x2 - x1 - 16) / 3;
		bottomCard(g, mx, my, x1, cy, x1 + cw, cy2, "CONFIG PROFILE", "Standard", "1 profile · saved automatically", "Manage", () -> go(View.CONFIGS));
		long cos = ModuleManager.MODULES.stream().filter(m -> m instanceof Cosmetic && m.isEnabled()).count();
		bottomCard(g, mx, my, x1 + cw + 8, cy, x1 + 2 * cw + 8, cy2, "COSMETICS", cos + " worn", "Wings, halos, hats and more", "Open", () -> go(View.SKINS));
		long huds = ModuleManager.MODULES.stream().filter(m -> m instanceof HudModule && m.isEnabled()).count();
		bottomCard(g, mx, my, x1 + 2 * cw + 16, cy, x2, cy2, "HUD", huds + " elements", "Drag them anywhere", "Customize", () -> hudEditor = true);
	}

	private int chip(GuiGraphicsExtractor g, int x, int y, String label) {
		int x2 = x + w(label) + 10;
		Render.round(g, x, y, x2, y + 11, 5, 0x22000000);
		Render.outline(g, x, y, x2, y + 11, 5, 0x18FFFFFF);
		t(g, label, x + 5, y + 2, 0xFFCFCDE0);
		return x2;
	}

	private void spark(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) {
		float max = 1;
		for (float f : FPS) max = Math.max(max, f);
		int n = FPS.length;
		for (int i = 0; i < n; i++) {
			int x = x1 + (x2 - x1) * i / n, h = (int) ((y2 - y1) * FPS[i] / max);
			g.fill(x, y2 - h, x + Math.max(1, (x2 - x1) / n - 1), y2, accent(60 + 160 * i / n));
		}
	}

	/** Segmented progress ring made of rotated ticks. */
	private void ring(GuiGraphicsExtractor g, int cx, int cy, int r, float pct) {
		int ticks = 48;
		for (int i = 0; i < ticks; i++) {
			float a = (float) (Math.PI * 2 * i / ticks - Math.PI / 2);
			boolean lit = i < Math.round(pct * ticks);
			g.pose().pushMatrix();
			g.pose().translate(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r);
			g.pose().rotate(a);
			g.fill(-4, -1, 3, 1, lit ? accent(255) : 0x22FFFFFF);
			g.pose().popMatrix();
		}
	}

	private void bottomCard(GuiGraphicsExtractor g, int mx, int my, int x1, int y1, int x2, int y2, String head, String title, String sub, String action, Runnable r) {
		boolean hov = Render.hover(mx, my, x1, y1, x2, y2);
		Render.round(g, x1, y1, x2, y2, 8, hov ? cardHover() : cardColor());
		Render.outline(g, x1, y1, x2, y2, 8, LINE);
		t(g, head, x1 + 10, y1 + 8, DIM);
		tb(g, title, x1 + 10, y1 + 20, TEXT);
		t(g, trim(sub, x2 - x1 - 20), x1 + 10, y1 + 31, SUB);
		tr(g, action, x2 - 10, y2 - 12, hov ? accent(255) : SUB);
		areas.add(new Area(x1, y1, x2, y2, (b, xx, yy) -> r.run()));
	}

	private void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
		Render.round(g, x - 2, y - 1, x + 24, y + 14, 7, on ? accent(255) : 0xFF3A3843);
		int k = on ? x + 11 : x - 1;
		Render.round(g, k, y + 1, k + 12, y + 13, 6, 0x30000000);
		Render.round(g, k, y, k + 12, y + 12, 6, 0xFFFFFFFF);
	}

	private float panelSpin;

	/** You, spinning slowly, left of the window - the real player entity so the cosmetics show live. */
	private void previewPanel(GuiGraphicsExtractor g, int mx, int x1, int top, int x2, int bottom) {
		Render.round(g, x1, top, x2, bottom, 10, bgColor());
		Render.outline(g, x1, top, x2, bottom, 10, accent(60));
		if (minecraft.player == null) { g.centeredText(font, Component.literal("Join a world").withStyle(UI), (x1 + x2) / 2, (top + bottom) / 2, SUB); return; }
		int ex0 = Math.round((x1 + 6) * s), ey0 = Math.round((top + 8) * s), ex1 = Math.round((x2 - 6) * s), ey1 = Math.round((bottom - 24) * s);
		try {
			var st = (net.minecraft.client.renderer.entity.state.LivingEntityRenderState) minecraft.getEntityRenderDispatcher().extractEntity(minecraft.player, 1.0F);
			st.shadowPieces.clear(); st.outlineColor = 0; st.displayFireAnimation = false; st.nameTag = null;
			panelSpin = (panelSpin + 1.0f) % 360f;
			st.bodyRot = 180f + panelSpin; st.yRot = 0f; st.xRot = 0f;
			float scale = (ey1 - ey0) / (Math.max(0.5f, st.boundingBoxHeight) * 1.25f) * 0.85f;
			g.entity(st, scale, new org.joml.Vector3f(0, st.boundingBoxHeight / 2f, 0), new org.joml.Quaternionf().rotateZ((float) Math.PI), new org.joml.Quaternionf(), ex0, ey0, ex1, ey1);
		} catch (RuntimeException e) { /* preview is cosmetic: never break the menu */ }
		g.centeredText(font, Component.literal(trim(minecraft.getUser().getName(), x2 - x1 - 10)).withStyle(UI), (x1 + x2) / 2, bottom - 16, TEXT);
	}

	// ---------------------------------------------------------------- category: cards that open in place
	private void category(GuiGraphicsExtractor g, int mx, int my, int x0, int y0, int x1, int x2) {
		List<Module> list = search.isEmpty() ? ModuleManager.in(category)
				: ModuleManager.MODULES.stream().filter(m -> (m.name + " " + m.description).toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();
		long on = list.stream().filter(Module::isEnabled).count();
		String title = search.isEmpty() ? category.title : "Search";
		String sub = (search.isEmpty() ? blurb(category) : "Results for “" + search + "”") + " · " + on + " of " + list.size() + " active";
		int top = header(g, mx, my, y0, x1, x2, title, sub, true);
		int bottom = y0 + H - 10;
		if (list.isEmpty()) { t(g, "Nothing here yet.", x1, top + 4, SUB); return; }
		if (expanded == null || !list.contains(expanded)) expanded = list.get(0);
		if (expanded != lastSel) { lastSel = expanded; scroll = 0; }
		final Module sel = expanded;
		int barTop = bottom - 28, paneBottom = barTop - 6, LW = 132;
		splitX = x1 + LW + 4;
		// ---- left: every module with its switch
		card(g, x1, top, x1 + LW, paneBottom);
		int lt = top + 4, lb = paneBottom - 4, rowH = 22;
		listScroll = Math.max(0, Math.min(listScroll, Math.max(0, list.size() * rowH - (lb - lt))));
		g.enableScissor(x1, lt, x1 + LW, lb);
		Module hovered = null;
		for (int i = 0; i < list.size(); i++) {
			Module m = list.get(i);
			int ry = lt + i * rowH - (int) listScroll;
			if (ry + rowH < lt || ry > lb) continue;
			boolean hov = Render.hover(mx, my, x1, Math.max(ry, lt), x1 + LW, Math.min(ry + rowH, lb));
			if (hov) hovered = m;
			if (m == sel) Render.round(g, x1 + 3, ry + 1, x1 + LW - 3, ry + rowH - 1, 9, accent(60));
			else if (hov) Render.round(g, x1 + 3, ry + 1, x1 + LW - 3, ry + rowH - 1, 9, cardHover());
			t(g, trim(m.name, LW - 46), x1 + 10, ry + 7, m == sel || m.isEnabled() ? TEXT : SUB);
			toggle(g, x1 + LW - 30, ry + 5, m.isEnabled());
			int hy1 = Math.max(ry, lt), hy2 = Math.min(ry + rowH, lb);
			if (hy2 > hy1) {
				areas.add(new Area(x1, hy1, x1 + LW - 34, hy2, (b, xx, yy) -> expanded = m));
				areas.add(new Area(x1 + LW - 34, hy1, x1 + LW, hy2, (b, xx, yy) -> m.toggle()));
			}
		}
		g.disableScissor();
		// ---- right: settings of the selected module
		int d1 = x1 + LW + 8;
		card(g, d1, top, x2, paneBottom);
		tb(g, trim(sel.name, x2 - d1 - 60), d1 + 10, top + 8, TEXT);
		toggle(g, x2 - 32, top + 7, sel.isEnabled());
		areas.add(new Area(x2 - 34, top + 4, x2 - 8, top + 20, (b, xx, yy) -> sel.toggle()));
		int clipTop = top + 24, clipBottom = paneBottom - 4;
		g.enableScissor(d1, clipTop, x2, clipBottom);
		int body = clipTop + 2 - (int) scroll;
		drawSettings(g, mx, my, sel, d1 + 10, x2 - 10, body, clipTop, clipBottom);
		if (sel instanceof JumpCircles jc) { int end = body + settingsHeight(sel) - 30; jumpPreview(g, jc, d1 + 10, end - PREVIEW_H - 2, x2 - 10, end - 2); }
		g.disableScissor();
		scroll = Math.max(0, Math.min(scroll, Math.max(0, settingsHeight(sel) - 30 - (clipBottom - clipTop))));
		// ---- bottom bar: what the hovered (or selected) module does
		Module shown = hovered != null ? hovered : sel;
		card(g, x1, barTop, x2, bottom);
		tb(g, trim(shown.name, 120), x1 + 10, barTop + 5, TEXT);
		int dy = barTop + 5;
		for (String line : wrap(shown.description, x2 - x1 - 140, 2)) { t(g, line, x1 + 130, dy, SUB); dy += 10; }
	}

	private Module lastSel;
	private double listScroll;
	private int splitX = Integer.MAX_VALUE;

	private static String blurb(Category c) {
		return switch (c) {
			case VISUALS -> "Visuals and effects";
			case WORLD -> "The world around you";
			case SKY -> "Sky, weather and atmosphere";
			case COSMETICS -> "Things you wear";
			case HUD -> "Info on your screen";
			case COMBAT -> "Combat tools";
			case CLIENT -> "How the client looks and works";
			case PACKS -> "Resource packs and asset pickers";
		};
	}

	/** Draws one module card (expanded if selected) and returns its bottom y. */
	private int moduleCard(GuiGraphicsExtractor g, int mx, int my, Module m, int x1, int y1, int x2, int clipTop, int clipBottom) {
		boolean exp = m == expanded;
		boolean narrow = 2 + Theme.INSTANCE.columns.index >= 3; // 3-4 columns: name on its own line, description below, toggle in the bottom corner
		int ch = narrow ? 58 : 36;
		boolean hasSettings = m.settings.stream().anyMatch(st -> !st.hidden);
		// shortcut: used to animate this card's height open/closed, but that meant every module below it kept
		// sliding down/up mid-animation and the scroll clamp kept re-fighting that - snap instantly instead so
		// nothing below ever moves on its own.
		float t = exp ? 1f : 0f;
		expandAnim.put(m, t);
		int y2 = y1 + ch + (int) (t * (settingsHeight(m) + 6));
		boolean vis = y2 > clipTop && y1 < clipBottom;
		if (!vis) return y2;
		boolean hov = Render.hover(mx, my, x1, Math.max(y1, clipTop), x2, Math.min(y1 + ch, clipBottom));
		Render.round(g, x1, y1, x2, y2, 8, Render.lerp(hov && t < 0.5f ? cardHover() : cardColor(), accent(255), 0.08f * t));
		Render.outline(g, x1, y1, x2, y2, 8, Render.lerp(m.isEnabled() ? accent(60) : LINE, accent(140), t));
		int tx = x1 + 10;
		int ty = narrow ? y1 + ch - 18 : y1 + (ch - 12) / 2; // toggle row
		tb(g, trim(m.name, x2 - tx - (narrow ? 8 : 48)), tx, y1 + 8, TEXT);
		if (narrow) { int dy = y1 + 21; for (String line : wrap(m.description, x2 - tx - 8, 2)) { t(g, line, tx, dy, SUB); dy += 10; } }
		else t(g, trim(m.description, x2 - tx - 50), tx, y1 + 20, SUB);
		g.text(font, t > 0.5f ? "˄" : "˅", x2 - 44, ty + 3, t > 0.5f ? TEXT : DIM, false);
		toggle(g, x2 - 32, ty, m.isEnabled());
		int hy1 = Math.max(y1, clipTop), hy2 = Math.min(y1 + ch, clipBottom);
		if (hy2 > hy1) {
			areas.add(new Area(x1, hy1, narrow ? x2 : x2 - 36, hy2, (b, xx, yy) -> {
				expanded = exp ? null : m; // every card has a Keybind row, so left click always opens it
			}));
			areas.add(new Area(x2 - 36, narrow ? Math.max(hy1, ty - 4) : hy1, x2, hy2, (b, xx, yy) -> m.toggle()));
		}
		if (t > 0.02f) {
			g.fill(x1 + 10, y1 + ch, x2 - 10, y1 + ch + 1, LINE);
			List<String> story = wrap(m.description, x2 - x1 - 24, 3);
			int sy = y1 + ch + 6;
			for (String line : story) { t(g, line, x1 + 12, sy, SUB); sy += 10; }
			drawSettings(g, mx, my, m, x1 + 12, x2 - 12, sy + 4, clipTop, clipBottom);
			if (m instanceof JumpCircles jc) jumpPreview(g, jc, x1 + 12, y2 - 6 - PREVIEW_H, x2 - 12, y2 - 6);
		}
		return y2;
	}

	private static final int PREVIEW_H = 56;

	/** Looping, always-animating preview of the Jump Circle style/color so you can see it before turning the module on. */
	private void jumpPreview(GuiGraphicsExtractor g, JumpCircles jc, int x1, int y1, int x2, int y2) {
		Render.round(g, x1, y1, x2, y2, 6, 0x14FFFFFF);
		Setting.Color color = (Setting.Color) find(jc, "Color");
		Setting.Mode style = (Setting.Mode) find(jc, "Style");
		Setting.Num duration = (Setting.Num) find(jc, "Duration");
		if (color == null || style == null || duration == null) return;
		t(g, "Preview", x1 + 6, y1 + 4, SUB);
		int cx = (x1 + x2) / 2, cy = (y1 + y2) / 2 + 4;
		int maxR = Math.min(x2 - x1, y2 - y1 - 14) / 2 - 4;
		double loopMs = Math.max(400, duration.value * 1000);
		double t = (System.currentTimeMillis() % (long) loopMs) / loopMs;
		float alpha = 1f - (float) t;
		int r = Math.max(2, (int) (maxR * t));
		int c = Render.alpha(color.rgb(255, 0), (int) (alpha * 220));
		switch (style.get()) {
			case "Filled" -> Render.round(g, cx - r, cy - r, cx + r, cy + r, r, Render.alpha(c, (int) (alpha * 90)));
			case "Double" -> { ring(g, cx, cy, r, 2, c); ring(g, cx, cy, Math.max(1, r - 6), 2, c); }
			default -> ring(g, cx, cy, r, 2, c);
		}
	}

	private void ring(GuiGraphicsExtractor g, int cx, int cy, int r, int w, int color) {
		Render.round(g, cx - r, cy - r, cx + r, cy + r, r, color);
		int ir = Math.max(0, r - w);
		Render.round(g, cx - ir, cy - ir, cx + ir, cy + ir, ir, bgColor());
	}

	private static Setting find(Module m, String name) {
		for (Setting st : m.settings) if (st.name.equals(name)) return st;
		return null;
	}

	private int storyLines(Module m, int width) { return wrap(m.description, width, 3).size(); }

	private int settingsHeight(Module m) {
		int n = 0;
		for (Setting st : m.settings) if (!st.hidden) n += rowH(st);
		int extra = m instanceof JumpCircles ? PREVIEW_H + 10 : 0;
		return 3 * 10 + 8 + n + 24 + 20 + extra;
	}

	private static final int TILE = 30;

	/** Height of one setting row; tile pickers need a grid below their name. */
	private static final int SKY_BANNER = 150, TILE_COLS = 6;

	private static boolean isSkyPicker(Setting st) { return dev.yoru.client.modules.SkyPacks.INSTANCE != null && st == dev.yoru.client.modules.SkyPacks.INSTANCE.picker(); }

	private int rowH(Setting st) {
		if (st instanceof Setting.Mode md && md.look == Setting.Mode.Look.TILES) return 16 + (isSkyPicker(st) ? SKY_BANNER + 6 : 0) + ((md.modes.length + TILE_COLS - 1) / TILE_COLS) * (TILE + 14) + 4;
		if (st instanceof Setting.Color) return 34; // hue strip + a saturation strip under it
		return 20;
	}

	private void drawSettings(GuiGraphicsExtractor g, int mx, int my, Module m, int x1, int x2, int y, int clipTop, int clipBottom) {
		{
			boolean visible = y + 16 > clipTop && y < clipBottom;
			boolean capturing = capturingKeyFor == m;
			t(g, "Keybind", x1, y + 4, 0xFFD4D2DE);
			String label;
			if (capturing) label = "Press a key";
			else if (m.keyBind < 0) label = "+";
			else label = m.bindLabel();
			int bw = Math.max(capturing ? 74 : 28, w(label) + 18), bx = x2 - bw;
			boolean hov = Render.hover(mx, my, bx, y, x2, y + 16);
			Render.round(g, bx, y, x2, y + 16, 8, capturing ? accent(210) : hov ? 0x30FFFFFF : 0x18FFFFFF);
			t(g, label, bx + (bw - w(label)) / 2, y + 4, capturing ? 0xFF0B0B10 : TEXT);
			if (visible) areas.add(new Area(bx, y, x2, y + 16, (btn, xx, yy) -> { if (btn == 1) { m.keyBind = -1; m.keyExtra = new int[0]; } else { capturingKeyFor = m; capKeys.clear(); } }));
			y += 20;
		}
		for (Setting st : m.settings) {
			if (st.hidden) continue;
			boolean visible = y + 16 > clipTop && y < clipBottom;
			boolean rs = st instanceof Setting.Num rn && rn.resettable;
			t(g, st.name, rs ? x1 + 12 : x1, y + 4, 0xFFD4D2DE);
			if (rs) {
				Setting.Num rn = (Setting.Num) st;
				boolean rh = Render.hover(mx, my, x1 - 2, y, x1 + 10, y + 16);
				t(g, "↺", x1, y + 4, rh ? 0xFFFFFFFF : SUB);
				if (visible) areas.add(new Area(x1 - 2, y, x1 + 10, y + 16, (btn, xx, yy) -> rn.reset()));
			}
			if (st instanceof Setting.Bool b) {
				toggle(g, x2 - 22, y + 2, b.value);
				if (visible) areas.add(new Area(x2 - 24, y, x2, y + 16, (btn, xx, yy) -> b.value = !b.value));
			} else if (st instanceof Setting.Num n) {
				int sx2 = x2 - 36, sx1 = Math.min(sx2 - 24, Math.max(x2 - Math.min(150, (x2 - x1) / 2 + 20), x1 + w(st.name) + (rs ? 22 : 10)));
				double pct = (n.value - n.min) / (n.max - n.min);
				int kx = sx1 + (int) ((sx2 - sx1) * pct);
				Render.round(g, sx1, y + 5, sx2, y + 10, 2, 0xFF34323D);
				Render.round(g, sx1, y + 5, Math.max(kx, sx1 + 4), y + 10, 2, accent(255));
				Render.round(g, kx - 6, y + 2, kx + 6, y + 14, 6, accent(70));
				Render.round(g, kx - 5, y + 2, kx + 5, y + 12, 5, 0xFFFFFFFF);
				tr(g, format(n), x2, y + 4, SUB);
				final int a = sx1, bb = sx2;
				if (visible) areas.add(new Area(sx1 - 4, y, sx2 + 4, y + 16, (btn, xx, yy) -> { dragNum = n; dragX1 = a; dragX2 = bb; dragTo(xx); }));
			} else if (st instanceof Setting.Mode md && md.look == Setting.Mode.Look.TILES) {
				// grid of preview tiles, 4 per row, label under each
				int cols = TILE_COLS, gapX = 6, tw = (x2 - x1 - gapX * (cols - 1)) / cols; // tiles stretch to fill the row
				int off = 0;
				if (isSkyPicker(st)) {
					// still preview: the tile under the cursor (or the applied sky) shows in the banner; nothing is applied until you click
					off = SKY_BANNER + 6;
					int pv = md.index;
					for (int i = 0; i < md.modes.length; i++) {
						int tx = x1 + (i % cols) * (tw + gapX), ty = y + 16 + off + (i / cols) * (TILE + 14);
						if (Render.hover(mx, my, tx, ty, tx + tw, ty + TILE)) pv = i;
					}
					int by = y + 16;
					if (by + SKY_BANNER > clipTop && by < clipBottom) {
						Render.round(g, x1, by, x2, by + SKY_BANNER, 8, 0xFF1A1920);
						if (dev.yoru.client.modules.SkyPreview.paint(g, md.modes[pv], x1 + 1, by + 1, x2 - 1, by + SKY_BANNER - 1))
							t(g, "loading sky...", x1 + (x2 - x1 - w("loading sky...")) / 2, by + SKY_BANNER / 2 - 3, 0xFFE6E4F0);
						String nm = md.modes[pv].replaceAll("(?i)\\.zip$", "").replace('_', ' ').replaceAll("[ ]*\\d+(\\.\\d+)+$", "");
						nm = trim(nm, x2 - x1 - 90);
						int lw = w("PREVIEW");
						Render.round(g, x1 + 6, by + 6, x1 + 6 + w(nm) + lw + 22, by + 20, 6, 0xB0101014);
						tb(g, "PREVIEW", x1 + 11, by + 9, 0xFFFFFFFF);
						t(g, nm, x1 + 17 + lw, by + 9, 0xFFBDBBC8);
						String hint = md.index == pv ? "applied" : "click to apply";
						Render.round(g, x2 - 14 - w(hint), by + SKY_BANNER - 19, x2 - 6, by + SKY_BANNER - 6, 6, 0xB0101014);
						t(g, hint, x2 - 10 - w(hint), by + SKY_BANNER - 16, 0xFFE6E4F0);
					}
				}
				for (int i = 0; i < md.modes.length; i++) {
					int tx = x1 + (i % cols) * (tw + gapX), ty = y + 16 + off + (i / cols) * (TILE + 14);
					boolean sel = md.index == i, hov = Render.hover(mx, my, tx, ty, tx + tw, ty + TILE);
					Render.round(g, tx, ty, tx + tw, ty + TILE, 6, sel ? 0xFF2C2A36 : hov ? 0xFF25242C : 0xFF1F1E25);
					Render.outline(g, tx, ty, tx + tw, ty + TILE, 6, sel ? accent(255) : LINE);
					if (visible || (ty + TILE > clipTop && ty < clipBottom)) md.preview.paint(g, i, tx + tw / 2, ty + TILE / 2, sel);
					String lbl = md.modes[i];
					// pack file names ("Miku_Pack_1.0.1.zip") overlapped each other: show a short, trimmed name instead
					if (m == PvpPacks.INSTANCE || m == dev.yoru.client.modules.SkyPacks.INSTANCE) lbl = trim(lbl.replaceAll("(?i)\\.zip$", "").replace('_', ' ').replaceAll("[ ]*\\d+(\\.\\d+)+$", ""), tw);
					t(g, lbl, tx + (tw - w(lbl)) / 2, ty + TILE + 3, sel ? TEXT : SUB);
					final int idx = i;
					if (ty + TILE > clipTop && ty < clipBottom) areas.add(new Area(tx, ty, tx + tw, ty + TILE, (btn, xx, yy) -> md.pick(idx)));
				}
			} else if (st instanceof Setting.Mode md && md.look == Setting.Mode.Look.SEGMENTS) {
				int segW = 0;
				for (String o : md.modes) segW = Math.max(segW, w(o) + 12);
				int sx = x2 - segW * md.modes.length;
				Render.round(g, sx, y, x2, y + 15, 7, 0xFF26252D);
				for (int i = 0; i < md.modes.length; i++) {
					int a1 = sx + i * segW;
					if (md.index == i) Render.round(g, a1 + 1, y + 1, a1 + segW - 1, y + 14, 6, accent(255));
					t(g, md.modes[i], a1 + (segW - w(md.modes[i])) / 2, y + 4, md.index == i ? 0xFF15141A : SUB);
					final int idx = i;
					if (visible) areas.add(new Area(a1, y, a1 + segW, y + 15, (btn, xx, yy) -> md.pick(idx)));
				}
			} else if (st instanceof Setting.Mode md) {
				boolean packPicker = m == PvpPacks.INSTANCE;
				int pw = Math.max(90, w(md.get()) + 40), px = x2 - pw - (packPicker ? 20 : 0);
				// a long label (e.g. "Heartbeat") could push the pill left far enough to cover the setting's own
				// name ("Effect") drawn at x1 - keep a lane for that name free no matter how wide the pill wants to be.
				int minPx = x1 + 70;
				if (px < minPx) { px = minPx; pw = x2 - px - (packPicker ? 20 : 0); }
				if (packPicker) {
					// The icon is rendered from the currently applied resource-pack stack, so it previews the real texture.
					var preview = PvpPacks.previewItem(st.name);
					if (!preview.isEmpty()) {
						g.pose().pushMatrix();
						g.pose().translate(x2 - pw - 18, y - 1);
						g.pose().scale(0.9f);
						g.item(preview, 0, 0);
						g.pose().popMatrix();
					}
				}
				Render.round(g, px, y, x2, y + 15, 8, 0xFF26252D);
				Render.outline(g, px, y, x2, y + 15, 8, LINE);
				t(g, "‹", px + 7, y + 4, SUB);
				t(g, "›", x2 - 11, y + 4, SUB);
				tb(g, md.get(), px + (pw - wb(md.get())) / 2, y + 4, TEXT);
				// fixed hit zones around each glyph instead of one shared halfway split: clicking the left "‹" was
				// landing as "forward" for players, so give each glyph its own small, unambiguous zone.
				if (visible) {
					areas.add(new Area(px, y, px + 18, y + 15, (btn, xx, yy) -> md.cycle(-1)));
					areas.add(new Area(px + 18, y, x2 - 18, y + 15, (btn, xx, yy) -> md.cycle(btn == 1 ? -1 : 1)));
					areas.add(new Area(x2 - 18, y, x2, y + 15, (btn, xx, yy) -> md.cycle(1)));
				}
			} else if (st instanceof Setting.Color c) {
				int dx = x2 - 6;
				// 2D palette: hue across, white (top) to full colour (bottom) down
				int hx2 = dx, hx1 = Math.max(x1 + w(st.name) + 10, hx2 - 110);
				if (hx2 - hx1 > 16) {
					int py1 = y + 2, py2 = y + 30;
					for (int i = hx1; i < hx2; i++) {
						float hh = (i - hx1) / (float) (hx2 - hx1);
						g.fillGradient(i, py1, i + 1, py2, 0xFFFFFFFF, java.awt.Color.HSBtoRGB(hh, 1f, 1f) | 0xFF000000);
					}
					int kx = hx1 + (int) ((hx2 - hx1) * c.hue), ky = py1 + (int) ((py2 - py1) * c.sat);
					Render.round(g, kx - 4, ky - 4, kx + 4, ky + 4, 4, 0xFFFFFFFF);
					Render.round(g, kx - 3, ky - 3, kx + 3, ky + 3, 3, java.awt.Color.HSBtoRGB(c.hue, c.sat, 1f) | 0xFF000000);
					if (visible) areas.add(new Area(hx1, py1, hx2, py2, (btn, xx, yy) -> {
						dragColor = c; palX1 = hx1; palX2 = hx2; palY1 = py1; palY2 = py2;
						pickColor(xx, yy);
					}));
				}
			}
			y += rowH(st);
		}
		y += 2;
		String lbl = "↺ Default";
		int dw = w(lbl) + 16;
		boolean dh = Render.hover(mx, my, x1, y, x1 + dw, y + 15);
		Render.round(g, x1, y, x1 + dw, y + 15, 7, dh ? 0x30FFFFFF : 0x18FFFFFF);
		t(g, lbl, x1 + 8, y + 4, TEXT);
		if (y + 15 > clipTop && y < clipBottom) areas.add(new Area(x1, y, x1 + dw, y + 15, (btn, xx, yy) -> m.resetSettings()));
	}

	private void drawDot(GuiGraphicsExtractor g, int cx, int cy, int r, float hue, boolean rainbow, boolean sel) {
		if (sel) Render.round(g, cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2, r + 2, 0xFFFFFFFF);
		if (sel) Render.round(g, cx - r - 1, cy - r - 1, cx + r + 1, cy + r + 1, r + 1, bgColor());
		if (rainbow) {
			for (int i = 0; i < r * 2; i++) {
				int c = java.awt.Color.HSBtoRGB(i / (float) (r * 2), 0.6f, 1f) | 0xFF000000;
				int dy = (int) Math.round(Math.sqrt(Math.max(0, r * r - (i - r + 0.5) * (i - r + 0.5))));
				g.fill(cx - r + i, cy - dy, cx - r + i + 1, cy + dy, c);
			}
		} else Render.round(g, cx - r, cy - r, cx + r, cy + r, r, java.awt.Color.HSBtoRGB(hue, 0.55f, 1f) | 0xFF000000);
	}

	private static String format(Setting.Num n) {
		if (n.min == 0 && n.max == 1) return Math.round(n.value * 100) + "%";
		return n.step >= 1 ? String.valueOf(n.i()) : String.format(Locale.ROOT, "%.2f", n.value);
	}

	private Setting.Color dragColor;
	private int palX1, palX2, palY1, palY2;

	private void pickColor(double xx, double yy) {
		dragColor.hue = (float) Math.max(0, Math.min(0.999, (xx - palX1) / (palX2 - palX1)));
		dragColor.sat = (float) Math.max(0, Math.min(1, (yy - palY1) / (palY2 - palY1)));
		dragColor.rainbow = false;
	}

	private void dragTo(double mx) {
		double pct = Math.max(0, Math.min(1, (mx - dragX1) / (double) (dragX2 - dragX1)));
		if (dragNum != null) dragNum.set(dragNum.min + pct * (dragNum.max - dragNum.min));
	}

	// ---------------------------------------------------------------- skins
	private Cosmetic selectedCos;
	private int rotMode = 1; // 0 follow mouse, 1 auto rotate, 2 static
	private double cosScroll;
	private float skinSpin;
	@SuppressWarnings("unused") private boolean skinPreviewFailed;

	private void skins(GuiGraphicsExtractor g, int mx, int my, int x0, int y0, int x1, int x2) {
		int top = header(g, mx, my, y0, x1, x2, "Skins", "Your look and cosmetics", false);
		int bottom = y0 + H - 12;

		// preview
		int p1 = x1, p2 = x1 + 104;
		card(g, p1, top, p2, bottom);
		Render.round(g, p1 + 18, bottom - 40, p2 - 18, bottom - 32, 4, accent(40));
		if (minecraft.player != null) {
			// The real player entity through the entity renderer, so the cosmetic layers (wings, halo, hats...) show up and
			// follow the toggles live; PlayerSkinWidget used a bare model without any of them.
			// The preview renders in real screen pixels and ignores this menu's pose scale (s), so it is sized and placed in screen space.
			int sw = p2 - p1 - 36, sh = bottom - 30 - (top + 8);
			int ex0 = Math.round((p1 + 18) * s), ey0 = Math.round((top + 8) * s), ex1 = Math.round((p1 + 18 + sw) * s), ey1 = Math.round((top + 8 + sh) * s);
			try {
				var st = (net.minecraft.client.renderer.entity.state.LivingEntityRenderState) minecraft.getEntityRenderDispatcher().extractEntity(minecraft.player, 1.0F);
				st.shadowPieces.clear();
				st.outlineColor = 0;
				st.displayFireAnimation = false;
				st.nameTag = null;
				if (rotMode == 2) skinSpin = 0f;
				else if (rotMode == 1) skinSpin = (skinSpin + 1.6f) % 360f;
				else skinSpin = (float) Math.max(-50, Math.min(50, -(mx - (p1 + 18 + sw / 2.0)) * 0.6));
				st.bodyRot = 180f + skinSpin;
				st.yRot = 0f; // head yaw is relative to the body: 180+spin here turned the head away from the body
				st.xRot = 0f;
				float scale = (ey1 - ey0) / (Math.max(0.5f, st.boundingBoxHeight) * 1.25f) * 0.8f; // 80% of the old size
				var rot = new org.joml.Quaternionf().rotateZ((float) Math.PI);
				g.entity(st, scale, new org.joml.Vector3f(0, st.boundingBoxHeight / 2f, 0), rot, new org.joml.Quaternionf(), ex0, ey0, ex1, ey1);
			} catch (RuntimeException e) { skinPreviewFailed = true; }
		} else {
			g.centeredText(font, Component.literal("Join a world").withStyle(UI), (p1 + p2) / 2, (top + bottom) / 2 - 10, SUB);
			g.centeredText(font, Component.literal("to see your skin").withStyle(UI), (p1 + p2) / 2, (top + bottom) / 2, SUB);
		}
		int ay = bottom - 24;
		Render.round(g, p1 + 8, ay, p2 - 8, ay + 16, 7, rotMode == 0 ? 0x18FFFFFF : accent(70));
		g.centeredText(font, Component.literal(rotMode == 1 ? "↻ Auto rotate" : rotMode == 2 ? "■ Static" : "↻ Follow mouse").withStyle(UI), (p1 + p2) / 2, ay + 5, TEXT);
		areas.add(new Area(p1 + 8, ay, p2 - 8, ay + 16, (b, xx, yy) -> rotMode = (rotMode + 1) % 3));

		// cosmetics list
		int c1 = p2 + 8, c2 = c1 + 98;
		List<Cosmetic> cos = ModuleManager.MODULES.stream().filter(m -> m instanceof Cosmetic).map(m -> (Cosmetic) m).toList();
		if (selectedCos == null && !cos.isEmpty()) selectedCos = cos.get(0);
		card(g, c1, top, c2, bottom);
		t(g, "COSMETICS", c1 + 10, top + 8, DIM);
		int yy = top + 22;
		for (Cosmetic c : cos) {
			boolean sel = c == selectedCos;
			if (sel) Render.round(g, c1 + 5, yy, c2 - 5, yy + 16, 8, accent(44));
			Render.round(g, c1 + 10, yy + 5, c1 + 16, yy + 11, 3, c.isEnabled() ? accent(255) : 0xFF44424D);
			t(g, trim(c.name, c2 - c1 - 30), c1 + 19, yy + 4, sel ? TEXT : 0xFFB9B7C4);
			areas.add(new Area(c1 + 5, yy, c2 - 5, yy + 16, (b, x, y) -> { c.toggle(); selectedCos = c; scroll = 0; }));
			yy += 17;
		}
		// selected cosmetic settings
		int s1 = c2 + 8;
		card(g, s1, top, x2, bottom);
		if (selectedCos == null) return;
		tb(g, selectedCos.name, s1 + 10, top + 8, TEXT);
		toggle(g, x2 - 32, top + 7, selectedCos.isEnabled());
		Cosmetic sc = selectedCos;
		areas.add(new Area(x2 - 34, top + 4, x2 - 8, top + 20, (b, x, y) -> sc.toggle()));
		int clipTop = top + 24, clipBottom = bottom - 4;
		g.enableScissor(s1, clipTop, x2, clipBottom);
		List<String> story = wrap(sc.description, x2 - s1 - 20, 3);
		int sy = clipTop + 2 - (int) scroll;
		for (String line : story) { t(g, line, s1 + 10, sy, SUB); sy += 10; }
		drawSettings(g, mx, my, sc, s1 + 10, x2 - 10, sy + 4, clipTop, clipBottom);
		g.disableScissor();
		scroll = Math.max(0, Math.min(scroll, Math.max(0, settingsHeight(sc) - (clipBottom - clipTop))));
	}

	// ---------------------------------------------------------------- configs / settings
	private void configs(GuiGraphicsExtractor g, int mx, int my, int y0, int x1, int x2) {
		int y = header(g, mx, my, y0, x1, x2, "Configs", "Your settings save automatically. Profiles keep whole setups.", false);
		card(g, x1, y, x2, y + 50);
		tb(g, "Active setup", x1 + 12, y + 8, TEXT);
		t(g, "config/yoru/config.json", x1 + 12, y + 20, SUB);
		int bx = button(g, mx, my, x1 + 12, y + 30, "Save now", Config::save);
		button(g, mx, my, bx + 6, y + 30, "Reload", Config::load);
		y += 58;
		var list = Config.profiles();
		tb(g, "PROFILES", x1 + 2, y, DIM);
		if (list.size() < Config.MAX_PROFILES) button(g, mx, my, x2 - 12 - w("New from current setup") - 8, y - 4, "New from current setup", () -> Config.saveProfile(Config.nextProfileName()));
		y += 14;
		if (list.isEmpty()) t(g, "No profiles yet. Make one to switch between setups (PvP, build, recording...).", x1 + 2, y + 4, SUB);
		for (String n : list) {
			card(g, x1, y, x2, y + 26);
			tb(g, n, x1 + 12, y + 9, TEXT);
			int rx = x2 - 8;
			rx -= w("Delete") + 20; button(g, mx, my, rx, y + 5, "Delete", () -> Config.deleteProfile(n));
			rx -= w("Overwrite") + 26; button(g, mx, my, rx, y + 5, "Overwrite", () -> Config.saveProfile(n));
			rx -= w("Load") + 26; button(g, mx, my, rx, y + 5, "Load", () -> Config.loadProfile(n));
			y += 30;
		}
	}

	private void settings(GuiGraphicsExtractor g, int mx, int my, int y0, int x1, int x2) {
		int y = header(g, mx, my, y0, x1, x2, "Settings", "Keys, reset and theme", false);
		card(g, x1, y, x2, y + 40);
		tb(g, "Keys", x1 + 12, y + 9, TEXT);
		t(g, "Menu: " + YoruClient.menuKey.getTranslatedKeyMessage().getString() + "    Zoom: " + YoruClient.zoomKey.getTranslatedKeyMessage().getString()
				+ "    (change them in Options › Controls)", x1 + 12, y + 22, SUB);
		y += 48;
		card(g, x1, y, x2, y + 50);
		tb(g, "Vanilla", x1 + 12, y + 9, TEXT);
		t(g, "Turns every Hoshi visual off and resets their settings.", x1 + 12, y + 21, SUB);
		button(g, mx, my, x2 - 80, y + 16, "Reset all", () -> { ModuleManager.vanilla(); Config.save(); });
		y += 58;
		card(g, x1, y, x2, y + 40);
		tb(g, "Theme", x1 + 12, y + 9, TEXT);
		t(g, "Accent color and panel style live in Client › Themes.", x1 + 12, y + 22, SUB);
		button(g, mx, my, x2 - 80, y + 12, "Open", () -> { category = Category.CLIENT; expanded = Theme.INSTANCE; go(View.CATEGORY); });
	}

	// ---------------------------------------------------------------- Hoshi Space (profile + real playtime records from dev.yoru.client.Space)
	private java.time.YearMonth spaceMonth = java.time.YearMonth.now();
	private float spaceSpin;

	private static String hoursShort(long ms) { return ms < 60000 ? "" : ms < 3600000 ? ms / 60000 + "m" : String.format("%.1fh", ms / 3600000.0); }

	private void space(GuiGraphicsExtractor g, int mx, int my, int y0, int x1, int x2) {
		int top = header(g, mx, my, y0, x1, x2, "Hoshi Space", "Your time in Minecraft, saved on this computer", false);
		int bottom = y0 + H - 12, b1 = top + 122, p2 = x1 + 104;

		// rotating 3D skin (the real player through the entity renderer, so cosmetics show)
		card(g, x1, top, p2, b1);
		String name = minecraft.getUser().getName();
		if (minecraft.player != null) {
			int sw = p2 - x1 - 16, ex0 = Math.round((x1 + 8) * s), ey0 = Math.round((top + 6) * s), ex1 = Math.round((x1 + 8 + sw) * s), ey1 = Math.round((b1 - 22) * s);
			try {
				var st = (net.minecraft.client.renderer.entity.state.LivingEntityRenderState) minecraft.getEntityRenderDispatcher().extractEntity(minecraft.player, 1.0F);
				st.shadowPieces.clear(); st.outlineColor = 0; st.displayFireAnimation = false; st.nameTag = null;
				spaceSpin = (spaceSpin + 1.2f) % 360f;
				st.bodyRot = 180f + spaceSpin; st.yRot = 0f; st.xRot = 0f;
				float scale = (ey1 - ey0) / (Math.max(0.5f, st.boundingBoxHeight) * 1.25f) * 0.85f;
				g.entity(st, scale, new org.joml.Vector3f(0, st.boundingBoxHeight / 2f, 0), new org.joml.Quaternionf().rotateZ((float) Math.PI), new org.joml.Quaternionf(), ex0, ey0, ex1, ey1);
			} catch (RuntimeException e) { avatar(g, (x1 + p2) / 2 - 22, top + 26, 44); }
		} else avatar(g, (x1 + p2) / 2 - 22, top + 26, 44);
		g.centeredText(font, Component.literal(trim(name, p2 - x1 - 12)).withStyle(UI), (x1 + p2) / 2, b1 - 14, TEXT);

		// headline numbers
		int c1 = p2 + 8;
		card(g, c1, top, x2, b1);
		var now = java.time.YearMonth.now();
		String best = dev.yoru.client.Space.topServer();
		String[][] rows = {
			{"Time with Hoshi", dev.yoru.client.Stats.fmt(dev.yoru.client.Stats.totalMs)},
			{"This month", dev.yoru.client.Stats.fmt(dev.yoru.client.Space.monthMs(now))},
			{"Days played this month", String.valueOf(dev.yoru.client.Space.monthDays(now))},
			{"Streak (best)", dev.yoru.client.Space.currentStreak() + " d  (" + dev.yoru.client.Space.bestStreak() + ")"},
			{"Longest session", dev.yoru.client.Stats.fmt(dev.yoru.client.Space.longestSession())},
			{"Sessions", String.valueOf(dev.yoru.client.Stats.sessions)},
			{"Most played", best == null ? "-" : trim(best, 120)},
		};
		for (int i = 0; i < rows.length; i++) {
			int ry = top + 9 + i * 15;
			t(g, rows[i][0], c1 + 10, ry, SUB);
			tr(g, rows[i][1], x2 - 10, ry, TEXT);
		}

		// scrolling part: calendar, month comparison, servers
		int sy0 = b1 + 8;
		g.enableScissor(x1 - 2, sy0, x2 + 2, bottom);
		int y = sy0 - (int) scroll;
		var ym = spaceMonth;
		int offset = ym.atDay(1).getDayOfWeek().getValue() - 1, rowsN = (offset + ym.lengthOfMonth() + 6) / 7, calH = 38 + rowsN * 24 + 6;
		card(g, x1, y, x2, y + calH);
		String label = ym.getMonth().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH) + " " + ym.getYear();
		tb(g, label, x1 + 10, y + 8, TEXT);
		if (y + 4 > sy0 - 12 && y + 4 < bottom - 12) {
			int bx = button(g, mx, my, x2 - 12 - 2 * 30 - 4, y + 4, "<", () -> spaceMonth = spaceMonth.minusMonths(1));
			button(g, mx, my, bx + 4, y + 4, ">", () -> { if (spaceMonth.isBefore(java.time.YearMonth.now())) spaceMonth = spaceMonth.plusMonths(1); });
		}
		int cw = (x2 - x1 - 20) / 7;
		String[] wd = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
		for (int i = 0; i < 7; i++) t(g, wd[i], x1 + 10 + i * cw + (cw - 3 - w(wd[i])) / 2, y + 24, DIM);
		long todayDay = java.time.LocalDate.now().toEpochDay();
		String hover = null;
		for (int d = 1; d <= ym.lengthOfMonth(); d++) {
			int col = (offset + d - 1) % 7, row = (offset + d - 1) / 7, cx = x1 + 10 + col * cw, cy = y + 36 + row * 24;
			long day = ym.atDay(d).toEpochDay(), ms = dev.yoru.client.Space.dayMs(day);
			float k = Math.min(1f, ms / (3 * 3600000f));
			Render.round(g, cx, cy, cx + cw - 3, cy + 21, 4, ms >= 60000 ? accent(45 + (int) (150 * k)) : 0x14FFFFFF);
			if (day == todayDay) Render.outline(g, cx, cy, cx + cw - 3, cy + 21, 4, accent(255));
			t(g, String.valueOf(d), cx + 3, cy + 2, ms >= 60000 ? TEXT : DIM);
			String hs = hoursShort(ms);
			if (!hs.isEmpty()) t(g, hs, cx + 3, cy + 11, TEXT);
			if (my >= sy0 && my < bottom && Render.hover(mx, my, cx, cy, cx + cw - 3, cy + 21)) hover = ym.atDay(d) + "  -  " + (ms < 60000 ? "no play" : dev.yoru.client.Stats.fmt(ms));
		}
		if (hover != null) tr(g, hover, x2 - 12 - 2 * 30 - 10, y + 9, SUB);
		y += calH + 8;

		// this month vs the one before
		var prev = ym.minusMonths(1);
		long a = dev.yoru.client.Space.monthMs(ym), b = dev.yoru.client.Space.monthMs(prev);
		int da = dev.yoru.client.Space.monthDays(ym), db = dev.yoru.client.Space.monthDays(prev);
		card(g, x1, y, x2, y + 50);
		t(g, "VS PREVIOUS MONTH", x1 + 10, y + 8, DIM);
		t(g, "Time  " + dev.yoru.client.Stats.fmt(a) + "  (" + (a >= b ? "+" : "-") + dev.yoru.client.Stats.fmt(Math.abs(a - b)) + " vs " + dev.yoru.client.Stats.fmt(b) + ")", x1 + 10, y + 21, TEXT);
		t(g, "Days  " + da + "  (" + (da >= db ? "+" : "-") + Math.abs(da - db) + " vs " + db + ")", x1 + 10, y + 33, TEXT);
		y += 58;

		// time per server
		var list = dev.yoru.client.Space.serversByTime();
		int shown = Math.min(6, list.size()), srvH = 26 + Math.max(1, shown) * 20;
		card(g, x1, y, x2, y + srvH);
		t(g, "TIME PER SERVER", x1 + 10, y + 8, DIM);
		if (list.isEmpty()) t(g, "Nothing recorded yet. Join a world or a server.", x1 + 10, y + 24, SUB);
		long max = list.isEmpty() ? 1 : Math.max(1, list.get(0).getValue());
		boolean leak = dev.yoru.client.modules.AntiLeak.INSTANCE != null && dev.yoru.client.modules.AntiLeak.INSTANCE.isEnabled();
		for (int i = 0; i < shown; i++) {
			int ry = y + 22 + i * 20;
			t(g, leak && !list.get(i).getKey().equals("Singleplayer") ? "•••" : trim(list.get(i).getKey(), x2 - x1 - 90), x1 + 10, ry, TEXT);
			tr(g, dev.yoru.client.Stats.fmt(list.get(i).getValue()), x2 - 10, ry, SUB);
			Render.round(g, x1 + 10, ry + 10, x2 - 10, ry + 13, 1, 0x18FFFFFF);
			Render.round(g, x1 + 10, ry + 10, x1 + 10 + Math.max(4, (int) ((x2 - x1 - 20) * (list.get(i).getValue() / (double) max))), ry + 13, 1, accent(255));
		}
		y += srvH + 6;
		g.disableScissor();
		int content = y + (int) scroll - sy0;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - sy0))));
	}

	// ---------------------------------------------------------------- fonts
	private void fonts(GuiGraphicsExtractor g, int mx, int my, int y0, int x1, int x2) {
		int top = header(g, mx, my, y0, x1, x2, "Fonts", "Pick the menu and title fonts. Applies instantly.", false);
		int bottom = y0 + H - 6;
		g.enableScissor(x1 - 2, top, x2 + 2, bottom);
		int y = top - (int) scroll;
		y = fontCard(g, mx, my, x1, x2, y, "Menu font", "Menus, buttons and text", true) + 8;
		y = fontCard(g, mx, my, x1, x2, y, "Title font", "MINECRAFT title screen", false) + 8;
		card(g, x1, y, x2, y + 50);
		tb(g, "Add your own", x1 + 12, y + 9, TEXT);
		t(g, "Drop a .ttf or .otf file onto this window. It is copied to the client's fonts folder.", x1 + 12, y + 22, SUB);
		t(g, "The game reloads once to load it.", x1 + 12, y + 33, DIM);
		y += 58;
		g.disableScissor();
		int content = y + (int) scroll - top;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
	}

	private int fontCard(GuiGraphicsExtractor g, int mx, int my, int x1, int x2, int y, String name, String sub, boolean menu) {
		var list = Fonts.all();
		String cur = menu ? Fonts.menu : Fonts.title;
		// lay the chips out first so the card is as tall as its rows
		int cx = x1 + 12, cy = y + 34, right = x2 - 12;
		record Chip(Fonts.Entry e, int x, int y, int w) {}
		List<Chip> chips = new ArrayList<>();
		for (var e : list) {
			Style st = Fonts.style(e.id(), menu ? "bold" : "title");
			int cw = font.width(Component.literal(e.label()).withStyle(st)) + 18;
			if (cx + cw > right) { cx = x1 + 12; cy += 24; }
			chips.add(new Chip(e, cx, cy, cw));
			cx += cw + 6;
		}
		int y2 = cy + 28;
		card(g, x1, y, x2, y2);
		tb(g, name, x1 + 12, y + 9, TEXT);
		t(g, sub, x1 + 12, y + 21, SUB);
		for (Chip c : chips) {
			boolean sel = c.e().id().equals(cur), hov = Render.hover(mx, my, c.x(), c.y(), c.x() + c.w(), c.y() + 20);
			Render.round(g, c.x(), c.y(), c.x() + c.w(), c.y() + 20, 7, sel ? accent(255) : hov ? 0xFF34323E : 0xFF2A2933);
			g.text(font, Component.literal(c.e().label()).withStyle(Fonts.style(c.e().id(), menu ? "bold" : "title")), c.x() + 9, c.y() + 6, sel ? 0xFF16141C : TEXT, false);
			String id = c.e().id();
			areas.add(new Area(c.x(), Math.max(c.y(), 0), c.x() + c.w(), c.y() + 20, (b, xx, yy) -> Fonts.select(menu, id)));
		}
		return y2;
	}

	@Override
	public void onFilesDrop(List<java.nio.file.Path> paths) {
		if (view == View.FONTS) Fonts.add(paths);
	}

	private int button(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, Runnable r) {
		int x2 = x + w(label) + 20;
		boolean hov = Render.hover(mx, my, x, y, x2, y + 16);
		Render.round(g, x, y + 1, x2, y + 17, 8, 0x28000000);
		Render.round(g, x, y, x2, y + 16, 8, hov ? accent(255) : 0xFF2C2B36);
		if (!hov) Render.outline(g, x, y, x2, y + 16, 8, LINE);
		t(g, label, x + 10, y + 5, hov ? 0xFF16141C : TEXT);
		areas.add(new Area(x, y, x2, y + 16, (b, xx, yy) -> r.run()));
		return x2;
	}

	// ---------------------------------------------------------------- HUD editor (real screen space)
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
		int bx = 8;
		t(g, "Layouts", bx, 9, 0xFFFFFFFF); bx += w("Layouts") + 10;
		for (String n : Config.hudLayouts()) {
			int nx = button(g, mx, my, bx, 5, n, () -> Config.loadHudLayout(n));
			areas.add(new Area(bx, 5, nx, 21, (b, xx, yy) -> { if (b == 1) Config.deleteHudLayout(n); else Config.loadHudLayout(n); }));
			bx = nx + 4;
		}
		if (Config.hudLayouts().size() < Config.MAX_PROFILES) button(g, mx, my, bx, 5, "+ Save this layout", () -> Config.saveHudLayout(Config.nextHudName()));
		else t(g, "(5 saved - right-click one to delete)", bx, 9, 0xFFAAAAAA);
		g.centeredText(font, Component.literal("Drag HUD elements. Press ESC or click here to go back.").withStyle(UI), width / 2, height - 30, 0xFFFFFFFF);
		areas.add(new Area(width / 2 - 140, height - 34, width / 2 + 140, height - 20, (b, xx, yy) -> hudEditor = false));
	}

	// ---------------------------------------------------------------- input
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		for (int i = areas.size() - 1; i >= 0; i--) {
			Area a = areas.get(i);
			if (Render.hover(v(e.x()), v(e.y()), a.x1, a.y1, a.x2, a.y2)) {
				// a module misbehaving on toggle (bad setting, missing asset) must not crash out of the whole menu
				long on0 = ModuleManager.MODULES.stream().filter(Module::isEnabled).count();
				try { a.action.run(e.button(), v(e.x()), v(e.y())); }
				catch (Throwable t) { dev.yoru.client.YoruClient.LOG.warn("Yoru menu: click handler failed", t); }
				long on1 = ModuleManager.MODULES.stream().filter(Module::isEnabled).count();
				if (Theme.INSTANCE != null) Theme.INSTANCE.clickSound(on1 > on0 ? 1 : on1 < on0 ? 2 : 0);
				return true;
			}
		}
		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragNum != null) { dragTo(v(e.x())); return true; }
		if (dragColor != null) { pickColor(v(e.x()), v(e.y())); return true; }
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
		dragColor = null;
		dragHud = null;
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double h, double v) {
		if (view == View.CATEGORY && !hudEditor && v(mx) < splitX) listScroll = Math.max(0, listScroll - v * 22);
		else scroll = Math.max(0, scroll - v * 22);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (capturingKeyFor != null) {
			if (e.key() == InputConstants.KEY_ESCAPE) { capturingKeyFor = null; return true; }
			// keys are collected while held; the bind is committed when the first one is released
			if (!capKeys.contains(e.key())) capKeys.add(e.key());
			return true;
		}
		if (e.key() == InputConstants.KEY_ESCAPE && hudEditor) { hudEditor = false; return true; }
		if (e.key() == InputConstants.KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
		if (YoruClient.menuKey.matches(e) && search.isEmpty()) { onClose(); return true; }
		if ((e.modifiers() & 6) == 0) { // no ctrl/alt
			int k = e.key();
			charSeen = false;
			fallbackChar = k >= InputConstants.KEY_A && k <= InputConstants.KEY_Z ? (char) ('a' + k - InputConstants.KEY_A) : k >= InputConstants.KEY_0 && k <= InputConstants.KEY_9 ? (char) ('0' + k - InputConstants.KEY_0) : k == InputConstants.KEY_SPACE ? ' ' : 0;
		}
		return super.keyPressed(e);
	}

	private void commitCapture() {
		capturingKeyFor.keyBind = capKeys.get(capKeys.size() - 1);
		capturingKeyFor.keyExtra = capKeys.subList(0, capKeys.size() - 1).stream().mapToInt(Integer::intValue).toArray();
		capturingKeyFor = null;
	}

	@Override
	public boolean keyReleased(KeyEvent e) {
		if (capturingKeyFor != null && !capKeys.isEmpty()) { commitCapture(); return true; }
		return super.keyReleased(e);
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		if (capturingKeyFor != null) return true;
		charSeen = true;
		if ((view == View.HOME || view == View.CATEGORY) && search.length() < 24) { search += e.codepointAsString(); scroll = 0; return true; }
		return super.charTyped(e);
	}

	@Override
	public void removed() { Config.save(); }
}
