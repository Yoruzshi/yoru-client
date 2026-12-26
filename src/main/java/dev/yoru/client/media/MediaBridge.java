package dev.yoru.client.media;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import dev.yoru.client.YoruClient;

/** What is playing on Windows (Spotify or any player), read through a small PowerShell script. No account needed. */
public final class MediaBridge {
	public record Track(boolean playing, String title, String artist, String album, long pos, long dur, long updated) {
		/** Current position, moving forward while playing. */
		public long position() {
			long p = playing ? pos + Math.max(0, System.currentTimeMillis() - updated) : pos;
			return dur > 0 ? Math.min(p, dur) : p;
		}
	}

	public static volatile Track track;
	public static volatile boolean coverChanged;
	public static final boolean SUPPORTED = System.getProperty("os.name", "").toLowerCase().contains("win");
	private static Path dir, cmd;
	public static Path cover;
	private static Thread thread;

	private MediaBridge() {}

	private static volatile Process child;

	public static synchronized void start() {
		if (!SUPPORTED || thread != null) return;
		Runtime.getRuntime().addShutdownHook(new Thread(() -> { Process c = child; if (c != null) c.destroyForcibly(); Path d = dir; if (d != null) try (var w = Files.walk(d)) { w.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete()); } catch (Exception ignored) {} })); // no PowerShell or temp folder left behind after the game closes
		thread = new Thread(MediaBridge::run, "Yoru media");
		thread.setDaemon(true);
		thread.start();
	}

	public static void send(String command) {
		if (cmd == null) return;
		try { Files.writeString(cmd, command); } catch (Exception e) { YoruClient.LOG.warn("media command failed", e); }
	}

	private static void run() {
		try {
			dir = Files.createTempDirectory("yoru-media");
			cmd = dir.resolve("cmd.txt");
			cover = dir.resolve("cover.img");
			Path script = dir.resolve("media.ps1");
			try (InputStream in = MediaBridge.class.getResourceAsStream("/assets/yoru/media/media.ps1")) { Files.write(script, in.readAllBytes()); }
			while (true) {
				Process p = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-File", script.toString(), cmd.toString(), cover.toString(), Long.toString(ProcessHandle.current().pid()))
						.redirectErrorStream(true).start();
				child = p;
				try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
					String line;
					while ((line = r.readLine()) != null) parse(line);
				}
				track = null;
				Thread.sleep(5000); // the script died (PowerShell missing or blocked): retry later
			}
		} catch (Exception e) {
			YoruClient.LOG.warn("media bridge stopped", e);
		}
	}

	static void parse(String line) {
		String[] f = line.split("\t", -1);
		if (f.length < 8) { if (line.startsWith("None")) track = null; return; }
		try {
			track = new Track(f[0].equals("Playing") || f[0].equals("4"), f[1], f[2], f[3], Long.parseLong(f[4]), Long.parseLong(f[5]), Long.parseLong(f[6]));
			if (f[7].equals("1")) coverChanged = true;
		} catch (NumberFormatException ignored) {}
	}
}
