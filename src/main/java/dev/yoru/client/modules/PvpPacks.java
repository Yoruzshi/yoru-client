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
import java.awt.FileDialog;
import java.awt.Frame;
import java.io.File;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Your own "mini vault": pick which bundled texture pack provides your sword, pickaxe, totem and crystal
 * independently of each other, and they're merged into a generated pack ("yoru_pvp_mix") that sits on top of
 * your other packs. Models and textures the item files point to are followed, so 3D packs come along whole.
 * Each picker only lists packs that actually contain that item (an anime-sky or GUI pack won't show up as a
 * sword choice just because it happens to sit in the resourcepacks folder).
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
		FIXED.put("Armor", new String[]{"assets/minecraft/textures/models/armor/leather_layer_1.png", "assets/minecraft/textures/models/armor/iron_layer_1.png", "assets/minecraft/textures/models/armor/diamond_layer_1.png", "assets/minecraft/textures/models/armor/netherite_layer_1.png", "assets/minecraft/textures/models/armor/gold_layer_1.png"});
		FIXED.put("Inventory", new String[]{"assets/minecraft/textures/gui/sprites/container/inventory.png", "assets/minecraft/textures/gui/container/inventory.png", "assets/minecraft/textures/gui/sprites/container/slot.png"});
		FIXED.put("HUD", new String[]{"assets/minecraft/textures/gui/sprites/hud/hotbar.png", "assets/minecraft/textures/gui/sprites/hud/hotbar_selection.png", "assets/minecraft/textures/gui/sprites/hud/crosshair.png", "assets/minecraft/textures/gui/sprites/hud/heart/full.png", "assets/minecraft/textures/gui/sprites/hud/food/full.png"});
		FIXED.put("Sky", new String[]{"assets/minecraft/textures/environment/sun.png", "assets/minecraft/textures/environment/moon_phases.png",
				"assets/minecraft/textures/environment/clouds.png", "assets/minecraft/textures/environment/end_sky.png"});
	}
	/** Set by the separate Sky module (Category.SKY), merged into the same overlay pack as everything else here. */
	private static volatile String skyWant = "Vanilla";
	public static void setSky(String name) { skyWant = name; }
	public static final String[] SKY_PROBE = FIXED.get("Sky");
	private final Setting.Mode sword = add(new Setting.Mode("Sword", 0, "Vanilla"));
	private final Setting.Mode pickaxe = add(new Setting.Mode("Pickaxe", 0, "Vanilla"));
	private final Setting.Mode totem = add(new Setting.Mode("Totem", 0, "Vanilla"));
	private final Setting.Mode crystal = add(new Setting.Mode("Crystal", 0, "Vanilla"));
	private final Setting.Mode goldenApple = add(new Setting.Mode("Golden Apple", 0, "Vanilla"));
	private final Setting.Mode enderPearl = add(new Setting.Mode("Ender Pearl", 0, "Vanilla"));
	private final Setting.Mode obsidian = add(new Setting.Mode("Obsidian", 0, "Vanilla"));
	private final Setting.Mode armor = add(new Setting.Mode("Armor", 0, "Vanilla"));
	private final Setting.Mode inventory = add(new Setting.Mode("Inventory", 0, "Vanilla"));
	private final Setting.Mode hud = add(new Setting.Mode("HUD", 0, "Vanilla"));
	private final Setting.Bool importPack = add(new Setting.Bool("Import resource pack", false));
	private volatile boolean importDialogOpen;
	private String applied;
	private int scan;

	public PvpPacks() {
		super("Baulo", "Built-in Yoru resource-pack manager: import ZIPs and mix textures by category without a separate Baulo mod.", Category.PACKS, true);
		INSTANCE = this;
		refresh();
	}

	/** Representative live item used by the ClickGUI to preview the selected pack's applied texture. */
	public static ItemStack previewItem(String category) {
		return switch (category) {
			case "Sword" -> new ItemStack(Items.DIAMOND_SWORD);
			case "Pickaxe" -> new ItemStack(Items.DIAMOND_PICKAXE);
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

	static List<Path> packs() {
		List<Path> out = new ArrayList<>();
		try (Stream<Path> s = Files.list(packsDir())) {
			s.filter(p -> !p.getFileName().toString().equals(MIX))
					.filter(p -> p.toString().endsWith(".zip") || Files.isRegularFile(p.resolve("pack.mcmeta")))
					.sorted().forEach(out::add);
		} catch (IOException ignored) {}
		return out;
	}

	private static boolean ensureFormatRange(JsonObject pack) {
		JsonElement format = pack.get("pack_format");
		if (format == null || !format.isJsonPrimitive() || !format.getAsJsonPrimitive().isNumber()) return false;
		int main = format.getAsInt();
		boolean changed = false;
		if (main <= 64) {
			// Legacy pack formats use supported_formats, not min_format/max_format.
			int low = main;
			JsonElement supported = pack.get("supported_formats");
			if (supported != null && !supported.isJsonNull()) {
				try {
					if (supported.isJsonArray() && supported.getAsJsonArray().size() > 0)
						low = Math.min(main, supported.getAsJsonArray().get(0).getAsInt());
					else if (supported.isJsonObject() && supported.getAsJsonObject().has("min_inclusive"))
						low = Math.min(main, supported.getAsJsonObject().get("min_inclusive").getAsInt());
					else if (supported.isJsonPrimitive() && supported.getAsJsonPrimitive().isNumber())
						low = Math.min(main, supported.getAsInt());
				} catch (RuntimeException ignored) { low = main; }
			}
			com.google.gson.JsonArray range = new com.google.gson.JsonArray();
			range.add(Math.max(15, low));
			range.add(64);
			if (!range.equals(pack.get("supported_formats"))) { pack.add("supported_formats", range); changed = true; }
			if (pack.has("min_format")) { pack.remove("min_format"); changed = true; }
			if (pack.has("max_format")) { pack.remove("max_format"); changed = true; }
		} else {
			JsonElement supported = pack.get("supported_formats");
			JsonElement low = null, high = null;
			if (supported != null && !supported.isJsonNull()) {
				if (supported.isJsonArray() && supported.getAsJsonArray().size() > 0) {
					var range = supported.getAsJsonArray(); low = range.get(0); high = range.get(range.size() - 1);
				} else if (supported.isJsonObject()) {
					JsonObject range = supported.getAsJsonObject(); low = range.get("min_inclusive"); high = range.get("max_inclusive");
				}
			}
			if (low == null || low.isJsonNull()) low = format;
			if (high == null || high.isJsonNull()) high = format;
			if (!pack.has("min_format")) { pack.add("min_format", low.deepCopy()); changed = true; }
			if (!pack.has("max_format")) { pack.add("max_format", high.deepCopy()); changed = true; }
			if (pack.has("supported_formats")) { pack.remove("supported_formats"); changed = true; }
		}
		return changed;
	}

	/** Opens a native file picker so packs can be imported without leaving Yoru. */
	private void openImportDialog() {
		importDialogOpen = true;
		try {
			java.awt.EventQueue.invokeLater(() -> {
				try {
					FileDialog dialog = new FileDialog((Frame) null, "Import a Yoru resource pack", FileDialog.LOAD);
					dialog.setFilenameFilter((dir, name) -> name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip"));
					dialog.setVisible(true);
					String chosen = dialog.getFile();
					String folder = dialog.getDirectory();
					if (chosen != null && folder != null) {
						Path source = new File(folder, chosen).toPath();
						mc.execute(() -> importPack(source));
					}
				} catch (Throwable e) {
					YoruClient.LOG.warn("PvP Packs: resource-pack picker failed", e);
				} finally {
					importDialogOpen = false;
				}
			});
		} catch (Throwable e) {
			importDialogOpen = false;
			YoruClient.LOG.warn("PvP Packs: could not open resource-pack picker", e);
		}
	}

	private void importPack(Path source) {
		if (source == null || !Files.isRegularFile(source) || !source.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) return;
		Path destination = null;
		try {
			// Read every entry to force ZIP CRC checks before importing a potentially damaged archive.
			try (var archive = new java.util.zip.ZipFile(source.toFile())) {
				var entries = archive.entries();
				while (entries.hasMoreElements()) {
					var entry = entries.nextElement();
					if (!entry.isDirectory()) try (var in = archive.getInputStream(entry)) {
						in.transferTo(java.io.OutputStream.nullOutputStream());
					}
				}
			}
			// Require a readable root pack.mcmeta before copying.
			try (FileSystem zip = FileSystems.newFileSystem(source)) {
				Path metaPath = zip.getPath("/pack.mcmeta");
				if (!Files.isRegularFile(metaPath)) throw new IOException("Missing pack.mcmeta");
				JsonObject meta = JsonParser.parseString(Files.readString(metaPath)).getAsJsonObject();
				if (!meta.has("pack") || !meta.get("pack").isJsonObject()) throw new IOException("Invalid pack metadata");
			}
			Files.createDirectories(packsDir());
			String filename = source.getFileName().toString().replaceAll("[^A-Za-z0-9._ -]", "_");
			destination = packsDir().resolve(filename);
			int suffix = 2;
			while (Files.exists(destination)) {
				String base = filename.substring(0, filename.length() - 4);
				destination = packsDir().resolve(base + " (" + suffix++ + ").zip");
			}
			Files.copy(source, destination);
			// Repair metadata in the imported copy only; never modify the user's original ZIP.
			try (FileSystem zip = FileSystems.newFileSystem(destination)) {
				Path metaPath = zip.getPath("/pack.mcmeta");
				JsonObject meta = JsonParser.parseString(Files.readString(metaPath)).getAsJsonObject();
				JsonObject pack = meta.getAsJsonObject("pack");
				if (ensureFormatRange(pack)) Files.writeString(metaPath, meta.toString(), StandardCharsets.UTF_8);
			}
			refresh();
			YoruClient.LOG.info("PvP Packs: imported {}", destination.getFileName());
		} catch (Exception e) {
			if (destination != null) try { Files.deleteIfExists(destination); } catch (IOException ignored) {}
			YoruClient.LOG.warn("PvP Packs: could not import {}", source.getFileName(), e);
		}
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

	private static String[] tieredPaths(String kind) {
		List<String> rels = new ArrayList<>();
		for (String t : TIERS) {
			rels.add("assets/minecraft/items/" + t + "_" + kind + ".json");
			rels.add("assets/minecraft/models/item/" + t + "_" + kind + ".json");
			rels.add("assets/minecraft/textures/item/" + t + "_" + kind + ".png");
		}
		return rels.toArray(String[]::new);
	}

	/** Lists only the packs that actually contain the given item, per picker, so irrelevant packs (sky, GUI, armor-only) don't show up as noise. */
	public void refresh() {
		List<Path> all = packs();
		set(sword, all, tieredPaths("sword"));
		set(pickaxe, all, tieredPaths("pickaxe"));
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

	@Override
	public void onTick() {
		if (importPack.value && !importDialogOpen) {
			importPack.value = false;
			openImportDialog();
		}
		if (scan++ % 100 == 0) refresh();
		String want = String.join("|", sword.get(), pickaxe.get(), totem.get(), crystal.get(), goldenApple.get(),
				enderPearl.get(), obsidian.get(), armor.get(), inventory.get(), hud.get(), skyWant);
		if (!want.equals(applied)) { applied = want; apply(want); }
	}

	@Override
	public void onDisable() {
		applied = null;
		apply("Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla|Vanilla");
	}

	private void apply(String want) {
		Path dir = packsDir().resolve(MIX);
		boolean any = !java.util.Arrays.stream(want.split("\\|", -1)).allMatch("Vanilla"::equals);
		String built = read(dir.resolve("yoru.txt"));
		boolean changed = false;
		if (any && !want.equals(built)) {
			try { build(dir, want); changed = true; } catch (Exception e) { YoruClient.LOG.warn("PvP Packs: could not build the mix", e); return; }
		}
		List<String> rp = mc.options.resourcePacks;
		String id = "file/" + MIX;
		int at = rp.indexOf(id);
		if (any && at != rp.size() - 1) { rp.remove(id); rp.add(id); changed = true; } // last = on top of every other pack
		if (!any && at >= 0) { rp.remove(id); changed = true; }
		if (!changed) return;
		PackRepository repo = mc.getResourcePackRepository();
		repo.reload();
		Pack p = repo.getPack(id);
		if (any && p != null && !p.getCompatibility().isCompatible() && !mc.options.incompatibleResourcePacks.contains(id)) mc.options.incompatibleResourcePacks.add(id);
		mc.options.loadSelectedResourcePacks(repo);
		mc.options.save();
		mc.reloadResourcePacks();
	}

	private void build(Path dir, String want) throws IOException {
		if (Files.exists(dir)) try (Stream<Path> s = Files.walk(dir)) { s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); }
		Files.createDirectories(dir);
		String[] pick = want.split("\\|", -1);
		String[] kinds = {"sword", "pickaxe", "Totem", "Crystal", "Golden Apple", "Ender Pearl", "Obsidian", "Armor", "Inventory", "HUD", "Sky"};
		JsonObject meta = null;
		int copied = 0;
		for (int k = 0; k < pick.length; k++) {
			if (pick[k].equals("Vanilla")) continue;
			Path src = packsDir().resolve(pick[k]);
			FileSystem zip = src.toString().endsWith(".zip") ? FileSystems.newFileSystem(src) : null;
			try {
				Pack0 pk = new Pack0(zip != null ? zip.getPath("/") : src);
				if (meta == null) meta = pk.meta();
				if (k < 2) {
					for (String t : TIERS) {
						copied += pk.copyTree("assets/minecraft/items/" + t + "_" + kinds[k] + ".json", dir);
						copied += pk.copyTree("assets/minecraft/models/item/" + t + "_" + kinds[k] + ".json", dir);
						copied += pk.copyTree("assets/minecraft/textures/item/" + t + "_" + kinds[k] + ".png", dir);
					}
				} else {
					for (String rel : FIXED.get(kinds[k])) copied += pk.copyTree(rel, dir);
				}
				pk.copyRaw("pack.png", dir);
			} finally { if (zip != null) zip.close(); }
		}
		if (meta == null) meta = new JsonObject();
		JsonObject pack = meta.has("pack") ? meta.getAsJsonObject("pack") : new JsonObject();
		pack.addProperty("description", "Yoru PvP mix: " + want.replace("|", " + "));
		// Resource-pack formats above 64 require an explicit supported range.
		// Some bundled packs declare a newer pack_format but omit these fields;
		// keep the generated overlay valid instead of emitting broken metadata.
		ensureFormatRange(pack);
		meta = new JsonObject();
		meta.add("pack", pack); // overlays dropped: their files were already merged into the base folders
		Files.writeString(dir.resolve("pack.mcmeta"), meta.toString());
		Files.writeString(dir.resolve("yoru.txt"), want);
		YoruClient.LOG.info("PvP Packs: built {} with {} files", want, copied);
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
			Files.copy(p, o, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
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
