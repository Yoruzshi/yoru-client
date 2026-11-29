package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Effect when something you hit dies. */
public class KillEffects extends Module {
	public static KillEffects INSTANCE;
	private final Setting.Mode effect = add(new Setting.Mode("Effect", 0, "Soul Reaper", "Blood", "Sakura", "Glacial", "Spectre", "Flame Pillar", "Shockwave"));
	private final Setting.Color color = add(new Setting.Color("Color", 0.0f, false));
	private final Setting.Bool sound = add(new Setting.Bool("Sound", true));

	private LivingEntity target;
	private long hitAt;

	public KillEffects() {
		super("Kill Effects", "When something you hit falls, it goes out in style: Soul Reaper, Blood, Sakura, Glacial, Spectre and more.", Category.VISUALS, false);
		INSTANCE = this;
	}

	void target(LivingEntity e) { target = e; hitAt = System.currentTimeMillis(); }

	@Override
	public void onTick() {
		if (target == null || mc.level == null) return;
		if (System.currentTimeMillis() - hitAt > 4000) { target = null; return; }
		if (target.isDeadOrDying() || target.isRemoved()) { play(target.getX(), target.getY(), target.getZ(), target.getBbHeight()); target = null; }
	}

	/** Public so the HUD/test can preview it. */
	public void play(double x, double y, double z, double h) {
		if (mc.level == null) return;
		var R = Effects.R;
		switch (effect.get()) {
			case "Soul Reaper" -> spiral(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, h + 1.5, 60);
			case "Blood" -> { for (int i = 0; i < 50; i++) p(Effects.particle("Color", 0xB00010), x, y + R.nextDouble() * h, z, 0.35); }
			case "Sakura" -> { for (int i = 0; i < 40; i++) p(ParticleTypes.CHERRY_LEAVES, x, y + R.nextDouble() * h * 1.5, z, 0.25); }
			case "Glacial" -> { for (int i = 0; i < 50; i++) p(ParticleTypes.SNOWFLAKE, x, y + R.nextDouble() * h, z, 0.3); }
			case "Spectre" -> spiral(ParticleTypes.END_ROD, x, y, z, h + 2, 70);
			case "Flame Pillar" -> { for (int i = 0; i < 60; i++) mc.level.addParticle(ParticleTypes.FLAME, x + (R.nextDouble() - .5) * .4, y + i * 0.05, z + (R.nextDouble() - .5) * .4, 0, 0.05, 0); }
			default -> { // Shockwave
				for (int i = 0; i < 48; i++) {
					double a = Math.PI * 2 * i / 48;
					mc.level.addParticle(Effects.particle("Color", color.rgb(255, i / 48f)), x, y + 0.1, z, Math.cos(a) * 0.4, 0, Math.sin(a) * 0.4);
				}
			}
		}
		if (sound.value) mc.level.playLocalSound(x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.6f, false);
	}

	private void spiral(ParticleOptions o, double x, double y, double z, double h, int n) {
		for (int i = 0; i < n; i++) {
			double t = i / (double) n, a = t * Math.PI * 6;
			mc.level.addParticle(o, x + Math.cos(a) * 0.6 * (1 - t), y + t * h, z + Math.sin(a) * 0.6 * (1 - t), 0, 0.02, 0);
		}
	}

	private void p(ParticleOptions o, double x, double y, double z, double spread) {
		var R = Effects.R;
		mc.level.addParticle(o, x, y, z, (R.nextDouble() - .5) * spread, R.nextDouble() * spread * 0.6, (R.nextDouble() - .5) * spread);
	}
}
