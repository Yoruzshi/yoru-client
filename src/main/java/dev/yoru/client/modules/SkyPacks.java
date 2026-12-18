package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Pick which bundled pack provides your sky — either vanilla sun/moon/clouds/end sky, or a full OptiFine-style sky (rendered by the bundled Nuit mod) like most of your anime packs ship. Merged the same way as PvP Packs. */
public class SkyPacks extends Module {
	public static SkyPacks INSTANCE;
	private final Setting.Mode sky = add(PvpPacks.tiled("Sky"));
	private int scan;

	public Setting.Mode picker() { return sky; }

	public SkyPacks() {
		super("Sky Packs", "Picks which bundled pack provides your sky, sun, moon and clouds - including OptiFine-style custom skies (needs Nuit, bundled).", Category.SKY, true);
		INSTANCE = this;
		refresh();
	}

	private void refresh() { PvpPacks.set(sky, PvpPacks.packs(), PvpPacks.SKY_PROBE_ALL); }

	@Override
	public void onTick() {
		if (scan++ % 1200 == 0) refresh(); // was every 5s - rescanning + reopening every pack zip that often caused periodic stutter
		PvpPacks.setSky(sky.get());
	}

	@Override
	public void onDisable() { PvpPacks.setSky("Vanilla"); }
}
