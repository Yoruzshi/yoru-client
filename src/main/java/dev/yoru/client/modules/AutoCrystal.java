package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Crystal PvP helper: places end crystals on obsidian next to the closest player and breaks crystals in reach. */
public class AutoCrystal extends Module {
	private final Setting.Num range = add(new Setting.Num("Range", 4.5, 3, 6, 0.1));
	private final Setting.Num targetRange = add(new Setting.Num("Target range", 8, 4, 12, 1));
	private final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 2, 0, 10, 1));
	private final Setting.Bool players = add(new Setting.Bool("Players", true));
	private final Setting.Bool mobs = add(new Setting.Bool("Mobs (to test it)", false));
	private final Setting.Bool autoSwitch = add(new Setting.Bool("Switch to crystals", true));
	private final Setting.Num keepAway = add(new Setting.Num("Keep away", 3, 2, 6, 0.5));
	private final Setting.Num minHealth = add(new Setting.Num("Stop below HP", 6, 0, 20, 1));
	private int wait;

	public AutoCrystal() {
		super("Auto Crystal", "Places end crystals on obsidian near the closest player and breaks them. Needs obsidian or bedrock near the target and crystals in your hotbar. Made for anarchy / crystal PvP - most servers ban this.", Category.COMBAT, false);
	}

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null || !p.isAlive()) return;
		if (p.getHealth() <= minHealth.value) return; // a bad crystal trade at low health kills you
		if (wait++ < delay.f()) return;
		double r2 = range.value * range.value;
		Vec3 eye = p.getEyePosition();
		LivingEntity target = null;
		for (LivingEntity o : mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(targetRange.value))) {
			if (o == p || !o.isAlive()) continue;
			if (o instanceof Player pl) { if (!players.value || Friends.is(pl.getGameProfile().name())) continue; }
			else if (!(mobs.value && o instanceof Mob)) continue;
			if (target == null || o.distanceToSqr(p) < target.distanceToSqr(p)) target = o;
		}
		if (target == null) return;
		// break first: a crystal in reach next to the target
		for (var e : mc.level.getEntitiesOfClass(EndCrystal.class, p.getBoundingBox().inflate(range.value))) {
			if (e.position().distanceToSqr(eye) > r2 || e.distanceTo(target) > 6 || e.distanceTo(p) < keepAway.value) continue;
			Hotbar.look(e.position().add(0, 0.5, 0));
			mc.gameMode.attack(p, e);
			wait = 0;
			return;
		}
		InteractionHand hand = p.getMainHandItem().is(Items.END_CRYSTAL) ? InteractionHand.MAIN_HAND : p.getOffhandItem().is(Items.END_CRYSTAL) ? InteractionHand.OFF_HAND : null;
		if (hand == null && autoSwitch.value) {
			int slot = Hotbar.find(st -> st.is(Items.END_CRYSTAL));
			if (slot >= 0) { Hotbar.select(slot); hand = InteractionHand.MAIN_HAND; }
		}
		if (hand == null) return;
		BlockPos best = null;
		double bestD = Double.MAX_VALUE;
		BlockPos c = target.blockPosition();
		for (int dx = -3; dx <= 3; dx++) for (int dy = -2; dy <= 1; dy++) for (int dz = -3; dz <= 3; dz++) {
			BlockPos b = c.offset(dx, dy, dz);
			var st = mc.level.getBlockState(b);
			if (!st.is(Blocks.OBSIDIAN) && !st.is(Blocks.BEDROCK)) continue;
			if (!mc.level.getBlockState(b.above()).isAir() || !mc.level.getBlockState(b.above(2)).isAir()) continue;
			if (Vec3.atCenterOf(b).distanceToSqr(eye) > r2 || Vec3.atCenterOf(b).distanceTo(p.position()) < keepAway.value) continue;
			if (!mc.level.getEntities(null, new AABB(b.above())).isEmpty()) continue; // something already stands there
			double d = Vec3.atCenterOf(b).distanceToSqr(target.position());
			if (d < bestD) { bestD = d; best = b; }
		}
		if (best == null) return;
		Hotbar.look(Vec3.atCenterOf(best).add(0, 0.5, 0));
		mc.gameMode.useItemOn(p, hand, new BlockHitResult(Vec3.atCenterOf(best).add(0, 0.5, 0), Direction.UP, best, false));
		wait = 0;
	}
}
