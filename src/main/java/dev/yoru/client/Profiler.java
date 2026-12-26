package dev.yoru.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import dev.yoru.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Per-module cost meter: nanoseconds spent in each module's tick / 3D render / HUD draw, shown as ms per second. Zero cost while off. */
public final class Profiler {
	private Profiler() {}

	public static volatile boolean on;
	private static final Map<Module, Long> ns = new ConcurrentHashMap<>();
	private static List<String> lines = List.of();
	private static long windowStart;
	private static long lastLog;

	public static long t() { return on ? System.nanoTime() : 0L; }

	public static void add(Module m, long start) {
		if (start != 0L) ns.merge(m, System.nanoTime() - start, Long::sum);
	}

	/** Draws the top costs, refreshed once per second. */
	public static void draw(GuiGraphicsExtractor g) {
		long now = System.nanoTime();
		if (windowStart == 0) windowStart = now;
		if (now - windowStart >= 1_000_000_000L) {
			double secs = (now - windowStart) / 1e9;
			List<Map.Entry<Module, Long>> all = new ArrayList<>(ns.entrySet());
			ns.clear();
			windowStart = now;
			all.sort(Map.Entry.<Module, Long>comparingByValue(Comparator.reverseOrder()));
			List<String> out = new ArrayList<>();
			double total = 0;
			for (var e : all) total += e.getValue() / 1e6 / secs;
			out.add(String.format("Hoshi modules: %.1f ms/s total", total));
			for (int i = 0; i < Math.min(10, all.size()); i++) out.add(String.format("%-18s %6.2f ms/s", all.get(i).getKey().name, all.get(i).getValue() / 1e6 / secs));
			lines = out;
			if (now - lastLog > 10_000_000_000L) { lastLog = now; YoruClient.LOG.info("Profiler: {}", String.join(" | ", out)); }
		}
		Minecraft mc = Minecraft.getInstance();
		int y = 4;
		for (String s : lines) { g.text(mc.font, Component.literal(s), 4, y, 0xFFFFFFFF, true); y += 10; }
	}
}
