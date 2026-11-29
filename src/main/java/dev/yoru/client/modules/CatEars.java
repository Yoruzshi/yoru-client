package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class CatEars extends Cosmetic {
	private final Setting.Bool wiggle = add(new Setting.Bool("Wiggle", true));

	public CatEars() { super("Cat Ears", "Cute cat ears with pink insides that wiggle now and then.", 0.92f, 0.5f); }

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		for (int side = -1; side <= 1; side += 2) {
			double w = wiggle.value ? Math.max(0, Math.sin(t * 3 + side)) * 0.03 : 0;
			double bx = side * 0.17, tx = side * (0.23 + w);
			Draw3D.cone(p, b, bx, -0.49, 0.02, tx, -0.74, 0.04, 0.1, 4, col(0, 1, t), col(0.4f, 1, t));
			Draw3D.cone(p, b, bx, -0.5, -0.03, tx, -0.68, -0.0, 0.055, 4, 0xF0FFC4D8, 0xF0FFC4D8); // pink inner ear
		}
	}
}
