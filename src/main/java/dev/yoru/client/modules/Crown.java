package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class Crown extends Cosmetic {
	private final Setting.Num spikes = add(new Setting.Num("Spikes", 8, 4, 14, 1));

	public Crown() { super("Crown", "A royal crown with glowing spikes, sitting right on your head.", 0.13f, 0.8f); }

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		double r = 0.3, y0 = -0.5, y1 = -0.6;
		int c = col(0, 1, t);
		Draw3D.tube(p, b, new double[][] {{0, y0, 0}, {0, y1, 0}}, new double[] {r, r}, 32, new int[] {c, c});
		int n = spikes.i();
		for (int i = 0; i < n; i++) {
			double a = Math.PI * 2 * i / n, x = Math.cos(a) * (r - 0.02), z = Math.sin(a) * (r - 0.02);
			Draw3D.cone(p, b, x, y1, z, x, y1 - 0.16, z, 0.055, 5, col(i / (float) n, 1, t), col(i / (float) n, 0.9f, t));
			if (glow.value) Draw3D.cone(p, b, x, y1 - 0.15, z, x, y1 - 0.2, z, 0.03, 4, col(0, 0.5f, t), 0);
		}
	}
}
