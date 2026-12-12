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

/** Scans around you for placed light sources (torches, lanterns, glowstone, etc) and boxes them through walls. Same scan pattern as Storage ESP. */
public class LightESP extends Module implements World3D.Renderer {
	private final Setting.Color color = add(new Setting.Color("Color", 0.12f, false));
	private final Setting.Num range = add(new Setting.Num("Range", 32, 8, 64, 1));
	private final Setting.Num width = add(new Setting.Num("Width", 0.02, 0.005, 0.06, 0.005));

	private volatile List<BlockPos> hits = List.of();
	private int timer;

	public LightESP() { super("Light ESP", "Scans nearby loaded chunks and boxes any placed light source (torches, lanterns, glowstone...), through walls.", Category.VISUALS, false); }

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
					if (isLight(mc.level.getBlockState(pos).getBlock())) found.add(pos.immutable());
				}
			}
		hits = found;
	}

	// shortcut: fixed list of common light sources instead of asking BlockState for its light level (API kept moving across MC versions)
	private static boolean isLight(net.minecraft.world.level.block.Block b) {
		return b == Blocks.TORCH || b == Blocks.WALL_TORCH || b == Blocks.SOUL_TORCH || b == Blocks.SOUL_WALL_TORCH
				|| b == Blocks.LANTERN || b == Blocks.SOUL_LANTERN || b == Blocks.GLOWSTONE || b == Blocks.SHROOMLIGHT
				|| b == Blocks.SEA_LANTERN || b == Blocks.JACK_O_LANTERN || b == Blocks.END_ROD || b == Blocks.BEACON
				|| b == Blocks.REDSTONE_LAMP || b == Blocks.GLOW_LICHEN || b == Blocks.CAMPFIRE || b == Blocks.SOUL_CAMPFIRE
				|| b == Blocks.MAGMA_BLOCK || b == Blocks.FIRE || b == Blocks.CRYING_OBSIDIAN || b == Blocks.ENDER_CHEST;
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		int c = 0xFF000000 | (color.rgb(255, 0) & 0xFFFFFF);
		for (BlockPos p : hits) Draw3D.edges(pose, buf, new AABB(p).inflate(0.01), width.value, c);
	}
}
