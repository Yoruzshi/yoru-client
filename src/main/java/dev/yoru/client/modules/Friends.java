package dev.yoru.client.modules;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.arguments.StringArgumentType;

import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/** Your friends' names are highlighted in the tab list. Add them with /friend add &lt;name&gt;. */
public class Friends extends Module {
	public static Friends INSTANCE;
	private static final Path FILE = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("yoru/friends.txt");
	private static final Set<String> NAMES = new LinkedHashSet<>();

	public Friends() {
		super("Friends", "Highlights your friends' names in the tab list. Manage the list with /friend add|remove|list.", Category.HUD, true);
		INSTANCE = this;
		load();
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(literal("friend")
				.then(literal("add").then(argument("name", StringArgumentType.word()).executes(Friends::add)))
				.then(literal("remove").then(argument("name", StringArgumentType.word()).executes(Friends::remove)))
				.then(literal("list").executes(Friends::list))));
	}

	public static boolean is(String name) { return NAMES.contains(name.toLowerCase(java.util.Locale.ROOT)); }

	public static void addDirect(String name) { NAMES.add(name.toLowerCase(java.util.Locale.ROOT)); save(); }

	/** Tints a friend's name; otherwise returns it unchanged. */
	public Component color(PlayerInfo info, Component name) {
		if (!isEnabled() || !is(info.getProfile().getName())) return name;
		return Component.literal("♥ ").withStyle(s -> s.withColor(0xFF4FE38C)).append(name.copy().withStyle(s -> s.withColor(0xFF4FE38C)));
	}

	private static int add(CommandContext<?> ctx) {
		String n = StringArgumentType.getString(ctx, "name");
		NAMES.add(n.toLowerCase(java.util.Locale.ROOT));
		save();
		say("§d[Yoru] §f" + n + " added to friends");
		return 1;
	}

	private static int remove(CommandContext<?> ctx) {
		String n = StringArgumentType.getString(ctx, "name");
		NAMES.remove(n.toLowerCase(java.util.Locale.ROOT));
		save();
		say("§d[Yoru] §f" + n + " removed from friends");
		return 1;
	}

	private static int list(CommandContext<?> ctx) {
		say(NAMES.isEmpty() ? "§d[Yoru] §fNo friends added yet" : "§d[Yoru] §fFriends: " + String.join(", ", NAMES));
		return 1;
	}

	private static void say(String s) { var p = net.minecraft.client.Minecraft.getInstance().player; if (p != null) p.sendSystemMessage(Component.literal(s)); }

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
