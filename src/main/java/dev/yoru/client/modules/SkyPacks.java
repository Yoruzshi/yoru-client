package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Pick which bundled pack provides your sun/moon/clouds/end sky — pulled straight out of your anime/texture packs (e.g. Marin), merged the same way as PvP Packs. */
public class SkyPacks extends Module {
	public static SkyPacks INSTANCE;
	private final Setting.Mode sky = add(new Setting.Mode("Sky", 0, "Vanilla"));
	private int scan;

	public SkyPacks() { super("Sky Packs", "Picks which bundled pack provides your sky, sun, moon and clouds.", Category.SKY, true); INSTANCE = this; refresh(); }

	private void refresh() { PvpPacks.set(sky, PvpPacks.packs(), PvpPacks.SKY_PROBE); }

	@Override
	public void onTick() {
		if (scan++ % 100 == 0) refresh();
		PvpPacks.setSky(sky.get());
	}

	@Override
	public void onDisable() { PvpPacks.setSky("Vanilla"); }
}
