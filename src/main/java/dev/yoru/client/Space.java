package dev.yoru.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Hoshi Space data: every session (start, end, active time, server), time per day and time per server.
 * Only counts while a world or server is open (never while the game is closed); a crash loses at most the last minute.
 * Files live in config/yoru/space: sessions.csv (start,end,active,server), days.csv (epochDay,ms), servers.csv (server,ms), current.txt (live session).
 */
public final class Space {
	public record Session(long start, long end, long active, String server) {}

	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("yoru/space");
	public static final List<Session> SESSIONS = new ArrayList<>();
	public static final TreeMap<Long, Long> DAYS = new TreeMap<>();
	public static final Map<String, Long> SERVERS = new LinkedHashMap<>();
	private static long curStart, curActive, lastTick, lastSave;
	private static String curServer;
	private static boolean inWorld;

	private Space() {}

	public static void init() {
		try {
			Files.createDirectories(DIR);
			for (String l : lines("sessions.csv")) {
				String[] p = l.split(",", 4);
				if (p.length == 4) SESSIONS.add(new Session(Long.parseLong(p[0]), Long.parseLong(p[1]), Long.parseLong(p[2]), p[3]));
			}
			for (String l : lines("days.csv")) { String[] p = l.split(","); if (p.length == 2) DAYS.put(Long.parseLong(p[0]), Long.parseLong(p[1])); }
			for (String l : lines("servers.csv")) { String[] p = l.split(",", 2); if (p.length == 2) SERVERS.put(p[1], Long.parseLong(p[0])); }
			// a session still on disk means the game was killed: close it at the last moment it was alive
			Path cur = DIR.resolve("current.txt");
			if (Files.exists(cur)) {
				String[] p = Files.readString(cur).trim().split(",", 4);
				if (p.length == 4 && Long.parseLong(p[2]) > 0) addSession(new Session(Long.parseLong(p[0]), Long.parseLong(p[1]), Long.parseLong(p[2]), p[3]));
				Files.deleteIfExists(cur);
			}
		} catch (Exception e) { YoruClient.LOG.warn("Could not read Hoshi Space data", e); }
		lastTick = System.currentTimeMillis();
	}

	private static List<String> lines(String f) throws java.io.IOException {
		Path p = DIR.resolve(f);
		return Files.exists(p) ? Files.readAllLines(p) : List.of();
	}

	private static String serverKey(Minecraft mc) {
		if (mc.getCurrentServer() != null) return mc.getCurrentServer().ip.toLowerCase(java.util.Locale.ROOT).replace(',', ';');
		return mc.hasSingleplayerServer() ? "Singleplayer" : "Other";
	}

	public static void tick(Minecraft mc) {
		long now = System.currentTimeMillis(), dt = now - lastTick;
		lastTick = now;
		boolean world = mc.level != null;
		String key = world ? serverKey(mc) : null;
		if (inWorld && (!world || !key.equals(curServer))) endSession(now);
		if (world && !inWorld) { inWorld = true; curStart = now; curActive = 0; curServer = key; }
		if (inWorld && dt > 0 && dt <= 5000) { // lag spikes / suspend are not playtime
			curActive += dt;
			DAYS.merge(LocalDate.now().toEpochDay(), dt, Long::sum);
			SERVERS.merge(curServer, dt, Long::sum);
		}
		if (now - lastSave > 60000) save(now);
	}

	private static void endSession(long now) {
		inWorld = false;
		if (curActive >= 1000) addSession(new Session(curStart, now, curActive, curServer));
		try { Files.deleteIfExists(DIR.resolve("current.txt")); } catch (Exception ignored) {}
		save(now);
	}

	private static void addSession(Session s) {
		SESSIONS.add(s);
		try { Files.writeString(DIR.resolve("sessions.csv"), s.start + "," + s.end + "," + s.active + "," + s.server + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND); }
		catch (Exception e) { YoruClient.LOG.warn("Could not save session", e); }
	}

	private static void save(long now) {
		lastSave = now;
		try {
			Files.createDirectories(DIR);
			StringBuilder d = new StringBuilder(), s = new StringBuilder();
			DAYS.forEach((k, v) -> d.append(k).append(',').append(v).append('\n'));
			SERVERS.forEach((k, v) -> s.append(v).append(',').append(k).append('\n'));
			Files.writeString(DIR.resolve("days.csv"), d.toString());
			Files.writeString(DIR.resolve("servers.csv"), s.toString());
			if (inWorld) Files.writeString(DIR.resolve("current.txt"), curStart + "," + now + "," + curActive + "," + curServer);
		} catch (Exception e) { YoruClient.LOG.warn("Could not save Hoshi Space", e); }
	}

	/** Called when the game closes. */
	public static void stop() {
		long now = System.currentTimeMillis();
		if (inWorld) endSession(now); else save(now);
	}

	// ---------------------------------------------------------------- queries (all computed from the saved records)

	public static long dayMs(long epochDay) { return DAYS.getOrDefault(epochDay, 0L); }

	public static boolean played(long epochDay) { return dayMs(epochDay) >= 60000; } // a day counts after a full minute

	public static long monthMs(java.time.YearMonth m) {
		long t = 0;
		for (int d = 1; d <= m.lengthOfMonth(); d++) t += dayMs(m.atDay(d).toEpochDay());
		return t;
	}

	public static int monthDays(java.time.YearMonth m) {
		int n = 0;
		for (int d = 1; d <= m.lengthOfMonth(); d++) if (played(m.atDay(d).toEpochDay())) n++;
		return n;
	}

	/** Days in a row you played, ending today (or yesterday, if you have not played yet today). */
	public static int currentStreak() {
		long d = LocalDate.now().toEpochDay();
		if (!played(d)) d--;
		int n = 0;
		while (played(d)) { n++; d--; }
		return n;
	}

	public static int bestStreak() {
		int best = 0, run = 0;
		long prev = Long.MIN_VALUE;
		for (var e : DAYS.entrySet()) {
			if (e.getValue() < 60000) continue;
			run = e.getKey() == prev + 1 ? run + 1 : 1;
			prev = e.getKey();
			best = Math.max(best, run);
		}
		return best;
	}

	/** The longest finished session, or the running one if it is longer. */
	public static long longestSession() {
		long best = inWorld ? curActive : 0;
		for (Session s : SESSIONS) best = Math.max(best, s.active);
		return best;
	}

	public static String topServer() {
		return SERVERS.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
	}

	public static List<Map.Entry<String, Long>> serversByTime() {
		return SERVERS.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).toList();
	}
}
