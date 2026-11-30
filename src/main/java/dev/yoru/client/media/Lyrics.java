package dev.yoru.client.media;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Synced lyrics from lrclib.net (free, no key). */
public final class Lyrics {
	public record Line(long time, String text) {}

	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
	private static final Pattern LRC = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\](.*)");
	private static volatile String key = "";
	public static volatile List<Line> lines = List.of();

	private Lyrics() {}

	/** Fetches lyrics when the track changes (async). */
	public static void update(MediaBridge.Track t) {
		String k = t == null ? "" : t.title() + "|" + t.artist();
		if (k.equals(key)) return;
		key = k;
		lines = List.of();
		if (t == null || t.title().isBlank()) return;
		Thread th = new Thread(() -> {
			List<Line> got = fetch(t);
			if (k.equals(key) && !got.isEmpty()) lines = got;
		}, "Yoru lyrics");
		th.setDaemon(true);
		th.start();
	}

	private static List<Line> fetch(MediaBridge.Track t) {
		try {
			String q = "track_name=" + enc(t.title()) + "&artist_name=" + enc(t.artist()) + (t.album().isBlank() ? "" : "&album_name=" + enc(t.album()))
					+ (t.dur() > 0 ? "&duration=" + t.dur() / 1000 : "");
			JsonElement e = get("https://lrclib.net/api/get?" + q);
			String synced = e != null && e.isJsonObject() ? str(e.getAsJsonObject(), "syncedLyrics") : null;
			if (synced == null) { // fuzzy search as a fallback
				JsonElement s = get("https://lrclib.net/api/search?track_name=" + enc(t.title()) + "&artist_name=" + enc(t.artist()));
				if (s != null && s.isJsonArray()) for (JsonElement r : s.getAsJsonArray()) if ((synced = str(r.getAsJsonObject(), "syncedLyrics")) != null) break;
			}
			return synced == null ? List.of() : parse(synced);
		} catch (Exception ex) {
			return List.of();
		}
	}

	static List<Line> parse(String lrc) {
		List<Line> out = new ArrayList<>();
		for (String raw : lrc.split("\n")) {
			Matcher m = LRC.matcher(raw.trim());
			if (m.matches()) out.add(new Line((long) ((Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2))) * 1000), m.group(3).trim()));
		}
		out.sort((a, b) -> Long.compare(a.time, b.time));
		return out;
	}

	/** Index of the line being sung at position ms, or -1 before the first. */
	public static int at(List<Line> ls, long ms) {
		int idx = -1;
		for (int i = 0; i < ls.size() && ls.get(i).time <= ms; i++) idx = i;
		return idx;
	}

	private static JsonElement get(String url) throws Exception {
		HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).header("User-Agent", "Yoru Client (Minecraft mod)").build(),
				HttpResponse.BodyHandlers.ofString());
		return r.statusCode() == 200 ? JsonParser.parseString(r.body()) : null;
	}

	private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null; }

	private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

	public static void main(String[] a) { // self-check of the LRC parser
		List<Line> l = parse("[00:01.50] hello\n[01:02.00]world\nnot a line");
		if (l.size() != 2 || l.get(0).time != 1500 || l.get(1).time != 62000 || !l.get(1).text.equals("world") || at(l, 2000) != 0 || at(l, 100) != -1) throw new AssertionError(l);
		MediaBridge.parse("Playing\tSong\tArtist\tAlbum\t1000\t200000\t" + System.currentTimeMillis() + "\t1");
		if (MediaBridge.track == null || !MediaBridge.track.playing() || !MediaBridge.coverChanged) throw new AssertionError();
		System.out.println("ok");
	}
}
