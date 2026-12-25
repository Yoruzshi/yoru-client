package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * Wings built like real ones: feathered wings are a bone chain with layered feathers
 * (primaries, secondaries, tertials, coverts); demon and dragon wings are finger bones
 * with a scalloped membrane; the butterfly has fore/hind wings with veins and spots.
 * Everything is laid out on a flat (u = outward, v = down) plane, then lifted and swept.
 */
public class Wings extends Cosmetic {
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Angel", "Bird", "Hummingbird", "Demon", "Dragon", "Butterfly", "Fairy", "Crystal", "Phoenix", "Skeletal"));
	private final Setting.Num size = add(new Setting.Num("Size", 1.0, 0.4, 1.6, 0.05));
	private final Setting.Num speed = add(new Setting.Num("Flap speed", 1, 0, 3, 0.1));
	private final Setting.Num spread = add(new Setting.Num("Spread", 0.85, 0, 1, 0.05));

	private PoseStack.Pose p;
	private VertexConsumer b;
	private int side;
	private double k, lift, sweep, bend;

	public Wings() { super("Wings", "Wings that live on your back: feathers that overlap like a real bird's, leathery demon and dragon wings, or a painted butterfly. They breathe, flap and fold.", 0.55f, 0.15f); }

	@Override public Part part() { return Part.BODY; }

	@Override
	public void geometry(PoseStack.Pose pose, VertexConsumer buf, AvatarRenderState s) {
		p = pose; b = buf;
		float t = time(s);
		String st = style.get();
		double sp = speed.value * switch (st) { case "Hummingbird" -> 9; case "Butterfly" -> 2.2; case "Fairy" -> 7; case "Bird" -> 1.6; case "Phoenix" -> 1.2; case "Crystal" -> 0.5; default -> 1; };
		k = size.value * switch (st) { case "Hummingbird" -> 0.6; case "Dragon" -> 1.25; case "Bird" -> 0.9; case "Fairy" -> 0.75; case "Phoenix" -> 1.15; case "Skeletal" -> 1.1; default -> 1; };
		double ph = t * 3.2 * sp;
		int ghosts = (st.equals("Hummingbird") || st.equals("Fairy")) && speed.value > 0 ? 3 : 1; // motion blur for very fast wings
		for (int g = 0; g < ghosts; g++) {
			double phase = ph - g * 0.55;
			float am = g == 0 ? 1f : 0.28f / g;
			double open = 0.25 + spread.value * 0.7;
			sweep = Math.toRadians(50 - open * 45 + (st.equals("Butterfly") || st.equals("Fairy") ? 30 : 16) * Math.sin(phase));
			lift = Math.toRadians(-8 - 14 * Math.sin(phase + 0.4) * (st.equals("Butterfly") ? 0.3 : 1));
			bend = 0.12 + 0.15 * Math.sin(phase - 0.8);
			for (side = -1; side <= 1; side += 2) {
				switch (st) {
					case "Demon" -> membrane(t, am, false);
					case "Dragon" -> membrane(t, am, true);
					case "Butterfly" -> butterfly(t, am);
					case "Fairy" -> fairy(t, am);
					case "Crystal" -> crystal(t, am);
					case "Skeletal" -> membrane(t, am, true);
					default -> feathers(t, am, st);
				}
			}
		}
	}

	/** Plane (u, v, depth) to body space. */
	private double[] at(double u, double v, double d) {
		u *= k; v *= k;
		double cl = Math.cos(lift), sl = Math.sin(lift);
		double U = u * cl - v * sl, V = u * sl + v * cl;
		double sw = sweep + bend * Math.max(0, U);
		return new double[] {side * (0.06 + U * Math.cos(sw)), 0.18 + V, 0.15 + U * Math.sin(sw) + d};
	}

	private void tri(double[] a, int ca, double[] c, int cc, double[] e, int ce) {
		Draw3D.quad(p, b, a[0], a[1], a[2], ca, c[0], c[1], c[2], cc, e[0], e[1], e[2], ce, e[0], e[1], e[2], ce);
	}

	private void quad(double[] a, int ca, double[] c, int cc, double[] e, int ce, double[] f, int cf) {
		Draw3D.quad(p, b, a[0], a[1], a[2], ca, c[0], c[1], c[2], cc, e[0], e[1], e[2], ce, f[0], f[1], f[2], cf);
	}

	private static int shade(int c, float m) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * m)), g = Math.min(255, (int) (((c >> 8) & 255) * m)), bl = Math.min(255, (int) ((c & 255) * m));
		return (c & 0xFF000000) | r << 16 | g << 8 | bl;
	}

	// ---------------------------------------------------------------- feathers

	/** Bone chain: shoulder, elbow, wrist, tip. */
	private static final double[][] ARM = {{0, 0}, {0.32, -0.22}, {0.66, -0.3}, {0.98, -0.16}};

	private static double[] along(double f) { // f in 0..3 over the bone chain
		int i = Math.min(2, (int) f);
		double r = f - i;
		return new double[] {ARM[i][0] + (ARM[i + 1][0] - ARM[i][0]) * r, ARM[i][1] + (ARM[i + 1][1] - ARM[i][1]) * r};
	}

	private void feathers(float t, float am, String st) {
		boolean bird = st.equals("Bird"), hum = st.equals("Hummingbird"), fire = st.equals("Phoenix");
		double narrow = hum ? 0.55 : bird ? 0.8 : 1;
		// tertials + secondaries along the upper arm and forearm
		int sec = hum ? 5 : 11;
		for (int i = 0; i < sec; i++) {
			double f = 0.3 + 1.7 * i / (sec - 1);
			double len = (hum ? 0.28 : 0.42) + 0.12 * i / sec;
			feather(along(f), Math.toRadians(100 - 8.0 * i / sec), len, 0.11 * narrow, 0.000, t, am, 0.35f + 0.3f * i / sec, 0.75f);
		}
		// primaries fan out from the hand, longest near the tip
		int pri = hum ? 9 : bird ? 8 : fire ? 13 : 10;
		for (int i = 0; i < pri; i++) {
			double r = i / (double) (pri - 1);
			double f = 2.0 + 0.95 * r;
			double ang = Math.toRadians(88 - 78 * r);
			double len = (hum ? 0.62 : 0.5) + (hum ? 0.12 : 0.22) * Math.sin(r * Math.PI * 0.85) + (bird ? 0.08 * r : 0) + (fire ? 0.3 * r * r : 0); // phoenix: long flame-tipped primaries
			double w = (bird ? 0.075 : 0.1) * narrow * (1 - 0.3 * r);
			feather(along(f), ang, len, w, 0.004, t, am, 0.65f + 0.35f * (float) r, bird ? 0.6f : 0.85f);
		}
		// two rows of coverts hide the feather bases
		int cov = hum ? 8 : 14;
		for (int row = 0; row < 2; row++) {
			for (int i = 0; i < cov; i++) {
				double f = 0.15 + 2.75 * i / (cov - 1);
				double ang = Math.toRadians(f < 2 ? 98 : 98 - (f - 2) * 70);
				double len = (row == 0 ? 0.24 : 0.14) * (hum ? 0.7 : 1);
				feather(along(f), ang, len, 0.09 * narrow, 0.008 + row * 0.004, t, am, (float) f / 3f, row == 0 ? 0.9f : 1f);
			}
		}
		// rounded leading edge over the bones
		for (int i = 0; i < 3; i++) {
			double[] a = ARM[i], c = ARM[i + 1];
			int ca = shade(col(i / 3f, am, t), 1.05f), cc = shade(col((i + 1) / 3f, am, t), 1.05f);
			quad(at(a[0], a[1] - 0.035, 0.016), ca, at(c[0], c[1] - 0.03, 0.016), cc, at(c[0], c[1] + 0.05, 0.016), cc, at(a[0], a[1] + 0.06, 0.016), ca);
		}
	}

	/** One tapered feather: dark quill base, lighter vane, pointed tip; glow adds a soft halo copy. */
	private void feather(double[] base, double ang, double len, double w, double d, float t, float am, float along, float bright) {
		double dx = Math.cos(ang), dy = Math.sin(ang), nx = -dy, ny = dx;
		double bx = base[0], by = base[1];
		double[][] o = {
				{bx, by}, {bx + dx * len * 0.25 + nx * w * 0.45, by + dy * len * 0.25 + ny * w * 0.45},
				{bx + dx * len * 0.78 + nx * w * 0.5, by + dy * len * 0.78 + ny * w * 0.5}, {bx + dx * len, by + dy * len},
				{bx + dx * len * 0.78 - nx * w * 0.4, by + dy * len * 0.78 - ny * w * 0.4}, {bx + dx * len * 0.25 - nx * w * 0.35, by + dy * len * 0.25 - ny * w * 0.35}};
		int cBase = shade(col(along, am, t), 0.55f * bright), cMid = shade(col(along, am, t), bright), cTip = shade(col(along + 0.1f, am, t), 1.15f * bright);
		quad(at(o[0][0], o[0][1], d), cBase, at(o[1][0], o[1][1], d), cMid, at(o[4][0], o[4][1], d), cMid, at(o[5][0], o[5][1], d), cMid);
		quad(at(o[1][0], o[1][1], d), cMid, at(o[2][0], o[2][1], d), cTip, at(o[3][0], o[3][1], d), cTip, at(o[4][0], o[4][1], d), cMid);
		// quill: a thin bright line down the middle
		double q = 0.006;
		quad(at(bx + nx * q, by + ny * q, d + 0.001), cBase, at(bx + dx * len * 0.9 + nx * q * 0.3, by + dy * len * 0.9 + ny * q * 0.3, d + 0.001), shade(cTip, 1.2f),
				at(bx + dx * len * 0.9 - nx * q * 0.3, by + dy * len * 0.9 - ny * q * 0.3, d + 0.001), shade(cTip, 1.2f), at(bx - nx * q, by - ny * q, d + 0.001), cBase);
		if (glow.value && len > 0.3) {
			int g0 = col(along, 0.22f * am, t), g1 = col(along, 0f, t);
			double gw = w * 1.9, gl = len * 1.1;
			quad(at(bx, by, d - 0.006), g0, at(bx + dx * gl * 0.5 + nx * gw, by + dy * gl * 0.5 + ny * gw, d - 0.006), g1,
					at(bx + dx * gl, by + dy * gl, d - 0.006), g1, at(bx + dx * gl * 0.5 - nx * gw, by + dy * gl * 0.5 - ny * gw, d - 0.006), g1);
		}
	}

	// ---------------------------------------------------------------- membrane wings

	private void membrane(float t, float am, boolean dragon) {
		boolean bare = style.get().equals("Skeletal"); // bones only, no skin
		double[] sh = {0, 0}, el = {0.3, -0.3}, wr = {0.6, -0.42};
		double[][] tips = dragon
				? new double[][] {{1.05, -0.62}, {1.12, -0.2}, {1.0, 0.18}, {0.78, 0.48}, {0.48, 0.66}}
				: new double[][] {{1.0, -0.55}, {1.05, -0.1}, {0.85, 0.3}, {0.55, 0.55}};
		int bone = shade(col(0.2f, am, t), 0.45f), boneHi = shade(col(0.5f, am, t), 0.7f);
		// membrane panels between fingers with a scalloped trailing edge
		double[] root = {0.12, 0.42};
		for (int i = 0; i < tips.length && !bare; i++) {
			double[] a = i == 0 ? root : tips[tips.length - i], c = tips[tips.length - i - 1];
			double mx = (a[0] + c[0]) / 2, my = (a[1] + c[1]) / 2;
			double[] m = {mx + (wr[0] - mx) * 0.28, my + (wr[1] - my) * 0.28}; // edge sags toward the wrist
			float fa = i / (float) tips.length, fc = (i + 1) / (float) tips.length;
			int cw = shade(col(0.1f, am, t), 0.6f), ca = col(fa, am, t), cc = col(fc, am, t), cm = shade(col((fa + fc) / 2, am, t), 0.85f);
			tri(at(wr[0], wr[1], 0), cw, at(a[0], a[1], 0), ca, at(m[0], m[1], 0), cm);
			tri(at(wr[0], wr[1], 0), cw, at(m[0], m[1], 0), cm, at(c[0], c[1], 0), cc);
		}
		// inner panel from shoulder/elbow down to the body
		int cIn = shade(col(0f, am, t), 0.7f);
		if (!bare) {
			quad(at(sh[0], sh[1], 0), cIn, at(el[0], el[1], 0), cIn, at(wr[0], wr[1], 0), shade(col(0.1f, am, t), 0.6f), at(root[0], root[1], 0), col(0f, am, t));
			quad(at(sh[0], sh[1], 0), cIn, at(root[0], root[1], 0), col(0f, am, t), at(0.02, 0.4, 0), cIn, at(0.02, 0.05, 0), cIn);
		}
		// bones: arm + fingers, thicker on dragons
		double r = dragon ? 0.032 : 0.024;
		if (bare) { bone = 0xFFCFC8B0; boneHi = 0xFFF2EEDD; r = 0.03; }
		bone(new double[][] {sh, el, wr}, new double[] {r * 1.3, r * 1.15, r}, bone, boneHi);
		for (double[] tip : tips) bone(new double[][] {wr, tip}, new double[] {r * 0.8, r * 0.25}, bone, boneHi);
		// claw on the wrist, spikes along a dragon's arm
		double[] w3 = at(wr[0], wr[1], 0.01), c3 = at(wr[0] + 0.03, wr[1] - 0.14, 0.01);
		Draw3D.cone(p, b, w3[0], w3[1], w3[2], c3[0], c3[1], c3[2], r * 0.9, 6, bone, boneHi);
		if (dragon) for (int i = 1; i <= 3; i++) {
			double f = i / 4.0;
			double ux = sh[0] + (wr[0] - sh[0]) * f, vy = sh[1] + (wr[1] - sh[1]) * f - (f < 0.5 ? f * 0.3 : (1 - f) * 0.2);
			double[] s0 = at(ux, vy, 0.01), s1 = at(ux - 0.02, vy - 0.11, 0.03);
			Draw3D.cone(p, b, s0[0], s0[1], s0[2], s1[0], s1[1], s1[2], 0.022, 5, bone, boneHi);
		}
		if (glow.value) for (double[] tip : tips) {
			double[] g = at(tip[0], tip[1], 0);
			Draw3D.cone(p, b, g[0], g[1], g[2], g[0], g[1] - 0.001, g[2], 0.05 * k, 8, col(1, 0.35f * am, t), col(1, 0, t));
		}
	}

	private void bone(double[][] pts, double[] radii, int c, int hi) {
		double[][] w = new double[pts.length][];
		int[] cs = new int[pts.length];
		for (int i = 0; i < pts.length; i++) { w[i] = at(pts[i][0], pts[i][1], 0.012); cs[i] = i == 0 ? c : hi; }
		double[] rr = radii.clone();
		for (int i = 0; i < rr.length; i++) rr[i] *= k;
		Draw3D.tube(p, b, w, rr, 6, cs);
	}

	// ---------------------------------------------------------------- fairy / crystal

	/** Four slender dragonfly-style wings: two long fore wings, two short hind wings, each a veined teardrop. */
	private void fairy(float t, float am) {
		double[][] wings = {{0.95, -0.55, 0.24}, {0.7, 0.35, 0.18}}; // length, centre angle (rad), half-width
		for (int w = 0; w < 2; w++) {
			double len = wings[w][0], ang = wings[w][1], hw = wings[w][2];
			int n = 14;
			double dx = Math.cos(ang), dy = Math.sin(ang), nx = -dy, ny = dx;
			for (int i = 0; i < n; i++) {
				double f0 = i / (double) n, f1 = (i + 1) / (double) n;
				double w0 = hw * Math.sin(Math.PI * Math.pow(f0, 0.7)), w1 = hw * Math.sin(Math.PI * Math.pow(f1, 0.7));
				double[] a = {dx * len * f0, dy * len * f0}, c = {dx * len * f1, dy * len * f1};
				int c0 = col((float) (f0 * 0.6 + w * 0.4), am * 0.55f, t), c1 = col((float) (f1 * 0.6 + w * 0.4), am * 0.4f, t);
				quad(at(a[0] + nx * w0, a[1] + ny * w0, 0.004 * w), c0, at(c[0] + nx * w1, c[1] + ny * w1, 0.004 * w), c1, at(c[0] - nx * w1, c[1] - ny * w1, 0.004 * w), c1, at(a[0] - nx * w0, a[1] - ny * w0, 0.004 * w), c0);
				if (i % 3 == 1) { // cross veins
					int vein = shade(c1 | 0xFF000000, 0.7f);
					double q = 0.004;
					quad(at(a[0] + nx * w0, a[1] + ny * w0, 0.006 * w + 0.002), vein, at(a[0] + nx * w0 + dx * q, a[1] + ny * w0 + dy * q, 0.006 * w + 0.002), vein, at(a[0] - nx * w0 + dx * q, a[1] - ny * w0 + dy * q, 0.006 * w + 0.002), vein, at(a[0] - nx * w0, a[1] - ny * w0, 0.006 * w + 0.002), vein);
				}
			}
			double[] tip = {dx * len, dy * len};
			quad(at(0, 0.012, 0.008), shade(col(0.2f, am, t), 0.6f), at(tip[0], tip[1] + 0.012, 0.008), shade(col(0.6f, am, t), 0.9f), at(tip[0], tip[1] - 0.012, 0.008), shade(col(0.6f, am, t), 0.9f), at(0, -0.012, 0.008), shade(col(0.2f, am, t), 0.6f));
		}
	}

	/** Angular crystal shards fanned out from the shoulder: each is a two-tone kite so every shard shows a lit and a shaded facet. */
	private void crystal(float t, float am) {
		int n = 9;
		for (int i = 0; i < n; i++) {
			double r = i / (double) (n - 1), ang = Math.toRadians(95 - 150 * r + 8 * Math.sin(t * 1.3 + i));
			double len = (0.5 + 0.5 * Math.sin(Math.PI * (0.15 + 0.7 * r)) + (i % 2 == 0 ? 0.12 : -0.05)) * 0.95, wd = 0.075;
			double dx = Math.cos(ang), dy = Math.sin(ang), nx = -dy, ny = dx;
			double bx = 0.04 + 0.1 * r, by = -0.04 + 0.1 * r;
			double mx = bx + dx * len * 0.55, my = by + dy * len * 0.55;
			int lit = shade(col((float) r, am, t), 1.25f), dark = shade(col((float) r, am, t), 0.6f), tip = shade(col((float) r + 0.15f, am, t), 1.45f);
			quad(at(bx, by, 0.003 * i), dark, at(mx + nx * wd, my + ny * wd, 0.003 * i), lit, at(bx + dx * len, by + dy * len, 0.003 * i), tip, at(mx, my, 0.003 * i - 0.004), lit);
			quad(at(bx, by, 0.003 * i), dark, at(mx, my, 0.003 * i - 0.004), lit, at(bx + dx * len, by + dy * len, 0.003 * i), tip, at(mx - nx * wd, my - ny * wd, 0.003 * i), dark);
		}
	}

	// ---------------------------------------------------------------- butterfly

	private void butterfly(float t, float am) {
		lobe(t, am, true);
		lobe(t, am, false);
	}

	private void lobe(float t, float am, boolean fore) {
		int n = 22;
		double[][] edge = new double[n + 1][];
		for (int i = 0; i <= n; i++) {
			double a = (fore ? Math.toRadians(-100) : Math.toRadians(0)) + (fore ? Math.toRadians(105) : Math.toRadians(95)) * i / n;
			double r = fore ? 0.95 * (0.35 + 0.65 * Math.pow(Math.sin(Math.PI * i / n), 0.6)) * (1 + 0.15 * Math.sin(i * 0.3))
					: 0.62 * (0.3 + 0.7 * Math.pow(Math.sin(Math.PI * i / n), 0.8));
			edge[i] = new double[] {Math.cos(a) * r, Math.sin(a) * r * (fore ? 0.85 : 1)};
		}
		double[] o = {0, fore ? -0.02 : 0.03};
		for (int i = 0; i < n; i++) {
			double[] a = edge[i], c = edge[i + 1];
			float fa = i / (float) n, fc = (i + 1) / (float) n;
			// inner fill, then a darker border band
			double[] ai = {o[0] + (a[0] - o[0]) * 0.82, o[1] + (a[1] - o[1]) * 0.82}, ci = {o[0] + (c[0] - o[0]) * 0.82, o[1] + (c[1] - o[1]) * 0.82};
			int root = shade(col(0, am, t), 0.5f), mid = col(fore ? fa * 0.6f : 0.4f + fa * 0.6f, am, t), mid2 = col(fore ? fc * 0.6f : 0.4f + fc * 0.6f, am, t);
			tri(at(o[0], o[1], 0), root, at(ai[0], ai[1], 0), mid, at(ci[0], ci[1], 0), mid2);
			int band = shade(mid, 0.3f), band2 = shade(mid2, 0.3f);
			quad(at(ai[0], ai[1], 0), band, at(a[0], a[1], 0), band, at(c[0], c[1], 0), band2, at(ci[0], ci[1], 0), band2);
			// veins every few segments
			if (i % 4 == 2) {
				double q = 0.006;
				int vein = shade(mid, 0.25f);
				quad(at(o[0], o[1] - q, 0.002), vein, at(ai[0], ai[1] - q, 0.002), vein, at(ai[0], ai[1] + q, 0.002), vein, at(o[0], o[1] + q, 0.002), vein);
			}
			// white spots in the border
			if (i % 5 == 3) {
				double sx = (a[0] + c[0]) / 2 * 0.91, sy = (a[1] + c[1]) / 2 * 0.91, sr = 0.022;
				int wht = (col(fa, am, t) & 0xFF000000) | 0xF4F4F4;
				quad(at(sx - sr, sy, 0.003), wht, at(sx, sy - sr, 0.003), wht, at(sx + sr, sy, 0.003), wht, at(sx, sy + sr, 0.003), wht);
			}
		}
		if (glow.value) {
			for (int i = 0; i < n; i++) {
				double[] a = edge[i], c = edge[i + 1];
				quad(at(a[0], a[1], -0.004), col(0, 0.25f * am, t), at(a[0] * 1.12, a[1] * 1.12, -0.004), col(0, 0, t), at(c[0] * 1.12, c[1] * 1.12, -0.004), col(0, 0, t), at(c[0], c[1], -0.004), col(0, 0.25f * am, t));
			}
		}
	}
}
