package dev.yoru.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.world.phys.AABB;

/** Tiny quad helpers for world-space effects. Everything is emitted double sided so culling never hides it. */
public final class Draw3D {
	private Draw3D() {}

	private static void v(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, int c) {
		b.addVertex(p, (float) x, (float) y, (float) z).setColor(c);
	}

	/** Quad a-b-c-d with per-vertex colors, both windings. */
	public static void quad(PoseStack.Pose p, VertexConsumer b,
			double ax, double ay, double az, int ca, double bx, double by, double bz, int cb,
			double cx, double cy, double cz, int cc, double dx, double dy, double dz, int cd) {
		v(p, b, ax, ay, az, ca); v(p, b, bx, by, bz, cb); v(p, b, cx, cy, cz, cc); v(p, b, dx, dy, dz, cd);
		v(p, b, dx, dy, dz, cd); v(p, b, cx, cy, cz, cc); v(p, b, bx, by, bz, cb); v(p, b, ax, ay, az, ca);
	}

	/** Flat horizontal ring between radii r1 and r2. */
	public static void ring(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, double r1, double r2, int segs, int cIn, int cOut) {
		for (int i = 0; i < segs; i++) {
			double a0 = Math.PI * 2 * i / segs, a1 = Math.PI * 2 * (i + 1) / segs;
			double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
			quad(p, b, x + c0 * r1, y, z + s0 * r1, cIn, x + c1 * r1, y, z + s1 * r1, cIn,
					x + c1 * r2, y, z + s1 * r2, cOut, x + c0 * r2, y, z + s0 * r2, cOut);
		}
	}

	/** Cone (china hat): base circle at y, tip at y + h. colors(i) lets the caller shade per segment. */
	public static void cone(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, double r, double h, int segs, java.util.function.IntUnaryOperator colors, int tip) {
		for (int i = 0; i < segs; i++) {
			double a0 = Math.PI * 2 * i / segs, a1 = Math.PI * 2 * (i + 1) / segs;
			int c0 = colors.applyAsInt(i), c1 = colors.applyAsInt(i + 1);
			quad(p, b, x + Math.cos(a0) * r, y, z + Math.sin(a0) * r, c0, x + Math.cos(a1) * r, y, z + Math.sin(a1) * r, c1,
					x, y + h, z, tip, x, y + h, z, tip);
		}
	}

	public static void box(PoseStack.Pose p, VertexConsumer b, AABB a, int c) {
		double x0 = a.minX, y0 = a.minY, z0 = a.minZ, x1 = a.maxX, y1 = a.maxY, z1 = a.maxZ;
		quad(p, b, x0, y0, z0, c, x1, y0, z0, c, x1, y1, z0, c, x0, y1, z0, c);
		quad(p, b, x0, y0, z1, c, x1, y0, z1, c, x1, y1, z1, c, x0, y1, z1, c);
		quad(p, b, x0, y0, z0, c, x0, y0, z1, c, x0, y1, z1, c, x0, y1, z0, c);
		quad(p, b, x1, y0, z0, c, x1, y0, z1, c, x1, y1, z1, c, x1, y1, z0, c);
		quad(p, b, x0, y1, z0, c, x1, y1, z0, c, x1, y1, z1, c, x0, y1, z1, c);
		quad(p, b, x0, y0, z0, c, x1, y0, z0, c, x1, y0, z1, c, x0, y0, z1, c);
	}

	/** The 12 edges of a box as thin bars (line render types are not stable across versions). */
	public static void edges(PoseStack.Pose p, VertexConsumer b, AABB a, double w, int c) {
		double x0 = a.minX, y0 = a.minY, z0 = a.minZ, x1 = a.maxX, y1 = a.maxY, z1 = a.maxZ;
		for (double y : new double[] {y0, y1}) for (double z : new double[] {z0, z1}) box(p, b, new AABB(x0, y - w, z - w, x1, y + w, z + w), c);
		for (double y : new double[] {y0, y1}) for (double x : new double[] {x0, x1}) box(p, b, new AABB(x - w, y - w, z0, x + w, y + w, z1), c);
		for (double x : new double[] {x0, x1}) for (double z : new double[] {z0, z1}) box(p, b, new AABB(x - w, y0, z - w, x + w, y1, z + w), c);
	}
}
