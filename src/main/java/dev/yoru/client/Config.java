package dev.yoru.client;

import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import dev.yoru.client.module.Setting;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yoru/config.json");

	private static final Path PROFILES = FILE.resolveSibling("profiles");
	public static final int MAX_PROFILES = 5;

	private Config() {}

	/** Names of the saved profiles (files in config/yoru/profiles). */
	public static java.util.List<String> profiles() {
		try (var st = Files.list(PROFILES)) {
			return st.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".json")).map(n -> n.substring(0, n.length() - 5)).sorted().toList();
		} catch (Exception e) { return java.util.List.of(); }
	}

	private static Path profile(String name) {
		Path f = PROFILES.resolve(name + ".json");
		if (!f.getFileName().toString().equals(name + ".json")) throw new IllegalArgumentException(name); // never leave the profiles folder
		return f;
	}

	/** Saves the current setup into a profile (creating or overwriting it). */
	public static void saveProfile(String name) {
		try { save(); Files.createDirectories(PROFILES); Files.copy(FILE, profile(name), java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
		catch (Exception e) { YoruClient.LOG.error("Could not save profile {}", name, e); }
	}

	/** Makes a profile the active setup and applies it right away. */
	public static void loadProfile(String name) {
		try { Files.createDirectories(FILE.getParent()); Files.copy(profile(name), FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING); load(); save(); }
		catch (Exception e) { YoruClient.LOG.error("Could not load profile {}", name, e); }
	}

	public static void deleteProfile(String name) {
		try { Files.deleteIfExists(profile(name)); } catch (Exception e) { YoruClient.LOG.error("Could not delete profile {}", name, e); }
	}

	public static String nextProfileName() {
		var have = profiles();
		for (int i = 1; ; i++) if (!have.contains("Profile " + i)) return "Profile " + i;
	}

	// ---- HUD layouts: where every HUD element sits (position, scale, on/off), saved apart from the module settings
	private static final Path HUD_LAYOUTS = FILE.resolveSibling("hud");

	public static java.util.List<String> hudLayouts() {
		try (var st = Files.list(HUD_LAYOUTS)) {
			return st.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".json")).map(n -> n.substring(0, n.length() - 5)).sorted().toList();
		} catch (Exception e) { return java.util.List.of(); }
	}

	public static String nextHudName() {
		var have = hudLayouts();
		for (int i = 1; ; i++) if (!have.contains("Layout " + i)) return "Layout " + i;
	}

	private static Path hudFile(String name) {
		Path f = HUD_LAYOUTS.resolve(name + ".json");
		if (!f.getFileName().toString().equals(name + ".json")) throw new IllegalArgumentException(name);
		return f;
	}

	public static void saveHudLayout(String name) {
		try {
			JsonObject root = new JsonObject();
			for (Module m : ModuleManager.MODULES) if (m instanceof dev.yoru.client.module.HudModule h) {
				JsonObject o = new JsonObject();
				o.addProperty("enabled", h.isEnabled());
				o.addProperty("x", h.x.value); o.addProperty("y", h.y.value); o.addProperty("scale", h.scale.value);
				root.add(h.name, o);
			}
			Files.createDirectories(HUD_LAYOUTS);
			Files.writeString(hudFile(name), GSON.toJson(root));
		} catch (Exception e) { YoruClient.LOG.error("Could not save HUD layout {}", name, e); }
	}

	public static void loadHudLayout(String name) {
		try {
			JsonObject root = GSON.fromJson(Files.readString(hudFile(name)), JsonObject.class);
			for (Module m : ModuleManager.MODULES) if (m instanceof dev.yoru.client.module.HudModule h && root.has(h.name)) {
				JsonObject o = root.getAsJsonObject(h.name);
				h.x.set(o.get("x").getAsDouble()); h.y.set(o.get("y").getAsDouble()); h.scale.set(o.get("scale").getAsDouble());
				h.setEnabled(o.get("enabled").getAsBoolean());
			}
			save();
		} catch (Exception e) { YoruClient.LOG.error("Could not load HUD layout {}", name, e); }
	}

	public static void deleteHudLayout(String name) {
		try { Files.deleteIfExists(hudFile(name)); } catch (Exception e) { YoruClient.LOG.error("Could not delete HUD layout {}", name, e); }
	}

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			JsonObject root = GSON.fromJson(Files.readString(FILE), JsonObject.class);
			java.util.List<Module> enableLater = new java.util.ArrayList<>(), disableLater = new java.util.ArrayList<>();
			for (Module m : ModuleManager.MODULES) try {
				if (!root.has(m.name)) continue;
				JsonObject o = root.getAsJsonObject(m.name);
				JsonObject s = o.getAsJsonObject("settings");
				for (Setting st : m.settings) {
					try {
						if (s != null && s.has(st.name)) st.load(s.get(st.name));
					} catch (RuntimeException e) {
						YoruClient.LOG.warn("Bad value for {}.{}", m.name, st.name);
					}
				}
				if (o.has("enabled") && o.get("enabled").getAsBoolean()) enableLater.add(m); else if (m.isEnabled()) disableLater.add(m); // modules that ship switched on were never switched off again from the saved state: // onEnable() often needs mc.options, which doesn't exist yet at load time (an NPE here aborted the whole config)
				if (o.has("key")) m.keyBind = o.get("key").getAsInt();
				if (o.has("extra")) m.keyExtra = java.util.stream.StreamSupport.stream(o.getAsJsonArray("extra").spliterator(), false).mapToInt(x -> x.getAsInt()).toArray();
			} catch (RuntimeException e) {
				YoruClient.LOG.warn("Could not load config of {}", m.name, e);
			}
			if (!enableLater.isEmpty() || !disableLater.isEmpty()) {
				Runnable apply = () -> {
					for (Module m : disableLater) try { m.setEnabled(false); } catch (RuntimeException e) { YoruClient.LOG.warn("Could not disable {}", m.name, e); }
					for (Module m : enableLater) try { m.setEnabled(true); } catch (RuntimeException e) { YoruClient.LOG.warn("Could not enable {}", m.name, e); }
				};
				if (net.minecraft.client.Minecraft.getInstance().options != null) apply.run();
				else {
					boolean[] done = {false};
					net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
						if (done[0] || mc.options == null) return;
						done[0] = true;
						apply.run();
					});
				}
			}
		} catch (Exception e) {
			YoruClient.LOG.error("Could not read Yoru config, using defaults", e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		for (Module m : ModuleManager.MODULES) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", m.isEnabled());
			o.addProperty("key", m.keyBind);
			var ex = new com.google.gson.JsonArray(); for (int k : m.keyExtra) ex.add(k); o.add("extra", ex);
			JsonObject s = new JsonObject();
			for (Setting st : m.settings) s.add(st.name, st.save());
			o.add("settings", s);
			root.add(m.name, o);
		}
		try {
			Files.createDirectories(FILE.getParent());
			Path tmp = FILE.resolveSibling("config.json.tmp");
			Files.writeString(tmp, GSON.toJson(root));
			Files.move(tmp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception e) {
			YoruClient.LOG.error("Could not save Yoru config", e);
		}
	}
}
