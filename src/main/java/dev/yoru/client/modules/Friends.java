package dev.yoru.client.modules;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/** Your friends' names are highlighted in the tab list. Pick "Add / remove" to toggle whoever is online right now. */
public class Friends extends Module {
	public static Friends INSTANCE;
	private static final Path FILE = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("yoru/friends.txt");
	private static final Set<String> NAMES = new LinkedHashSet<>();
	private final Setting.Mode pick = add(new Setting.Mode("Add / remove", 0, "(nobody online)"));
	private String[] plainNames = {"(nobody online)"};
	private String lastPlain = "(nobody online)";

	public Friends() {
		super("Friends", "Highlights your friends' names in the tab list. Pick a name below to add or remove them.", Category.HUD, true);
		INSTANCE = this;
		load();
	}

	public static boolean is(String name) { return NAMES.contains(name.toLowerCase(java.util.Locale.ROOT)); }

	public static void addDirect(String name) { NAMES.add(name.toLowerCase(java.util.Locale.ROOT)); save(); }

	/** Tints a friend's name; otherwise returns it unchanged. */
	public Component color(PlayerInfo info, Component name) {
		if (!isEnabled() || !is(info.getProfile().getName())) return name;
		return Component.literal("♥ ").withStyle(s -> s.withColor(0xFF4FE38C)).append(name.copy().withStyle(s -> s.withColor(0xFF4FE38C)));
	}

	@Override
	public void onTick() {
		// which plain name was selected before this tick's rebuild, so a real click can be told apart from the star just changing
		String selectedBefore = pick.index < plainNames.length ? plainNames[pick.index] : lastPlain;

		var conn = mc.getConnection();
		java.util.List<String> plain = new java.util.ArrayList<>();
		java.util.List<String> labels = new java.util.ArrayList<>();
		if (conn != null) for (PlayerInfo i : conn.getOnlinePlayers()) {
			String n = i.getProfile().getName();
			plain.add(n); labels.add(is(n) ? "★ " + n : n);
		}
		if (plain.isEmpty()) { plain.add("(nobody online)"); labels.add("(nobody online)"); }
		plainNames = plain.toArray(String[]::new);
		pick.setModes(labels.toArray(String[]::new));

		if (!selectedBefore.equals(lastPlain) && !selectedBefore.startsWith("(")) {
			if (is(selectedBefore)) NAMES.remove(selectedBefore.toLowerCase(java.util.Locale.ROOT)); else NAMES.add(selectedBefore.toLowerCase(java.util.Locale.ROOT));
			save();
		}
		lastPlain = selectedBefore;
	}

	private static void load() {
		try { if (Files.exists(FILE)) NAMES.addAll(Files.readAllLines(FILE)); } catch (Exception e) { YoruClient.LOG.warn("Could not read friends list", e); }
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, NAMES.stream().collect(Collectors.joining("\n")));
		} catch (Exception e) { YoruClient.LOG.warn("Could not save friends list", e); }
	}
}
