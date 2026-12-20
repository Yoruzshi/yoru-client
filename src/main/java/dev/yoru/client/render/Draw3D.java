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

	/** Nested cube: outer edges, a smaller inner cube and a joint along each of the 8 corner diagonals. */
	public static void doubleCube(PoseStack.Pose p, VertexConsumer b, AABB a, double w, int c) {
		double in = Math.min(0.2, Math.min(a.getXsize(), Math.min(a.getYsize(), a.getZsize())) * 0.3);
		AABB inner = a.deflate(in);
		edges(p, b, a, w, c);
		edges(p, b, inner, w * 0.75, c);
		for (double x : new double[] {0, 1}) for (double y : new double[] {0, 1}) for (double z : new double[] {0, 1}) {
			double[] o = {x == 0 ? a.minX : a.maxX, y == 0 ? a.minY : a.maxY, z == 0 ? a.minZ : a.maxZ};
			double[] i = {x == 0 ? inner.minX : inner.maxX, y == 0 ? inner.minY : inner.maxY, z == 0 ? inner.minZ : inner.maxZ};
			tube(p, b, new double[][] {o, i}, new double[] {w * 0.6, w * 0.6}, 4, new int[] {c, c});
		}
	}

	/** Corner brackets only (no full edges): a short L on each of the box's 8 corners, like a target-lock ESP. */
	public static void corners(PoseStack.Pose p, VertexConsumer b, AABB a, double w, double len, int c) {
		double x0 = a.minX, y0 = a.minY, z0 = a.minZ, x1 = a.maxX, y1 = a.maxY, z1 = a.maxZ;
		double lx = Math.min(len, a.getXsize() / 2), ly = Math.min(len, a.getYsize() / 2), lz = Math.min(len, a.getZsize() / 2);
		for (double x : new double[] {x0, x1}) for (double y : new double[] {y0, y1}) for (double z : new double[] {z0, z1}) {
			double sx = x == x0 ? 1 : -1, sy = y == y0 ? 1 : -1, sz = z == z0 ? 1 : -1;
			box(p, b, new AABB(Math.min(x, x + sx * lx) - w, y - w, z - w, Math.max(x, x + sx * lx) + w, y + w, z + w), c);
			box(p, b, new AABB(x - w, Math.min(y, y + sy * ly) - w, z - w, x + w, Math.max(y, y + sy * ly) + w, z + w), c);
			box(p, b, new AABB(x - w, y - w, Math.min(z, z + sz * lz) - w, x + w, y + w, Math.max(z, z + sz * lz) + w), c);
		}
	}

	/** Cone between any two points (horns, ears, spikes). */
	public static void cone(PoseStack.Pose p, VertexConsumer b, double bx, double by, double bz, double tx, double ty, double tz, double r, int segs, int cBase, int cTip) {
		tube(p, b, new double[][] {{bx, by, bz}, {tx, ty, tz}}, new double[] {r, 0}, segs, new int[] {cBase, cTip});
	}

	/** Tube through points with per-point radius and color (curved horns, tails). */
	public static void tube(PoseStack.Pose p, VertexConsumer b, double[][] pts, double[] radii, int segs, int[] colors) {
		for (int k = 0; k + 1 < pts.length; k++) {
			double[] a = pts[k], c = pts[k + 1];
			double ax = c[0] - a[0], ay = c[1] - a[1], az = c[2] - a[2];
			double len = Math.sqrt(ax * ax + ay * ay + az * az);
			if (len < 1e-6) continue;
			ax /= len; ay /= len; az /= len;
			// two vectors perpendicular to the axis
			double ux, uy, uz;
			if (Math.abs(ay) < 0.9) { ux = az; uy = 0; uz = -ax; } else { ux = 0; uy = -az; uz = ay; }
			double ul = Math.sqrt(ux * ux + uy * uy + uz * uz); ux /= ul; uy /= ul; uz /= ul;
			double vx = ay * uz - az * uy, vy = az * ux - ax * uz, vz = ax * uy - ay * ux;
			for (int i = 0; i < segs; i++) {
				double t0 = Math.PI * 2 * i / segs, t1 = Math.PI * 2 * (i + 1) / segs;
				double c0 = Math.cos(t0), s0 = Math.sin(t0), c1 = Math.cos(t1), s1 = Math.sin(t1);
				double r0 = radii[k], r1 = radii[k + 1];
				quad(p, b,
						a[0] + (ux * c0 + vx * s0) * r0, a[1] + (uy * c0 + vy * s0) * r0, a[2] + (uz * c0 + vz * s0) * r0, colors[k],
						a[0] + (ux * c1 + vx * s1) * r0, a[1] + (uy * c1 + vy * s1) * r0, a[2] + (uz * c1 + vz * s1) * r0, colors[k],
						c[0] + (ux * c1 + vx * s1) * r1, c[1] + (uy * c1 + vy * s1) * r1, c[2] + (uz * c1 + vz * s1) * r1, colors[k + 1],
						c[0] + (ux * c0 + vx * s0) * r1, c[1] + (uy * c0 + vy * s0) * r1, c[2] + (uz * c0 + vz * s0) * r1, colors[k + 1]);
			}
		}
	}

	/** Filled polygon fanned from its first point (wings). */
	public static void fan(PoseStack.Pose p, VertexConsumer b, double[][] pts, int cRoot, int cEdge) {
		double[] o = pts[0];
		for (int i = 1; i + 1 < pts.length; i++) {
			double[] a = pts[i], c = pts[i + 1];
			quad(p, b, o[0], o[1], o[2], cRoot, a[0], a[1], a[2], cEdge, c[0], c[1], c[2], cEdge, o[0], o[1], o[2], cRoot);
		}
	}
}
