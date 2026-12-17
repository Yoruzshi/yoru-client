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
	// bone box per limb, in that limb's own local space (blocks): head, body, right arm, left arm, right leg, left leg
	private static final double[][] BOX = {
			{-0.25, -0.5, -0.25, 0.25, 0, 0.25}, {-0.25, 0, -0.125, 0.25, 0.75, 0.125},
			{-0.1875, -0.125, -0.125, 0.0625, 0.625, 0.125}, {-0.0625, -0.125, -0.125, 0.1875, 0.625, 0.125},
			{-0.125, 0, -0.125, 0.125, 0.75, 0.125}, {-0.125, 0, -0.125, 0.125, 0.75, 0.125}};

	public static SkeletonChams INSTANCE;
	// the skin is opaque and drew over the bones, so they were hidden inside it; with this on the skin parts are not rendered
	public final Setting.Bool hideSkin = add(new Setting.Bool("Hide skin", true));

	public SkeletonChams() {
		super("Skeleton", "Shows the bones of your Minecraft character inside the model, as if it were an x-ray.", 0.68f, 0.04f);
		opacity.value = 1;
		INSTANCE = this;
	}

	@Override public Part part() { return Part.LIMBS; }
	@Override public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {}

	@Override
	public void limbGeometry(int part, PoseStack.Pose p, VertexConsumer b, AvatarRenderState st) {
		float t = time(st);
		double[] x = BOX[part];
		double cx = (x[0] + x[3]) / 2, cz = (x[2] + x[5]) / 2, top = x[1], bot = x[4];
		int bone = col(part / 6f, 1, t);
		int halo = (Math.max(0, ((bone >>> 24) & 0xFF) * 3 / 10) << 24) | (bone & 0xFFFFFF); // soft wide glow behind the crisp bone
		// shortcut: used to also fill a faint translucent "skin" box per limb so the bone read as inside the body,
		// but RenderTypes.debugFilledBox() doesn't alpha-blend the way a normal translucent box would, so even a
		// low fade value painted a solid white box - just the bones themselves now, no box.
		// the long bone running the limb's length, with a wider translucent halo pass underneath for an x-ray glow
		double w = (part == 1 ? 0.05 : 0.035);
		if (glow.value) Draw3D.tube(p, b, new double[][] {{cx, top + w, cz}, {cx, bot - w, cz}}, new double[] {w * 2.3, w * 2.3}, 8, new int[] {halo, halo});
		Draw3D.tube(p, b, new double[][] {{cx, top + w, cz}, {cx, bot - w, cz}}, new double[] {w, w}, 8, new int[] {bone, bone});
		// round joint caps at each end
		Draw3D.box(p, b, new AABB(cx - w * 1.4, top, cz - w * 1.4, cx + w * 1.4, top + w * 2, cz + w * 1.4), bone);
		Draw3D.box(p, b, new AABB(cx - w * 1.4, bot - w * 2, cz - w * 1.4, cx + w * 1.4, bot, cz + w * 1.4), bone);
		if (part == 1) { // ribcage + spine + pelvis hint on the body, for a more anatomical read
			for (int i = 0; i < 4; i++) {
				double ry = top + 0.13 + i * 0.1;
				Draw3D.edges(p, b, new AABB(x[0] + 0.02, ry, x[2] + 0.01, x[3] - 0.02, ry + 0.025, x[5] - 0.01), 0.011, bone);
			}
			Draw3D.tube(p, b, new double[][] {{cx, top + 0.06, cz}, {cx, bot - 0.1, cz}}, new double[] {0.016, 0.016}, 6, new int[] {bone, bone});
			Draw3D.edges(p, b, new AABB(cx - 0.09, bot - 0.1, cz - 0.07, cx + 0.09, bot - 0.02, cz + 0.07), 0.012, bone);
		}
		if (part == 0) { // skull: solid cranium, dark eye sockets and a nose notch, plus the jaw line
			Draw3D.box(p, b, new AABB(x[0], x[1], x[2], x[3], x[4] - 0.12, x[5]), bone);
			int dark = 0xFF16161C;
			Draw3D.box(p, b, new AABB(-0.19, -0.33, x[2] - 0.012, -0.05, -0.2, x[2] + 0.01), dark);
			Draw3D.box(p, b, new AABB(0.05, -0.33, x[2] - 0.012, 0.19, -0.2, x[2] + 0.01), dark);
			Draw3D.box(p, b, new AABB(-0.025, -0.18, x[2] - 0.012, 0.025, -0.1, x[2] + 0.01), dark);
			Draw3D.edges(p, b, new AABB(x[0] + 0.04, x[4] - 0.14, x[2] + 0.04, x[3] - 0.04, x[4] - 0.01, x[5] - 0.04), 0.014, bone);
			for (int i = 0; i < 4; i++) Draw3D.box(p, b, new AABB(-0.12 + i * 0.065, x[4] - 0.12, x[2] - 0.005, -0.08 + i * 0.065, x[4] - 0.06, x[2] + 0.01), 0xFFE8E4D8);
		}
	}
}
