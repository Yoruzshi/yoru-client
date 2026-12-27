package dev.yoru.client.render;

import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Through-wall ESP drawn as a screen overlay: world points are projected by hand and lines are drawn as GUI fills, so
 * it never depends on the 3D depth buffer (the world render types are depth-tested and hide behind walls).
 * Projects with the camera's real matrices (see World3D.captureMatrices), so FOV changes, sprint FOV and the window aspect are exact.
 */
public final class Esp2D {
	private Esp2D() {}

	/** Implemented by modules that draw a through-wall overlay. */
	public interface Overlay { void draw2D(GuiGraphicsExtractor g); }

	public static void drawAll(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || mc.gui.screen() != null) return;
		for (Module m : ModuleManager.MODULES) if (m instanceof Overlay o && m.isEnabled()) o.draw2D(g);
	}

	/** Projects a world point to GUI coordinates; null if behind the camera. */
	public static double[] project(GuiGraphicsExtractor g, Vec3 p) {
		double[] c = clip(p);
		return c[3] < NEAR ? null : toScreen(g, c);
	}

	private static final double NEAR = 0.05;

	/** Clip-space {x, y, z, w}. Uses the game's real camera matrices; the hand-made view math below is only a fallback. */
	private static double[] clip(Vec3 p) {
		if (dev.yoru.client.render.World3D.hasMatrices()) {
			var v = dev.yoru.client.render.World3D.clip(p.x, p.y, p.z);
			return new double[] {v.x, v.y, v.z, v.w};
		}
		double[] v = view(p);
		var mc = Minecraft.getInstance();
		double t = Math.tan(Math.toRadians(mc.options.fov().get()) / 2), aspect = (double) mc.getWindow().getWidth() / mc.getWindow().getHeight();
		return new double[] {v[0] / (t * aspect), v[1] / t, 0, v[2]};
	}

	// view-space: {right, up, forward}
	private static double[] view(Vec3 p) {
		var cam = Minecraft.getInstance().gameRenderer.mainCamera();
		Vec3 c = cam.position();
		double yaw = Math.toRadians(cam.yRot()), pitch = Math.toRadians(cam.xRot());
		double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
		double dx = p.x - c.x, dy = p.y - c.y, dz = p.z - c.z;
		return new double[] {dx * rx + dz * rz, dx * ux + dy * uy + dz * uz, dx * fx + dy * fy + dz * fz};
	}

	private static double[] toScreen(GuiGraphicsExtractor g, double[] c) {
		return new double[] {g.guiWidth() / 2.0 * (1 + c[0] / c[3]), g.guiHeight() / 2.0 * (1 - c[1] / c[3])};
	}

	/** A world-space line, clipped to the near plane, drawn as dots `th` px wide. */
	public static void line(GuiGraphicsExtractor g, Vec3 a, Vec3 b, int argb, int th) {
		double[] va = clip(a), vb = clip(b);
		if (va[3] < NEAR && vb[3] < NEAR) return;
		if (va[3] < NEAR) va = lerp(va, vb, (NEAR - va[3]) / (vb[3] - va[3]));
		else if (vb[3] < NEAR) vb = lerp(vb, va, (NEAR - vb[3]) / (va[3] - vb[3]));
		double[] sa = toScreen(g, va), sb = toScreen(g, vb);
		screenLine(g, sa[0], sa[1], sb[0], sb[1], argb, th);
	}

	private static double[] lerp(double[] a, double[] b, double t) {
		return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, a[3] + (b[3] - a[3]) * t};
	}

	public static void screenLine(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1, int argb, int th) {
		double dx = x1 - x0, dy = y1 - y0, len = Math.max(Math.abs(dx), Math.abs(dy));
		if (len > 4000 || Double.isNaN(len)) return;
		int n = (int) Math.ceil(len / th);
		for (int i = 0; i <= n; i++) {
			double t = n == 0 ? 0 : (double) i / n;
			int x = (int) Math.round(x0 + dx * t), y = (int) Math.round(y0 + dy * t);
			g.fill(x, y, x + th, y + th, argb);
		}
	}

	/** The 12 edges of a block-sized box, through walls. */
	public static void box(GuiGraphicsExtractor g, AABB a, int argb, int th) {
		double[] xs = {a.minX, a.maxX}, ys = {a.minY, a.maxY}, zs = {a.minZ, a.maxZ};
		for (double y : ys) for (double z : zs) line(g, new Vec3(xs[0], y, z), new Vec3(xs[1], y, z), argb, th);
		for (double y : ys) for (double x : xs) line(g, new Vec3(x, y, zs[0]), new Vec3(x, y, zs[1]), argb, th);
		for (double x : xs) for (double z : zs) line(g, new Vec3(x, ys[0], z), new Vec3(x, ys[1], z), argb, th);
	}

	/** Line from the crosshair to a point, only the part in front of the camera. */
	public static void tracer(GuiGraphicsExtractor g, Vec3 to, int argb, int th) {
		double[] c = clip(to);
		if (c[3] < NEAR) { // behind you: point the line along the screen edge direction instead of drawing nothing
			double ang = Math.atan2(-c[1], c[0]), cx = g.guiWidth() / 2.0, cy = g.guiHeight() / 2.0, r = Math.min(cx, cy) - 14;
			screenLine(g, cx, cy, cx + Math.cos(ang) * r, cy + Math.sin(ang) * r, argb, th);
			return;
		}
		double[] s = toScreen(g, c);
		screenLine(g, g.guiWidth() / 2.0, g.guiHeight() / 2.0, s[0], s[1], argb, th);
	}

	/** Text over a world point. Skipped when the point is behind you or off screen (it used to mirror into view). */
	public static void label(GuiGraphicsExtractor g, Vec3 at, String s, int argb) {
		double[] p = project(g, at);
		if (p == null || p[0] < -200 || p[0] > g.guiWidth() + 200 || p[1] < -20 || p[1] > g.guiHeight() + 20) return;
		var f = Minecraft.getInstance().font;
		g.text(f, s, (int) p[0] - f.width(s) / 2, (int) p[1] - 4, argb);
	}
}
