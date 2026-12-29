package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Extra particles when you hit something. Also feeds Kill Effects. */
public class HitParticles extends Module {
	private final Setting.Mode type = add(new Setting.Mode("Particle", 0, "Crit", "Magic", "Hearts", "Stars", "Flame", "Soul", "Snow", "Sakura", "Color"));
	private final Setting.Color color = add(new Setting.Color("Color", 0.0f, true));
	private final Setting.Num amount = add(new Setting.Num("Amount", 12, 1, 40, 1));

	public HitParticles() {
		super("Hit Particles", "Every hit you land bursts into particles: crits, magic, hearts, stars, flames, snow or your own color.", Category.COSMETICS, false);
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && player == mc.player) {
				if (entity instanceof LivingEntity le) KillEffects.INSTANCE.target(le);
				if (isEnabled()) burst(entity);
			}
			return InteractionResult.PASS;
		});
	}

	private void burst(Entity e) {
		if (mc.level == null) return;
		for (int i = 0; i < amount.i(); i++) {
			double x = e.getX() + (Effects.R.nextDouble() - 0.5) * e.getBbWidth();
			double y = e.getY() + Effects.R.nextDouble() * e.getBbHeight();
			double z = e.getZ() + (Effects.R.nextDouble() - 0.5) * e.getBbWidth();
			mc.level.addParticle(Effects.particle(type.get(), color.rgb(255, i * 0.05f)), x, y, z,
					(Effects.R.nextDouble() - 0.5) * 0.3, Effects.R.nextDouble() * 0.2, (Effects.R.nextDouble() - 0.5) * 0.3);
		}
	}
}
