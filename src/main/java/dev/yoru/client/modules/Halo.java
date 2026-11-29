package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class Halo extends Cosmetic {
	private final Setting.Num size = add(new Setting.Num("Size", 0.3, 0.15, 0.6, 0.01));
	private final Setting.Num height = add(new Setting.Num("Height", 0.22, 0.05, 0.6, 0.01));
	private final Setting.Bool bob = add(new Setting.Bool("Float", true));

	public Halo() { super("Halo", "A ring of light floats above your head and bobs gently as you move.", 0.13f, 0.6f); }

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		double y = -0.5 - height.value + (bob.value ? Math.sin(t * 2.2) * 0.025 : 0);
		double r = size.value;
		int c = col(0, 1, t), clear = c & 0xFFFFFF;
		Draw3D.ring(p, b, 0, y, 0, r - 0.04, r, 40, c, c);
		if (glow.value) {
			Draw3D.ring(p, b, 0, y, 0, r, r + 0.08, 40, col(0, 0.45f, t), clear);
			Draw3D.ring(p, b, 0, y, 0, r - 0.12, r - 0.04, 40, clear, col(0, 0.45f, t));
		}
	}
}
