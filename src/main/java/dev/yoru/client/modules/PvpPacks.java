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
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * Takes the sword textures from one resource pack and the pickaxe textures from another and merges them into a
 * generated pack ("yoru_pvp_mix") that sits on top of your other packs. Models and textures the item files point
 * to are followed, so 3D packs like Blades of Majestica come along whole.
 */
public class PvpPacks extends Module {
	public static PvpPacks INSTANCE;
	public static final String MIX = "yoru_pvp_mix";
	private static final String[] TIERS = {"wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"};
	private final Setting.Mode sword = add(new Setting.Mode("Sword", 0, "Vanilla"));
	private final Setting.Mode pickaxe = add(new Setting.Mode("Pickaxe", 0, "Vanilla"));
	private String applied;
	private int scan;

	public PvpPacks() {
		super("PvP Packs", "Sword from one texture pack, pickaxe from another. Blades of Majestica and other PvP packs come with the client; drop more packs in your resourcepacks folder and they show up here.", Category.VISUALS, true);
		INSTANCE = this;
		refresh();
	}

	public static Path packsDir() { return FabricLoader.getInstance().getGameDir().resolve("resourcepacks"); }

	/** Lists the packs in the resourcepacks folder as choices. */
	public void refresh() {
		List<String> names = new ArrayList<>(List.of("Vanilla"));
		try (Stream<Path> s = Files.list(packsDir())) {
			s.filter(p -> !p.getFileName().toString().equals(MIX))
					.filter(p -> p.toString().endsWith(".zip") || Files.isRegularFile(p.resolve("pack.mcmeta")))
					.map(p -> p.getFileName().toString()).sorted().forEach(names::add);
		} catch (IOException ignored) {} // no folder yet: only Vanilla
		sword.setModes(names.toArray(String[]::new));
		pickaxe.setModes(names.toArray(String[]::new));
	}

	@Override
	public void onTick() {
		if (scan++ % 100 == 0) refresh();
		String want = sword.get() + "|" + pickaxe.get();
		if (!want.equals(applied)) { applied = want; apply(want); }
	}

	@Override
	public void onDisable() { applied = null; apply("Vanilla|Vanilla"); }

	private void apply(String want) {
		Path dir = packsDir().resolve(MIX);
		boolean any = !want.equals("Vanilla|Vanilla");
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
		String[] pick = want.split("\\|");
		JsonObject meta = null;
		int copied = 0;
		for (int k = 0; k < 2; k++) {
			if (pick[k].equals("Vanilla")) continue;
			Path src = packsDir().resolve(pick[k]);
			FileSystem zip = src.toString().endsWith(".zip") ? FileSystems.newFileSystem(src) : null;
			try {
				Pack0 pk = new Pack0(zip != null ? zip.getPath("/") : src);
				if (meta == null) meta = pk.meta();
				String kind = k == 0 ? "sword" : "pickaxe";
				for (String t : TIERS) {
					copied += pk.copyTree("assets/minecraft/items/" + t + "_" + kind + ".json", dir);
					copied += pk.copyTree("assets/minecraft/models/item/" + t + "_" + kind + ".json", dir);
					copied += pk.copyTree("assets/minecraft/textures/item/" + t + "_" + kind + ".png", dir);
				}
				pk.copyRaw("pack.png", dir);
			} finally { if (zip != null) zip.close(); }
		}
		if (meta == null) meta = new JsonObject();
		JsonObject pack = meta.has("pack") ? meta.getAsJsonObject("pack") : new JsonObject();
		pack.addProperty("description", "Yoru PvP mix: " + want.replace("|", " + "));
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
