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

	private Config() {}

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			JsonObject root = GSON.fromJson(Files.readString(FILE), JsonObject.class);
			for (Module m : ModuleManager.MODULES) {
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
				m.setEnabled(o.get("enabled").getAsBoolean());
				if (o.has("key")) m.keyBind = o.get("key").getAsInt();
				if (o.has("mods")) m.keyMods = o.get("mods").getAsInt();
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
			o.addProperty("mods", m.keyMods);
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
