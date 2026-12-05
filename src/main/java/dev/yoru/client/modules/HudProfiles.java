package dev.yoru.client.modules;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;

/** Three save slots for the whole HUD layout (position + scale of every draggable element). */
public final class HudProfiles {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yoru/hud_profiles.json");
	private static JsonObject data;

	private HudProfiles() {}

	private static JsonObject data() {
		if (data == null) {
			data = new JsonObject();
			try {
				if (Files.exists(FILE)) data = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
			} catch (IOException | RuntimeException ignored) {}
		}
		return data;
	}

	public static boolean has(int slot) { return data().has("slot" + slot); }

	public static void save(int slot) {
		JsonObject o = new JsonObject();
		for (Module m : ModuleManager.MODULES) {
			if (!(m instanceof HudModule h)) continue;
			JsonObject e = new JsonObject();
			e.addProperty("x", h.x.value);
			e.addProperty("y", h.y.value);
			e.addProperty("scale", h.scale.value);
			o.add(m.name, e);
		}
		data().add("slot" + slot, o);
		try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE, data.toString()); } catch (IOException ignored) {}
	}

	public static void apply(int slot) {
		if (!(data().get("slot" + slot) instanceof JsonObject o)) return;
		for (Module m : ModuleManager.MODULES) {
			if (!(m instanceof HudModule h) || !(o.get(m.name) instanceof JsonObject e)) continue;
			if (e.has("x")) h.x.value = e.get("x").getAsDouble();
			if (e.has("y")) h.y.value = e.get("y").getAsDouble();
			if (e.has("scale")) h.scale.value = e.get("scale").getAsDouble();
		}
	}
}
