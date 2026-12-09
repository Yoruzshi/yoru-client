package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Tall, dark pointed peg-legs replacing your legs - an original design, not a copy of any specific brand's leg cosmetic. */
public class KorbloxLegs extends Cosmetic {
	public KorbloxLegs() {
		super("Pointed Legs", "Replaces your legs with tall dark peg-legs tapering to a point.", 0.75f, 0.1f);
	}

	@Override public Part part() { return Part.LIMBS; }
	@Override public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {}

	@Override
	public void limbGeometry(int part, PoseStack.Pose p, VertexConsumer b, AvatarRenderState st) {
		if (part != 4 && part != 5) return; // legs only
		int c = col(part == 4 ? 0f : 0.5f, 1, time(st));
		int dark = 0xFF101014;
		// hip (wide) -> ankle -> sharp point extending past the normal foot length
		Draw3D.tube(p, b, new double[][] {{0, 0, 0}, {0, 0.7, 0}, {0, 1.0, 0}},
				new double[] {0.14, 0.1, 0.0}, 8, new int[] {dark, c, c});
	}
}
