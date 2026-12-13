package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;

/** Boosts color vibrancy with a bundled, more-saturated texture pack - no shader, just a resource pack toggle. */
public class Saturation extends Module {
	private static final String ID = "file/BestSaturation.zip";

	public Saturation() { super("Saturation", "Toggles a bundled more-vibrant texture pack on top of everything else - a real resource pack, not a shader.", Category.WORLD, false); }

	@Override public void onEnable() { apply(true); }
	@Override public void onDisable() { apply(false); }

	private void apply(boolean on) {
		var rp = mc.options.resourcePacks;
		int at = rp.indexOf(ID);
		if (on && at < 0) rp.add(ID);
		else if (!on && at >= 0) rp.remove(ID);
		else return;
		// deferred to the next tick: doing the reload synchronously mid-click races the current frame's rendering and can crash the game outright.
		mc.execute(() -> {
			PackRepository repo = mc.getResourcePackRepository();
			repo.reload();
			Pack p = repo.getPack(ID);
			if (on && p != null && !p.getCompatibility().isCompatible() && !mc.options.incompatibleResourcePacks.contains(ID)) mc.options.incompatibleResourcePacks.add(ID);
			mc.options.loadSelectedResourcePacks(repo);
			mc.options.save();
			mc.reloadResourcePacks();
		});
	}
}
