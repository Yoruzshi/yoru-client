package dev.yoru.client.modules;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/** Shared particle picker for hit / kill effects. */
final class Effects {
	private Effects() {}
	static final RandomSource R = RandomSource.create();

	static ParticleOptions particle(String type, int rgb) {
		return switch (type) {
			case "Crit" -> ParticleTypes.CRIT;
			case "Magic" -> ParticleTypes.ENCHANTED_HIT;
			case "Hearts" -> ParticleTypes.HEART;
			case "Stars" -> ParticleTypes.END_ROD;
			case "Flame" -> ParticleTypes.FLAME;
			case "Soul" -> ParticleTypes.SOUL_FIRE_FLAME;
			case "Snow" -> ParticleTypes.SNOWFLAKE;
			case "Sakura" -> ParticleTypes.CHERRY_LEAVES;
			default -> new DustParticleOptions(rgb & 0xFFFFFF, 1.2f);
		};
	}
}
