package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** Renders a translucent glass-grid floor under your feet, like a lobby/hub aesthetic. Purely visual, no real blocks change. */
public class GlassFloor extends Module implements World3D.Renderer {
	public static GlassFloor INSTANCE;

	private final Setting.Color color = add(new Setting.Color("Color", 0.75f, false));
	private final Setting.Num opacity = add(new Setting.Num("Opacity", 0.8, 0.1, 1, 0.05));
	private final Setting.Num radius = add(new Setting.Num("Radius", 10, 4, 24, 1));
	private final Setting.Bool reflect = add(new Setting.Bool("Reflection", true));

	public GlassFloor() {
		super("Glass Floor", "A glass floor under your feet that shimmers and reflects the sky. Purely visual, no blocks change.", Category.VISUALS, false);
		INSTANCE = this;
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		if (mc.player == null) return;
		int r = (int) radius.value;
		double y = Math.floor(mc.player.getY()) + 0.02;
		int px = (int) Math.floor(mc.player.getX()), pz = (int) Math.floor(mc.player.getZ());
		int fill = color.rgb((int) (opacity.value * 60), 0);
		float glow = 0.75f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 400.0); // slow shimmer so the floor reads as light, not as a glass block
		int line = color.rgb((int) (opacity.value * 255 * glow), 0.08f);
		for (int x = -r; x < r; x++) {
			for (int z = -r; z < r; z++) {
				double x0 = px + x, z0 = pz + z, x1 = x0 + 1, z1 = z0 + 1;
				int f = fill;
				if (reflect.value) { // fake sky reflection: cells fade toward a sky tint with distance, strongest at grazing angles (fresnel-like)
					double d = Math.sqrt((x + 0.5) * (x + 0.5) + (z + 0.5) * (z + 0.5)) / r;
					int a = (int) Math.min(255, opacity.value * 60 + d * 110 * opacity.value);
					int rr = (int) (120 + 90 * d), gg = (int) (170 + 60 * d), bb = 255;
					f = (a << 24) | (rr << 16) | (gg << 8) | bb;
				}
				Draw3D.quad(pose, buf, x0, y, z0, f, x1, y, z0, f, x1, y, z1, f, x0, y, z1, f);
			}
		}
		double lw = 0.03, ly = y + 0.001;
		for (int x = -r; x <= r; x++) {
			double x0 = px + x - lw, x1 = px + x + lw;
			Draw3D.quad(pose, buf, x0, ly, pz - r, line, x1, ly, pz - r, line, x1, ly, pz + r, line, x0, ly, pz + r, line);
		}
		for (int z = -r; z <= r; z++) {
			double z0 = pz + z - lw, z1 = pz + z + lw;
			Draw3D.quad(pose, buf, px - r, ly, z0, line, px + r, ly, z0, line, px + r, ly, z1, line, px - r, ly, z1, line);
		}
	}
}
