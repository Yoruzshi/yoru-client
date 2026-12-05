package dev.yoru.client.modules;

import java.util.Random;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.util.Render;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.AABB;

/** A glowing neon shell over your own player model with lightning crawling across it. */
public class NeonChams extends Cosmetic {
	private final Setting.Bool lightning = add(new Setting.Bool("Lightning", true));
	private final Setting.Num fill = add(new Setting.Num("Fill", 1.0, 0, 1, 0.05));
	// part boxes in each part's own space (blocks): head, body, right arm, left arm, right leg, left leg
	private static final double[][] BOX = {
			{-0.25, -0.5, -0.25, 0.25, 0, 0.25}, {-0.25, 0, -0.125, 0.25, 0.75, 0.125},
			{-0.1875, -0.125, -0.125, 0.0625, 0.625, 0.125}, {-0.0625, -0.125, -0.125, 0.1875, 0.625, 0.125},
			{-0.125, 0, -0.125, 0.125, 0.75, 0.125}, {-0.125, 0, -0.125, 0.125, 0.75, 0.125}};

	public NeonChams() {
		super("Neon Chams", "Your player glows like neon: a bright outline and colored shell with lightning crawling over you.", 0.14f, 0.85f);
		opacity.value = 1;
	}

	@Override public Part part() { return Part.LIMBS; }
	@Override public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {}

	@Override
	public void limbGeometry(int part, PoseStack.Pose p, VertexConsumer b, AvatarRenderState st) {
		float t = time(st);
		double[] bx = BOX[part];
		double g = 0.03;
		AABB box = new AABB(bx[0] - g, bx[1] - g, bx[2] - g, bx[3] + g, bx[4] + g, bx[5] + g);
		int c = col(part / 6f, 1, t), soft = Render.alpha(c, (int) (fill.value * 255));
		Draw3D.box(p, b, box, soft);
		Draw3D.edges(p, b, box, 0.012, Render.lerp(c, 0xFFFFFFFF, 0.35f));
		Draw3D.edges(p, b, box.inflate(0.012), 0.02, Render.alpha(c, 70)); // outer glow
		if (!lightning.value) return;
		// jagged bolts on the front and back faces, re-rolled several times a second
		Random r = new Random((long) (t * 8) * 13 + part * 101);
		int core = Render.lerp(c, 0xFFFFFFFF, 0.8f);
		for (int k = 0; k < 2; k++) {
			double z = r.nextBoolean() ? box.minZ - 0.004 : box.maxZ + 0.004;
			double[][] pts = new double[6][];
			double x = box.minX + r.nextDouble() * box.getXsize();
			for (int i = 0; i < 6; i++) {
				double y = box.minY + box.getYsize() * i / 5.0;
				x = Math.max(box.minX, Math.min(box.maxX, x + (r.nextDouble() - 0.5) * box.getXsize() * 0.6));
				pts[i] = new double[] {x, y, z};
			}
			double[] w = new double[6];
			int[] cs = new int[6];
			for (int i = 0; i < 6; i++) { w[i] = 0.007; cs[i] = core; }
			Draw3D.tube(p, b, pts, w, 4, cs);
		}
	}
}
