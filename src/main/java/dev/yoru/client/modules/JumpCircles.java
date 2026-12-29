package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;

/** Expanding rings under your feet when you jump and/or land (shockwave). */
public class JumpCircles extends Module implements World3D.Renderer {
	public static JumpCircles INSTANCE;
	private final Setting.Color color = add(new Setting.Color("Color", 0.55f, true));
	private final Setting.Mode trigger = add(new Setting.Mode("Trigger", 0, "Jump", "Land", "Both"));
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Ring", "Double", "Filled", "Glow", "Beam", "Shock", "Logo"));
	private final Setting.Mode anim = add(new Setting.Mode("Animation", 0, "None", "Pulse", "Heartbeat"));
	private final Setting.Num radius = add(new Setting.Num("Radius", 1.2, 0.3, 4, 0.1));
	private final Setting.Num thickness = add(new Setting.Num("Thickness", 0.12, 0.02, 0.6, 0.02));
	private final Setting.Num duration = add(new Setting.Num("Duration", 0.9, 0.2, 3, 0.1));

	private record Circle(double x, double y, double z, long start) {}
	private final List<Circle> circles = new ArrayList<>();
	private boolean wasOnGround = true;

	public JumpCircles() {
		super("Jump Circles", "Every jump leaves a ring of light that grows under your feet and fades away. Land hard and it becomes a shockwave.", Category.COSMETICS, false);
		INSTANCE = this;
	}

	public void spawn(double x, double y, double z) {
		if (circles.size() < 16) circles.add(new Circle(x, y + 0.02, z, System.currentTimeMillis()));
	}

	@Override
	public void onTick() {
		if (mc.player == null) return;
		boolean on = mc.player.onGround();
		boolean jump = wasOnGround && !on && mc.player.getDeltaMovement().y > 0.1;
		boolean land = !wasOnGround && on;
		if ((jump && !trigger.is("Land")) || (land && !trigger.is("Jump"))) spawn(mc.player.getX(), mc.player.getY(), mc.player.getZ());
		wasOnGround = on;
		long now = System.currentTimeMillis();
		circles.removeIf(c -> now - c.start > duration.value * 1000);
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		long now = System.currentTimeMillis();
		for (int i = 0; i < circles.size(); i++) {
			Circle c = circles.get(i);
			float p = (float) ((now - c.start) / (duration.value * 1000));
			if (p > 1) continue;
			float ease = 1 - (1 - p) * (1 - p) * (1 - p);
			double r = radius.value * ease, th = thickness.value;
			float alpha = 1 - p;
			double at = now / 1000.0;
			alpha *= switch (anim.get()) {
				case "Pulse" -> (float) (0.6 + 0.4 * Math.sin(at * 8));
				case "Heartbeat" -> { double hb = at * 2.2 % 1; yield (float) (hb < 0.12 ? 1 : hb < 0.22 ? 0.4 : hb < 0.3 ? 1 : 0.3); }
				default -> 1f;
			};
			int col = World3D.fade(color.rgb(220, i * 0.15f), alpha), clear = col & 0xFFFFFF;
			switch (style.get()) {
				case "Double" -> {
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th), r, 48, col, col);
					double r2 = r * 0.6;
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r2 - th * 0.7), r2, 40, col, col);
				}
				case "Filled" -> Draw3D.ring(pose, buf, c.x, c.y, c.z, 0, r, 48, World3D.fade(col, 0.15f), col);
				case "Glow" -> {
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th * 2.5), r, 48, clear, col);
					Draw3D.ring(pose, buf, c.x, c.y, c.z, r, r + th * 1.5, 48, col, clear);
				}
				case "Beam" -> {
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th), r, 48, col, col);
					int beamCol = World3D.fade(col, alpha * 0.5f);
					Draw3D.cone(pose, buf, c.x, c.y, c.z, r * 0.8, (1 - p) * 1.4, 24, j -> beamCol, clear);
				}
				case "Shock" -> {
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th), r, 48, col, col);
					double r2 = radius.value * (1 - ease) * 0.8;
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r2 - th * 0.6), r2, 40, World3D.fade(col, 1 - alpha), World3D.fade(col, 1 - alpha));
				}
				case "Logo" -> {
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th * 0.6), r, 48, col, col);
					drawLogo(pose, buf, c.x, c.y, c.z, r * 0.65, at, col);
				}
				default -> Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th), r, 48, col, col);
			}
		}
	}

	/** The client's four-point star emblem (same shape as the title screen logo), laid flat on the ground. */
	private static void drawLogo(PoseStack.Pose pose, VertexConsumer buf, double cx, double cy, double cz, double r, double spin, int col) {
		double k = r / 13.0;
		for (int q = 0; q < 4; q++) {
			double ang = spin + Math.PI / 2 * q, ca = Math.cos(ang), sa = Math.sin(ang);
			for (int i = 0; i < 13; i++) {
				double x0 = -(13 - i) / 4.0 - 1, z0 = -i - 2, x1 = (13 - i) / 4.0 + 1, z1 = -i - 1;
				double[][] corners = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
				double[][] w = new double[4][2];
				for (int n = 0; n < 4; n++) {
					double lx = corners[n][0] * k, lz = corners[n][1] * k;
					w[n][0] = cx + lx * ca - lz * sa;
					w[n][1] = cz + lx * sa + lz * ca;
				}
				Draw3D.quad(pose, buf, w[0][0], cy, w[0][1], col, w[1][0], cy, w[1][1], col, w[2][0], cy, w[2][1], col, w[3][0], cy, w[3][1], col);
			}
		}
	}
}
