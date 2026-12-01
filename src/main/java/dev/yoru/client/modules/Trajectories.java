package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.Vec3;

/** Draws a trail behind flying arrows and pearls, and marks exactly where a flying pearl/arrow will land. */
public class Trajectories extends Module implements dev.yoru.client.render.World3D.Renderer {
	private final Setting.Bool trail = add(new Setting.Bool("Arrow trail", true));
	private final Setting.Bool landing = add(new Setting.Bool("Landing spot", true));
	private final Setting.Color color = add(new Setting.Color("Color", 0.45f, false));

	private final Map<Integer, List<Vec3>> trails = new LinkedHashMap<>();
	private record Landing(Vec3 pos) {}
	private final Map<Integer, Landing> landings = new LinkedHashMap<>();

	public Trajectories() { super("Trajectories", "Trails behind flying arrows/pearls and an exact marker where they'll land.", Category.COMBAT, true); }

	@Override
	public void onDisable() { trails.clear(); landings.clear(); }

	@Override
	public void onTick() {
		if (mc.level == null) return;
		var alive = new java.util.HashSet<Integer>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof AbstractArrow) && !(e instanceof ThrownEnderpearl)) continue;
			alive.add(e.getId());
			if (trail.value) {
				List<Vec3> pts = trails.computeIfAbsent(e.getId(), k -> new ArrayList<>());
				pts.add(e.position());
				while (pts.size() > 40) pts.remove(0);
			}
			if (landing.value) landings.put(e.getId(), new Landing(predictLanding(e)));
		}
		trails.keySet().retainAll(alive);
		landings.keySet().retainAll(alive);
	}

	/** Steps the real flight physics (gravity+drag) forward tick by tick until it would enter a solid block. */
	private Vec3 predictLanding(Entity e) {
		boolean arrow = e instanceof AbstractArrow;
		double gravity = arrow ? 0.05 : 0.03, drag = 0.99;
		Vec3 pos = e.position(), vel = e.getDeltaMovement();
		for (int i = 0; i < 300; i++) {
			Vec3 next = pos.add(vel);
			BlockPos bp = new BlockPos((int) Math.floor(next.x), (int) Math.floor(next.y), (int) Math.floor(next.z));
			if (!mc.level.getBlockState(bp).isAir()) return pos;
			pos = next;
			vel = vel.multiply(drag, drag, drag).subtract(0, gravity, 0);
		}
		return pos;
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		int c = color.rgb(220, 0);
		if (trail.value) for (List<Vec3> pts : trails.values()) {
			if (pts.size() < 2) continue;
			double[][] line = new double[pts.size()][];
			int[] colors = new int[pts.size()];
			for (int i = 0; i < pts.size(); i++) {
				Vec3 v = pts.get(i);
				line[i] = new double[] {v.x, v.y, v.z};
				colors[i] = dev.yoru.client.render.World3D.fade(c, (i + 1f) / pts.size());
			}
			double[] radii = new double[pts.size()];
			java.util.Arrays.fill(radii, 0.035);
			Draw3D.tube(pose, buf, line, radii, 6, colors);
		}
		if (landing.value) for (Landing l : landings.values()) {
			Draw3D.ring(pose, buf, l.pos.x, l.pos.y + 0.02, l.pos.z, 0.18, 0.3, 20, c, 0x00000000 | (c & 0xFFFFFF));
			Draw3D.ring(pose, buf, l.pos.x, l.pos.y + 0.02, l.pos.z, 0.03, 0.08, 10, c, c);
		}
	}
}
