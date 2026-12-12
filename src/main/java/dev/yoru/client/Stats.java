package dev.yoru.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import net.fabricmc.loader.api.FabricLoader;

/** Tracks total/today playtime and session count across runs, independent of whether the Playtime HUD element is shown. */
public final class Stats {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yoru/playtime.txt");
	public static long totalMs, todayMs;
	public static int sessions;
	private static long today;
	private static long lastTick;

	private Stats() {}

	public static void init() {
		today = LocalDate.now().toEpochDay();
		try {
			if (Files.exists(FILE)) {
				String[] p = Files.readString(FILE).trim().split(",");
				totalMs = Long.parseLong(p[0]);
				long savedDay = Long.parseLong(p[1]);
				todayMs = savedDay == today ? Long.parseLong(p[2]) : 0;
				sessions = p.length > 3 ? Integer.parseInt(p[3]) : 0;
			}
		} catch (Exception ignored) {}
		sessions++;
		lastTick = System.currentTimeMillis();
		save();
	}

	public static void tick() {
		long now = System.currentTimeMillis();
		long dt = now - lastTick;
		lastTick = now;
		if (dt <= 0 || dt > 5000) return; // skip pauses/lag spikes/first call
		long day = LocalDate.now().toEpochDay();
		if (day != today) { today = day; todayMs = 0; }
		totalMs += dt;
		todayMs += dt;
	}

	public static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, totalMs + "," + today + "," + todayMs + "," + sessions);
		} catch (Exception ignored) {}
	}

	public static String fmt(long ms) {
		long m = ms / 60000, h = m / 60;
		return h > 0 ? h + "h " + (m % 60) + "m" : (m) + "m";
	}
}
