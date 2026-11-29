package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;
import net.minecraft.world.phys.Vec3;

/** Floating glowing ring above your head (visible in third person / F5). */
public class Halo extends Module implements World3D.Renderer {
	private final Setting.Color color = add(new Setting.Color("Color", 0.14f, false));
	private final Setting.Num size = add(new Setting.Num("Size", 0.32, 0.15, 0.8, 0.01));
	private final Setting.Num heightS = add(new Setting.Num("Height", 0.55, 0.1, 1, 0.05));
	private final Setting.Bool glow = add(new Setting.Bool("Glow", true));
	private final Setting.Bool bob = add(new Setting.Bool("Float", true));

	public Halo() { super("Halo", "Angel ring above your head.", Category.COSMETICS, false); }

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		if (mc.player == null || mc.options.getCameraType().isFirstPerson()) return;
		Vec3 p = mc.player.getPosition(pt);
		double y = p.y + mc.player.getBbHeight() + heightS.value + (bob.value ? Math.sin(System.currentTimeMillis() / 400.0) * 0.04 : 0);
		double r = size.value;
		int c = color.rgb(235, 0), clear = c & 0xFFFFFF;
		Draw3D.ring(pose, buf, p.x, y, p.z, r - 0.045, r, 40, c, c);
		if (glow.value) {
			Draw3D.ring(pose, buf, p.x, y, p.z, r, r + 0.09, 40, World3D.fade(c, 0.5f), clear);
			Draw3D.ring(pose, buf, p.x, y, p.z, r - 0.13, r - 0.045, 40, clear, World3D.fade(c, 0.5f));
		}
	}
}
