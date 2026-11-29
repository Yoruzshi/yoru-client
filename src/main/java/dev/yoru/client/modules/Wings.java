package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Animated angel / demon wings on your back. */
public class Wings extends Cosmetic {
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Angel", "Demon", "Butterfly"));
	private final Setting.Num size = add(new Setting.Num("Size", 0.9, 0.4, 1.6, 0.05));
	private final Setting.Num speed = add(new Setting.Num("Flap speed", 1, 0, 3, 0.1));

	// outlines: x outward, y (negative = up)
	private static final double[][] ANGEL = {{0, 0}, {0.2, -0.3}, {0.5, -0.55}, {0.85, -0.62}, {1.0, -0.5}, {0.95, -0.3}, {0.85, -0.1}, {0.75, 0.15}, {0.6, 0.4}, {0.45, 0.6}, {0.3, 0.72}, {0.15, 0.5}, {0.05, 0.25}};
	private static final double[][] DEMON = {{0, 0}, {0.3, -0.4}, {0.75, -0.65}, {1.05, -0.55}, {0.9, -0.25}, {0.95, 0.05}, {0.75, -0.05}, {0.7, 0.25}, {0.5, 0.12}, {0.4, 0.42}, {0.25, 0.2}, {0.1, 0.3}};
	private static final double[][] BUTTERFLY = {{0, 0}, {0.15, -0.5}, {0.45, -0.75}, {0.8, -0.7}, {0.85, -0.4}, {0.55, -0.05}, {0.75, 0.2}, {0.7, 0.5}, {0.45, 0.6}, {0.2, 0.4}};

	public Wings() { super("Wings", "Wings that live on your back: they breathe, flap and follow your body. Angel, demon or butterfly.", 0.55f, 0.15f); }

	@Override public Part part() { return Part.BODY; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		double[][] shape = style.is("Demon") ? DEMON : style.is("Butterfly") ? BUTTERFLY : ANGEL;
		double k = size.value, flap = Math.toRadians(25 + 22 * Math.sin(t * 3.2 * speed.value));
		for (int side = -1; side <= 1; side += 2) {
			double[][] pts = new double[shape.length][];
			double[][] glowPts = new double[shape.length][];
			for (int i = 0; i < shape.length; i++) {
				double x = shape[i][0] * k, y = shape[i][1] * k;
				pts[i] = place(side, x, y, flap);
				glowPts[i] = place(side, x * 1.08, y * 1.08, flap);
			}
			Draw3D.fan(p, b, pts, col(0, 1, t), col(0.8f, 1, t));
			if (glow.value) Draw3D.fan(p, b, glowPts, col(0, 0.3f, t), col(0.8f, 0f, t));
		}
	}

	/** Wing root on the upper back; sweeps backwards by the flap angle. */
	private static double[] place(int side, double x, double y, double flap) {
		return new double[] {side * (0.05 + x * Math.cos(flap)), 0.2 + y, 0.14 + x * Math.sin(flap)};
	}
}
