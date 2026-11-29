package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Animated halos: classic ring, burning ring, a comet chasing its own trail, spinning spikes or a gyroscope. */
public class Halo extends Cosmetic {
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Classic", "Fire", "Comet", "Spikes", "Gyro"));
	private final Setting.Num size = add(new Setting.Num("Size", 0.3, 0.15, 0.6, 0.01));
	private final Setting.Num height = add(new Setting.Num("Height", 0.22, 0.05, 0.6, 0.01));
	private final Setting.Num spin = add(new Setting.Num("Spin speed", 1, 0, 3, 0.1));
	private final Setting.Bool bob = add(new Setting.Bool("Float", true));

	public Halo() { super("Halo", "A ring of light above your head. Keep it classic, set it on fire, let a comet chase its tail around it, or spin it like a gyroscope.", 0.13f, 0.6f); }

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		double y = -0.5 - height.value + (bob.value ? Math.sin(t * 2.2) * 0.025 : 0);
		double r = size.value, rot = t * spin.value;
		int c = col(0, 1, t), clear = c & 0xFFFFFF;
		switch (style.get()) {
			case "Fire" -> fire(p, b, y, r, t);
			case "Comet" -> comet(p, b, y, r, t, rot);
			case "Spikes" -> spikes(p, b, y, r, t, rot);
			case "Gyro" -> gyro(p, b, y, r, t, rot);
			default -> {}
		}
		if (!style.is("Gyro")) Draw3D.ring(p, b, 0, y, 0, r - 0.035, r, 48, c, c);
		if (glow.value) {
			Draw3D.ring(p, b, 0, y, 0, r, r + 0.08, 48, col(0, 0.45f, t), clear);
			Draw3D.ring(p, b, 0, y, 0, r - 0.11, r - 0.035, 48, clear, col(0, 0.45f, t));
		}
	}

	/** Flame tongues licking up from the ring; two crossed quads each so they read from every angle. */
	private void fire(PoseStack.Pose p, VertexConsumer b, double y, double r, float t) {
		int n = 28;
		for (int i = 0; i < n; i++) {
			double a = Math.PI * 2 * i / n;
			double flick = 0.5 + 0.5 * Math.sin(t * 9 + i * 2.7) * Math.sin(t * 5.3 + i * 1.3);
			double h = 0.06 + 0.1 * flick, w = 0.03;
			double cx = Math.cos(a) * (r - 0.017), cz = Math.sin(a) * (r - 0.017);
			double sway = Math.sin(t * 6 + i) * 0.015;
			int base = brighten(col(i / (float) n, 1, t)), tip = col(i / (float) n + 0.05f, 0, t);
			double tx = -Math.sin(a) * w, tz = Math.cos(a) * w, rx = Math.cos(a) * w, rz = Math.sin(a) * w;
			Draw3D.quad(p, b, cx - tx, y, cz - tz, base, cx + tx, y, cz + tz, base, cx + sway, y - h, cz, tip, cx + sway, y - h, cz, tip);
			Draw3D.quad(p, b, cx - rx, y, cz - rz, base, cx + rx, y, cz + rz, base, cx + sway, y - h, cz, tip, cx + sway, y - h, cz, tip);
		}
	}

	/** A bright head races around the ring, its tail thinning and fading behind it. */
	private void comet(PoseStack.Pose p, VertexConsumer b, double y, double r, float t, double rot) {
		int n = 30;
		double head = rot * 3.2;
		for (int k = 0; k < 2; k++) {
			double h0 = head + k * Math.PI;
			for (int i = 0; i < n; i++) {
				double a0 = h0 - i * 0.09, a1 = h0 - (i + 1) * 0.09;
				double w0 = 0.045 * (1 - i / (double) n), w1 = 0.045 * (1 - (i + 1) / (double) n);
				int c0 = brighten(col(i / (float) n, 1 - i / (float) n, t)), c1 = col((i + 1) / (float) n, 1 - (i + 1) / (float) n, t);
				Draw3D.quad(p, b, Math.cos(a0) * (r - w0), y, Math.sin(a0) * (r - w0), c0, Math.cos(a1) * (r - w1), y, Math.sin(a1) * (r - w1), c1,
						Math.cos(a1) * (r + w1), y, Math.sin(a1) * (r + w1), c1, Math.cos(a0) * (r + w0), y, Math.sin(a0) * (r + w0), c0);
			}
			double hx = Math.cos(h0) * r, hz = Math.sin(h0) * r;
			Draw3D.cone(p, b, hx, y + 0.035, hz, hx, y - 0.035, hz, 0.035, 8, 0xFFFFFFFF, 0xFFFFFFFF);
		}
	}

	private void spikes(PoseStack.Pose p, VertexConsumer b, double y, double r, float t, double rot) {
		int n = 10;
		for (int i = 0; i < n; i++) {
			double a = rot * 0.8 + Math.PI * 2 * i / n;
			double h = (i % 2 == 0 ? 0.13 : 0.08) * (0.85 + 0.15 * Math.sin(t * 3 + i));
			double x = Math.cos(a) * (r - 0.017), z = Math.sin(a) * (r - 0.017);
			Draw3D.cone(p, b, x, y, z, x * 1.05, y - h, z * 1.05, 0.022, 4, col(i / (float) n, 1, t), brighten(col(i / (float) n, 1, t)));
		}
	}

	/** Two rings tumbling on different axes around a still core. */
	private void gyro(PoseStack.Pose p, VertexConsumer b, double y, double r, float t, double rot) {
		Draw3D.ring(p, b, 0, y, 0, r * 0.18, r * 0.24, 20, brighten(col(0, 1, t)), col(0, 1, t));
		for (int k = 0; k < 2; k++) {
			double tilt = rot * (k == 0 ? 1.6 : -1.1) + k;
			double rr = r * (k == 0 ? 1 : 0.78);
			int n = 40;
			for (int i = 0; i < n; i++) {
				double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
				double[] p0 = tilted(a0, rr, tilt, k), p1 = tilted(a1, rr, tilt, k), q0 = tilted(a0, rr - 0.03, tilt, k), q1 = tilted(a1, rr - 0.03, tilt, k);
				int ca = col(i / (float) n, 1, t), cb = col((i + 1) / (float) n, 1, t);
				Draw3D.quad(p, b, p0[0], y + p0[1], p0[2], ca, p1[0], y + p1[1], p1[2], cb, q1[0], y + q1[1], q1[2], cb, q0[0], y + q0[1], q0[2], ca);
			}
		}
	}

	private static double[] tilted(double a, double r, double tilt, int axis) {
		double x = Math.cos(a) * r, z = Math.sin(a) * r, c = Math.cos(tilt) , s = Math.sin(tilt) * 0.6;
		return axis == 0 ? new double[] {x, z * s, z * c} : new double[] {x * c, x * s, z};
	}

	private static int brighten(int c) {
		int r = (c >> 16) & 255, g = (c >> 8) & 255, bl = c & 255;
		r += (255 - r) / 2; g += (255 - g) / 2; bl += (255 - bl) / 2;
		return (c & 0xFF000000) | r << 16 | g << 8 | bl;
	}
}
