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
 * shortcut: ignores dynamic FOV effects (sprint/speed), so boxes drift a little while sprinting; upgrade by reading the real projection matrix.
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
		double[] v = view(p);
		return v == null ? null : toScreen(g, v);
	}

	// view-space: {right, up, forward}
	private static double[] view(Vec3 p) {
		var cam = Minecraft.getInstance().gameRenderer.mainCamera();
		Vec3 c = cam.position();
		double yaw = Math.toRadians(cam.yRot()), pitch = Math.toRadians(cam.xRot());
		double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy; // right x forward (x and z had the wrong sign, so boxes slid down/up when pitched)
		double dx = p.x - c.x, dy = p.y - c.y, dz = p.z - c.z;
		return new double[] {dx * rx + dz * rz, dx * ux + dy * uy + dz * uz, dx * fx + dy * fy + dz * fz};
	}

	private static double[] toScreen(GuiGraphicsExtractor g, double[] v) {
		double t = Math.tan(Math.toRadians(Minecraft.getInstance().options.fov().get()) / 2), w = g.guiWidth(), h = g.guiHeight();
		return new double[] {w / 2 * (1 + v[0] / (v[2] * t * w / h)), h / 2 * (1 - v[1] / (v[2] * t))};
	}

	/** A world-space line, clipped to the near plane, drawn as dots `th` px wide. */
	public static void line(GuiGraphicsExtractor g, Vec3 a, Vec3 b, int argb, int th) {
		double[] va = view(a), vb = view(b);
		double near = 0.05;
		if (va[2] < near && vb[2] < near) return;
		if (va[2] < near) va = lerp(va, vb, (near - va[2]) / (vb[2] - va[2]));
		else if (vb[2] < near) vb = lerp(vb, va, (near - vb[2]) / (va[2] - vb[2]));
		double[] sa = toScreen(g, va), sb = toScreen(g, vb);
		screenLine(g, sa[0], sa[1], sb[0], sb[1], argb, th);
	}

	private static double[] lerp(double[] a, double[] b, double t) {
		return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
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
		double[] v = view(to);
		if (v[2] < 0.05) { // behind you: point the line along the screen edge direction instead of drawing nothing
			double ang = Math.atan2(-v[1], v[0]), cx = g.guiWidth() / 2.0, cy = g.guiHeight() / 2.0, r = Math.min(cx, cy) - 14;
			screenLine(g, cx, cy, cx + Math.cos(ang) * r, cy + Math.sin(ang) * r, argb, th);
			return;
		}
		double[] s = toScreen(g, v);
		screenLine(g, g.guiWidth() / 2.0, g.guiHeight() / 2.0, s[0], s[1], argb, th);
	}

	public static void label(GuiGraphicsExtractor g, Vec3 at, String s, int argb) {
		double[] p = project(g, at);
		if (p == null) return;
		var f = Minecraft.getInstance().font;
		g.text(f, s, (int) p[0] - f.width(s) / 2, (int) p[1] - 4, argb);
	}
}
