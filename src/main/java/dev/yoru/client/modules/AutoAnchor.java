package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.Vec3;

/** Respawn-anchor PvP: places an anchor next to the closest target, charges it with glowstone and sets it off. Only explodes outside the Nether. */
public class AutoAnchor extends Module {
	private final Setting.Num range = add(new Setting.Num("Range", 4.5, 3, 6, 0.1));
	private final Setting.Num targetRange = add(new Setting.Num("Target range", 8, 4, 12, 1));
	private final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 3, 0, 10, 1));
	private final Setting.Num minDist = add(new Setting.Num("Keep away", 3.5, 2, 6, 0.5));
	private final Setting.Num minHealth = add(new Setting.Num("Stop below HP", 8, 0, 20, 1));
	private final Setting.Bool players = add(new Setting.Bool("Players", true));
	private final Setting.Bool mobs = add(new Setting.Bool("Mobs (to test it)", false));
	private int wait;

	public AutoAnchor() {
		super("Auto Anchor", "Places a respawn anchor next to the closest target, charges it with glowstone and explodes it. Needs an anchor and glowstone in your hotbar and does nothing in the Nether. Made for anarchy - most servers ban this.", Category.COMBAT, false);
	}

	/** One action on an anchor: charge it with glowstone, or - once charged - click it with anything else to set it off. */
	static boolean step(BlockPos a, double keepAway) {
		var p = net.minecraft.client.Minecraft.getInstance().player;
		var level = p.level();
		if (Vec3.atCenterOf(a).distanceTo(p.position()) < keepAway) return false;
		if (level.getBlockState(a).getValue(RespawnAnchorBlock.CHARGE) == 0) {
			int g = Hotbar.find(s -> s.is(Items.GLOWSTONE));
			if (g < 0) return false;
			Hotbar.select(g);
		} else {
			int o = Hotbar.find(s -> !s.is(Items.GLOWSTONE));
			if (o < 0) return false;
			Hotbar.select(o);
		}
		Hotbar.click(a, Direction.UP);
		return true;
	}

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null || !p.isAlive()) return;
		if (mc.level.dimension() == Level.NETHER || p.getHealth() <= minHealth.value) return;
		if (wait++ < delay.f()) return;
		LivingEntity target = null;
		for (LivingEntity o : mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(targetRange.value))) {
			if (o == p || !o.isAlive()) continue;
			if (o instanceof Player pl) { if (!players.value || Friends.is(pl.getGameProfile().name())) continue; }
			else if (!(mobs.value && o instanceof Mob)) continue;
			if (target == null || o.distanceToSqr(p) < target.distanceToSqr(p)) target = o;
		}
		if (target == null) return;
		Vec3 eye = p.getEyePosition();
		double r2 = range.value * range.value;
		BlockPos c = target.blockPosition(), anchor = null, support = null;
		double bestD = Double.MAX_VALUE;
		for (int dx = -3; dx <= 3; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -3; dz <= 3; dz++) {
			BlockPos b = c.offset(dx, dy, dz);
			var st = mc.level.getBlockState(b);
			Vec3 ctr = Vec3.atCenterOf(b);
			if (ctr.distanceToSqr(eye) > r2) continue;
			if (st.is(Blocks.RESPAWN_ANCHOR)) { anchor = b; continue; }
			if (st.isAir() || !st.isFaceSturdy(mc.level, b, Direction.UP)) continue;
			if (!mc.level.getBlockState(b.above()).isAir() || !mc.level.getBlockState(b.above(2)).isAir()) continue;
			if (ctr.distanceTo(p.position()) < minDist.value) continue;
			double d = ctr.distanceToSqr(target.position());
			if (d < bestD) { bestD = d; support = b; }
		}
		if (anchor != null) { if (step(anchor, minDist.value)) wait = 0; return; }
		int slot = Hotbar.find(s -> s.is(Items.RESPAWN_ANCHOR));
		if (support == null || slot < 0 || Hotbar.find(s -> s.is(Items.GLOWSTONE)) < 0) return;
		Hotbar.select(slot);
		Hotbar.click(support, Direction.UP);
		wait = 0;
	}
}
