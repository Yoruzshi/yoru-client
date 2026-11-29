package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class Horns extends Cosmetic {
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Demon", "Fire Horns", "Ram"));
	private final Setting.Num size = add(new Setting.Num("Size", 1, 0.5, 1.8, 0.05));
	private final Setting.Num flame = add(new Setting.Num("Flame size", 1, 0.3, 2, 0.05));

	public Horns() { super("Horns", "Curved horns that grow from your head. Fire Horns burn like the Roblox ones: dark horns and a roaring flame in the same color that streams behind you when you run.", 0f, 0.85f); }

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		double k = size.value;
		boolean fire = style.is("Fire Horns"), ram = style.is("Ram");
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
			for (int i = 0; i < pts.length; i++) {
				float f = i / (float) (pts.length - 1);
				cols[i] = fire ? shade(col(f, 1, t), 0.18f + 0.5f * f) : col(f * (ram ? 0.5f : 1), 1, t); // fire horns: charred base, glowing tips
			}
			Draw3D.tube(p, b, pts, radii, 10, cols);
			if (glow.value) {
				double[] gr = new double[radii.length];
				int[] gc = new int[radii.length];
				for (int i = 0; i < radii.length; i++) { gr[i] = radii[i] + 0.025; gc[i] = col(i / (float) (radii.length - 1), 0.22f, t); }
				gc[gc.length - 1] &= 0xFFFFFF;
				Draw3D.tube(p, b, pts, gr, 10, gc);
			}
			if (fire) {
				double[] tip = pts[pts.length - 1];
				flame(p, b, tip[0], tip[1], tip[2], 0.16 * flame.value * k, 0.045 * flame.value * k, t, side * 3.1, s.walkAnimationSpeed);
			}
		}
		// the big flame jet from the crown of the head
		if (fire) flame(p, b, 0, -0.52, 0.02, 0.85 * flame.value * k, 0.16 * flame.value * k, t, 0, s.walkAnimationSpeed);
	}

	/** A flickering flame column of crossed strips; it leans back the faster you move. */
	private void flame(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, double len, double w, float t, double seed, float move) {
		int n = 9;
		double lean = Math.min(1, move * 1.6);
		double[][] c = new double[n + 1][];
		double[] wd = new double[n + 1];
		for (int i = 0; i <= n; i++) {
			double f = i / (double) n;
			double flick = 1 + 0.25 * Math.sin(t * 13 + seed + f * 7) * Math.sin(t * 7.3 + seed * 2);
			double up = len * f * (1 - lean * 0.45) * flick, back = len * f * f * (0.15 + lean * 1.4);
			c[i] = new double[] {x + Math.sin(t * 8 + seed + f * 5) * 0.025 * f, y - up, z + back};
			wd[i] = w * Math.pow(1 - f, 0.75) * (0.8 + 0.4 * Math.sin(Math.PI * Math.min(1, f * 2.2))) * flick;
		}
		for (int i = 0; i < n; i++) {
			float f0 = i / (float) n, f1 = (i + 1) / (float) n;
			int c0 = heat(f0, t), c1 = heat(f1, t);
			double[] a = c[i], d = c[i + 1];
			Draw3D.quad(p, b, a[0] - wd[i], a[1], a[2], c0, a[0] + wd[i], a[1], a[2], c0, d[0] + wd[i + 1], d[1], d[2], c1, d[0] - wd[i + 1], d[1], d[2], c1);
			Draw3D.quad(p, b, a[0], a[1], a[2] - wd[i], c0, a[0], a[1], a[2] + wd[i], c0, d[0], d[1], d[2] + wd[i + 1], c1, d[0], d[1], d[2] - wd[i + 1], c1);
			// white-hot core in the lower half
			if (f0 < 0.45) {
				double cw = wd[i] * 0.4, cw1 = wd[i + 1] * 0.4;
				int h0 = (c0 & 0xFF000000) | 0xFFF6D8, h1 = (c1 & 0xFF000000) | 0xFFF6D8;
				Draw3D.quad(p, b, a[0] - cw, a[1], a[2] - 0.002, h0, a[0] + cw, a[1], a[2] - 0.002, h0, d[0] + cw1, d[1], d[2] - 0.002, f1 < 0.45 ? h1 : c1 & 0xFFFFFF, d[0] - cw1, d[1], d[2] - 0.002, f1 < 0.45 ? h1 : c1 & 0xFFFFFF);
			}
		}
	}

	/** Flame color: bright near the base, horn color in the body, fading out at the tip. */
	private int heat(float f, float t) {
		int c = col(f * 0.6f, Math.max(0, 1 - f * f) * 0.95f, t);
		float m = 1.6f - f;
		return shade(c, m);
	}

	private static int shade(int c, float m) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * m)), g = Math.min(255, (int) (((c >> 8) & 255) * m)), bl = Math.min(255, (int) ((c & 255) * m));
		return (c & 0xFF000000) | r << 16 | g << 8 | bl;
	}
}
