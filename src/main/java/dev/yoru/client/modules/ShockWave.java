package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** A ring of particles that spreads out along the floor when you jump and/or land. Visible to you only. */
public class ShockWave extends Module {
	private final Setting.Mode when = add(new Setting.Mode("When", 2, "Jump", "Land", "Both").segments());
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Colored dust", "Cloud", "Stars", "Flame", "Soul", "Sparks"));
	private final Setting.Color color = add(new Setting.Color("Color", 0.75f, false));
	private final Setting.Num size = add(new Setting.Num("Size", 5, 1, 12, 1));
	private final Setting.Num density = add(new Setting.Num("Density", 3, 1, 6, 1));
	private final Setting.Num rings = add(new Setting.Num("Rings", 2, 1, 3, 1));
	private final Setting.Num minFall = add(new Setting.Num("Min fall (blocks)", 1.5, 0, 6, 0.5));
	public static int waves; // counted for the gametest
	private boolean wasGround = true;
	private float fall;

	public ShockWave() {
		super("Shock Wave", "A ring spreads out along the floor when you jump or land - the harder the fall, the bigger the wave. Size, style, colour and rings change live. Only you see it.", Category.COSMETICS, false);
	}

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.level == null) return;
		boolean ground = p.onGround();
		if (wasGround && !ground && p.getDeltaMovement().y > 0 && !when.is("Land")) wave(1f);
		if (!wasGround && ground && !when.is("Jump") && fall >= minFall.value) wave(Math.min(2f, 0.7f + fall / 6f));
		if (!ground) fall = Math.max(fall, (float) p.fallDistance); else fall = 0;
		wasGround = ground;
	}

	private ParticleOptions particle() {
		return switch (style.get()) {
			case "Cloud" -> ParticleTypes.CLOUD;
			case "Stars" -> ParticleTypes.END_ROD;
			case "Flame" -> ParticleTypes.FLAME;
			case "Soul" -> ParticleTypes.SOUL_FIRE_FLAME;
			case "Sparks" -> ParticleTypes.ELECTRIC_SPARK;
			default -> new DustParticleOptions(color.rgb(0, 0) & 0xFFFFFF, 1.4f);
		};
	}

	private void wave(float power) {
		waves++;
		var p = mc.player;
		ParticleOptions opt = particle();
		int n = 18 * density.i();
		for (int r = 0; r < rings.i(); r++) {
			double speed = (0.06 + size.value * 0.03) * power * (1 - r * 0.3);
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n;
				double dx = Math.cos(a), dz = Math.sin(a);
				mc.level.addParticle(opt, p.getX() + dx * 0.5, p.getY() + 0.05 + r * 0.04, p.getZ() + dz * 0.5, dx * speed, 0.01, dz * speed);
			}
		}
	}
}
