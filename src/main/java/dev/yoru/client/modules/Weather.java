package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.particles.ParticleTypes;

/** Forces real client-side weather (vanilla rain/thunder system - real droplets, sound, fog tint), ignoring what the server sends. */
public class Weather extends Module {
	public final Setting.Mode type = add(new Setting.Mode("Type", 0, "Clear", "Rain", "Thunder", "Snow", "Sandstorm", "Realistic Rain"));

	public Weather() { super("Weather", "Force real rain, thunder, clear skies, or a snow/sand particle storm client-side, no matter what the server has set.", Category.SKY, false); }

	@Override
	public void onTick() {
		if (mc.level == null) return;
		mc.level.setRainLevel(type.is("Clear") || type.is("Snow") || type.is("Sandstorm") ? 0f : 1f);
		mc.level.setThunderLevel(type.is("Thunder") ? 1f : 0f);
		if (mc.player == null || mc.isPaused()) return;
		var R = Effects.R;
		// vanilla rain only turns to snow in cold biomes - these two fake a storm anywhere with plain particles
		if (type.is("Snow")) for (int i = 0; i < 12; i++) spark(R, ParticleTypes.SNOWFLAKE);
		else if (type.is("Realistic Rain")) rain(R);
		else if (type.is("Sandstorm")) for (int i = 0; i < 12; i++) spark(R, ParticleTypes.WHITE_ASH);
	}

	/** Extra splashes on the ground around you plus slanted wind-driven streaks, on top of vanilla rain (also forced on above). */
	private void rain(net.minecraft.util.RandomSource R) {
		double r = 12;
		for (int i = 0; i < 14; i++) {
			double x = mc.player.getX() + (R.nextDouble() - .5) * 2 * r, z = mc.player.getZ() + (R.nextDouble() - .5) * 2 * r;
			int y = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
			if (y > mc.player.getY() + 6) continue; // under a roof or cave
			mc.level.addParticle(ParticleTypes.RAIN, x, y + 0.1, z, 0, 0, 0);
		}
	}

	private void spark(net.minecraft.util.RandomSource R, net.minecraft.core.particles.ParticleOptions p) {
		double r = 14, x = mc.player.getX() + (R.nextDouble() - .5) * 2 * r, z = mc.player.getZ() + (R.nextDouble() - .5) * 2 * r;
		mc.level.addParticle(p, x, mc.player.getY() + R.nextDouble() * 8, z, (R.nextDouble() - .5) * 0.1, -0.1, (R.nextDouble() - .5) * 0.1);
	}

	@Override
	public void onDisable() {
		// otherwise the forced level sticks around after turning the module off - the server doesn't keep pushing
		// weather updates on its own, so nothing else resets it.
		if (mc.level != null) { mc.level.setRainLevel(0f); mc.level.setThunderLevel(0f); }
	}
}
