package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.util.Render;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.AABB;

/**
 * Anatomical skeleton overlay: skull, eye sockets, spine, rib cage, pelvis,
 * paired long bones and bright joints. Geometry follows each player-model part.
 */
public class SkeletonChams extends Cosmetic {
	private final Setting.Num skinFade = add(new Setting.Num("Skin fade", 0.0, 0, 0.4, 0.02));
	// All geometry uses the same block-space units as the other Cosmetic renderers.
	private static final double[][] BOX = {
			{-0.25, -0.5, -0.25, 0.25, 0, 0.25}, {-0.25, 0, -0.125, 0.25, 0.75, 0.125},
			{-0.1875, -0.125, -0.125, 0.0625, 0.625, 0.125}, {-0.0625, -0.125, -0.125, 0.1875, 0.625, 0.125},
			{-0.125, 0, -0.125, 0.125, 0.75, 0.125}, {-0.125, 0, -0.125, 0.125, 0.75, 0.125}};

	public SkeletonChams() {
		super("Skeleton", "Anatomical skeleton drawn over the player skin, with an optional soft glow and selectable color.", 0.0f, 0.0f);
		saturation.value = 0.75;
		color.sat = 0.0f; // Neutral white by default; the shared palette sets saturation when a color is picked.
		opacity.value = 1;
		glow.value = false; // Keep the anatomical bones crisp by default; glow remains user-toggleable.
	}

	@Override public Part part() { return Part.LIMBS; }
	@Override public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {}

	private void line(PoseStack.Pose p, VertexConsumer b, double[][] pts, double radius, int color) {
		// Cosmetic geometry is authored in block-space units, matching Cosmetic's contract.
		double[] r = new double[pts.length]; int[] colors = new int[pts.length];
		java.util.Arrays.fill(r, radius); java.util.Arrays.fill(colors, color);
		if (glow.value) {
			double[] glowR = new double[pts.length]; int[] glowC = new int[pts.length];
			java.util.Arrays.fill(glowR, radius * 2.8);
			java.util.Arrays.fill(glowC, Render.alpha(color, 42));
			Draw3D.tube(p, b, pts, glowR, 8, glowC);
		}
		Draw3D.tube(p, b, pts, r, 8, colors);
	}

	/** Filled rounded bone/skull volume in the current model-part space. */
	private void ellipsoid(PoseStack.Pose p, VertexConsumer b, double cx, double cy, double cz,
			double rx, double ry, double rz, int color) {
		int rings = 8, segs = 16;
		for (int j = 0; j < rings; j++) {
			double v0 = -Math.PI / 2 + Math.PI * j / rings;
			double v1 = -Math.PI / 2 + Math.PI * (j + 1) / rings;
			for (int i = 0; i < segs; i++) {
				double u0 = Math.PI * 2 * i / segs, u1 = Math.PI * 2 * (i + 1) / segs;
				double[] a = {cx + rx*Math.cos(v0)*Math.cos(u0), cy + ry*Math.sin(v0), cz + rz*Math.cos(v0)*Math.sin(u0)};
				double[] d = {cx + rx*Math.cos(v0)*Math.cos(u1), cy + ry*Math.sin(v0), cz + rz*Math.cos(v0)*Math.sin(u1)};
				double[] cc = {cx + rx*Math.cos(v1)*Math.cos(u1), cy + ry*Math.sin(v1), cz + rz*Math.cos(v1)*Math.sin(u1)};
				double[] e = {cx + rx*Math.cos(v1)*Math.cos(u0), cy + ry*Math.sin(v1), cz + rz*Math.cos(v1)*Math.sin(u0)};
				Draw3D.quad(p, b, a[0],a[1],a[2],color, d[0],d[1],d[2],color,
						cc[0],cc[1],cc[2],color, e[0],e[1],e[2],color);
			}
		}
	}

	private void loop(PoseStack.Pose p, VertexConsumer b, double cx, double cy, double cz,
			double rx, double ry, double radius, int color) {
		double[][] pts = new double[17][3];
		for (int i = 0; i < 17; i++) {
			double a = Math.PI * 2 * i / 16.0;
			pts[i] = new double[] {cx + Math.cos(a) * rx, cy + Math.sin(a) * ry, cz};
		}
		line(p, b, pts, radius, color);
	}

	@Override
	public void limbGeometry(int part, PoseStack.Pose p, VertexConsumer b, AvatarRenderState st) {
		float t = time(st);
		int pink = col(part / 6f, 1, t);
		int core = RenderCore(pink);
		double[] x = BOX[part];
		double cx = (x[0] + x[3]) / 2, cy = (x[1] + x[4]) / 2;
		if (skinFade.value > 0) {
			int shell = ((int)(skinFade.value * 255) << 24) | 0xFFFFFF;
			Draw3D.box(p, b, new AABB(x[0], x[1], x[2], x[3], x[4], x[5]), shell);
		}
		if (part == 0) {
			// Solid rounded cranium, dark eye sockets and a defined jaw, like the supplied reference.
			ellipsoid(p, b, 0, -0.265, -0.105, 0.145, 0.18, 0.105, core);
			loop(p, b, 0, -0.27, -0.185, 0.145, 0.17, 0.028, pink);
			ellipsoid(p, b, -0.058, -0.275, -0.205, 0.043, 0.052, 0.018, 0xFF17131A);
			ellipsoid(p, b, 0.058, -0.275, -0.205, 0.043, 0.052, 0.018, 0xFF17131A);
			ellipsoid(p, b, 0, -0.17, -0.207, 0.018, 0.032, 0.012, 0xFF17131A);
			loop(p, b, 0, -0.08, -0.19, 0.095, 0.052, 0.024, pink);
			line(p, b, new double[][] {{-0.09,-0.04,-0.19},{-0.05,-0.015,-0.2},{0,-0.005,-0.2},{0.05,-0.015,-0.2},{0.09,-0.04,-0.19}}, 0.022, pink);
			return;
		}
		if (part == 1) {
			// Sternum and spine.
			line(p, b, new double[][] {{0,0.08,-0.15},{0,0.23,-0.16},{0,0.4,-0.16},{0,0.57,-0.15},{0,0.72,-0.13}}, 0.04, pink);
			// Five paired curved ribs around the chest.
			for (int i = 0; i < 5; i++) {
				double y = 0.13 + i * 0.105, w = 0.09 + i * 0.018;
				line(p, b, new double[][] {{0,y,-0.16},{-w*0.45,y-0.025,-0.17},{-w,y+0.015,-0.15},{-w*1.12,y+0.07,-0.13}}, 0.036, pink);
				line(p, b, new double[][] {{0,y,-0.16},{w*0.45,y-0.025,-0.17},{w,y+0.015,-0.15},{w*1.12,y+0.07,-0.13}}, 0.038, pink);
			}
			// Lower rib arch and pelvis.
			loop(p, b, 0, 0.69, -0.14, 0.17, 0.075, 0.035, pink);
			line(p, b, new double[][] {{-0.16,0.64,-0.14},{-0.12,0.76,-0.15},{0,0.79,-0.16},{0.12,0.76,-0.15},{0.16,0.64,-0.14}}, 0.03, pink);
			return;
		}
		// Paired long bones and bright joints for arms and legs.
		double z = -0.155, width = part < 4 ? 0.035 : 0.045;
		line(p, b, new double[][] {{cx-width, x[1]+0.08,z},{cx-width*0.7,cy,z-0.01},{cx-width*0.5,x[4]-0.08,z}}, 0.028, pink);
		line(p, b, new double[][] {{cx+width, x[1]+0.08,z},{cx+width*0.7,cy,z-0.01},{cx+width*0.5,x[4]-0.08,z}}, 0.021, pink);
		joint(p,b,cx,x[1]+0.04,z,pink);
		joint(p,b,cx,cy,z,pink);
		joint(p,b,cx,x[4]-0.04,z,pink);
	}

	private void joint(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, int color) {
		double r = 0.06; // rounded joint radius in block-space units
		if (glow.value) {
			int halo = Render.alpha(color, 42);
			Draw3D.box(p, b, new AABB(x-r*1.8,y-r*1.8,z-r*1.8,x+r*1.8,y+r*1.8,z+r*1.8), halo);
		}
		ellipsoid(p, b, x, y, z, r, r, r, color);
	}

	private static int RenderCore(int color) {
		return dev.yoru.client.util.Render.lerp(color, 0xFFFFFFFF, 0.45f);
	}
}
