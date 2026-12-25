package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Esp2D;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Scans around you (singleplayer only) for Ancient Debris and draws a box through walls. Rescans a few times a second. */
public class AncientDebrisESP extends Module implements Esp2D.Overlay {
	private final Setting.Color color = add(new Setting.Color("Color", 0.08f, false));
	private final Setting.Num range = add(new Setting.Num("Range", 24, 8, 48, 1));

	private final Setting.Num width = add(new Setting.Num("Line width", 1, 1, 3, 1));
	private final Setting.Bool tracer = add(new Setting.Bool("Tracer line", true));

	private volatile List<BlockPos> hits = List.of();
	private int timer;

	public AncientDebrisESP() { super("Ancient Debris ESP", "Scans nearby loaded chunks and boxes any Ancient Debris you're near, through walls. Singleplayer only.", Category.COMBAT, false); }

	@Override
	public boolean singleplayerOnly() { return true; }

	@Override
	public void onDisable() { hits = List.of(); }

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || timer++ % 40 != 0) return;
		int r = range.i();
		int px = mc.player.getBlockX(), py = mc.player.getBlockY(), pz = mc.player.getBlockZ();
		List<BlockPos> found = new ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int minY = Math.max(mc.level.getMinY(), py - r), maxY = Math.min(mc.level.getMaxY() - 1, py + r);
		// chunk sections whose palette cannot hold debris are skipped without touching a block (the old brute force did up to 2M lookups in one tick)
		for (int cx = (px - r) >> 4; cx <= (px + r) >> 4 && found.size() < 400; cx++)
			for (int cz = (pz - r) >> 4; cz <= (pz + r) >> 4 && found.size() < 400; cz++) {
				var ch = mc.level.getChunkSource().getChunkNow(cx, cz);
				if (ch == null) continue;
				var secs = ch.getSections();
				for (int si = 0; si < secs.length && found.size() < 400; si++) {
					int sy = (ch.getMinSectionY() + si) << 4;
					if (sy + 15 < minY || sy > maxY) continue;
					var sec = secs[si];
					if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(st -> st.is(Blocks.ANCIENT_DEBRIS))) continue;
					for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int ly = 0; ly < 16; ly++) {
						int x = (cx << 4) + lx, z = (cz << 4) + lz, y = sy + ly;
						if (x < px - r || x > px + r || z < pz - r || z > pz + r || y < minY || y > maxY) continue;
						if (sec.getBlockState(lx, ly, lz).is(Blocks.ANCIENT_DEBRIS)) found.add(new BlockPos(x, y, z));
					}
				}
			}
		hits = found;
	}

	@Override
	public void draw2D(GuiGraphicsExtractor g) {
		int c = 0xFF000000 | (color.rgb(255, 0) & 0xFFFFFF), th = width.i();
		for (BlockPos p : hits) {
			AABB box = new AABB(p).inflate(0.01);
			Esp2D.box(g, box, c, th);
			Vec3 mid = box.getCenter();
			if (tracer.value) Esp2D.tracer(g, mid, c & 0xB0FFFFFF, 1);
			Esp2D.label(g, new Vec3(mid.x, box.maxY + 0.3, mid.z), "%s %dm".formatted("Debris", (int) mid.distanceTo(mc.player.position())), c);
		}
	}
}
