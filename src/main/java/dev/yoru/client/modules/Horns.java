package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.util.Render;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class Horns extends Cosmetic {
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Demon", "Fire Horns", "Ram"));
	private final Setting.Num size = add(new Setting.Num("Size", 1, 0.5, 1.8, 0.05));
	private final Setting.Color flameColor = add(new Setting.Color("Flame color", 0.07f, false));
	private final Setting.Num flame = add(new Setting.Num("Flame size", 1.35, 0.3, 2.5, 0.05));

	public Horns() { super("Horns", "Curved horns that grow from your head. Fire Horns: thick charcoal horns with thorns, colored tips and a soft living flame rising between them. Pick the horn and flame colors apart.", 0f, 0.85f); }

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		double k = size.value;
		if (style.is("Fire Horns")) { fireHorns(p, b, s, t, k); return; }
		boolean ram = style.is("Ram");
		for (int side = -1; side <= 1; side += 2) {
			double[][] pts;
			double[] radii;
			if (ram) { // a curl that spirals back and down around the ear
				int n = 12;
				pts = new double[n][]; radii = new double[n];
				for (int i = 0; i < n; i++) {
					double f = i / (double) (n - 1), a = Math.toRadians(-120 + 430 * f), r = 0.17 * k * (1 - 0.55 * f);
					pts[i] = new double[] {side * (0.2 + 0.13 * k * f), -0.36 - Math.sin(a) * r, 0.04 + Math.cos(a) * r};
					radii[i] = (0.075 - 0.055 * f) * k;
				}
			} else {
				pts = new double[][] {{side * 0.17, -0.47, -0.1}, {side * (0.17 + 0.09 * k), -0.47 - 0.15 * k, -0.06}, {side * (0.17 + 0.16 * k), -0.47 - 0.28 * k, 0.04}, {side * (0.17 + 0.13 * k), -0.47 - 0.38 * k, 0.17 * k}};
				radii = new double[] {0.07 * k, 0.055 * k, 0.035 * k, 0};
			}
			int[] cols = new int[pts.length];
			for (int i = 0; i < pts.length; i++) cols[i] = col(i / (float) (pts.length - 1) * (ram ? 0.5f : 1), 1, t);
			Draw3D.tube(p, b, pts, radii, 10, cols);
			if (glow.value) glowTube(p, b, pts, radii, t);
		}
	}

	// ---------------------------------------------------------------- fire horns

	/** Horn spine (model space, right side): starts at the side of the head, bends out, then sweeps up to a point. */
	private static final double[][] SPINE = {{0.22, -0.30, 0.02}, {0.33, -0.36, 0.03}, {0.42, -0.47, 0.03}, {0.47, -0.63, 0.02}, {0.47, -0.80, 0.01}, {0.43, -0.96, 0.0}, {0.37, -1.10, -0.01}};
	private static final double[] SPINE_R = {0.085, 0.082, 0.074, 0.062, 0.047, 0.03, 0.0};

	private void fireHorns(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s, float t, double k) {
		int base = 0xFF2E2E33, band = 0xFF1B1B1F;
		for (int side = -1; side <= 1; side += 2) {
			int n = SPINE.length;
			double[][] pts = new double[n][];
			double[] radii = new double[n];
			int[] cols = new int[n];
			for (int i = 0; i < n; i++) {
				double f = i / (double) (n - 1);
				pts[i] = new double[] {side * SPINE[i][0] * (i == 0 ? 1 : k), -0.30 + (SPINE[i][1] + 0.30) * k, SPINE[i][2] * k};
				radii[i] = SPINE_R[i] * k;
				// charcoal up to the middle, then blending into the horn color at the tip
				float m = (float) Math.max(0, (f - 0.35) / 0.65);
				cols[i] = Render.lerp(base, shade(col((float) f, 1, t), 0.55f + 0.6f * m), m * m * 0.9f + (i == n - 1 ? 0.1f : 0));
			}
			Draw3D.tube(p, b, pts, radii, 8, cols);
			// thick bands around the base
			for (int i = 0; i < 2; i++) {
				double[] a = lerp(pts[i], pts[i + 1], 0.35), c = lerp(pts[i], pts[i + 1], 0.75);
				Draw3D.tube(p, b, new double[][] {a, c}, new double[] {radii[i] * 1.12, radii[i + 1] * 1.12}, 8, new int[] {band, band});
			}
			// thorns: outward and backward along the horn, longer toward the tip
			for (int i = 0; i < 9; i++) {
				double f = 0.12 + 0.8 * i / 8.0;
				int seg = Math.min(n - 2, (int) (f * (n - 1)));
				double r = f * (n - 1) - seg;
				double[] c = lerp(pts[seg], pts[seg + 1], r);
				double rad = SPINE_R[seg] * k * (1 - r) + SPINE_R[seg + 1] * k * r;
				double[] dir = i % 2 == 0 ? new double[] {side * 0.9, -0.35, 0.25} : new double[] {side * 0.25, -0.2, i % 4 == 1 ? 0.95 : -0.95};
				double len = (0.06 + 0.07 * f) * k;
				double[] tip = {c[0] + dir[0] * (rad + len), c[1] + dir[1] * (rad + len), c[2] + dir[2] * (rad + len)};
				double[] root = {c[0] + dir[0] * rad * 0.6, c[1] + dir[1] * rad * 0.6, c[2] + dir[2] * rad * 0.6};
				int tc = Render.lerp(band, shade(col((float) f, 1, t), 0.8f), (float) Math.max(0, f - 0.3));
				Draw3D.cone(p, b, root[0], root[1], root[2], tip[0], tip[1], tip[2], 0.018 * k, 4, band, tc);
			}
			if (glow.value) glowTube(p, b, pts, radii, t);
		}
		puffFlame(p, b, t, k * flame.value, s.walkAnimationSpeed);
	}

	/**
	 * A soft flame made of glowing puffs that rise, swell, drift and fade; each puff is a radial-gradient disc
	 * in three vertical planes so it reads as a volume from any side.
	 */
	private void puffFlame(PoseStack.Pose p, VertexConsumer b, float t, double k, float move) {
		float hue = flameColor.rainbow ? (t * 0.25f) % 1f : flameColor.hue;
		int edge = java.awt.Color.HSBtoRGB(hue, 0.95f * flameColor.satMul(), 1f) & 0xFFFFFF;
		int mid = java.awt.Color.HSBtoRGB(hue + 0.05f, 0.75f * flameColor.satMul(), 1f) & 0xFFFFFF;
		int core = java.awt.Color.HSBtoRGB(hue + 0.09f, 0.35f * flameColor.satMul(), 1f) & 0xFFFFFF;
		float op = (float) Math.min(1, opacity.value * 1.2);
		double lean = Math.min(1, move * 1.5);
		int n = 16;
		for (int i = 0; i < n; i++) {
			double seed = i * 12.9898;
			double f = ((i / (double) n) + t * 0.85) % 1.0; // age 0..1, puffs loop upward
			double y = -0.5 - f * 0.85 * k;
			double x = Math.sin(t * 3.1 + seed) * 0.05 * f * k;
			double z = Math.cos(t * 2.3 + seed) * 0.04 * f * k + lean * f * f * 0.5 * k;
			double r = (0.07 + 0.2 * Math.sin(Math.PI * Math.min(1, f * 1.15 + 0.08))) * k * (1 - 0.35 * f);
			float a = (float) (Math.min(1, f * 6) * Math.pow(1 - f, 1.3)) * op;
			int cc = mixRgb(core, mid, (float) Math.min(1, f * 1.6)), ce = mixRgb(mid, edge, (float) f);
			puff(p, b, x, y, z, r, alpha(cc, a * 0.85f), alpha(ce, 0));
		}
		// bright core column near the base
		for (int i = 0; i < 6; i++) {
			double f = ((i / 6.0) + t * 1.4) % 1.0;
			double y = -0.52 - f * 0.4 * k, r = 0.08 * k * (1 - f * 0.6);
			puff(p, b, Math.sin(t * 5 + i) * 0.015, y, lean * f * 0.15 * k, r, alpha(0xFFFFF4, (float) ((1 - f) * 0.8) * op), alpha(core, 0));
		}
	}

	private static void puff(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, double r, int center, int rim) {
		int seg = 10;
		for (int plane = 0; plane < 3; plane++) {
			double ang = Math.PI * plane / 3, ca = Math.cos(ang), sa = Math.sin(ang);
			for (int i = 0; i < seg; i++) {
				double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
				double u0 = Math.cos(a0) * r, v0 = Math.sin(a0) * r, u1 = Math.cos(a1) * r, v1 = Math.sin(a1) * r;
				Draw3D.quad(p, b, x, y, z, center, x + u0 * ca, y + v0, z + u0 * sa, rim, x + u1 * ca, y + v1, z + u1 * sa, rim, x, y, z, center);
			}
		}
	}

	private void glowTube(PoseStack.Pose p, VertexConsumer b, double[][] pts, double[] radii, float t) {
		double[] gr = new double[radii.length];
		int[] gc = new int[radii.length];
		for (int i = 0; i < radii.length; i++) { gr[i] = radii[i] + 0.025; gc[i] = col(i / (float) (radii.length - 1), 0.22f, t); }
		gc[gc.length - 1] &= 0xFFFFFF;
		Draw3D.tube(p, b, pts, gr, 10, gc);
	}

	private static double[] lerp(double[] a, double[] c, double r) { return new double[] {a[0] + (c[0] - a[0]) * r, a[1] + (c[1] - a[1]) * r, a[2] + (c[2] - a[2]) * r}; }

	private static int alpha(int rgb, float a) { return (Math.max(0, Math.min(255, (int) (a * 255))) << 24) | (rgb & 0xFFFFFF); }

	private static int mixRgb(int c1, int c2, float t) { return Render.lerp(0xFF000000 | c1, 0xFF000000 | c2, t) & 0xFFFFFF; }

	private static int shade(int c, float m) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * m)), g = Math.min(255, (int) (((c >> 8) & 255) * m)), bl = Math.min(255, (int) ((c & 255) * m));
		return (c & 0xFF000000) | r << 16 | g << 8 | bl;
	}
}
