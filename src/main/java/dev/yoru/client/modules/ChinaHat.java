package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;
import net.minecraft.world.phys.Vec3;

/** Translucent cone hat (visible in third person / F5). */
public class ChinaHat extends Module implements World3D.Renderer {
	private final Setting.Color color = add(new Setting.Color("Color", 0.6f, true));
	private final Setting.Num radius = add(new Setting.Num("Radius", 0.6, 0.3, 1.2, 0.05));
	private final Setting.Num heightS = add(new Setting.Num("Height", 0.3, 0.1, 0.8, 0.05));
	private final Setting.Num opacity = add(new Setting.Num("Opacity", 0.55, 0.1, 1, 0.05));

	public ChinaHat() { super("China Hat", "Cone hat with RGB gradient.", Category.COSMETICS, false); }

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		if (mc.player == null || mc.options.getCameraType().isFirstPerson()) return;
		Vec3 p = mc.player.getPosition(pt);
		double y = p.y + mc.player.getBbHeight() + 0.02 - (mc.player.isCrouching() ? 0.2 : 0);
		int a = (int) (opacity.value * 255);
		int segs = 36;
		Draw3D.cone(pose, buf, p.x, y, p.z, radius.value, heightS.value, segs, i -> color.rgb(a, i / (float) segs), color.rgb(Math.min(255, a + 40), 0.5f));
		Draw3D.ring(pose, buf, p.x, y, p.z, radius.value - 0.02, radius.value, segs, color.rgb(255, 0), color.rgb(255, 0));
	}
}
