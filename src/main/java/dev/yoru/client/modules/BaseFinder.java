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
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;

/** Base finding for your own world: highlights storage/spawners and marks chunks that look like bases. */
public class BaseFinder extends Module implements World3D.Renderer {
	private final Setting.Num radius = add(new Setting.Num("Chunk radius", 8, 2, 16, 1));
	private final Setting.Bool storage = add(new Setting.Bool("Storage boxes", true));
	private final Setting.Bool spawners = add(new Setting.Bool("Spawners", true));
	private final Setting.Bool chunks = add(new Setting.Bool("Mark base chunks", true));
	private final Setting.Num threshold = add(new Setting.Num("Base threshold", 6, 2, 40, 1));
	private final Setting.Num opacity = add(new Setting.Num("Opacity", 0.35, 0.1, 1, 0.05));

	private record Hit(AABB box, int color) {}
	private volatile List<Hit> hits = List.of();
	private volatile List<int[]> baseChunks = List.of();
	private int timer, lastBases;

	public BaseFinder() { super("Base Finder", "Highlights chests, shulkers, spawners and chunks full of storage.", Category.COMBAT, false); }

	@Override
	public boolean singleplayerOnly() { return true; }

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || timer++ % 20 != 0) return; // rescan once a second
		List<Hit> h = new ArrayList<>();
		List<int[]> bases = new ArrayList<>();
		int pcx = mc.player.getBlockX() >> 4, pcz = mc.player.getBlockZ() >> 4, r = radius.i();
		for (int cx = pcx - r; cx <= pcx + r; cx++) for (int cz = pcz - r; cz <= pcz + r; cz++) {
			if (!mc.level.hasChunk(cx, cz)) continue;
			int count = 0;
			for (BlockEntity be : mc.level.getChunk(cx, cz).getBlockEntities().values()) {
				int col = colorOf(be);
				if (col == 0) continue;
				if (!(be instanceof SpawnerBlockEntity)) count++;
				if ((be instanceof SpawnerBlockEntity ? spawners.value : storage.value) && h.size() < 2000) h.add(new Hit(new AABB(be.getBlockPos()).inflate(0.002), col));
			}
			if (count >= threshold.i()) bases.add(new int[] {cx, cz, count});
		}
		hits = h;
		baseChunks = bases;
		if (bases.size() > lastBases && chunks.value) mc.player.sendSystemMessage(Component.literal("§d[Yoru] §fBase Finder: " + bases.size() + " chunk(s) with lots of storage nearby"));
		lastBases = bases.size();
	}

	private int colorOf(BlockEntity be) {
		if (be instanceof SpawnerBlockEntity) return 0xFF4A5A;
		if (be instanceof ShulkerBoxBlockEntity) return 0xC77DFF;
		if (be instanceof EnderChestBlockEntity) return 0x2EE6C8;
		if (be instanceof ChestBlockEntity) return 0xFFB13B;
		if (be instanceof Container) return 0x9AA4B0;
		return 0;
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		int a = (int) (opacity.value * 255);
		for (Hit hit : hits) {
			Draw3D.box(pose, buf, hit.box, (a << 24) | hit.color);
			Draw3D.edges(pose, buf, hit.box, 0.01, 0xE0000000 | hit.color);
		}
		if (chunks.value && mc.player != null) {
			double y = mc.player.getY() + 0.05;
			for (int[] c : baseChunks) {
				double x0 = c[0] * 16, z0 = c[1] * 16;
				Draw3D.edges(pose, buf, new AABB(x0, y, z0, x0 + 16, y + 0.01, z0 + 16), 0.04, 0xD0FF3B6B);
				Draw3D.box(pose, buf, new AABB(x0, y, z0, x0 + 16, y + 0.01, z0 + 16), 0x30FF3B6B);
			}
		}
	}
}
