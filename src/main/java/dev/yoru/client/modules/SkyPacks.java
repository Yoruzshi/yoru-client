package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Pick which bundled pack provides your sky — either vanilla sun/moon/clouds/end sky, or a full OptiFine-style sky (rendered by the bundled Nuit mod) like most of your anime packs ship. Merged the same way as PvP Packs. */
public class SkyPacks extends Module {
	public static SkyPacks INSTANCE;
	private final Setting.Mode sky = add(PvpPacks.tiled("Sky"));
	private final Setting.Num intensity = add(new Setting.Num("Intensity", 1.0, 0.3, 2.0, 0.05));
	private final Setting.Color tint = add(new Setting.Color("Tint", 0.55f, false));
	private final Setting.Num tintStrength = add(new Setting.Num("Tint Strength", 0, 0, 1, 0.05));
	private int scan;

	public SkyPacks() {
		super("Sky Packs", "Picks which bundled pack provides your sky, sun, moon and clouds - including OptiFine-style custom skies (needs Nuit, bundled). Intensity/Tint re-color the sky's own images, baked in when the mix builds, no reload needed beyond that.", Category.SKY, true);
		INSTANCE = this;
		refresh();
	}

	private void refresh() { PvpPacks.set(sky, PvpPacks.packs(), PvpPacks.SKY_PROBE_ALL); }

	@Override
	public void onTick() {
		if (scan++ % 1200 == 0) refresh(); // was every 5s - rescanning + reopening every pack zip that often caused periodic stutter
		PvpPacks.setSky(sky.get());
		PvpPacks.setSkyAdjust(intensity.value, tint.hue, tintStrength.value);
	}

	@Override
	public void onDisable() { PvpPacks.setSky("Vanilla"); }
}
