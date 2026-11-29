package dev.yoru.client.modules;

import java.util.Comparator;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Attacks nearby targets. Singleplayer only (auto-off on servers). */
public class KillAura extends Module {
	private final Setting.Num range = add(new Setting.Num("Range", 3.5, 2, 6, 0.1));
	private final Setting.Mode reload = add(new Setting.Mode("Reload", 0, "Charged 100%", "CPS"));
	private final Setting.Num cps = add(new Setting.Num("CPS", 10, 1, 20, 1));
	private final Setting.Mode priority = add(new Setting.Mode("Priority", 0, "Closest", "Lowest HP", "Angle"));
	private final Setting.Bool monsters = add(new Setting.Bool("Monsters", true));
	private final Setting.Bool animals = add(new Setting.Bool("Animals", false));
	private final Setting.Bool players = add(new Setting.Bool("Players", false));
	private final Setting.Bool rotate = add(new Setting.Bool("Look at target", true));
	private final Setting.Bool walls = add(new Setting.Bool("Through walls", false));
	private long lastHit;

	public KillAura() { super("Kill Aura", "Hits mobs around you. Reload: wait full charge or by CPS.", Category.COMBAT, false); }

	@Override
	public boolean singleplayerOnly() { return true; }

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null || !mc.player.isAlive()) return;
		boolean ready = reload.is("CPS") ? System.currentTimeMillis() - lastHit >= 1000 / cps.value : mc.player.getAttackStrengthScale(0.5f) >= 1f;
		if (!ready) return;
		Vec3 eye = mc.player.getEyePosition();
		double r2 = range.value * range.value;
		LivingEntity target = null;
		Comparator<LivingEntity> cmp = switch (priority.get()) {
			case "Lowest HP" -> Comparator.comparingDouble(LivingEntity::getHealth);
			case "Angle" -> Comparator.comparingDouble(e -> angleTo(e));
			default -> Comparator.comparingDouble(e -> e.distanceToSqr(mc.player));
		};
		for (var e : mc.level.entitiesForRendering()) {
			if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive() || le.isInvulnerable()) continue;
			if (le.getEyePosition().distanceToSqr(eye) > r2 && le.position().distanceToSqr(eye) > r2) continue;
			if (!valid(le) || (!walls.value && !mc.player.hasLineOfSight(le))) continue;
			if (target == null || cmp.compare(le, target) < 0) target = le;
		}
		if (target == null) return;
		if (rotate.value) {
			Vec3 d = target.getBoundingBox().getCenter().subtract(eye);
			mc.player.setYRot((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f);
			mc.player.setXRot((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
		}
		mc.gameMode.attack(mc.player, target);
		mc.player.swing(InteractionHand.MAIN_HAND);
		lastHit = System.currentTimeMillis();
	}

	private boolean valid(LivingEntity e) {
		if (e instanceof Player) return players.value;
		MobCategory c = e.getType().getCategory();
		if (c == MobCategory.MONSTER) return monsters.value;
		return c != MobCategory.MISC && animals.value;
	}

	private double angleTo(LivingEntity e) {
		Vec3 d = e.position().subtract(mc.player.position());
		double yaw = Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG - 90;
		return Math.abs(Mth.wrapDegrees(yaw - mc.player.getYRot()));
	}
}
