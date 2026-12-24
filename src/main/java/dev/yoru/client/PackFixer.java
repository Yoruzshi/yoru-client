package dev.yoru.client;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Enumeration;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

/** Adds the min_format/max_format 26.x requires to resource packs in the resourcepacks folder that declare a pack_format above 64 without them (stops the "Error reading pack metadata" log spam). */
public final class PackFixer {
	private PackFixer() {}

	public static void runAsync() {
		Thread t = new Thread(PackFixer::run, "yoru-pack-fixer");
		t.setDaemon(true);
		t.start();
	}

	private static void run() {
		Path dir = FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
		if (!Files.isDirectory(dir)) return;
		try (Stream<Path> s = Files.list(dir)) {
			s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".zip")).forEach(PackFixer::fix);
		} catch (IOException e) { YoruClient.LOG.warn("PackFixer: could not list packs", e); }
	}

	private static void fix(Path zip) {
		Path tmp = zip.resolveSibling(zip.getFileName() + ".yorutmp");
		try {
			byte[] fixed;
			try (ZipFile z = new ZipFile(zip.toFile())) {
				ZipEntry e = z.getEntry("pack.mcmeta");
				if (e == null) return;
				JsonObject root = JsonParser.parseString(new String(z.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
				JsonObject pack = root.getAsJsonObject("pack");
				if (pack == null || pack.has("min_format")) return;
				int pf = pack.has("pack_format") ? pack.get("pack_format").getAsInt() : 0, lo = pf, hi = pf;
				if (pack.has("supported_formats") && pack.get("supported_formats").isJsonObject()) {
					var sf = pack.getAsJsonObject("supported_formats");
					if (sf.has("min_inclusive")) lo = sf.get("min_inclusive").getAsInt();
					if (sf.has("max_inclusive")) hi = sf.get("max_inclusive").getAsInt();
				}
				if (Math.max(pf, hi) <= 64) return; // nothing newer than 64 declared: nothing to add
				var min = new com.google.gson.JsonArray(); min.add(Math.min(lo, pf == 0 ? lo : pf)); min.add(0);
				var max = new com.google.gson.JsonArray(); max.add(Math.max(pf, hi)); max.add(0);
				pack.add("min_format", min); pack.add("max_format", max);
				fixed = root.toString().getBytes(StandardCharsets.UTF_8);
				try (OutputStream o = Files.newOutputStream(tmp); ZipOutputStream out = new ZipOutputStream(o)) {
					for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements();) {
						ZipEntry src = en.nextElement();
						out.putNextEntry(new ZipEntry(src.getName()));
						if (src.getName().equals("pack.mcmeta")) out.write(fixed);
						else if (!src.isDirectory()) z.getInputStream(src).transferTo(out);
						out.closeEntry();
					}
				}
			}
			Files.move(tmp, zip, StandardCopyOption.REPLACE_EXISTING);
			YoruClient.LOG.info("PackFixer: added min_format/max_format to {}", zip.getFileName());
		} catch (Exception e) { // e.g. the file is locked while the game has it open: it is retried on the next start
			try { Files.deleteIfExists(tmp); } catch (IOException ignored) {}
		}
	}
}
