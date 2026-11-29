package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Hats that move: a top hat with sparkles, a witch hat whose tip sways, a bouncing party hat, a wizard hat with orbiting stars and a propeller cap. */
public class Hat extends Cosmetic {
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Top Hat", "Witch", "Party", "Wizard", "Propeller"));
	private final Setting.Num size = add(new Setting.Num("Size", 1, 0.6, 1.5, 0.05));

	public Hat() { super("Hat", "A hat that moves with you: sparkling top hat, a witch hat whose tip sways as you walk, a bouncing party hat, a wizard hat with stars in orbit, or a propeller cap that spins.", 0.75f, 0.7f); }

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		double k = size.value, y = -0.5;
		int c = col(0, 1, t), dark = shade(c, 0.35f), band = col(0.5f, 1, t);
		switch (style.get()) {
			case "Witch", "Wizard" -> {
				boolean wiz = style.is("Wizard");
				Draw3D.ring(p, b, 0, y - 0.005, 0, 0, 0.42 * k, 32, wiz ? c : dark, wiz ? c : dark);
				double sway = Math.sin(t * 2.4) * 0.06 + s.walkAnimationSpeed * 0.12;
				double[][] pts = {{0, y, 0}, {0, y - 0.2 * k, 0.01}, {0.02, y - 0.38 * k, 0.05 + sway * 0.4}, {0.04, y - 0.5 * k, 0.16 + sway}, {0.03, y - 0.52 * k, 0.28 + sway * 1.3}};
				Draw3D.tube(p, b, pts, new double[] {0.27 * k, 0.18 * k, 0.1 * k, 0.05 * k, 0}, 16, new int[] {wiz ? c : dark, wiz ? c : dark, wiz ? band : dark, wiz ? band : dark, band});
				Draw3D.tube(p, b, new double[][] {{0, y - 0.01, 0}, {0, y - 0.06 * k, 0}}, new double[] {0.275 * k, 0.25 * k}, 16, new int[] {band, band});
				if (wiz) for (int i = 0; i < 5; i++) star(p, b, t * 1.4 + i * Math.PI * 2 / 5, 0.42 * k, y - 0.25 * k + Math.sin(t * 2 + i) * 0.05, t, i);
			}
			case "Party" -> {
				double bounce = Math.abs(Math.sin(t * 4)) * 0.04;
				int n = 16;
				for (int i = 0; i < n; i++) {
					double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
					int sc = (i / 2) % 2 == 0 ? c : col(0.6f, 1, t);
					Draw3D.quad(p, b, Math.cos(a0) * 0.18 * k, y, Math.sin(a0) * 0.18 * k, sc, Math.cos(a1) * 0.18 * k, y, Math.sin(a1) * 0.18 * k, sc,
							0, y - 0.42 * k - bounce, 0, sc, 0, y - 0.42 * k - bounce, 0, sc);
				}
				double py = y - 0.44 * k - bounce * 1.6;
				Draw3D.tube(p, b, new double[][] {{0, py + 0.04, 0}, {0, py, 0}, {0, py - 0.05, 0}}, new double[] {0.02, 0.055 * k, 0.01}, 10, new int[] {0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF});
			}
			case "Propeller" -> {
				Draw3D.tube(p, b, new double[][] {{0, y + 0.01, 0}, {0, y - 0.1 * k, 0}, {0, y - 0.15 * k, 0}}, new double[] {0.275 * k, 0.24 * k, 0.02}, 16, new int[] {c, col(0.5f, 1, t), c});
				Draw3D.quad(p, b, -0.26, y + 0.01, -0.26, band, 0.26, y + 0.01, -0.26, band, 0.26, y + 0.01, -0.4 * k, band, -0.26, y + 0.01, -0.4 * k, band); // visor
				double spin = t * 18;
				for (int i = 0; i < 3; i++) {
					double a = spin + i * Math.PI * 2 / 3, ca = Math.cos(a), sa = Math.sin(a), l = 0.3 * k, w = 0.05 * k;
					double py = y - 0.2 * k;
					Draw3D.quad(p, b, -sa * w, py, ca * w, 0xFFE8E8E8, ca * l - sa * w * 1.6, py, sa * l + ca * w * 1.6, col(i / 3f, 1, t),
							ca * l + sa * w * 1.6, py, sa * l - ca * w * 1.6, col(i / 3f, 1, t), sa * w, py, -ca * w, 0xFFE8E8E8);
				}
				Draw3D.tube(p, b, new double[][] {{0, y - 0.14 * k, 0}, {0, y - 0.22 * k, 0}}, new double[] {0.02, 0.02}, 6, new int[] {0xFFCCCCCC, 0xFFCCCCCC});
			}
			default -> { // top hat
				Draw3D.ring(p, b, 0, y - 0.005, 0, 0, 0.38 * k, 32, dark, dark);
				Draw3D.tube(p, b, new double[][] {{0, y, 0}, {0, y - 0.38 * k, 0}}, new double[] {0.24 * k, 0.25 * k}, 24, new int[] {dark, shade(c, 0.5f)});
				Draw3D.ring(p, b, 0, y - 0.38 * k, 0, 0, 0.25 * k, 24, shade(c, 0.5f), shade(c, 0.5f));
				Draw3D.tube(p, b, new double[][] {{0, y - 0.02, 0}, {0, y - 0.09 * k, 0}}, new double[] {0.245 * k, 0.245 * k}, 24, new int[] {band, band});
				for (int i = 0; i < 6; i++) {
					double a = t * 0.9 + i * 1.05, h = (t * 0.5 + i * 0.17) % 1;
					sparkle(p, b, Math.cos(a) * 0.32 * k, y - 0.1 - h * 0.45 * k, Math.sin(a) * 0.32 * k, 0.03 * (1 - h), col(i / 6f, (float) (1 - h), t));
				}
			}
		}
	}

	private void star(PoseStack.Pose p, VertexConsumer b, double a, double r, double y, float t, int i) {
		sparkle(p, b, Math.cos(a) * r, y, Math.sin(a) * r, 0.045, (col(i / 5f, 1, t) & 0xFF000000) | 0xFFE680);
	}

	/** Four-point sparkle made of two crossed diamonds. */
	private static void sparkle(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, double r, int c) {
		Draw3D.quad(p, b, x - r, y, z, c, x, y - r, z, 0xFFFFFFFF & c | 0xFFFFFF, x + r, y, z, c, x, y + r, z, c);
		Draw3D.quad(p, b, x, y, z - r, c, x, y - r, z, c | 0xFFFFFF, x, y, z + r, c, x, y + r, z, c);
	}

	private static int shade(int c, float m) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * m)), g = Math.min(255, (int) (((c >> 8) & 255) * m)), bl = Math.min(255, (int) ((c & 255) * m));
		return (c & 0xFF000000) | r << 16 | g << 8 | bl;
	}
}
