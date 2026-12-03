package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.AABB;

/** Bone-white skeleton visible inside your player model, like an x-ray of yourself. */
public class SkeletonChams extends Cosmetic {
	private final Setting.Num skinFade = add(new Setting.Num("Skin fade", 0.06, 0, 0.4, 0.02));
	// bone box per limb, in that limb's own local space (blocks): head, body, right arm, left arm, right leg, left leg
	private static final double[][] BOX = {
			{-0.25, -0.5, -0.25, 0.25, 0, 0.25}, {-0.25, 0, -0.125, 0.25, 0.75, 0.125},
			{-0.1875, -0.125, -0.125, 0.0625, 0.625, 0.125}, {-0.0625, -0.125, -0.125, 0.1875, 0.625, 0.125},
			{-0.125, 0, -0.125, 0.125, 0.75, 0.125}, {-0.125, 0, -0.125, 0.125, 0.75, 0.125}};

	public SkeletonChams() {
		super("Skeleton", "Shows the bones of your Minecraft character inside the model, as if it were an x-ray.", 0.13f, 0.02f);
		opacity.value = 1;
	}

	@Override public Part part() { return Part.LIMBS; }
	@Override public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {}

	@Override
	public void limbGeometry(int part, PoseStack.Pose p, VertexConsumer b, AvatarRenderState st) {
		float t = time(st);
		double[] x = BOX[part];
		double cx = (x[0] + x[3]) / 2, cz = (x[2] + x[5]) / 2, top = x[1], bot = x[4];
		int bone = col(part / 6f, 1, t);
		// a faint translucent "skin" shell so the bone reads as inside the body, not floating in air
		if (skinFade.value > 0) {
			AABB skin = new AABB(x[0], x[1], x[2], x[3], x[4], x[5]);
			Draw3D.box(p, b, skin, ((int) (skinFade.value * 255) << 24) | 0xFFFFFF);
		}
		// the long bone running the limb's length
		double w = (part == 1 ? 0.05 : 0.035);
		Draw3D.tube(p, b, new double[][] {{cx, top + w, cz}, {cx, bot - w, cz}}, new double[] {w, w}, 6, new int[] {bone, bone});
		// round joint caps at each end
		Draw3D.box(p, b, new AABB(cx - w * 1.4, top, cz - w * 1.4, cx + w * 1.4, top + w * 2, cz + w * 1.4), bone);
		Draw3D.box(p, b, new AABB(cx - w * 1.4, bot - w * 2, cz - w * 1.4, cx + w * 1.4, bot, cz + w * 1.4), bone);
		if (part == 1) { // simple ribcage hint on the body
			for (int i = 0; i < 3; i++) {
				double ry = top + 0.15 + i * 0.12;
				Draw3D.edges(p, b, new AABB(x[0] + 0.02, ry, x[2] + 0.01, x[3] - 0.02, ry + 0.03, x[5] - 0.01), 0.012, bone);
			}
		}
		if (part == 0) { // a jaw-line hint on the head
			Draw3D.edges(p, b, new AABB(x[0] + 0.05, x[4] - 0.14, x[2] + 0.1, x[3] - 0.05, x[4] - 0.02, x[5] - 0.1), 0.012, bone);
		}
	}
}
