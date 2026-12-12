package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;

/** Scans for mob spawners and shines a tall beam straight up from each one, through walls. Same scan pattern as Storage/Light ESP. */
public class SpawnerBeam extends Module implements World3D.Renderer {
	private final Setting.Color color = add(new Setting.Color("Color", 0.33f, false));
	private final Setting.Num range = add(new Setting.Num("Range", 32, 8, 64, 1));

	private volatile List<BlockPos> hits = List.of();
	private int timer;

	public SpawnerBeam() { super("Spawner Beam", "Scans nearby loaded chunks and shines a tall beam up from any mob spawner, through walls.", Category.VISUALS, false); }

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
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		int outline = 0xFF000000 | (color.rgb(255, 0) & 0xFFFFFF);
		int beam = color.rgb(60, 0);
		for (BlockPos p : hits) {
			Draw3D.edges(pose, buf, new AABB(p).inflate(0.01), 0.02, outline);
			Draw3D.box(pose, buf, new AABB(p.getX() + 0.3, p.getY() + 1, p.getZ() + 0.3, p.getX() + 0.7, p.getY() + 320, p.getZ() + 0.7), beam);
		}
	}
}
