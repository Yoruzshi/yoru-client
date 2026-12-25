package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.util.Render;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.AABB;

/** An aura around your player: Realism (gyroscope rings, orbiting swords, rune circle), Lightning, Flame or Sakura. */
public class PlayerAura extends Cosmetic {
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Realism", "Lightning", "Flame", "Sakura", "Butterfly", "Crypto", "Frost", "Galaxy", "Shadow", "Water"));
	private final Setting.Mode coin = add(new Setting.Mode("Coin", 0, "Bitcoin", "Ethereum", "Binance"));
	private final Setting.Num size = add(new Setting.Num("Size", 1.4, 0.6, 2.2, 0.05));
	private final Setting.Num speed = add(new Setting.Num("Speed", 1, 0.2, 3, 0.1));
	private final Setting.Bool circle = add(new Setting.Bool("Rune circle", true));
	private static final double FEET = 1.49, MID = 0.72;

	public PlayerAura() {
		super("Player Aura", "An aura around you: Realism with spinning rings, orbiting golden swords and a rune circle, crackling Lightning, Flame, Sakura petals, Frost crystals, a Galaxy spiral, Shadow tendrils or Water ripples.", 0.12f, 0.8f);
	}

	@Override public Part part() { return Part.BODY; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState st) {
		float t = time(st) * speed.f();
		double s = size.value;
		if (circle.value) runeCircle(p, b, s, t);
		switch (style.get()) {
			case "Lightning" -> lightning(p, b, s, t);
			case "Flame" -> flame(p, b, s, t);
			case "Sakura" -> sakura(p, b, s, t);
			case "Butterfly" -> butterflies(p, b, s, t);
			case "Crypto" -> crypto(p, b, s, t);
			case "Frost" -> frost(p, b, s, t);
			case "Galaxy" -> galaxy(p, b, s, t);
			case "Shadow" -> shadow(p, b, s, t);
			case "Water" -> water(p, b, s, t);
			default -> realism(p, b, s, t);
		}
	}

	// ---------------------------------------------------------------- Realism
	private void realism(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		int bronze = 0xFF6A4E22, gold = col(0.5f, 1, t);
		// three gyroscope rings, each turning about a different axis
		double[][] axes = {{1, 0, 0}, {0, 0, 1}, {0.7, 0, 0.7}};
		for (int k = 0; k < 3; k++) {
			double r = (0.78 - k * 0.07) * s, ang = t * (0.6 + k * 0.35) * (k % 2 == 0 ? 1 : -1);
			int n = 40;
			double[][] pts = new double[n + 1][];
			int[] cols = new int[n + 1];
			double[] rad = new double[n + 1];
			for (int i = 0; i <= n; i++) {
				double a = Math.PI * 2 * i / n;
				double[] v = rot(new double[] {Math.cos(a) * r, Math.sin(a) * r, 0}, axes[k], ang + k * 1.1);
				v = rot(v, new double[] {0, 1, 0}, t * 0.3 + k * 2.1);
				pts[i] = new double[] {v[0], MID + v[1], v[2]};
				rad[i] = 0.022 * s;
				cols[i] = (i % 6 == 0) ? Render.lerp(bronze, gold, 0.7f) : Render.lerp(bronze, 0xFF8A6A30, (float) (0.5 + 0.5 * Math.sin(a * 3 + t)));
			}
			Draw3D.tube(p, b, pts, rad, 5, cols);
		}
		// golden swords orbiting the waist
		for (int i = 0; i < 3; i++) {
			double a = t * 0.9 + i * Math.PI * 2 / 3, r = 0.58 * s, y = MID + Math.sin(t * 1.3 + i * 2) * 0.12;
			sword(p, b, Math.cos(a) * r, y, Math.sin(a) * r, a + Math.PI / 2, 0.85 * s, gold, t + i);
		}
		sparkles(p, b, s, t, gold, 18);
	}

	/** A sword lying horizontally, pointing along heading (radians in the xz plane). */
	private static void sword(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, double heading, double len, int gold, float t) {
		double dx = Math.cos(heading), dz = Math.sin(heading), w = len * 0.045;
		double hx = -dz, hz = dx; // across the blade
		double tipX = x + dx * len * 0.62, tipZ = z + dz * len * 0.62, baseX = x - dx * len * 0.1, baseZ = z - dz * len * 0.1;
		int edge = Render.lerp(gold, 0xFFFFF4C8, 0.6f), dark = Render.lerp(gold, 0xFF3A2808, 0.55f);
		// blade: two bevelled faces meeting at the ridge
		Draw3D.quad(p, b, baseX + hx * w, y, baseZ + hz * w, edge, tipX, y, tipZ, 0xFFFFFFFF, x + dx * len * 0.3, y + w * 0.5, z + dz * len * 0.3, gold, baseX, y + w * 0.5, baseZ, gold);
		Draw3D.quad(p, b, baseX - hx * w, y, baseZ - hz * w, dark, tipX, y, tipZ, edge, x + dx * len * 0.3, y + w * 0.5, z + dz * len * 0.3, gold, baseX, y + w * 0.5, baseZ, gold);
		Draw3D.quad(p, b, baseX + hx * w, y, baseZ + hz * w, dark, tipX, y, tipZ, edge, x + dx * len * 0.3, y - w * 0.5, z + dz * len * 0.3, dark, baseX, y - w * 0.5, baseZ, dark);
		Draw3D.quad(p, b, baseX - hx * w, y, baseZ - hz * w, dark, tipX, y, tipZ, edge, x + dx * len * 0.3, y - w * 0.5, z + dz * len * 0.3, dark, baseX, y - w * 0.5, baseZ, dark);
		// cross guard, grip and a red gem pommel
		double gx = baseX, gz = baseZ;
		Draw3D.tube(p, b, new double[][] {{gx + hx * w * 3.2, y, gz + hz * w * 3.2}, {gx - hx * w * 3.2, y, gz - hz * w * 3.2}}, new double[] {w * 0.4, w * 0.4}, 4, new int[] {dark, dark});
		double px = x - dx * len * 0.36, pz = z - dz * len * 0.36;
		Draw3D.tube(p, b, new double[][] {{gx, y, gz}, {px, y, pz}}, new double[] {w * 0.35, w * 0.35}, 4, new int[] {0xFF1A120A, 0xFF1A120A});
		int gem = Render.lerp(0xFFB0121E, 0xFFFF4A4A, (float) (0.5 + 0.5 * Math.sin(t * 3)));
		Draw3D.box(p, b, new AABB(px - w * 0.7, y - w * 0.7, pz - w * 0.7, px + w * 0.7, y + w * 0.7, pz + w * 0.7), gem);
	}

	private void runeCircle(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		int c = col(0.3f, 0.9f, t), faint = Render.alpha(c, 70);
		double R = 1.0 * s, r = 0.82 * s, spin = t * 0.25;
		Draw3D.ring(p, b, 0, FEET, 0, R - 0.025 * s, R, 64, c, c);
		Draw3D.ring(p, b, 0, FEET, 0, r - 0.02 * s, r, 64, c, c);
		Draw3D.ring(p, b, 0, FEET + 0.001, 0, 0, R, 48, faint, Render.alpha(c, 0)); // soft glow on the ground
		// two interlaced triangles
		for (int tri = 0; tri < 2; tri++) for (int i = 0; i < 3; i++) {
			double a0 = spin + tri * Math.PI / 3 + i * Math.PI * 2 / 3, a1 = a0 + Math.PI * 2 / 3;
			bar(p, b, Math.cos(a0) * r, Math.sin(a0) * r, Math.cos(a1) * r, Math.sin(a1) * r, 0.012 * s, c);
		}
		// runes between the two rings: short strokes forming little glyphs
		for (int i = 0; i < 18; i++) {
			double a = -spin * 0.6 + i * Math.PI * 2 / 18, mr = (R + r) / 2, cx = Math.cos(a) * mr, cz = Math.sin(a) * mr, g = 0.045 * s;
			int seed = i * 7 + 3;
			for (int k = 0; k < 2 + seed % 2; k++) {
				double ang = ((seed * (k + 3)) % 6) * Math.PI / 3 + a;
				bar(p, b, cx - Math.cos(ang) * g, cz - Math.sin(ang) * g, cx + Math.cos(ang) * g, cz + Math.sin(ang) * g, 0.007 * s, c);
			}
		}
	}

	private static void bar(PoseStack.Pose p, VertexConsumer b, double x1, double z1, double x2, double z2, double w, int c) {
		double dx = x2 - x1, dz = z2 - z1, l = Math.sqrt(dx * dx + dz * dz);
		if (l < 1e-6) return;
		double nx = -dz / l * w, nz = dx / l * w;
		Draw3D.quad(p, b, x1 + nx, FEET, z1 + nz, c, x2 + nx, FEET, z2 + nz, c, x2 - nx, FEET, z2 - nz, c, x1 - nx, FEET, z1 - nz, c);
	}

	private static void sparkles(PoseStack.Pose p, VertexConsumer b, double s, float t, int c, int n) {
		for (int i = 0; i < n; i++) {
			double f = ((t * 0.35 + i * 0.137) % 1 + 1) % 1, a = i * 2.4 + t * 0.5, r = (0.3 + (i * 37 % 10) / 14.0) * s;
			double x = Math.cos(a) * r, z = Math.sin(a) * r, y = FEET - f * 1.6 * s, sz = 0.012 * s * (1 + Math.sin(t * 6 + i));
			int cc = Render.alpha(Render.lerp(c, 0xFFFFFFFF, 0.5f), (int) (255 * Math.sin(f * Math.PI)));
			Draw3D.box(p, b, new AABB(x - sz, y - sz, z - sz, x + sz, y + sz, z + sz), cc);
		}
	}

	// ---------------------------------------------------------------- Lightning
	private void lightning(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		int c = col(0.5f, 1, t), core = Render.lerp(c, 0xFFFFFFFF, 0.75f);
		long frame = (long) (t * 9);
		for (int k = 0; k < 6; k++) {
			java.util.Random r = new java.util.Random(frame * 31 + k);
			double a = r.nextDouble() * Math.PI * 2, rad = (0.38 + r.nextDouble() * 0.25) * s;
			double[][] pts = new double[7][];
			double y0 = FEET - r.nextDouble() * 0.3, y1 = -0.1 - r.nextDouble() * 0.4;
			for (int i = 0; i < 7; i++) {
				double f = i / 6.0, aa = a + (r.nextDouble() - 0.5) * 0.6;
				pts[i] = new double[] {Math.cos(aa) * rad * (1 + (r.nextDouble() - 0.5) * 0.4), y0 + (y1 - y0) * f, Math.sin(aa) * rad * (1 + (r.nextDouble() - 0.5) * 0.4)};
			}
			double[] w1 = new double[7], w2 = new double[7];
			int[] c1 = new int[7], c2 = new int[7];
			for (int i = 0; i < 7; i++) { w1[i] = 0.035 * s; w2[i] = 0.01 * s; c1[i] = Render.alpha(c, 60); c2[i] = core; }
			Draw3D.tube(p, b, pts, w1, 4, c1);
			Draw3D.tube(p, b, pts, w2, 4, c2);
		}
		sparkles(p, b, s, t * 2, c, 12);
	}

	// ---------------------------------------------------------------- Flame
	private void flame(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		int n = 16;
		for (int i = 0; i < n; i++) {
			double a = i * Math.PI * 2 / n + t * 0.4, r = 0.62 * s;
			double h = (0.45 + 0.35 * Math.abs(Math.sin(t * 5 + i * 1.7))) * s;
			double x = Math.cos(a) * r, z = Math.sin(a) * r;
			int base = col(0f, 0.9f, t), tip = Render.alpha(col(1f, 1, t), 0);
			Draw3D.cone(p, b, x, FEET, z, x * 0.85 + Math.sin(t * 7 + i) * 0.04, FEET - h, z * 0.85, 0.09 * s, 6, base, tip);
			Draw3D.cone(p, b, x, FEET, z, x * 0.9, FEET - h * 0.6, z * 0.9, 0.045 * s, 5, 0xFFFFF2B0, Render.alpha(0xFFFFE080, 0));
		}
		sparkles(p, b, s, t * 1.5f, col(0.6f, 1, t), 16);
	}

	// ---------------------------------------------------------------- Sakura
	private void sakura(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		for (int i = 0; i < 28; i++) {
			double f = ((t * 0.12 + i / 28.0) % 1 + 1) % 1, a = i * 2.39996 + t * 0.8, r = (0.45 + 0.25 * Math.sin(i)) * s;
			double x = Math.cos(a) * r, z = Math.sin(a) * r, y = FEET - f * 1.9 * s;
			double ps = 0.05 * s, tilt = t * 2 + i;
			int c = Render.alpha(i % 3 == 0 ? 0xFFFFE3EC : 0xFFF08FB0, (int) (255 * Math.sin(f * Math.PI)));
			double ux = Math.cos(tilt) * ps, uy = Math.sin(tilt) * ps * 0.6;
			Draw3D.quad(p, b, x - ux, y - uy, z, c, x, y - ps * 0.4, z + ps * 0.5, c, x + ux, y + uy, z, Render.alpha(c, (c >>> 24) / 2), x, y + ps * 0.4, z - ps * 0.5, c);
		}
	}

	// ---------------------------------------------------------------- Butterfly
	private void butterflies(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		for (int i = 0; i < 10; i++) {
			double f = i * 0.628, orbit = t * (0.5 + (i % 3) * 0.15) + f;
			double r = (0.5 + (i % 4) * 0.12) * s, y = FEET - 0.9 * s - 0.5 * s * Math.sin(t * (0.7 + i * 0.05) + f);
			double x = Math.cos(orbit) * r, z = Math.sin(orbit) * r;
			double heading = orbit + Math.PI / 2;
			wing(p, b, x, y, z, heading, 0.045 * s, Math.sin(t * 9 + f) * 0.5 + 0.5, col(i / 10f, 1, t));
		}
	}

	/** A small pair of flapping wings at a point, facing heading (radians in the xz plane). flap: 0 closed .. 1 open. */
	static void wing(PoseStack.Pose p, VertexConsumer b, double x, double y, double z, double heading, double size, double flap, int c) {
		double dx = Math.cos(heading), dz = Math.sin(heading);
		double spread = 0.3 + 0.7 * flap;
		double wx = -dz * size * spread, wz = dx * size * spread;
		int edge = c & 0xFFFFFF | 0xC0000000;
		for (int side = -1; side <= 1; side += 2) {
			Draw3D.quad(p, b, x, y, z, c, x + dx * size * 0.5, y, z + dz * size * 0.5, edge,
					x + wx * side + dx * size * 0.3, y - size * 0.5, z + wz * side + dz * size * 0.3, edge, x, y, z, c);
		}
	}

	// ---------------------------------------------------------------- Crypto
	/** Original-design coin discs (no real logos) orbiting at torso height, colored per coin pick. */
	private void crypto(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		int base = switch (coin.get()) {
			case "Ethereum" -> 0xFF6F6FFF;
			case "Binance" -> 0xFFF0C419;
			default -> 0xFFF2A341; // Bitcoin-ish orange
		};
		int accent = switch (coin.get()) {
			case "Ethereum" -> 0xFFC9C9FF;
			case "Binance" -> 0xFFFFF2B0;
			default -> 0xFFFFE2B0;
		};
		int rim = Render.lerp(base, 0xFF2A1A05, 0.55f);
		int n = 5;
		for (int i = 0; i < n; i++) {
			double a = t * 0.8 + i * Math.PI * 2 / n, r = 0.75 * s;
			double y = MID + 0.25 * s + Math.sin(t * 1.4 + i * 1.7) * 0.08 * s;
			coinDisc(p, b, Math.cos(a) * r, y, Math.sin(a) * r, a, 0.22 * s, base, rim, accent);
		}
		sparkles(p, b, s, t, base, 14);
	}

	/** A flat, two-tone disc standing upright, facing outward along `facing` (Draw3D.ring is always horizontal, so built by hand here). */
	private static void coinDisc(PoseStack.Pose p, VertexConsumer b, double cx, double cy, double cz, double facing, double r, int base, int rim, int accent) {
		double nx = Math.cos(facing), nz = Math.sin(facing);
		int segs = 16;
		double[][] outer = new double[segs + 2][];
		double[][] inner = new double[segs + 2][];
		outer[0] = new double[] {cx, cy, cz};
		inner[0] = new double[] {cx, cy, cz};
		for (int i = 0; i <= segs; i++) {
			double th = Math.PI * 2 * i / segs, cosT = Math.cos(th), sinT = Math.sin(th);
			outer[i + 1] = new double[] {cx + nx * r * cosT, cy + r * sinT, cz + nz * r * cosT};
			inner[i + 1] = new double[] {cx + nx * r * 0.55 * cosT, cy + r * 0.55 * sinT, cz + nz * r * 0.55 * cosT};
		}
		Draw3D.fan(p, b, outer, base, rim);
		Draw3D.fan(p, b, inner, accent, base);
	}

	// ---------------------------------------------------------------- Frost
	private void frost(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		int ice = Render.lerp(col(0.3f, 1, t), 0xFFBFE8FF, 0.65f), deep = Render.lerp(ice, 0xFF2B6FB0, 0.6f);
		for (int i = 0; i < 8; i++) {
			double a = t * 0.7 + i * Math.PI / 4, r = (0.62 + 0.1 * (i % 2)) * s;
			double y = MID - 0.15 * s + Math.sin(t * 1.5 + i * 1.3) * 0.18 * s, x = Math.cos(a) * r, z = Math.sin(a) * r, h = (0.2 + 0.06 * (i % 3)) * s;
			Draw3D.cone(p, b, x, y, z, x, y - h, z, 0.05 * s, 6, deep, ice);
			Draw3D.cone(p, b, x, y, z, x, y + h * 0.7, z, 0.05 * s, 6, deep, Render.alpha(ice, 160));
		}
		for (int i = 0; i < 26; i++) { // snow drifting down
			double f = ((t * 0.18 + i * 0.0385) % 1 + 1) % 1, a = i * 2.4 + t * 0.4, r = (0.35 + (i * 13 % 10) / 14.0) * s, sz = 0.012 * s;
			double x = Math.cos(a) * r, z = Math.sin(a) * r, y = FEET - 1.7 * s * (1 - f);
			Draw3D.box(p, b, new AABB(x - sz, y - sz, z - sz, x + sz, y + sz, z + sz), Render.alpha(0xFFFFFFFF, (int) (255 * Math.sin(f * Math.PI))));
		}
	}

	// ---------------------------------------------------------------- Galaxy
	private void galaxy(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		for (int arm = 0; arm < 3; arm++) for (int i = 0; i < 26; i++) {
			double f = i / 25.0, a = arm * Math.PI * 2 / 3 + i * 0.32 + t * 0.9, r = (0.15 + f * 0.85) * s;
			double y = MID + Math.sin(a * 2 + t) * 0.07 * s, sz = (0.028 - 0.02 * f) * s, x = Math.cos(a) * r, z = Math.sin(a) * r;
			int c = Render.alpha(Render.lerp(col((float) f, 1, t), 0xFFFFFFFF, f < 0.2 ? 0.7f : 0.15f), (int) (255 * (1 - f * 0.55)));
			Draw3D.box(p, b, new AABB(x - sz, y - sz, z - sz, x + sz, y + sz, z + sz), c);
		}
		int core = Render.lerp(col(0f, 1, t), 0xFFFFFFFF, 0.6f); // bright core
		Draw3D.box(p, b, new AABB(-0.05 * s, MID - 0.05 * s, -0.05 * s, 0.05 * s, MID + 0.05 * s, 0.05 * s), core);
		sparkles(p, b, s, t, col(0.8f, 1, t), 10);
	}

	// ---------------------------------------------------------------- Shadow
	private void shadow(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		int dark = 0xFF14081F, glow = col(0.6f, 1, t);
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4 + Math.sin(t * 0.6 + i) * 0.25, r = 0.5 * s, h = (1.1 + 0.4 * Math.sin(t * 1.3 + i * 2)) * s;
			int n = 9;
			double[][] pts = new double[n][];
			double[] w1 = new double[n], w2 = new double[n];
			int[] c1 = new int[n], c2 = new int[n];
			for (int k = 0; k < n; k++) {
				double f = k / (n - 1.0), aa = a + Math.sin(t * 2 + i + f * 5) * 0.28 * f, rr = r * (1 - 0.45 * f) + Math.sin(t * 2.4 + i * 1.7 + f * 4) * 0.08 * s * f;
				pts[k] = new double[] {Math.cos(aa) * rr, FEET - f * h, Math.sin(aa) * rr};
				w1[k] = 0.05 * s * (1 - f * 0.9); w2[k] = 0.016 * s * (1 - f * 0.8);
				c1[k] = Render.alpha(dark, (int) (230 * (1 - f * 0.7))); c2[k] = Render.alpha(glow, (int) (200 * (1 - f)));
			}
			Draw3D.tube(p, b, pts, w1, 5, c1);
			Draw3D.tube(p, b, pts, w2, 4, c2);
		}
	}

	// ---------------------------------------------------------------- Water
	private void water(PoseStack.Pose p, VertexConsumer b, double s, float t) {
		int blue = Render.lerp(col(0.5f, 1, t), 0xFF3FA9F5, 0.6f);
		for (int k = 0; k < 3; k++) { // ripples spreading over the ground
			double f = ((t * 0.45 + k / 3.0) % 1 + 1) % 1, r = (0.2 + f * 0.95) * s;
			int c = Render.alpha(blue, (int) (200 * (1 - f)));
			Draw3D.ring(p, b, 0, FEET, 0, r - 0.03 * s, r, 48, c, c);
		}
		for (int i = 0; i < 30; i++) { // droplets climbing in two spirals
			double f = i / 30.0, a = t * 1.3 + i * 0.7 + (i % 2) * Math.PI, r = (0.5 + 0.1 * Math.sin(t + i)) * s;
			double x = Math.cos(a) * r, z = Math.sin(a) * r, y = FEET - f * 1.7 * s, sz = 0.02 * s * (1 - f * 0.4);
			Draw3D.box(p, b, new AABB(x - sz, y - sz * 1.3, z - sz, x + sz, y + sz * 1.3, z + sz), Render.alpha(Render.lerp(blue, 0xFFFFFFFF, (float) f * 0.5f), (int) (230 * (1 - f * 0.4))));
		}
	}

	/** Rotates v around a unit-ish axis by angle (Rodrigues). */
	static double[] rot(double[] v, double[] axis, double ang) {
		double l = Math.sqrt(axis[0] * axis[0] + axis[1] * axis[1] + axis[2] * axis[2]);
		double kx = axis[0] / l, ky = axis[1] / l, kz = axis[2] / l, c = Math.cos(ang), s = Math.sin(ang);
		double dot = kx * v[0] + ky * v[1] + kz * v[2];
		double cx = ky * v[2] - kz * v[1], cy = kz * v[0] - kx * v[2], cz = kx * v[1] - ky * v[0];
		return new double[] {v[0] * c + cx * s + kx * dot * (1 - c), v[1] * c + cy * s + ky * dot * (1 - c), v[2] * c + cz * s + kz * dot * (1 - c)};
	}
}
