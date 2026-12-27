package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Pick which bundled pack provides your sky — either vanilla sun/moon/clouds/end sky, or a full OptiFine-style sky (rendered by the bundled Nuit mod) like most of your anime packs ship. Merged the same way as PvP Packs. */
public class SkyPacks extends Module {
	public static SkyPacks INSTANCE;
	private final Setting.Mode sky = add(PvpPacks.tiled("Sky"));

	public Setting.Mode picker() { return sky; }

	public SkyPacks() {
		super("Sky Packs", "Picks which bundled pack provides your sky, sun, moon and clouds - including OptiFine-style custom skies (needs Nuit, bundled).", Category.SKY, true);
		INSTANCE = this;
		refresh();
	}

	/** Re-reads the packs folder (the menu calls this when it opens, so a pack added after launch shows up). */
	public void rescan() { refresh(); }

	private final Setting.Num drift = add(new Setting.Num("Sky drift (deg/s)", 1.5, 0, 6, 0.1));

	private String lastStamp;

	private void refresh() { String st = PvpPacks.stamp(); if (st.equals(lastStamp)) return; lastStamp = st; PvpPacks.set(sky, PvpPacks.packs(), PvpPacks.SKY_PROBE_ALL); dev.yoru.client.YoruClient.LOG.info("Sky Packs: {} skies found", sky.modes.length - 1); if (!preloaded) { preloaded = true; SkyPreview.preload(sky.modes.clone()); } }
	private boolean preloaded;

	@Override
	public void onTick() {
		// OptiFine cube skies apply instantly (own renderer); anything else still goes through the pack mix
		String sel = sky.get();
		InstantSky.drift = drift.f(); // live: read again every frame, nothing reloads
		PvpPacks.setSky(InstantSky.set(sel) == InstantSky.State.UNSUPPORTED ? sel : "Vanilla");
	}

	@Override
	public void onDisable() { InstantSky.set("Vanilla"); PvpPacks.setSky("Vanilla"); }
}
