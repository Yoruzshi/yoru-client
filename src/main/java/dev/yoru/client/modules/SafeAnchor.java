package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.Vec3;

/** Puts a block between you and a charged anchor, so its explosion reaches you far less. */
public class SafeAnchor extends Module {
	private final Setting.Num radius = add(new Setting.Num("Radius", 6, 3, 8, 1));
	private final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 2, 0, 10, 1));
	private int wait;

	public SafeAnchor() {
		super("Safe Anchor", "When a charged respawn anchor is near you, places a block (obsidian first) on the side facing you and on top, to soak up the explosion. Needs blocks in your hotbar. Made for anarchy - most servers ban this.", Category.COMBAT, false);
	}

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null || !p.isAlive() || mc.level.dimension() == Level.NETHER) return;
		if (wait++ < delay.f()) return;
		int r = radius.i();
		BlockPos me = p.blockPosition();
		for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) {
			BlockPos a = me.offset(dx, dy, dz);
			var st = mc.level.getBlockState(a);
			if (!st.is(Blocks.RESPAWN_ANCHOR) || st.getValue(RespawnAnchorBlock.CHARGE) == 0) continue;
			Vec3 away = p.position().subtract(Vec3.atCenterOf(a));
			Direction side = Direction.getApproximateNearest(away.x, 0, away.z);
			for (Direction f : new Direction[]{side, Direction.UP}) if (cover(a.relative(f), a)) { wait = 0; return; }
		}
	}

	/** Places a block at `at` by clicking a solid neighbour of it - never the anchor itself, clicking that would set it off. */
	private boolean cover(BlockPos at, BlockPos anchor) {
		if (!mc.level.getBlockState(at).isAir()) return false;
		int slot = Hotbar.find(s -> s.is(Items.OBSIDIAN));
		if (slot < 0) slot = Hotbar.find(s -> s.getItem() instanceof BlockItem && !s.is(Items.RESPAWN_ANCHOR) && !s.is(Items.GLOWSTONE) && !s.is(Items.END_CRYSTAL));
		if (slot < 0) return false;
		for (Direction d : Direction.values()) {
			BlockPos n = at.relative(d);
			if (n.equals(anchor) || mc.level.getBlockState(n).isAir() || !mc.level.getBlockState(n).isFaceSturdy(mc.level, n, d.getOpposite())) continue;
			Hotbar.select(slot);
			Hotbar.click(n, d.getOpposite());
			return true;
		}
		return false;
	}
}
