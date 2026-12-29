package dev.yoru.client.modules;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.yoru.client.YoruClient;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Saved places with distance and a direction hint. Switch "Add here" on to save where you stand; they are kept per server / world. */
public class Waypoints extends HudModule {
	private record Wp(String world, String dim, String name, int x, int y, int z) {}

	private static final Path FILE = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("yoru/waypoints.txt");
	private static final List<Wp> ALL = new ArrayList<>();
	private final Setting.Bool add = add(new Setting.Bool("Add here", false));
	private final Setting.Bool removeNearest = add(new Setting.Bool("Remove nearest", false));
	private final Setting.Num max = add(new Setting.Num("Shown", 4, 1, 8, 1));

	public Waypoints() {
		super("Waypoints", "Saves places (base, portal, farm). Switch 'Add here' on to save where you stand; shows distance and which way to turn.", false, 0.01, 0.3);
		load();
	}

	private static String world() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.getCurrentServer() != null) return mc.getCurrentServer().ip.toLowerCase(Locale.ROOT);
		var srv = mc.getSingleplayerServer();
		return srv == null ? "local" : "sp:" + srv.getWorldData().getLevelName();
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null) return;
		String dim = mc.level.dimension().toString(), world = world();
		if (add.value) {
			add.value = false;
			addHere();
		}
		if (removeNearest.value) {
			removeNearest.value = false;
			ALL.stream().filter(w -> w.world.equals(world) && w.dim.equals(dim)).min(java.util.Comparator.comparingDouble(w -> dist2(w))).ifPresent(w -> { ALL.remove(w); save(); });
		}
	}

	/** Also called by the "Save waypoint" key, so it works without opening the menu. */
	public static void addHere() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;
		String dim = mc.level.dimension().toString(), world = world();
		int n = (int) ALL.stream().filter(w -> w.world.equals(world)).count() + 1;
		ALL.add(new Wp(world, dim, "Place " + n, mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()));
		save();
		ModuleToasts.say("Waypoint saved", "Place " + n + "  ·  " + mc.player.getBlockX() + ", " + mc.player.getBlockY() + ", " + mc.player.getBlockZ() + (INSTANCE_ON() ? "" : "  (turn Waypoints on to see it)"));
	}

	private static boolean INSTANCE_ON() { return dev.yoru.client.module.ModuleManager.MODULES.stream().anyMatch(m -> m instanceof Waypoints && m.isEnabled()); }

	private double dist2(Wp w) { return mc.player.distanceToSqr(w.x + 0.5, w.y, w.z + 0.5); }

	/** 8 ASCII hints so it renders in any font: ^ ahead, > right, v behind, < left. */
	private static String hint(double rel) {
		String[] h = {"^", "^>", ">", "v>", "v", "<v", "<", "<^"};
		return h[(int) Math.round(((rel % 360 + 360) % 360) / 45.0) % 8];
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		List<String> lines = new ArrayList<>();
		if (editor) { lines.add("Base  ^  142 m"); lines.add("Portal  >  36 m"); }
		else if (mc.player != null && mc.level != null) {
			String dim = mc.level.dimension().toString(), world = world();
			boolean leak = AntiLeak.INSTANCE != null && AntiLeak.INSTANCE.isEnabled();
			ALL.stream().filter(w -> w.world.equals(world) && w.dim.equals(dim)).sorted(java.util.Comparator.comparingDouble(this::dist2)).limit((long) max.value).forEach(w -> {
				double bearing = Math.toDegrees(Math.atan2(-(w.x + 0.5 - mc.player.getX()), w.z + 0.5 - mc.player.getZ()));
				lines.add(w.name + "  " + hint(bearing - mc.player.getYRot()) + "  " + (leak ? "•••" : (int) Math.sqrt(dist2(w)) + " m"));
			});
		}
		if (lines.isEmpty()) { w = 0; h = 0; return; }
		int tw = 0;
		for (String l : lines) tw = Math.max(tw, Hud.width(l));
		w = tw + 16;
		h = 8 + lines.size() * 11;
		Hud.pill(g, 0, 0, w, h);
		for (int i = 0; i < lines.size(); i++) Hud.text(g, lines.get(i), 8, 5 + i * 11, 0xFFFFFFFF);
	}

	private static void load() {
		try {
			if (!Files.exists(FILE)) return;
			for (String l : Files.readAllLines(FILE)) {
				String[] p = l.split("\\|");
				if (p.length == 6) ALL.add(new Wp(p[0], p[1], p[2], Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5])));
			}
		} catch (Exception e) { YoruClient.LOG.warn("Could not read waypoints", e); }
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			List<String> out = new ArrayList<>();
			for (Wp w : ALL) out.add(w.world + "|" + w.dim + "|" + w.name + "|" + w.x + "|" + w.y + "|" + w.z);
			Files.write(FILE, out);
		} catch (Exception e) { YoruClient.LOG.warn("Could not save waypoints", e); }
	}
}
