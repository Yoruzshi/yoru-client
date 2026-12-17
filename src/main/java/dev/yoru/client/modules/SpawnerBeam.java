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
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;

/** Scans for mob spawners and shines a tall beam straight up from each one, through walls. Same scan pattern as Storage/Light ESP. */
public class SpawnerBeam extends Module implements Esp2D.Overlay {
	private final Setting.Color color = add(new Setting.Color("Color", 0.33f, false));
	private final Setting.Num range = add(new Setting.Num("Range", 32, 8, 64, 1));

	private final Setting.Num width = add(new Setting.Num("Line width", 1, 1, 3, 1));
	private final Setting.Bool tracer = add(new Setting.Bool("Tracer line", true));

	private volatile List<BlockPos> hits = List.of();
	private int timer;

	public SpawnerBeam() { super("Spawner Beam", "Scans nearby loaded chunks and marks any mob spawner with a box, label and line to it, through walls.", Category.COMBAT, false); }

	@Override
	public void onDisable() { hits = List.of(); }

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || timer++ % 40 != 0) return;
		int r = range.i();
		int px = mc.player.getBlockX(), py = mc.player.getBlockY(), pz = mc.player.getBlockZ();
		List<BlockPos> found = new ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int y0 = Math.max(mc.level.getMinY(), py - r), y1 = Math.min(mc.level.getMaxY() - 1, py + r);
		for (int x = px - r; x <= px + r && found.size() < 100; x++)
			for (int z = pz - r; z <= pz + r && found.size() < 100; z++) {
				if (!mc.level.hasChunk(x >> 4, z >> 4)) continue;
				for (int y = y0; y <= y1 && found.size() < 100; y++) {
					pos.set(x, y, z);
					if (mc.level.getBlockEntity(pos) instanceof SpawnerBlockEntity) found.add(pos.immutable());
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
			Esp2D.label(g, new Vec3(mid.x, box.maxY + 0.3, mid.z), "%s %dm".formatted("Spawner", (int) mid.distanceTo(mc.player.position())), c);
		}
	}
}
