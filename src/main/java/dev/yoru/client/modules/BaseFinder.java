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
import net.minecraft.world.phys.Vec3;

/**
 * Base finding for your own world. Scans loaded chunks (also underground) and marks the whole chunk when it looks like:
 * a chest stash, a farm (hoppers / spawners / redstone storage) or a big group of entities (mob farm, villagers, frames).
 */
public class BaseFinder extends Module implements World3D.Renderer {
	private final Setting.Num radius = add(new Setting.Num("Chunk radius", 8, 2, 16, 1));
	private final Setting.Bool stashes = add(new Setting.Bool("Stashes (chests)", true));
	private final Setting.Num stashMin = add(new Setting.Num("Stash min containers", 4, 2, 40, 1));
	private final Setting.Bool suspicious = add(new Setting.Bool("Suspicious chunks (blue)", true));
	private final Setting.Bool tracers = add(new Setting.Bool("Lines to stashes", true));
	private final Setting.Bool farms = add(new Setting.Bool("Farms (hoppers/spawners)", true));
	private final Setting.Num farmMin = add(new Setting.Num("Farm min hoppers", 3, 1, 40, 1));
	private final Setting.Bool entities = add(new Setting.Bool("Entity groups", true));
	private final Setting.Num entityMin = add(new Setting.Num("Entity min", 12, 4, 100, 1));
	private final Setting.Bool boxes = add(new Setting.Bool("Box each container", false));
	private final Setting.Num opacity = add(new Setting.Num("Opacity", 0.18, 0.1, 1, 0.05));
	private final Setting.Color stashColor = add(new Setting.Color("Stash color", 0.93f, false));
	private final Setting.Color susColor = add(new Setting.Color("Suspicious color", 0.6f, false));
	private final Setting.Bool borderOnly = add(new Setting.Bool("Border only", false));
	private final Setting.Bool beams = add(new Setting.Bool("Storage beams", true));
	private final Setting.Bool espTracers = add(new Setting.Bool("Storage tracers", false));

	private static final int STASH = 0xFF2A3A, FARM = 0xFF3B6B, MOBS = 0x3B8CFF, SUS = 0x3B8CFF;
	private record Hit(AABB box, int color) {}
	private record Beam(double x, double y, double z, int color) {}
	private volatile List<Beam> beamList = List.of();
	private record Mark(int cx, int cz, int color, String why) {}
	private volatile List<Hit> hits = List.of();
	private volatile List<Mark> marks = List.of();
	private int timer, lastMarks;
	private final java.util.Map<Long, Double> floorY = new java.util.HashMap<>();

	public BaseFinder() { super("Chunk Finder", "Scans the chunks around you, even underground. Chunk floors with stashes, farms or crowds light up, and lines point you to them.", Category.COMBAT, true); }

	@Override
	public boolean singleplayerOnly() { return true; }

	@Override
	public void onDisable() { hits = List.of(); marks = List.of(); beamList = List.of(); lastMarks = 0; floorY.clear(); }

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || timer++ % 20 != 0) return; // rescan once a second
		List<Hit> h = new ArrayList<>();
		List<Beam> bl = new ArrayList<>();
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
				if ((beams.value || espTracers.value) && bl.size() < 400 && !(be instanceof HopperBlockEntity))
					bl.add(new Beam(be.getBlockPos().getX() + 0.5, be.getBlockPos().getY(), be.getBlockPos().getZ() + 0.5, col));
			}
			int mobCount = mobs.getOrDefault(key(cx, cz), 0);
			if (stashes.value && chests >= stashMin.i()) m.add(new Mark(cx, cz, STASH, chests + " containers"));
			else if (farms.value && farm >= farmMin.i()) m.add(new Mark(cx, cz, SUS, "farm"));
			else if (entities.value && mobCount >= entityMin.i()) m.add(new Mark(cx, cz, SUS, mobCount + " entities"));
			else if (suspicious.value && (chests >= 2 || farm >= 1)) m.add(new Mark(cx, cz, SUS, "suspicious"));
		}
		hits = h;
		marks = m;
		Vec3 pp = mc.player.position();
		bl.sort(java.util.Comparator.comparingDouble(bm -> pp.distanceToSqr(bm.x, bm.y, bm.z)));
		beamList = bl;
		long stashCount = m.stream().filter(k -> k.color == STASH).count();
		if (stashCount > lastMarks) {
			Mark last = m.stream().filter(k -> k.color == STASH).reduce((a, b) -> b).orElseThrow();
			mc.player.sendSystemMessage(Component.literal("§d[Hoshi] §fChunk Finder: chunk " + last.cx + ", " + last.cz + " (§d" + last.why + "§f) at x " + (last.cx * 16 + 8) + " z " + (last.cz * 16 + 8)));
		}
		lastMarks = (int) stashCount;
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
		// chunk floor only (at your height), plus lines from your crosshair to stashes
		var cam = World3D.camera();
		var look = mc.player.getViewVector(pt);
		double sx = cam.x + look.x * 0.6, sy = cam.y + look.y * 0.6, sz = cam.z + look.z * 0.6;
		for (Mark mk : marks) {
			double x0 = mk.cx * 16, z0 = mk.cz * 16;
			// pinned where the chunk was first marked: following the player's height made the floor bob with every jump
			double y = floorY.computeIfAbsent(key(mk.cx, mk.cz), k -> Math.floor(mc.player.getY()) + 0.03);
			AABB floor = new AABB(x0, y, z0, x0 + 16, y + 0.02, z0 + 16);
			int mc2 = (mk.color == STASH ? stashColor : susColor).rgb(255, 0) & 0xFFFFFF;
			int fa = Math.max(0x22, Math.min(0xB0, (int) (opacity.value * 255 * 1.2)));
			// filled floor split into 16 one-block tiles with gaps, like a grid
			for (int i = 0; i < 4 && !borderOnly.value; i++) for (int j = 0; j < 4; j++) {
				AABB tile = new AABB(x0 + i * 4 + 0.08, y, z0 + j * 4 + 0.08, x0 + i * 4 + 3.92, y + 0.02, z0 + j * 4 + 3.92);
				Draw3D.box(pose, buf, tile, fa << 24 | mc2);
			}
			Draw3D.edges(pose, buf, floor, 0.04, 0xD0000000 | mc2);
			if (tracers.value && (mk.color == STASH || suspicious.value)) {
				int tc = (mk.color == STASH ? 0xE0 : 0x90) << 24 | mc2;
				Draw3D.tube(pose, buf, new double[][] {{sx, sy, sz}, {x0 + 8, y + 0.5, z0 + 8}}, new double[] {0.006, 0.05}, 4, new int[] {tc, tc});
			}
		}
		int shown = 0;
		for (Beam bm : beamList) {
			if (shown++ > 120) break;
			int c = bm.color == STASH ? stashColor.rgb(255, 0) & 0xFFFFFF : bm.color;
			if (beams.value) beam(pose, buf, bm.x, bm.y, bm.z, c);
			if (espTracers.value) Draw3D.tube(pose, buf, new double[][] {{sx, sy, sz}, {bm.x, bm.y + 0.5, bm.z}}, new double[] {0.004, 0.03}, 4, new int[] {0xB0000000 | c, 0xB0000000 | c});
		}
	}

	/** A glowing light pillar from the container straight up, so you see it rising out of the ground. */
	private static void beam(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, int c) {
		double top = y + 48, r = 0.09, rg = 0.22;
		int solid = 0xE0000000 | c, fade = c & 0xFFFFFF, soft = 0x50000000 | c;
		for (int side = 0; side < 4; side++) {
			double a0 = Math.PI / 2 * side + Math.PI / 4, a1 = a0 + Math.PI / 2;
			double x0 = x + Math.cos(a0) * r, z0 = z + Math.sin(a0) * r, x1 = x + Math.cos(a1) * r, z1 = z + Math.sin(a1) * r;
			Draw3D.quad(pose, buf, x0, y, z0, solid, x1, y, z1, solid, x1, top, z1, fade, x0, top, z0, fade);
			double gx0 = x + Math.cos(a0) * rg, gz0 = z + Math.sin(a0) * rg, gx1 = x + Math.cos(a1) * rg, gz1 = z + Math.sin(a1) * rg;
			Draw3D.quad(pose, buf, gx0, y, gz0, soft, gx1, y, gz1, soft, gx1, top, gz1, fade, gx0, top, gz0, fade);
		}
		Draw3D.ring(pose, buf, x, y + 1.02, z, 0.25, 0.42, 20, solid, soft);
	}
}
