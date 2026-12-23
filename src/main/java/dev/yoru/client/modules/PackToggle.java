package dev.yoru.client.modules;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import dev.yoru.client.YoruClient;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

/** Turns a single bundled resourcepack fully on/off by name, for simple one-click toggles like Low Fire / Low Shield. */
final class PackToggle {
	private PackToggle() {}

	/** First pack file/folder in resourcepacks whose name contains this (case-insensitive), excluding our own generated mix. */
	static String find(String contains) {
		try (Stream<Path> s = Files.list(PvpPacks.packsDir())) {
			return s.map(p -> p.getFileName().toString())
					.filter(n -> !n.equals(PvpPacks.MIX) && n.toLowerCase().contains(contains))
					.findFirst().orElse(null);
		} catch (IOException e) { return null; }
	}

	static void set(String name, boolean on) {
		if (name == null) return;
		Minecraft mc = Minecraft.getInstance();
		String id = "file/" + name;
		var rp = mc.options.resourcePacks;
		boolean had = rp.remove(id);
		if (on) rp.add(id); // last = highest priority
		String mix = "file/" + PvpPacks.MIX;
		if (rp.remove(mix)) rp.add(mix); // the PvP Packs mix must stay on top, or this pack would override the totem/sword you picked
		if (!on && !had) return;
		// deferred to the next tick: doing the reload synchronously mid-click races the current frame's rendering and can crash the game outright.
		mc.execute(() -> {
			PackRepository repo = mc.getResourcePackRepository();
			repo.reload();
			var pk = repo.getPack(id);
			// a pack from an older version is "incompatible": without this mark loadSelectedResourcePacks silently drops it and the toggle does nothing
			if (on && pk != null && !pk.getCompatibility().isCompatible() && !mc.options.incompatibleResourcePacks.contains(id)) mc.options.incompatibleResourcePacks.add(id);
			mc.options.loadSelectedResourcePacks(repo);
			mc.options.save();
			mc.reloadResourcePacks();
			YoruClient.LOG.info("Pack toggle: {} -> {}", name, on);
		});
	}
}
