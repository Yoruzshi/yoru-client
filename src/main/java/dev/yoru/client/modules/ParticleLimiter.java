package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.server.level.ParticleStatus;

/** A friendlier front-end for the vanilla particle amount, as its own toggle. Restores your setting when disabled. */
public class ParticleLimiter extends Module {
	private final Setting.Mode amount = add(new Setting.Mode("Amount", 1, "All", "Decreased", "Minimal", "None"));
	private ParticleStatus saved;

	public ParticleLimiter() { super("Particle Limiter", "Caps particles to cut down on visual clutter and lag.", Category.CLIENT, false); }

	@Override public void onEnable() { saved = mc.options.particles().get(); apply(); }
	@Override public void onDisable() { mc.options.particles().set(saved); }

	@Override
	public void onTick() {
		apply();
	}

	private void apply() {
		if (amount.is("None")) mc.particleEngine.clearParticles(); // vanilla's lowest setting still spawns some, so wipe them as they appear
		mc.options.particles().set(switch (amount.get()) {
			case "Minimal", "None" -> ParticleStatus.MINIMAL;
			case "Decreased" -> ParticleStatus.DECREASED;
			default -> ParticleStatus.ALL;
		});
	}
}
