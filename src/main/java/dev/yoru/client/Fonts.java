package dev.yoru.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * Client fonts. Built-in families ship as assets/yoru/font/f_<id>_<role>.json (switching is instant, no reload);
 * fonts the player adds (.ttf/.otf dropped onto the menu) are copied to config/yoru/fonts and published through a
 * small "yoru_fonts" resource pack, which needs one reload.
 */
public final class Fonts {
	public record Entry(String id, String label) {}

	public static final List<Entry> BUILTIN = List.of(
			new Entry("outfit", "Outfit"), new Entry("poppins", "Poppins"), new Entry("kanit", "Kanit"), new Entry("prompt", "Prompt"),
			new Entry("sarabun", "Sarabun"), new Entry("mitr", "Mitr"), new Entry("lilita", "Lilita One"),
			new Entry("righteous", "Righteous"), new Entry("pacifico", "Pacifico"));
	private static final String[] ROLES = {"ui", "bold", "big", "title"};
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yoru/fonts.json");
	private static final Path USER_DIR = FabricLoader.getInstance().getConfigDir().resolve("yoru/fonts");
	private static final String PACK = "yoru_fonts";

	public static String menu = "outfit", title = "lilita";
	public static Style UI = style("outfit", "ui"), BOLD = style("outfit", "bold"), BIG = style("outfit", "big"), TITLE = style("lilita", "title");
	private static final List<Entry> user = new ArrayList<>();

	private Fonts() {}

	public static void init() {
		try {
			if (Files.exists(FILE)) {
				JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
				if (o.has("menu")) menu = o.get("menu").getAsString();
				if (o.has("title")) title = o.get("title").getAsString();
			}
		} catch (Exception e) { YoruClient.LOG.warn("Fonts: bad fonts.json", e); }
		scan();
		if (!exists(menu)) menu = "outfit";
		if (!exists(title)) title = "lilita";
		refresh();
	}

	public static List<Entry> all() {
		List<Entry> l = new ArrayList<>(BUILTIN);
		l.addAll(user);
		return l;
	}

	private static boolean exists(String id) { return all().stream().anyMatch(e -> e.id.equals(id)); }

	public static Style style(String id, String role) {
		return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(YoruClient.ID, "f_" + id + "_" + role)));
	}

	private static void refresh() {
		UI = style(menu, "ui"); BOLD = style(menu, "bold"); BIG = style(menu, "big"); TITLE = style(title, "title");
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			JsonObject o = new JsonObject();
			o.addProperty("menu", menu); o.addProperty("title", title);
			Files.writeString(FILE, o.toString());
		} catch (IOException e) { YoruClient.LOG.warn("Fonts: could not save", e); }
	}

	public static void select(boolean forMenu, String id) {
		if (!exists(id)) return;
		if (forMenu) menu = id; else title = id;
		refresh(); save();
	}

	private static String slug(String name) { return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", ""); }

	private static String stem(Path p) { return p.getFileName().toString().replaceFirst("\\.[^.]+$", ""); }

	private static String ext(Path p) { String n = p.getFileName().toString().toLowerCase(Locale.ROOT); return n.endsWith(".ttf") ? ".ttf" : n.endsWith(".otf") ? ".otf" : null; }

	private static void scan() {
		user.clear();
		if (!Files.isDirectory(USER_DIR)) return;
		try (Stream<Path> s = Files.list(USER_DIR)) {
			s.filter(p -> ext(p) != null).sorted().forEach(p -> {
				String sl = slug(stem(p));
				if (!sl.isEmpty()) user.add(new Entry("u_" + sl, stem(p)));
			});
		} catch (IOException e) { YoruClient.LOG.warn("Fonts: scan failed", e); }
	}

	/** Dropped files: copy the fonts in, rebuild the pack, reload once. Returns how many were added. */
	public static int add(List<Path> files) {
		int n = 0;
		try {
			Files.createDirectories(USER_DIR);
			for (Path p : files) {
				String e = ext(p);
				String sl = slug(stem(p));
				if (e == null || sl.isEmpty() || !Files.isRegularFile(p)) continue;
				Files.copy(p, USER_DIR.resolve(sl + e), StandardCopyOption.REPLACE_EXISTING);
				n++;
			}
		} catch (IOException e) { YoruClient.LOG.warn("Fonts: could not copy", e); }
		if (n > 0) { scan(); rebuildPack(); }
		return n;
	}

	public static Path folder() { return USER_DIR; }

	private static void rebuildPack() {
		Minecraft mc = Minecraft.getInstance();
		Path dir = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(PACK);
		try {
			if (Files.exists(dir)) try (Stream<Path> s = Files.walk(dir)) { s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); }
			Path fd = dir.resolve("assets/yoru/font");
			Files.createDirectories(fd);
			try (Stream<Path> s = Files.list(USER_DIR)) {
				for (Path src : (Iterable<Path>) s.filter(p -> ext(p) != null)::iterator) {
					String id = "u_" + slug(stem(src));
					String file = id + ".ttf"; // freetype reads the data, so an .otf copied under .ttf still loads
					Files.copy(src, fd.resolve(file), StandardCopyOption.REPLACE_EXISTING);
					for (String role : ROLES) {
						double size = role.equals("big") ? 15 : role.equals("title") ? 11 : role.equals("bold") ? 8.5 : 8;
						double shift = role.equals("title") ? 1 : role.equals("big") ? 0 : 0.5;
						Files.writeString(fd.resolve("f_" + id + "_" + role + ".json"), "{\"providers\":[{\"type\":\"ttf\",\"file\":\"yoru:" + file + "\",\"size\":" + size
								+ ",\"oversample\":6.0,\"shift\":[0," + shift + "]},{\"type\":\"reference\",\"id\":\"minecraft:default\"}]}");
					}
				}
			}
			Files.writeString(dir.resolve("pack.mcmeta"), "{\"pack\":{\"description\":\"Yoru fonts\",\"pack_format\":64,\"supported_formats\":{\"min_inclusive\":30,\"max_inclusive\":999}}}");
		} catch (IOException e) { YoruClient.LOG.warn("Fonts: could not build the font pack", e); return; }
		String id = "file/" + PACK;
		List<String> rp = mc.options.resourcePacks;
		if (!rp.contains(id)) rp.add(id);
		mc.execute(() -> {
			PackRepository repo = mc.getResourcePackRepository();
			repo.reload();
			Pack p = repo.getPack(id);
			if (p != null && !p.getCompatibility().isCompatible() && !mc.options.incompatibleResourcePacks.contains(id)) mc.options.incompatibleResourcePacks.add(id);
			mc.options.loadSelectedResourcePacks(repo);
			mc.options.save();
			mc.reloadResourcePacks();
		});
	}
}
