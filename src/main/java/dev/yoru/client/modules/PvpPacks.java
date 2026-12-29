package dev.yoru.client.modules;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Your own "mini vault": pick which bundled texture pack provides your pickaxe, totem, crystal, armor and more,
 * independently of each other, and they're merged into a generated pack ("yoru_pvp_mix") that sits on top of
 * your other packs. Models and textures the item files point to are followed, so 3D packs come along whole.
 * Each picker only lists packs that actually contain that item (an anime-sky or GUI pack won't show up as a
 * pickaxe choice just because it happens to sit in the resourcepacks folder).
 * Swords (anime/PvP packs) are tiered like pickaxes; the 3D knife customization is a separate thing (Knife.java).
 */
public class PvpPacks extends Module {
	public static PvpPacks INSTANCE;
	public static final String MIX = "yoru_pvp_mix";
	private static final String[] TIERS = {"wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"};
	/** label -> fixed relative paths that count as "this pack has it" and get copied (sword/pickaxe build their own per tier below). */
	private static final java.util.LinkedHashMap<String, String[]> FIXED = new java.util.LinkedHashMap<>();
	static {
		FIXED.put("Totem", new String[]{"assets/minecraft/textures/item/totem_of_undying.png", "assets/minecraft/models/item/totem_of_undying.json", "assets/minecraft/items/totem_of_undying.json"});
		FIXED.put("Crystal", new String[]{"assets/minecraft/textures/entity/end_crystal/end_crystal.png"});
		FIXED.put("Golden Apple", new String[]{"assets/minecraft/textures/item/golden_apple.png", "assets/minecraft/textures/item/enchanted_golden_apple.png", "assets/minecraft/models/item/golden_apple.json", "assets/minecraft/models/item/enchanted_golden_apple.json", "assets/minecraft/items/golden_apple.json", "assets/minecraft/items/enchanted_golden_apple.json"});
		FIXED.put("Ender Pearl", new String[]{"assets/minecraft/textures/item/ender_pearl.png", "assets/minecraft/models/item/ender_pearl.json", "assets/minecraft/items/ender_pearl.json"});
		FIXED.put("Obsidian", new String[]{"assets/minecraft/blockstates/obsidian.json", "assets/minecraft/models/block/obsidian.json", "assets/minecraft/textures/block/obsidian.png"});
		// 26.x armor lives in entity/equipment (the old models/armor/*_layer_1 paths are gone): body layer + leggings layer per material
		java.util.List<String> armor = new java.util.ArrayList<>();
		for (String m : new String[]{"leather", "chainmail", "iron", "gold", "diamond", "netherite", "copper"})
			for (String d : new String[]{"humanoid", "humanoid_leggings"}) armor.add("assets/minecraft/textures/entity/equipment/" + d + "/" + m + ".png");
		FIXED.put("Armor", armor.toArray(String[]::new));
		FIXED.put("Inventory", new String[]{"assets/minecraft/textures/gui/sprites/container/inventory.png", "assets/minecraft/textures/gui/container/inventory.png", "assets/minecraft/textures/gui/sprites/container/slot.png"});
		FIXED.put("HUD", new String[]{"assets/minecraft/textures/gui/sprites/hud/hotbar.png", "assets/minecraft/textures/gui/sprites/hud/hotbar_selection.png", "assets/minecraft/textures/gui/sprites/hud/crosshair.png", "assets/minecraft/textures/gui/sprites/hud/heart/full.png", "assets/minecraft/textures/gui/sprites/hud/food/full.png"});
		FIXED.put("Sky", new String[]{"assets/minecraft/textures/environment/sun.png", "assets/minecraft/textures/environment/moon_phases.png",
				"assets/minecraft/textures/environment/clouds.png", "assets/minecraft/textures/environment/end_sky.png"});
	}
	/** Set by the separate Sky module (Category.SKY), merged into the same overlay pack as everything else here. */
	private static volatile String skyWant = "Vanilla";
	public static void setSky(String name) { skyWant = name; }
	public static final String[] SKY_PROBE = FIXED.get("Sky");
	/** OptiFine-style sky packs (a custom starfield folder, rendered by the bundled Nuit mod) don't have any of the vanilla files above. */
	static final String OPTIFINE_SKY_DIR = "assets/minecraft/optifine/sky";
	public static final String[] SKY_PROBE_ALL = java.util.stream.Stream.concat(
			java.util.Arrays.stream(SKY_PROBE), java.util.stream.Stream.of(OPTIFINE_SKY_DIR + "/world0/sky6.properties")
	).toArray(String[]::new);
	private static final String[] KINDS = {"pickaxe", "sword", "axe", "Totem", "Crystal", "Golden Apple", "Ender Pearl", "Obsidian", "Armor", "Inventory", "HUD", "Sky"};
	/** Set by Sky Packs: a brightness multiplier and optional hue tint (-1 = none), baked into the sky's own image files when the mix is built. */
	private static volatile double skyIntensity = 1.0, skyTintHue = -1, skyTintStrength = 0;
	public static void setSkyAdjust(double intensity, double tintHue, double tintStrength) {
		skyIntensity = intensity; skyTintHue = tintHue; skyTintStrength = tintStrength;
	}
	private final Setting.Mode pickaxe = add(tiled("Pickaxe"));
	private final Setting.Mode sword = add(tiled("Sword"));
	private final Setting.Mode axe = add(tiled("Axe"));
	private final Setting.Mode totem = add(tiled("Totem"));
	public final Setting.Bool totemSmallPop = add(new Setting.Bool("Small Pop", false));
	private final Setting.Mode crystal = add(tiled("Crystal"));
	private final Setting.Mode goldenApple = add(tiled("Golden Apple"));
	private final Setting.Mode enderPearl = add(tiled("Ender Pearl"));
	private final Setting.Mode obsidian = add(tiled("Obsidian"));
	private final Setting.Mode armor = add(tiled("Armor"));
	private final Setting.Mode inventory = add(tiled("Inventory"));
	private final Setting.Mode hud = add(tiled("HUD"));

	/** Every PvP Packs picker: a gallery tile per pack, thumbnail sampled from that pack's own real texture file. */
	static Setting.Mode tiled(String category) {
		Setting.Mode m = new Setting.Mode(category, 0, "Vanilla");
		m.tiles((g, i, cx, cy, sel) -> previewTile(g, category, m.modes[i], cx, cy));
		return m;
	}

	/** One gallery tile: the pack's real texture if we could sample one, otherwise the plain item icon. */
	private static void previewTile(GuiGraphicsExtractor g, String category, String pack, int cx, int cy) {
		TextureResources thumb = thumb(category, pack);
		// sun/moon/sky pngs are light-on-transparent and vanished on the dark tile (the "black square"), so give them a sky to sit on
		if (category.equals("Sky")) g.fillGradient(cx - 13, cy - 13, cx + 13, cy + 13, 0xFF2E6FD8, 0xFF9CCBFF);
		if (thumb != null) {
			dev.yoru.client.util.Render.tex(g, thumb, cx - 12, cy - 12, 24, 24, 0, 0, 24, 24, 24, 24);
			return;
		}
		ItemStack icon = previewItem(category);
		if (icon.isEmpty()) return;
		g.pose().pushMatrix();
		g.pose().translate(cx - 8, cy - 8);
		g.item(icon, 0, 0);
		g.pose().popMatrix();
	}

	private static final java.util.Map<String, TextureResources> THUMBS = new java.util.HashMap<>();
	private static final java.util.Map<String, int[]> THUMB_PIXELS = new java.util.concurrent.ConcurrentHashMap<>();
	private static final java.util.Set<String> THUMB_STARTED = java.util.concurrent.ConcurrentHashMap.newKeySet();
	private static final java.util.concurrent.ExecutorService THUMB_POOL = java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "yoru-thumbs"); t.setDaemon(true); return t; });
	private static final int[] NO_THUMB = new int[0];

	/** 24x24 preview texture for one (category, pack) pick. The pack's PNG (some skies are 9600x6400) is read and shrunk on a worker thread; null until it is ready, or if unavailable. */
	private static TextureResources thumb(String category, String pack) {
		String key = category + "|" + pack;
		TextureResources t = THUMBS.get(key);
		if (t != null) return t;
		int[] px = THUMB_PIXELS.get(key);
		if (px == null) {
			if (THUMB_STARTED.add(key)) THUMB_POOL.execute(() -> THUMB_PIXELS.put(key, sample(category, pack)));
			return null;
		}
		if (px.length == 0) return null;
		NativeImage tile = new NativeImage(24, 24, false);
		for (int y = 0; y < 24; y++) for (int x = 0; x < 24; x++) tile.setPixel(x, y, px[y * 24 + x]);
		t = TextureResources.from2dImage(() -> "yoru thumb", tile);
		THUMBS.put(key, t);
		return t;
	}

	/** Files that show what this picker changes, best first; the first one the pack actually has becomes its tile. */
	private static String[] thumbSources(String category) {
		String m = "assets/minecraft/textures/";
		return switch (category) {
			case "Pickaxe" -> new String[]{m + "item/netherite_pickaxe.png", m + "item/diamond_pickaxe.png", m + "item/iron_pickaxe.png"};
			case "Sword" -> new String[]{m + "item/netherite_sword.png", m + "item/diamond_sword.png", m + "item/iron_sword.png"};
			case "Axe" -> new String[]{m + "item/netherite_axe.png", m + "item/diamond_axe.png", m + "item/iron_axe.png"};
			case "Totem" -> new String[]{m + "item/totem_of_undying.png"};
			case "Crystal" -> new String[]{m + "item/end_crystal.png", m + "entity/end_crystal/end_crystal.png"};
			case "Golden Apple" -> new String[]{m + "item/golden_apple.png"};
			case "Ender Pearl" -> new String[]{m + "item/ender_pearl.png"};
			case "Obsidian" -> new String[]{m + "block/obsidian.png"};
			case "Armor" -> new String[]{m + "item/diamond_chestplate.png", m + "item/netherite_chestplate.png", m + "item/iron_chestplate.png"};
			case "Inventory" -> new String[]{m + "gui/container/inventory.png", m + "gui/sprites/container/inventory.png", m + "gui/sprites/container/slot.png"};
			case "HUD" -> new String[]{m + "gui/sprites/hud/heart/full.png", m + "gui/sprites/hud/food/full.png", m + "gui/sprites/hud/crosshair.png", m + "gui/sprites/hud/hotbar.png"};
			case "Sky" -> new String[]{m + "environment/sun.png"};
			default -> new String[0];
		};
	}

	/** Same file from the game's own vanilla assets, so the "Vanilla" tile stays vanilla whatever pack is applied. */
	/** The file the game currently loads (highest-priority pack), i.e. what "no PvP Packs pick" shows. */
	static byte[] readTop(String rel) {
		try {
			var id = net.minecraft.resources.Identifier.withDefaultNamespace(rel.substring("assets/minecraft/".length()));
			var stack = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResourceStack(id);
			if (stack.isEmpty()) return null;
			try (var is = stack.get(stack.size() - 1).open()) { return is.readAllBytes(); }
		} catch (Exception e) { return null; }
	}

	static byte[] readVanilla(String rel) {
		try {
			var id = net.minecraft.resources.Identifier.withDefaultNamespace(rel.substring("assets/minecraft/".length()));
			// resource stack runs lowest priority first, so entry 0 is the vanilla file under any applied pack
			var stack = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResourceStack(id);
			if (stack.isEmpty()) return null;
			try (var is = stack.get(0).open()) { return is.readAllBytes(); }
		} catch (Exception e) { return null; }
	}

	/** Worker thread: finds the pack's representative PNG and shrinks it to 24x24 ARGB (sub-sampled while decoding, so a huge sky never gets fully loaded). */
	/** Recolours an icon with the pack texture's dominant colour (saturated pixels count most), keeping the icon's shading. Null when the texture can't be read. */
	private static int[] tinted(int[] base, byte[] tex) {
		if (tex == null || base.length != 24 * 24) return null;
		try {
			var im = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(tex));
			double r = 0, g = 0, b = 0, wsum = 0;
			for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
				int c = im.getRGB(x, y);
				if ((c >>> 24) < 128) continue;
				int cr = (c >> 16) & 255, cg = (c >> 8) & 255, cb = c & 255;
				double mx = Math.max(cr, Math.max(cg, cb)), mn = Math.min(cr, Math.min(cg, cb));
				double w = (mx - mn) / 255.0 * (mx / 255.0) + 0.02;
				r += cr * w; g += cg * w; b += cb * w; wsum += w;
			}
			if (wsum <= 0) return null;
			int[] out = new int[base.length];
			for (int i = 0; i < base.length; i++) {
				int c = base[i], al = c >>> 24;
				if (al == 0) continue;
				float l = Math.min(1.3f, (((c >> 16) & 255) * 0.3f + ((c >> 8) & 255) * 0.59f + (c & 255) * 0.11f) / 255f * 1.4f);
				out[i] = al << 24 | Math.min(255, (int) (r / wsum * l)) << 16 | Math.min(255, (int) (g / wsum * l)) << 8 | Math.min(255, (int) (b / wsum * l));
			}
			return out;
		} catch (Exception e) { return null; }
	}

	private static int[] sample(String category, String pack) {
		if ((category.equals("Crystal") || category.equals("Armor")) && !pack.equals("Vanilla")) {
			// crystal textures are bare UV sheets and armor icons are always the vanilla chestplate: show the vanilla icon in the pack's colour
			byte[] tex = null;
			if (category.equals("Crystal")) tex = readAsset(packsDir().resolve(pack), "assets/minecraft/textures/entity/end_crystal/end_crystal.png");
			else for (String m : new String[]{"diamond", "netherite", "iron", "gold", "chainmail", "leather"}) if ((tex = readAsset(packsDir().resolve(pack), "assets/minecraft/textures/entity/equipment/humanoid/" + m + ".png")) != null) break;
			int[] t = tinted(sample(category, "Vanilla"), tex);
			if (t != null) return t;
		}
		byte[] bytes = null;
		String srcRel = null;
		if (VIRTUAL.containsKey(pack)) return modelThumb(VIRTUAL.get(pack));
		for (String rel : thumbSources(category)) {
			bytes = pack.equals("Vanilla") ? readVanilla(rel) : readAsset(packsDir().resolve(pack), rel);
			if (bytes != null) { srcRel = rel; break; }
		}
		// model-only packs (Spunky's totem just shrinks the pop) have no png: show the vanilla texture instead of an item drawn through the live model
		if (bytes == null && !category.equals("Sky") && !pack.equals("Vanilla")) for (String rel : thumbSources(category)) if ((bytes = readVanilla(rel)) != null) break;
		boolean box = false;
		if (bytes == null && category.equals("Sky") && !pack.equals("Vanilla")) { bytes = firstFileBytes(packsDir().resolve(pack), OPTIFINE_SKY_DIR); box = bytes != null; } // OptiFine-only skies have no sun.png
		if (bytes == null) return NO_THUMB;
		try (var in = javax.imageio.ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(bytes))) {
			var readers = javax.imageio.ImageIO.getImageReadersByFormatName("png");
			if (!readers.hasNext()) return NO_THUMB;
			var r = readers.next();
			try {
				r.setInput(in, true, true);
				int fw = r.getWidth(0), fh = Math.min(r.getHeight(0), fw); // ignore animation frames below the first square
				int y0 = 0;
				if (box) { // OptiFine sky: a 3x2 cube image, its bottom row is the horizon (side faces) - that is what you actually see
					fw = r.getWidth(0); int h = r.getHeight(0);
					if (Math.abs(h * 3 - fw * 2) <= fw / 40) { y0 = h / 2; fh = h - h / 2; } else fh = h;
				}
				var par = r.getDefaultReadParam();
				// the 256x256 inventory sheet only has the panel in its top-left 176x166; the rest is icons and empty space
				boolean sheet = category.equals("Inventory") && srcRel != null && srcRel.endsWith("gui/container/inventory.png") && fw >= 256;
				if (sheet) { fh = fw * 166 / 256; fw = fw * 176 / 256; }
				par.setSourceRegion(new java.awt.Rectangle(0, y0, fw, fh));
				int k = Math.max(1, fw / 96);
				par.setSourceSubsampling(k, k, 0, 0);
				var img = r.read(0, par);
				int[] out = new int[24 * 24];
				for (int y = 0; y < 24; y++) for (int x = 0; x < 24; x++) out[y * 24 + x] = img.getRGB(Math.min(img.getWidth() - 1, x * img.getWidth() / 24), Math.min(img.getHeight() - 1, y * img.getHeight() / 24));
				if (sheet) for (int i = 0; i < out.length; i++) { // transparent panels: show them on the vanilla panel grey so the slots read
					int c = out[i], a = c >>> 24;
					if (a == 255) continue;
					int rr = (((c >> 16) & 255) * a + 0xC6 * (255 - a)) / 255, gg = (((c >> 8) & 255) * a + 0xC6 * (255 - a)) / 255, bb = ((c & 255) * a + 0xC6 * (255 - a)) / 255;
					out[i] = 0xFF000000 | rr << 16 | gg << 8 | bb;
				}
				return out;
			} finally { r.dispose(); }
		} catch (Throwable e) { return NO_THUMB; }
	}

	private static int key(String category, String pack) { return (category + "|" + pack).hashCode(); }
	private String applied;
	private int scan;

	public PvpPacks() {
		super("PvP Packs", "Your own mini vault: pick the pickaxe, totem and crystal (etc) from your bundled packs, independently of each other. Totem: Small Pop shrinks the pop animation, and Options > Controls > Yoru has a rebindable key to cycle totem skins.", Category.PACKS, true);
		INSTANCE = this;
		refresh();
	}

	/** Representative live item used by the ClickGUI to preview the selected pack's applied texture. */
	public static ItemStack previewItem(String category) {
		return switch (category) {
			case "Pickaxe" -> new ItemStack(Items.DIAMOND_PICKAXE);
			case "Sword" -> new ItemStack(Items.DIAMOND_SWORD);
			case "Axe" -> new ItemStack(Items.DIAMOND_AXE);
			case "Totem" -> new ItemStack(Items.TOTEM_OF_UNDYING);
			case "Crystal" -> new ItemStack(Items.END_CRYSTAL);
			case "Golden Apple" -> new ItemStack(Items.GOLDEN_APPLE);
			case "Ender Pearl" -> new ItemStack(Items.ENDER_PEARL);
			case "Obsidian" -> new ItemStack(Items.OBSIDIAN);
			case "Armor" -> new ItemStack(Items.DIAMOND_CHESTPLATE);
			case "Inventory" -> new ItemStack(Items.CHEST);
			case "HUD" -> new ItemStack(Items.SHIELD);
			default -> ItemStack.EMPTY;
		};
	}

	public static Path packsDir() { return FabricLoader.getInstance().getGameDir().resolve("resourcepacks"); }

	/** Names of the packs the modpack ships (config/yoru/bundled_packs.txt); null in dev runs, where every pack is listed. */
	private static java.util.Set<String> bundled() {
		try {
			Path f = FabricLoader.getInstance().getConfigDir().resolve("yoru/bundled_packs.txt");
			if (Files.isRegularFile(f)) return new java.util.HashSet<>(Files.readAllLines(f));
		} catch (IOException ignored) {}
		return null;
	}

	static List<Path> packs() {
		List<Path> out = new ArrayList<>();
		var own = bundled();
		try (Stream<Path> s = Files.list(packsDir())) {
			s.filter(p -> !p.getFileName().toString().equals(MIX))
					.filter(p -> own == null || own.contains(p.getFileName().toString())) // packs you add yourself stay out of PvP Packs/Sky Packs (they still work from Minecraft's pack screen)
					.filter(p -> !p.getFileName().toString().toLowerCase().contains("saturation")) // the Saturation pack has its own module, it is not a sword/totem/sky choice
					.filter(p -> p.toString().endsWith(".zip") || Files.isRegularFile(p.resolve("pack.mcmeta")))
					.sorted().forEach(out::add);
		} catch (IOException ignored) {}
		return out;
	}

	static boolean has(Path pack, String... rels) {
		FileSystem zip = pack.toString().endsWith(".zip") ? null : null;
		try {
			zip = pack.toString().endsWith(".zip") ? FileSystems.newFileSystem(pack) : null;
			Pack0 pk = new Pack0(zip != null ? zip.getPath("/") : pack);
			for (String r : rels) if (pk.find(r) != null) return true;
			return false;
		} catch (Exception e) { return false; }
		finally { if (zip != null) try { zip.close(); } catch (IOException ignored) {} }
	}

	/** First .png found under a folder inside a pack (zip or plain dir) - for a thumbnail when there's no single fixed filename to probe (OptiFine skies). */
	static byte[] firstFileBytes(Path pack, String relDir) {
		FileSystem zip = null;
		try {
			zip = pack.toString().endsWith(".zip") ? FileSystems.newFileSystem(pack) : null;
			Path base = (zip != null ? zip.getPath("/") : pack).resolve(relDir);
			if (!Files.isDirectory(base)) return null;
			try (Stream<Path> s = Files.walk(base)) {
				Path first = s.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".png")).findFirst().orElse(null);
				return first == null ? null : Files.readAllBytes(first);
			}
		} catch (Exception e) { return null; }
		finally { if (zip != null) try { zip.close(); } catch (IOException ignored) {} }
	}

	/** Raw bytes of one asset from a pack (zip or folder), following overlays. Null if the pack doesn't have it. */
	/** Anime totems/swords often have see-through pockets inside the art (between hair and arms) that show up as missing squares in the hand/GUI. Transparent pixels not connected to the image edge are painted with the nearest solid colour. */
	static byte[] fillHoles(byte[] png) {
		try (NativeImage img = NativeImage.read(png)) {
			int w = img.getWidth(), h = img.getHeight(), n = w * h;
			boolean[] outside = new boolean[n];
			int[] q = new int[n]; int qs = 0, qe = 0;
			for (int i = 0; i < n; i++) {
				int x = i % w, y = i / w;
				if ((x == 0 || y == 0 || x == w - 1 || y == h - 1) && (img.getPixel(x, y) >>> 24) < 20) { outside[i] = true; q[qe++] = i; }
			}
			while (qs < qe) {
				int i = q[qs++], x = i % w, y = i / w;
				for (int d = 0; d < 4; d++) {
					int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), ny = y + (d == 2 ? 1 : d == 3 ? -1 : 0);
					if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
					int j = ny * w + nx;
					if (!outside[j] && (img.getPixel(nx, ny) >>> 24) < 20) { outside[j] = true; q[qe++] = j; }
				}
			}
			// nearest-solid-colour flood into each enclosed hole
			int[] col = new int[n]; boolean[] set = new boolean[n]; qs = qe = 0; int holes = 0;
			for (int i = 0; i < n; i++) {
				int px = img.getPixel(i % w, i / w);
				if ((px >>> 24) >= 20) { col[i] = px; set[i] = true; q[qe++] = i; } else if (!outside[i]) holes++;
			}
			if (holes == 0) return png;
			while (qs < qe) {
				int i = q[qs++], x = i % w, y = i / w;
				for (int d = 0; d < 4; d++) {
					int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), ny = y + (d == 2 ? 1 : d == 3 ? -1 : 0);
					if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
					int j = ny * w + nx;
					if (set[j] || outside[j]) continue;
					set[j] = true; col[j] = col[i] | 0xFF000000; q[qe++] = j;
				}
			}
			for (int i = 0; i < n; i++) if (!outside[i] && (img.getPixel(i % w, i / w) >>> 24) < 20 && set[i]) img.setPixel(i % w, i / w, col[i]);
			Path tmp = Files.createTempFile("yoru-fill", ".png");
			try { img.writeToFile(tmp); return Files.readAllBytes(tmp); } finally { Files.deleteIfExists(tmp); }
		} catch (Exception e) { return png; } // anything odd (animated strip, bad PNG): keep the original
	}

	static byte[] readAsset(Path pack, String rel) {
		FileSystem zip = null;
		try {
			zip = pack.toString().endsWith(".zip") ? FileSystems.newFileSystem(pack) : null;
			Pack0 pk = new Pack0(zip != null ? zip.getPath("/") : pack);
			Path p = pk.find(rel);
			return p == null ? null : Files.readAllBytes(p);
		} catch (Exception e) { return null; }
		finally { if (zip != null) try { zip.close(); } catch (IOException ignored) {} }
	}

	private static String[] tieredPaths(String kind) {
		List<String> rels = new ArrayList<>();
		for (String t : TIERS) {
			rels.add("assets/minecraft/items/" + t + "_" + kind + ".json");
			rels.add("assets/minecraft/models/item/" + t + "_" + kind + ".json");
			rels.add("assets/minecraft/textures/item/" + t + "_" + kind + ".png");
		}
		return rels.toArray(String[]::new);
	}

	/** Picker entry name -> {pack file, model}: Blades of Majestica-style packs ship 3D sword models that only show up when an item carries a special name; each becomes a tile that skins every sword tier. */
	static final java.util.Map<String, String[]> VIRTUAL = new java.util.concurrent.ConcurrentHashMap<>();

	/** Named models of a pack's diamond_sword item definition (custom_name -> model). Needs at least 3 so a pack with a stray special sword stays a normal tile. */
	private static List<String> extraSwords(List<Path> all) {
		List<String> names = new ArrayList<>();
		for (Path p : all) {
			if (!p.toString().endsWith(".zip")) continue;
			byte[] def = readAsset(p, "assets/minecraft/items/diamond_sword.json");
			if (def == null) continue;
			List<String[]> found = new ArrayList<>();
			try {
				var cases = ModelThumb.parse(new String(def, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject("model").getAsJsonArray("cases");
				if (cases != null) for (var ce : cases) {
					var c = ce.getAsJsonObject();
					if (!c.has("when") || !c.has("model") || !c.getAsJsonObject("model").has("model")) continue;
					String when = c.get("when").isJsonArray() ? c.getAsJsonArray("when").get(0).getAsString() : c.get("when").getAsString();
					String model = c.getAsJsonObject("model").get("model").getAsString().replace("minecraft:", "");
					if (model.startsWith("item/")) found.add(new String[]{when, model.substring(5)});
				}
			} catch (Exception e) { YoruClient.LOG.info("PvP Packs: sword list of {} unreadable: {}", p.getFileName(), e.toString()); }
			if (found.size() < 3) continue;
			for (String[] f : found) {
				String key = f[0] + ".zip"; // the picker strips ".zip" for the label
				if (VIRTUAL.containsKey(key) || readAsset(p, "assets/minecraft/models/item/" + f[1] + ".json") == null) continue;
				VIRTUAL.put(key, new String[]{p.getFileName().toString(), f[1]});
				names.add(key);
			}
		}
		return names;
	}

	/** One 24x24 thumbnail of a 3D sword model, drawn with ModelThumb. */
	private static int[] modelThumb(String[] virt) { return modelThumb(virt, 24); }

	private static int[] modelThumb(String[] virt, int size) {
		Path pack = packsDir().resolve(virt[0]);
		byte[] json = readAsset(pack, "assets/minecraft/models/item/" + virt[1] + ".json");
		if (json == null) return NO_THUMB;
		int[] px = ModelThumb.render(new String(json, java.nio.charset.StandardCharsets.UTF_8), id -> readAsset(pack, "assets/minecraft/textures/" + id + ".png"), size);
		return px == null ? NO_THUMB : px;
	}

	/** Knives page: every named model of the knife pack(s) (the ones Blades-of-Majestica-style swords are not knives, so only packs with "knives" in the name). */
	public static List<String> knives() {
		return VIRTUAL.entrySet().stream().filter(e -> e.getValue()[0].toLowerCase(java.util.Locale.ROOT).contains("knive")).map(java.util.Map.Entry::getKey).sorted().toList();
	}

	/** The sword pick, which for knives is the knife key ("Vanilla" when none). */
	public String equippedKnife() { return sword.get(); }

	/** Equips a knife (or "Vanilla" to unequip) and switches the module on so it applies. */
	public void equipKnife(String key) {
		for (int i = 0; i < sword.modes.length; i++) if (sword.modes[i].equals(key)) { sword.pick(i); break; }
		if (!isEnabled()) setEnabled(true);
		dev.yoru.client.Config.save();
	}

	private static final java.util.Map<String, TextureResources> KNIFE_TEX = new java.util.HashMap<>();
	private static final java.util.Map<String, int[]> KNIFE_PIX = new java.util.concurrent.ConcurrentHashMap<>();
	private static final java.util.Set<String> KNIFE_STARTED = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** A knife drawn at size x size (nearest-sampled texture); null until the worker thread has rendered it. */
	public static TextureResources knifeTex(String key, int size) {
		String k = size + "|" + key;
		TextureResources t = KNIFE_TEX.get(k);
		if (t != null) return t;
		int[] px = KNIFE_PIX.get(k);
		if (px == null) {
			String[] v = VIRTUAL.get(key);
			if (v != null && KNIFE_STARTED.add(k)) THUMB_POOL.execute(() -> {
				int[] r = NO_THUMB;
				try { r = modelThumb(v, size); } catch (Exception e) { YoruClient.LOG.info("Knife preview {} failed: {}", key, e.toString()); }
				KNIFE_PIX.put(k, r);
			});
			return null;
		}
		if (px.length == 0) return null;
		NativeImage img = new NativeImage(size, size, false);
		for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) img.setPixel(x, y, px[y * size + x]);
		t = TextureResources.from2dImage(() -> "yoru knife", img);
		KNIFE_TEX.put(k, t);
		return t;
	}

	/** Debug (CI): contact sheet of every named-sword thumbnail. */
	public static java.awt.image.BufferedImage swordSheet() {
		var keys = new ArrayList<>(new java.util.TreeSet<>(VIRTUAL.keySet()));
		int cols = 14, rows = Math.max(1, (keys.size() + cols - 1) / cols), z = 5;
		var img = new java.awt.image.BufferedImage(cols * 24 * z, rows * 24 * z, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		for (int i = 0; i < keys.size(); i++) {
			int[] px = modelThumb(VIRTUAL.get(keys.get(i)));
			for (int j = 0; j < px.length; j++) for (int dy = 0; dy < z; dy++) for (int dx = 0; dx < z; dx++) img.setRGB((i % cols) * 24 * z + (j % 24) * z + dx, (i / cols) * 24 * z + (j / 24) * z + dy, px[j] == 0 ? 0xFF303038 : px[j]);
		}
		return img;
	}

	static Path packPath(String pick) {
		var v = VIRTUAL.get(pick);
		return packsDir().resolve(v != null ? v[0] : pick);
	}

	/** Cheap fingerprint of the packs folder (names, sizes, mtimes): the menu and the sky tab rescan only when it changed, instead of reopening every zip each time. */
	static String stamp() {
		StringBuilder b = new StringBuilder();
		try (Stream<Path> s = Files.list(packsDir())) {
			s.filter(p -> !p.getFileName().toString().equals(MIX)).sorted().forEach(p -> { try { b.append(p.getFileName()).append(Files.size(p)).append(Files.getLastModifiedTime(p).toMillis()).append(';'); } catch (IOException ignored) {} });
		} catch (IOException ignored) {}
		return b.toString();
	}
	private String lastStamp;

	/** Lists only the packs that actually contain the given item, per picker, so irrelevant packs (sky, GUI, armor-only) don't show up as noise. */
	public void refresh() {
		String st = stamp();
		if (st.equals(lastStamp)) return;
		lastStamp = st;
		capable.clear();
		List<Path> all = packs();
		set(pickaxe, all, tieredPaths("pickaxe"));
		set(sword, all, tieredPaths("sword"));
		var more = extraSwords(all);
		if (!more.isEmpty()) { List<String> m = new ArrayList<>(List.of(sword.modes)); m.addAll(more); sword.setModes(m.toArray(String[]::new)); }
		set(axe, all, tieredPaths("axe"));
		set(totem, all, FIXED.get("Totem"));
		set(crystal, all, FIXED.get("Crystal"));
		set(goldenApple, all, FIXED.get("Golden Apple"));
		set(enderPearl, all, FIXED.get("Ender Pearl"));
		set(obsidian, all, FIXED.get("Obsidian"));
		set(armor, all, FIXED.get("Armor"));
		set(inventory, all, FIXED.get("Inventory"));
		set(hud, all, FIXED.get("HUD"));
	}

	static void set(Setting.Mode m, List<Path> all, String[] probe) {
		List<String> names = new ArrayList<>(List.of("Vanilla"));
		for (Path p : all) if (has(p, probe)) names.add(p.getFileName().toString());
		m.setModes(names.toArray(String[]::new));
	}

	/** Bound to a (rebindable, see Options > Controls > Hoshi Client) keybind - cycles to the next totem skin, "Dxmy's Totems"-style. */
	public void cycleTotem() {
		if (totem.modes.length == 0) return;
		totem.index = (totem.index + 1) % totem.modes.length;
	}

	@Override
	public void onTick() {
		if (scan++ == 0) refresh(); // once at start; the menu rescans when opened (rescanning + reopening every pack zip on a timer caused periodic stutter)
		// while the atlas is being re-stitched (during a reload, right after joining) patchItems() reports "not in place", which flipped `want` and triggered another rebuild + reload, forever
		if (SpritePatch.atlasToken() == null) return;
		// plain-texture item packs swap in place with no reload; those pickers then count as Vanilla for the mix
		String pk = fast("Pickaxe", pickaxe.get()), sw = fast("Sword", sword.get()), ax = fast("Axe", axe.get()), tt = fast("Totem", totem.get()), cr = fast("Crystal", crystal.get()), ga = fast("Golden Apple", goldenApple.get()), ep = fast("Ender Pearl", enderPearl.get());
		String want = String.join("|", pk, sw, ax, tt, cr, ga,
				ep, fast("Obsidian", obsidian.get()), fast("Armor", armor.get()), inventory.get(), hud.get(), skyWant)
				+ "|" + skyIntensity + "|" + skyTintHue + "|" + skyTintStrength; // not pack names - ignored past KINDS.length, just here so a change rebuilds
		// debounce: dragging Intensity/Tint changes `want` every tick, and each change rebuilds the zip and reloads all resources (froze the game)
		if (!want.equals(pending)) { pending = want; settle = 0; }
		else if (settle < SETTLE_TICKS) settle++;
		if (settle >= SETTLE_TICKS && !building && !want.equals(applied)) { applied = want; apply(want); }
	}

	/** Item textures that can be swapped in place per picker, by sprite name (a pack that also ships a model/items file for one needs the real reload). */
	private static String[] spriteNames(String kind) {
		return switch (kind) {
			case "Pickaxe" -> java.util.Arrays.stream(TIERS).map(t -> t + "_pickaxe").toArray(String[]::new);
			case "Sword" -> java.util.Arrays.stream(TIERS).map(t -> t + "_sword").toArray(String[]::new);
			case "Axe" -> java.util.Arrays.stream(TIERS).map(t -> t + "_axe").toArray(String[]::new);
			case "Totem" -> new String[]{"totem_of_undying"};
			case "Golden Apple" -> new String[]{"golden_apple", "enchanted_golden_apple"};
			default -> new String[]{"ender_pearl"};
		};
	}

	private final java.util.Map<String, Boolean> capable = new java.util.HashMap<>();

	/**
	 * Whether a pick can be swapped in place is decided once per (kind, pack) and remembered. Before, every tick asked "did the patch work right now?",
	 * and during/after a reload it briefly said no, so the mix string flipped and rebuilt + reloaded again (the endless login reload and the glitching sword).
	 */
	private String fast(String kind, String pack) {
		if (pack.equals("Vanilla")) { patchItems(kind, pack); return "Vanilla"; }
		boolean ok = capable.computeIfAbsent(kind + "|" + pack, k -> sameSize(kind, pack));
		if (ok) patchItems(kind, pack); // re-applies after a reload; a failure here never changes the mix
		return ok ? "Vanilla" : pack;
	}

	/** PNG width/height from the header, 0 if it isn't a PNG. */
	private static long dims(byte[] b) {
		if (b == null || b.length < 24 || b[1] != 'P') return 0;
		return ((long) (((b[16] & 255) << 24) | ((b[17] & 255) << 16) | ((b[18] & 255) << 8) | (b[19] & 255)) << 32) | (((b[20] & 255) << 24) | ((b[21] & 255) << 16) | ((b[22] & 255) << 8) | (b[23] & 255));
	}

	/**
	 * Decided from the files only, never from the atlas as it is right now: a 32 px anime sword "fits" while the mix pack that carries it is
	 * loaded and not after it is removed, which made the swap flip between in-place and mix on every menu open and ended on vanilla.
	 */
	private boolean sameSize(String kind, String pack) {
		if (kind.equals("Crystal")) {
			long v = dims(readVanilla("assets/minecraft/textures/entity/end_crystal/end_crystal.png"));
			return v != 0 && v == dims(readAsset(packsDir().resolve(pack), "assets/minecraft/textures/entity/end_crystal/end_crystal.png"));
		}
		if (kind.equals("Obsidian")) {
			Path dir = packsDir().resolve(pack);
			long v = dims(readVanilla("assets/minecraft/textures/block/obsidian.png"));
			return v != 0 && readAsset(dir, "assets/minecraft/blockstates/obsidian.json") == null && readAsset(dir, "assets/minecraft/models/block/obsidian.json") == null
					&& v == dims(readAsset(dir, "assets/minecraft/textures/block/obsidian.png"));
		}
		if (kind.equals("Armor")) {
			var files = armorFiles(pack);
			if (files.isEmpty()) return false;
			for (var e : files.entrySet()) { long v = dims(readVanilla("assets/minecraft/" + e.getKey())); if (v == 0 || v != dims(e.getValue())) return false; }
			return true;
		}
		var tex = itemTextures(kind, pack);
		if (tex.isEmpty()) return false;
		for (var b : tex.values()) if (b != null && dims(b) != ((16L << 32) | 16)) return false;
		return true;
	}

	/** The end crystal is one standalone entity texture: overwritten on the GPU when the pack's copy has the same size, otherwise the normal rebuild + reload. */
	private boolean patchCrystal(String pack) {
		final String path = "textures/entity/end_crystal/end_crystal.png";
		Object token = SpritePatch.entityToken(path);
		if (token == null) return false;
		Live st = live.computeIfAbsent("Crystal", k -> new Live());
		if (pack.equals("Vanilla") && st.pack == null) return true;
		if (!pack.equals(st.pack == null ? "Vanilla" : st.pack) || token != st.token) {
			byte[] b = pack.equals("Vanilla") ? readTop("assets/minecraft/" + path) : readAsset(packsDir().resolve(pack), "assets/minecraft/" + path);
			if (b == null || !SpritePatch.entity(path, b)) return false;
			YoruClient.LOG.info("PvP Packs: Crystal '{}' swapped in place (no reload)", pack);
			st.pack = pack.equals("Vanilla") ? null : pack;
			st.token = token;
		}
		return true;
	}

	private static final String[] ARMOR_MATS = {"diamond", "netherite", "iron", "gold", "chainmail", "leather", "copper"};

	/** Armor textures the pack carries, keyed by path under assets/minecraft; a missing material borrows the first one the pack has (same rule as the mix build's fillArmor). */
	private java.util.Map<String, byte[]> armorFiles(String pack) {
		var out = new java.util.LinkedHashMap<String, byte[]>();
		Path dir = packsDir().resolve(pack);
		for (String layer : new String[]{"humanoid", "humanoid_leggings"}) {
			byte[] base = null;
			for (String m : ARMOR_MATS) if ((base = readAsset(dir, "assets/minecraft/textures/entity/equipment/" + layer + "/" + m + ".png")) != null) break;
			if (base == null) continue;
			for (String m : ARMOR_MATS) {
				byte[] b = readAsset(dir, "assets/minecraft/textures/entity/equipment/" + layer + "/" + m + ".png");
				out.put("textures/entity/equipment/" + layer + "/" + m + ".png", b != null ? b : base);
			}
		}
		return out;
	}

	/** Armor is a set of standalone entity textures: overwritten on the GPU when every one keeps its size, so no reload. */
	private boolean patchArmor(String pack) {
		var files = pack.equals("Vanilla") ? null : armorFiles(pack);
		Live st = live.computeIfAbsent("Armor", k -> new Live());
		if (pack.equals("Vanilla") && st.pack == null) return true;
		Object token = SpritePatch.entityToken("textures/entity/equipment/humanoid/diamond.png");
		if (token == null) return false;
		if (!pack.equals(st.pack == null ? "Vanilla" : st.pack) || token != st.token) {
			if (files == null) { files = new java.util.LinkedHashMap<>(); for (var k : armorFiles(st.pack).keySet()) files.put(k, readTop("assets/minecraft/" + k)); }
			for (var e : files.entrySet()) if (e.getValue() == null || !SpritePatch.entity(e.getKey(), e.getValue())) return false;
			YoruClient.LOG.info("PvP Packs: Armor '{}' swapped in place ({} textures, no reload)", pack, files.size());
			st.pack = pack.equals("Vanilla") ? null : pack;
			st.token = token;
		}
		return true;
	}

	/** Obsidian's block texture is one sprite on the block atlas: same in-place swap as the item sprites. */
	private boolean patchObsidian(String pack) {
		final String path = "assets/minecraft/textures/block/obsidian.png";
		Object token = SpritePatch.blockToken();
		if (token == null) return false;
		Live st = live.computeIfAbsent("Obsidian", k -> new Live());
		if (pack.equals("Vanilla") && st.pack == null) return true;
		if (!pack.equals(st.pack == null ? "Vanilla" : st.pack) || token != st.token) {
			byte[] b = pack.equals("Vanilla") ? readTop(path) : readAsset(packsDir().resolve(pack), path);
			if (b == null || !SpritePatch.block("block/obsidian", b)) return false;
			YoruClient.LOG.info("PvP Packs: Obsidian '{}' swapped in place (no reload)", pack);
			st.pack = pack.equals("Vanilla") ? null : pack;
			st.token = token;
		}
		return true;
	}

	private static final class Live { String pack; Object token; }
	private final java.util.Map<String, Live> live = new java.util.HashMap<>();
	private final java.util.Map<String, java.util.Map<String, byte[]>> texCache = new java.util.HashMap<>();

	private java.util.Map<String, byte[]> itemTextures(String kind, String pack) {
		return texCache.computeIfAbsent(kind + "|" + pack, k -> {
			var out = new java.util.LinkedHashMap<String, byte[]>();
			for (String n : spriteNames(kind)) {
				if (pack.equals("Vanilla")) { out.put(n, readTop("assets/minecraft/textures/item/" + n + ".png")); continue; }
				if (VIRTUAL.containsKey(pack)) return java.util.Collections.emptyMap(); // 3D models: always through the mix pack
				Path dir = packsDir().resolve(pack);
				if (readAsset(dir, "assets/minecraft/items/" + n + ".json") != null || readAsset(dir, "assets/minecraft/models/item/" + n + ".json") != null) return java.util.Collections.emptyMap();
				byte[] b = readAsset(dir, "assets/minecraft/textures/item/" + n + ".png");
				if (b != null) out.put(n, fillHoles(b));
			}
			return out;
		});
	}

	/** True when this picker's choice is handled in place (no reload needed). Re-applies after any reload that re-stitched the atlas. */
	private boolean patchItems(String kind, String pack) {
		if (kind.equals("Crystal")) return patchCrystal(pack);
		if (kind.equals("Armor")) return patchArmor(pack);
		if (kind.equals("Obsidian")) return patchObsidian(pack);
		var tex = itemTextures(kind, pack);
		if (tex.isEmpty()) return false;
		Object token = SpritePatch.atlasToken();
		if (token == null) return false;
		Live st = live.computeIfAbsent(kind, k -> new Live());
		if (pack.equals("Vanilla") && st.pack == null) return true; // nothing was changed, nothing to restore
		if (!pack.equals(st.pack == null ? "Vanilla" : st.pack) || token != st.token) {
			for (var e : tex.entrySet()) if (e.getValue() != null && !SpritePatch.fits("item/" + e.getKey(), e.getValue())) return false; // HD / animated / unknown sprite: needs the real reload
			int done = 0;
			for (var e : tex.entrySet()) if (e.getValue() != null && SpritePatch.item("item/" + e.getKey(), e.getValue())) done++;
			YoruClient.LOG.info("PvP Packs: {} '{}' swapped in place ({} textures, no reload)", kind, pack, done);
			st.pack = pack.equals("Vanilla") ? null : pack;
			st.token = token;
		}
		return true;
	}

	private static final int SETTLE_TICKS = 3;
	private String pending;
	private int settle;

	@Override
	public void onDisable() {
		texCache.clear();
		for (var e : new java.util.ArrayList<>(live.entrySet())) if (e.getValue().pack != null) patchItems(e.getKey(), "Vanilla"); // put the in-place swaps back
		applied = null;
		apply("Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla");
	}

	private void apply(String want) {
		Path dir = packsDir().resolve(MIX);
		boolean any = !java.util.Arrays.stream(want.split("\\|", -1)).limit(KINDS.length).allMatch("Vanilla"::equals);
		String built = read(dir.resolve("yoru.txt"));
		boolean changed = false;
		if (any && !want.equals(built)) {
			// building copies files out of the zips and bakes the sky tint into huge images: that froze the game for seconds when done on the render thread
			building = true;
			Path stage = FabricLoader.getInstance().getGameDir().resolve("yoru_mix_build"); // outside resourcepacks: the live mix is never half-written while the game has it loaded
			Thread t = new Thread(() -> {
				boolean ok = true;
				try { build(stage, want); } catch (Exception e) { ok = false; YoruClient.LOG.warn("PvP Packs: could not build the mix", e); }
				boolean good = ok;
				mc.execute(() -> { building = false; if (good && swap(stage, dir)) finish(any, true); });
			}, "yoru-pack-build");
			t.setDaemon(true);
			t.start();
			return;
		}
		finish(any, changed);
	}

	private volatile boolean building;

	private static void deleteTree(Path dir) throws IOException {
		if (Files.exists(dir)) try (Stream<Path> s = Files.walk(dir)) { s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); }
	}

	/** Replaces the live mix with the finished build in one step on the main thread, right before the reload. False (old mix kept) if the files are locked. */
	private static boolean swap(Path stage, Path live) {
		Path old = stage.resolveSibling("yoru_mix_old");
		try {
			deleteTree(old);
			if (Files.exists(live)) Files.move(live, old); // a rename: if it fails the old mix is still intact
			Files.move(stage, live);
			deleteTree(old);
			return true;
		} catch (IOException | RuntimeException e) {
			YoruClient.LOG.warn("PvP Packs: could not swap in the new mix", e);
			try { if (!Files.exists(live) && Files.exists(old)) Files.move(old, live); } catch (IOException ignored) {}
			return false;
		}
	}

	private void finish(boolean any, boolean changed) {
		List<String> rp = mc.options.resourcePacks;
		String id = "file/" + MIX;
		int at = rp.indexOf(id);
		if (any && (at < 0 || at != rp.size() - 1)) { rp.remove(id); rp.add(id); changed = true; } // last = on top of every other pack
		if (!any && at >= 0) { rp.remove(id); changed = true; }
		if (!changed) return;
		// deferred to the next tick: doing the reload synchronously mid-click races the current frame's rendering and can crash the game outright.
		mc.execute(() -> {
			PackRepository repo = mc.getResourcePackRepository();
			repo.reload();
			Pack p = repo.getPack(id);
			if (any && p != null && !p.getCompatibility().isCompatible() && !mc.options.incompatibleResourcePacks.contains(id)) mc.options.incompatibleResourcePacks.add(id);
			YoruClient.LOG.info("PvP Packs: finish any={} found={} compatible={} selected-before={}", any, p != null, p != null && p.getCompatibility().isCompatible(), mc.options.resourcePacks);
			mc.options.loadSelectedResourcePacks(repo);
			YoruClient.LOG.info("PvP Packs: selected-after={} available={}", mc.options.resourcePacks, repo.getAvailableIds());
			mc.options.save();
			mc.reloadResourcePacks();
		});
	}

	private void build(Path dir, String want) throws IOException {
		if (Files.exists(dir)) try (Stream<Path> s = Files.walk(dir)) { s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); }
		Files.createDirectories(dir);
		String[] pick = want.split("\\|", -1);
		String[] kinds = KINDS;
		JsonObject meta = null;
		int copied = 0;
		for (int k = 0; k < kinds.length; k++) {
			if (pick[k].equals("Vanilla")) continue;
			Path src = packPath(pick[k]);
			var virt = VIRTUAL.get(pick[k]);
			FileSystem zip = src.toString().endsWith(".zip") ? FileSystems.newFileSystem(src) : null;
			try {
				Pack0 pk = new Pack0(zip != null ? zip.getPath("/") : src);
				if (meta == null) meta = pk.meta();
				if (virt != null) {
					// the model and its textures go in once; every sword tier's item definition points at it (no custom name needed)
					String mrel = "assets/minecraft/models/item/" + virt[1] + ".json";
					Path mp = pk.find(mrel);
					if (mp != null) {
						copied += pk.copyTree(mrel, dir);
						for (var te : ModelThumb.parse(Files.readString(mp)).getAsJsonObject("textures").entrySet()) {
							String tid = te.getValue().getAsString().replace("minecraft:", "");
							if (tid.startsWith("#")) continue;
							copied += pk.copyTree("assets/minecraft/textures/" + tid + ".png", dir);
							copied += pk.copyTree("assets/minecraft/textures/" + tid + ".png.mcmeta", dir);
						}
						for (String t : TIERS) {
							Path o = dir.resolve("assets/minecraft/items/" + t + "_sword.json");
							Files.createDirectories(o.getParent());
							Files.writeString(o, "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"minecraft:item/" + virt[1] + "\"}}");
							copied++;
						}
					}
				} else if (kinds[k].equals("pickaxe") || kinds[k].equals("sword") || kinds[k].equals("axe")) {
					for (String t : TIERS) {
						copied += pk.copyTree("assets/minecraft/items/" + t + "_" + kinds[k] + ".json", dir);
						copied += pk.copyTree("assets/minecraft/models/item/" + t + "_" + kinds[k] + ".json", dir);
						copied += pk.copyTree("assets/minecraft/textures/item/" + t + "_" + kinds[k] + ".png", dir);
					}
				} else {
					for (String rel : FIXED.get(kinds[k])) copied += pk.copyTree(rel, dir);
					if (kinds[k].equals("Sky")) {
						copied += pk.copyDir(OPTIFINE_SKY_DIR, dir);
			shrinkSky(dir);
			tintSky(dir);
					}
				}
				pk.copyRaw("pack.png", dir);
			} finally { if (zip != null) zip.close(); }
		}
		fillArmor(dir);
		if (meta == null) meta = new JsonObject();
		JsonObject pack = meta.has("pack") ? meta.getAsJsonObject("pack") : new JsonObject();
		pack.addProperty("description", "Yoru PvP mix: " + want.replace("|", " + "));
		// the source pack's own format (e.g. 18/34) made 26.4 reject the mix ("requires a supported_formats field"), so packs from older versions never applied
		pack.addProperty("pack_format", 64);
		// same wide range as the bundled packs (make_mrpack.py): compatible with the running game, so the pack screen has no reason to rewrite the selection and reload on close
		var lo = new com.google.gson.JsonArray(); lo.add(30); lo.add(0);
		var hi = new com.google.gson.JsonArray(); hi.add(999); hi.add(0);
		pack.add("min_format", lo); pack.add("max_format", hi);
		JsonObject sf = new JsonObject(); sf.addProperty("min_inclusive", 30); sf.addProperty("max_inclusive", 999);
		pack.add("supported_formats", sf);
		meta = new JsonObject();
		meta.add("pack", pack); // overlays dropped: their files were already merged into the base folders
		Files.writeString(dir.resolve("pack.mcmeta"), meta.toString());
		Files.writeString(dir.resolve("yoru.txt"), want);
		YoruClient.LOG.info("PvP Packs: built {} with {} files", want, copied);
	}

	/** Most anime packs retexture only diamond (or diamond + netherite), so wearing iron/gold/netherite showed no change at all. Materials the pack skips borrow its first available one. */
	private static void fillArmor(Path dir) {
		String[] mats = {"diamond", "netherite", "iron", "gold", "chainmail", "leather", "copper"};
		for (String layer : new String[]{"humanoid", "humanoid_leggings"}) {
			Path d = dir.resolve("assets/minecraft/textures/entity/equipment/" + layer);
			Path src = null;
			for (String m : mats) if (Files.isRegularFile(d.resolve(m + ".png"))) { src = d.resolve(m + ".png"); break; }
			if (src == null) continue;
			for (String m : mats) try { if (!Files.exists(d.resolve(m + ".png"))) Files.copy(src, d.resolve(m + ".png")); } catch (IOException ignored) {}
		}
	}

	/** Sky images of 9600x6400 and more cost hundreds of MB of RAM and seconds per reload; past 4096 px wide they are box-averaged down (the sky is blurry far away anyway). */
	private static void shrinkSky(Path dir) {
		Path ofDir = dir.resolve(OPTIFINE_SKY_DIR);
		if (!Files.isDirectory(ofDir)) return;
		List<Path> files = new ArrayList<>();
		try (Stream<Path> s = Files.walk(ofDir)) { s.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".png")).forEach(files::add); } catch (IOException ignored) {}
		for (Path f : files) try (NativeImage img = NativeImage.read(Files.readAllBytes(f))) {
			int k = (img.getWidth() + 4095) / 4096;
			if (k < 2) continue;
			int nw = img.getWidth() / k, nh = img.getHeight() / k;
			try (NativeImage out = new NativeImage(nw, nh, false)) {
				for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) {
					long a = 0, r = 0, g = 0, b = 0;
					for (int dy = 0; dy < k; dy++) for (int dx = 0; dx < k; dx++) {
						int c = img.getPixel(x * k + dx, y * k + dy);
						a += c >>> 24; r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255;
					}
					int n = k * k;
					out.setPixel(x, y, (int) ((a / n) << 24 | (r / n) << 16 | (g / n) << 8 | (b / n)));
				}
				out.writeToFile(f);
			}
		} catch (Exception ignored) {} // a sky that can't be shrunk is just left at full size
	}

	/** Applies Sky Packs' intensity/tint to every sky image just copied into the mix (vanilla sun/moon/clouds/end_sky + any OptiFine starfield pngs). Skipped entirely when both are at their defaults. */
	private static void tintSky(Path dir) {
		if (skyIntensity == 1.0 && skyTintStrength <= 0) return;
		List<Path> files = new ArrayList<>();
		for (String rel : FIXED.get("Sky")) files.add(dir.resolve(rel));
		Path ofDir = dir.resolve(OPTIFINE_SKY_DIR);
		if (Files.isDirectory(ofDir)) {
			try (Stream<Path> s = Files.walk(ofDir)) {
				s.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".png")).forEach(files::add);
			} catch (IOException ignored) {}
		}
		for (Path f : files) {
			if (!Files.exists(f)) continue;
			try (NativeImage img = NativeImage.read(Files.readAllBytes(f))) {
				for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
					int argb = img.getPixel(x, y);
					int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, gg = (argb >>> 8) & 0xFF, b = argb & 0xFF;
					float[] hsb = java.awt.Color.RGBtoHSB(r, gg, b, null);
					float bri = Math.max(0, Math.min(1, hsb[2] * (float) skyIntensity));
					float hue = skyTintStrength > 0 ? (float) skyTintHue : hsb[0];
					float sat = skyTintStrength > 0 ? Math.max(hsb[1], (float) skyTintStrength) : hsb[1];
					int rgb = java.awt.Color.HSBtoRGB(hue, sat, bri) & 0xFFFFFF;
					img.setPixel(x, y, (a << 24) | rgb);
				}
				img.writeToFile(f);
			} catch (Exception ignored) {}
		}
	}

	private static String read(Path p) {
		try { return Files.readString(p); } catch (IOException e) { return null; }
	}

	/** One source pack, with its overlay folders checked before the base folders (newest version first). */
	private static final class Pack0 {
		final Path root;
		final List<String> overlays = new ArrayList<>();
		final Set<String> done = new HashSet<>();

		Pack0(Path root) {
			this.root = root;
			JsonObject m = meta();
			if (m != null && m.has("overlays")) for (JsonElement e : m.getAsJsonObject("overlays").getAsJsonArray("entries"))
				overlays.add(0, e.getAsJsonObject().get("directory").getAsString());
		}

		JsonObject meta() {
			try { return JsonParser.parseString(Files.readString(root.resolve("pack.mcmeta"))).getAsJsonObject(); } catch (Exception e) { return null; }
		}

		Path find(String rel) {
			for (String o : overlays) { Path p = root.resolve(o).resolve(rel); if (Files.isRegularFile(p)) return p; }
			Path p = root.resolve(rel);
			return Files.isRegularFile(p) ? p : null;
		}

		void copyRaw(String rel, Path out) throws IOException {
			Path p = find(rel);
			if (p == null) return;
			Path o = out.resolve(rel);
			Files.createDirectories(o.getParent());
			if (rel.contains("textures/item/") && rel.endsWith(".png")) Files.write(o, fillHoles(Files.readAllBytes(p)));
			else Files.copy(p, o, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		}

		/** Copies every file under a folder (overlays first, then base) - for OptiFine sky configs, which reference their own images by relative path instead of JSON. */
		int copyDir(String relDir, Path out) throws IOException {
			int n = 0;
			List<Path> bases = new ArrayList<>();
			for (String o : overlays) bases.add(root.resolve(o).resolve(relDir));
			bases.add(root.resolve(relDir));
			for (Path base : bases) {
				if (!Files.isDirectory(base)) continue;
				try (Stream<Path> s = Files.walk(base)) {
					for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile)::iterator) {
						String rel = relDir + "/" + base.relativize(p).toString().replace('\\', '/');
						if (!done.add(rel)) continue;
						Path o2 = out.resolve(rel);
						Files.createDirectories(o2.getParent());
						Files.copy(p, o2, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
						n++;
					}
				}
			}
			return n;
		}

		/** Copies a file and everything its JSON points to (models, textures, animations). Returns files copied. */
		int copyTree(String start, Path out) throws IOException {
			int n = 0;
			ArrayDeque<String> todo = new ArrayDeque<>(List.of(start));
			while (!todo.isEmpty()) {
				String rel = todo.pop();
				if (!done.add(rel)) continue;
				Path p = find(rel);
				if (p == null) continue;
				copyRaw(rel, out); n++;
				if (rel.endsWith(".png")) { todo.push(rel + ".mcmeta"); continue; }
				if (!rel.endsWith(".json")) continue;
				try {
					List<String> refs = new ArrayList<>();
					strings(JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)), refs);
					for (String s : refs) {
						if (s.isEmpty() || s.startsWith("#") || s.contains(" ")) continue;
						int c = s.indexOf(':');
						String ns = c < 0 ? "minecraft" : s.substring(0, c), path = c < 0 ? s : s.substring(c + 1);
						todo.push("assets/" + ns + "/models/" + path + ".json");
						todo.push("assets/" + ns + "/textures/" + path + ".png");
						todo.push("assets/" + ns + "/items/" + path + ".json");
					}
				} catch (Exception ignored) {} // not JSON we understand: the file itself is still copied
			}
			return n;
		}

		private static void strings(JsonElement e, List<String> out) {
			if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) out.add(e.getAsString());
			else if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> strings(x, out));
			else if (e.isJsonObject()) e.getAsJsonObject().entrySet().forEach(x -> strings(x.getValue(), out));
		}
	}
}
