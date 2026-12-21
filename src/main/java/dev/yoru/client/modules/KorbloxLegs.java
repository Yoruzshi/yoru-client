package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Tall, dark pointed peg-legs replacing your legs - an original design, not a copy of any specific brand's leg cosmetic. */
public class KorbloxLegs extends Cosmetic {
	public static KorbloxLegs INSTANCE;
	private final dev.yoru.client.module.Setting.Mode leg = add(new dev.yoru.client.module.Setting.Mode("Leg", 0, "Right", "Left"));

	private final dev.yoru.client.module.Setting.Num length = add(new dev.yoru.client.module.Setting.Num("Length", 0.8, 0.4, 1.4, 0.05));

	/** 4 = right leg, 5 = left leg: the one replaced by the peg. */
	public int legPart() { return leg.index == 0 ? 4 : 5; }

	public KorbloxLegs() {
		super("Pointed Legs", "Replaces your legs with tall dark peg-legs tapering to a point.", 0.75f, 0.1f);
		INSTANCE = this;
	}

	@Override public Part part() { return Part.LIMBS; }
	@Override public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {}

	@Override
	public void limbGeometry(int part, PoseStack.Pose p, VertexConsumer b, AvatarRenderState st) {
		if (part != legPart()) return;
		int c = col(0f, 1, time(st));
		int dark = 0xFF101014;
		double L = length.value; // only the length scales, the thickness stays
		// hip (wide) -> ankle -> sharp point extending past the normal foot length
		Draw3D.tube(p, b, new double[][] {{0, 0, 0}, {0, 0.7 * L, 0}, {0, L, 0}},
				new double[] {0.14, 0.1, 0.0}, 8, new int[] {dark, c, c});
	}
}
