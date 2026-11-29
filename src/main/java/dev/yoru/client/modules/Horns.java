package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class Horns extends Cosmetic {
	private final Setting.Num size = add(new Setting.Num("Size", 1, 0.5, 1.8, 0.05));

	public Horns() { super("Horns", "Curved demon horns that grow from your head, with a soft glow.", 0f, 0.85f); }

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		double k = size.value;
		for (int side = -1; side <= 1; side += 2) {
			double[][] pts = {{side * 0.17, -0.47, -0.1}, {side * (0.17 + 0.09 * k), -0.47 - 0.15 * k, -0.06}, {side * (0.17 + 0.16 * k), -0.47 - 0.28 * k, 0.04}, {side * (0.17 + 0.13 * k), -0.47 - 0.38 * k, 0.17 * k}};
			double[] radii = {0.07 * k, 0.055 * k, 0.035 * k, 0};
			Draw3D.tube(p, b, pts, radii, 10, new int[] {col(0, 1, t), col(0.3f, 1, t), col(0.6f, 1, t), col(1, 1, t)});
			if (glow.value) Draw3D.tube(p, b, pts, new double[] {0.1 * k, 0.08 * k, 0.055 * k, 0.02}, 10, new int[] {col(0, 0.25f, t), col(0.3f, 0.25f, t), col(0.6f, 0.25f, t), 0});
		}
	}
}
