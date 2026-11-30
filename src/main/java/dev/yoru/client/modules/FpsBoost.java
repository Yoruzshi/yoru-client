package dev.yoru.client.modules;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

/**
 * One switch for more FPS, on servers and in singleplayer: lighter video settings per profile, and an
 * auto mode that lowers or raises render distance to hold your target FPS. Turning it off restores your settings.
 */
public class FpsBoost extends Module {
	private final Setting.Mode profile = add(new Setting.Mode("Profile", 1, "Balanced", "PvP", "Max FPS").segments());
	private final Setting.Bool auto = add(new Setting.Bool("Auto render distance", true));
	private final Setting.Num target = add(new Setting.Num("Target FPS", 120, 30, 300, 10));
	// per profile: render distance, simulation distance, entity distance, biome blend, particles
	private static final int[][] PROFILES = {{10, 8, 100, 2, 1}, {8, 6, 75, 0, 1}, {6, 5, 50, 0, 2}};
	private final Map<OptionInstance<?>, Object> saved = new LinkedHashMap<>();
	private int appliedProfile = -1, low, high;

	public FpsBoost() {
		super("FPS Boost", "More FPS on servers and singleplayer: lighter settings (no clouds, fewer particles, no shadows, unlimited frame rate) and auto render distance to hold your target FPS. Turning it off gives your old settings back.", Category.CLIENT, false);
	}

	@Override public void onEnable() { apply(); }

	@Override
	public void onDisable() {
		restore();
		appliedProfile = -1;
	}

	@Override
	public void onTick() {
		if (profile.index != appliedProfile) { restore(); apply(); }
		if (!auto.value || mc.level == null) return;
		// every tick: count seconds below / far above the target, then step the render distance by one
		int fps = mc.getFps(), max = PROFILES[profile.index][0];
		OptionInstance<Integer> rd = mc.options.renderDistance();
		low = fps < target.value - 10 ? low + 1 : 0;
		high = fps > target.value + 40 ? high + 1 : 0;
		if (low > 60 && rd.get() > 4) { rd.set(rd.get() - 1); low = 0; }
		if (high > 200 && rd.get() < max) { rd.set(rd.get() + 1); high = 0; }
	}

	private void apply() {
		Options o = mc.options;
		int[] p = PROFILES[profile.index];
		put(o.renderDistance(), p[0]);
		put(o.simulationDistance(), p[1]);
		put(o.entityDistanceScaling(), p[2] / 100.0);
		put(o.biomeBlendRadius(), p[3]);
		put(o.particles(), p[4] == 2 ? ParticleStatus.MINIMAL : ParticleStatus.DECREASED);
		put(o.cloudStatus(), CloudStatus.OFF);
		put(o.entityShadows(), false);
		put(o.enableVsync(), false);
		put(o.framerateLimit(), 260); // 260 = unlimited
		put(o.chunkSectionFadeInTime(), 0.0);
		put(o.vignette(), false);
		if (profile.index == 2) { put(o.ambientOcclusion(), false); put(o.improvedTransparency(), false); }
		appliedProfile = profile.index;
	}

	private <T> void put(OptionInstance<T> opt, T value) {
		saved.putIfAbsent(opt, opt.get());
		try { opt.set(value); } catch (RuntimeException ignored) {} // a value outside this version's range: keep the user's
	}

	@SuppressWarnings("unchecked")
	private void restore() {
		for (var e : saved.entrySet()) ((OptionInstance<Object>) e.getKey()).set(e.getValue());
		saved.clear();
	}
}
