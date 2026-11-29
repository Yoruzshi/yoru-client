package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class ChinaHat extends Cosmetic {
	private final Setting.Num radius = add(new Setting.Num("Radius", 0.55, 0.3, 1, 0.05));
	private final Setting.Num height = add(new Setting.Num("Height", 0.28, 0.1, 0.6, 0.02));

	public ChinaHat() {
		super("China Hat", "A see-through cone hat with a color gradient flowing around it.", 0.6f, 0.75f);
		color.rainbow = true;
	}

	@Override public Part part() { return Part.HEAD; }

	@Override
	public void geometry(PoseStack.Pose p, VertexConsumer b, AvatarRenderState s) {
		float t = time(s);
		int segs = 36;
		double y = -0.54;
		Draw3D.cone(p, b, 0, y, 0, radius.value, -height.value, segs, i -> col(i / (float) segs, 0.75f, t), col(0.5f, 0.95f, t));
		Draw3D.ring(p, b, 0, y, 0, radius.value - 0.02, radius.value, segs, col(0, 1, t), col(0, 1, t));
		if (glow.value) Draw3D.ring(p, b, 0, y, 0, radius.value, radius.value + 0.07, segs, col(0, 0.4f, t), 0);
	}
}
