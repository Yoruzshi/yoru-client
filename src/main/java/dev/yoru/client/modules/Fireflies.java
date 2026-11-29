package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.particles.ParticleTypes;

/** Ambient fireflies floating around you. Client side, cheap vanilla particles. */
public class Fireflies extends Module {
	private final Setting.Num density = add(new Setting.Num("Density", 3, 1, 10, 1));
	private final Setting.Num range = add(new Setting.Num("Range", 10, 4, 24, 1));

	public Fireflies() { super("Fireflies", "Tiny glowing fireflies drift around you, like a calm summer night in any biome.", Category.WORLD, false); }

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || mc.isPaused()) return;
		var R = Effects.R;
		for (int i = 0; i < density.i(); i++) {
			if (R.nextFloat() > 0.5f) continue;
			double r = range.value;
			mc.level.addParticle(ParticleTypes.FIREFLY, mc.player.getX() + (R.nextDouble() - .5) * 2 * r,
					mc.player.getY() + R.nextDouble() * 4 - 0.5, mc.player.getZ() + (R.nextDouble() - .5) * 2 * r, 0, 0, 0);
		}
	}
}
