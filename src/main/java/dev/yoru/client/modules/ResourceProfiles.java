package dev.yoru.client.modules;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.yoru.client.module.Setting;
import net.fabricmc.loader.api.FabricLoader;

/** Three save slots for your whole "which pack provides what" combo (PvP Packs + Sky Packs), so you can swap looks with one click. */
public final class ResourceProfiles {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yoru/pack_profiles.json");
	private static JsonObject data;

	private ResourceProfiles() {}

	private static JsonObject data() {
		if (data == null) {
			data = new JsonObject();
			try {
				if (Files.exists(FILE)) data = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
			} catch (IOException | RuntimeException ignored) {}
		}
		return data;
	}

	private static List<Setting.Mode> slots() {
		List<Setting.Mode> list = new ArrayList<>();
		if (PvpPacks.INSTANCE != null) for (Setting s : PvpPacks.INSTANCE.settings) if (s instanceof Setting.Mode md) list.add(md);
		if (SkyPacks.INSTANCE != null) for (Setting s : SkyPacks.INSTANCE.settings) if (s instanceof Setting.Mode md) list.add(md);
		return list;
	}

	public static boolean has(int slot) { return data().has("slot" + slot); }

	public static void save(int slot) {
		JsonObject o = new JsonObject();
		for (Setting.Mode md : slots()) o.addProperty(md.name, md.get());
		data().add("slot" + slot, o);
		try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE, data.toString()); } catch (IOException ignored) {}
	}

	public static void apply(int slot) {
		if (!(data().get("slot" + slot) instanceof JsonObject o)) return;
		for (Setting.Mode md : slots()) if (o.has(md.name)) md.load(o.get(md.name));
	}
}
