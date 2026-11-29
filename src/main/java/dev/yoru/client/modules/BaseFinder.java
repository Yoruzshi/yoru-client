package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Base finding for your own world. Scans loaded chunks (also underground) and marks the whole chunk when it looks like:
 * a chest stash, a farm (hoppers / spawners / redstone storage) or a big group of entities (mob farm, villagers, frames).
 */
public class BaseFinder extends Module implements World3D.Renderer {
	private final Setting.Num radius = add(new Setting.Num("Chunk radius", 8, 2, 16, 1));
	private final Setting.Bool stashes = add(new Setting.Bool("Stashes (chests)", true));
	private final Setting.Num stashMin = add(new Setting.Num("Stash min chests", 6, 2, 40, 1));
	private final Setting.Bool farms = add(new Setting.Bool("Farms (hoppers/spawners)", true));
	private final Setting.Num farmMin = add(new Setting.Num("Farm min hoppers", 4, 1, 40, 1));
	private final Setting.Bool entities = add(new Setting.Bool("Entity groups", true));
	private final Setting.Num entityMin = add(new Setting.Num("Entity min", 15, 4, 100, 1));
	private final Setting.Bool boxes = add(new Setting.Bool("Box each container", true));
	private final Setting.Num opacity = add(new Setting.Num("Opacity", 0.3, 0.1, 1, 0.05));

	private static final int STASH = 0xFFB13B, FARM = 0xFF3B6B, MOBS = 0xB06CFF;
	private record Hit(AABB box, int color) {}
	private record Mark(int cx, int cz, int color, String why) {}
	private volatile List<Hit> hits = List.of();
	private volatile List<Mark> marks = List.of();
	private int timer, lastMarks;

	public BaseFinder() { super("Base Finder", "Marks chunks with chest stashes, farms or big groups of entities, even underground.", Category.COMBAT, false); }

	@Override
	public boolean singleplayerOnly() { return true; }

	@Override
	public void onDisable() { hits = List.of(); marks = List.of(); lastMarks = 0; }

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || timer++ % 20 != 0) return; // rescan once a second
		List<Hit> h = new ArrayList<>();
		List<Mark> m = new ArrayList<>();
		int pcx = mc.player.getBlockX() >> 4, pcz = mc.player.getBlockZ() >> 4, r = radius.i();

		Map<Long, Integer> mobs = new HashMap<>();
		if (entities.value) for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof Player) continue;
			mobs.merge(key(e.getBlockX() >> 4, e.getBlockZ() >> 4), 1, Integer::sum);
		}

		for (int cx = pcx - r; cx <= pcx + r; cx++) for (int cz = pcz - r; cz <= pcz + r; cz++) {
			if (!mc.level.hasChunk(cx, cz)) continue;
			int chests = 0, farm = 0;
			for (BlockEntity be : mc.level.getChunk(cx, cz).getBlockEntities().values()) {
				int col = colorOf(be);
				if (col == 0) continue;
				if (be instanceof HopperBlockEntity) farm++;
				else if (be instanceof SpawnerBlockEntity) farm += 4;
				else chests++;
				if (boxes.value && h.size() < 3000) h.add(new Hit(new AABB(be.getBlockPos()).inflate(0.002), col));
			}
			int mobCount = mobs.getOrDefault(key(cx, cz), 0);
			if (stashes.value && chests >= stashMin.i()) m.add(new Mark(cx, cz, STASH, chests + " containers"));
			else if (farms.value && farm >= farmMin.i()) m.add(new Mark(cx, cz, FARM, "farm"));
			else if (entities.value && mobCount >= entityMin.i()) m.add(new Mark(cx, cz, MOBS, mobCount + " entities"));
		}
		hits = h;
		marks = m;
		if (m.size() > lastMarks) {
			Mark last = m.get(m.size() - 1);
			mc.player.sendSystemMessage(Component.literal("§d[Yoru] §fBase Finder: chunk " + last.cx + ", " + last.cz + " (§d" + last.why + "§f) at x " + (last.cx * 16 + 8) + " z " + (last.cz * 16 + 8)));
		}
		lastMarks = m.size();
	}

	private static long key(int cx, int cz) { return ((long) cx << 32) | (cz & 0xFFFFFFFFL); }

	private int colorOf(BlockEntity be) {
		if (be instanceof SpawnerBlockEntity) return FARM;
		if (be instanceof HopperBlockEntity) return 0xFF8A3B;
		if (be instanceof ShulkerBoxBlockEntity) return 0xC77DFF;
		if (be instanceof EnderChestBlockEntity) return 0x2EE6C8;
		if (be instanceof ChestBlockEntity) return STASH;
		if (be instanceof Container) return 0x9AA4B0;
		return 0;
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		if (mc.level == null || mc.player == null) return;
		int a = (int) (opacity.value * 255);
		for (Hit hit : hits) {
			Draw3D.box(pose, buf, hit.box, (a << 24) | hit.color);
			Draw3D.edges(pose, buf, hit.box, 0.01, 0xE0000000 | hit.color);
		}
		// whole chunk column: floor square at your height + corner pillars from bedrock up
		double y = mc.player.getY() + 0.05, bottom = mc.level.getMinY(), top = mc.player.getY() + 24;
		for (Mark mk : marks) {
			double x0 = mk.cx * 16, z0 = mk.cz * 16;
			AABB floor = new AABB(x0, y, z0, x0 + 16, y + 0.01, z0 + 16);
			Draw3D.box(pose, buf, floor, (Math.max(30, a / 3) << 24) | mk.color);
			Draw3D.edges(pose, buf, floor, 0.05, 0xE0000000 | mk.color);
			Draw3D.edges(pose, buf, new AABB(x0, bottom, z0, x0 + 16, top, z0 + 16), 0.06, 0x90000000 | mk.color);
		}
	}
}
