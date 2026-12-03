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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Scans around you (singleplayer only) for Ancient Debris and draws a box through walls. Rescans a few times a second. */
public class AncientDebrisESP extends Module implements World3D.Renderer {
	private final Setting.Color color = add(new Setting.Color("Color", 0.08f, false));
	private final Setting.Num range = add(new Setting.Num("Range", 24, 8, 48, 1));
	private final Setting.Num width = add(new Setting.Num("Width", 0.02, 0.005, 0.06, 0.005));

	private volatile List<BlockPos> hits = List.of();
	private int timer;

	public AncientDebrisESP() { super("Ancient Debris ESP", "Scans nearby loaded chunks and boxes any Ancient Debris you're near, through walls. Singleplayer only.", Category.VISUALS, false); }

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
		int y0 = Math.max(mc.level.getMinY(), py - r), y1 = Math.min(mc.level.getMaxY() - 1, py + r);
		for (int x = px - r; x <= px + r && found.size() < 400; x++)
			for (int z = pz - r; z <= pz + r && found.size() < 400; z++) {
				if (!mc.level.hasChunk(x >> 4, z >> 4)) continue;
				for (int y = y0; y <= y1 && found.size() < 400; y++) {
					pos.set(x, y, z);
					if (mc.level.getBlockState(pos).is(Blocks.ANCIENT_DEBRIS)) found.add(pos.immutable());
				}
			}
		hits = found;
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		int c = 0xFF000000 | (color.rgb(255, 0) & 0xFFFFFF);
		for (BlockPos p : hits) Draw3D.edges(pose, buf, new AABB(p).inflate(0.01), width.value, c);
	}
}
