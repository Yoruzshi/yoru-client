package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.World3D;

/** Ambient butterflies drifting around the world near you, like Fireflies but wider and slower. Atmosphere, not a player aura. */
public class Butterflies extends Module implements World3D.Renderer {
	private final Setting.Color color = add(new Setting.Color("Color", 0.78f, true));
	private final Setting.Num density = add(new Setting.Num("Density", 10, 2, 30, 1));
	private final Setting.Num range = add(new Setting.Num("Range", 14, 6, 30, 1));
	private final Setting.Num size = add(new Setting.Num("Size", 0.38, 0.20, 0.80, 0.02));

	public Butterflies() { super("Butterflies", "Butterflies drift through the air around you, as an ambient atmosphere effect.", Category.WORLD, false); }

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		if (mc.level == null || mc.player == null) return;
		double t = (mc.player.tickCount + pt) / 20.0;
		double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ(), r = range.value;
		int n = density.i();
		for (int i = 0; i < n; i++) {
			double seed = i * 12.9898;
			double cx = px + (frac(Math.sin(seed) * 4000) - 0.5) * 2 * r;
			double cz = pz + (frac(Math.sin(seed * 1.7) * 4000) - 0.5) * 2 * r;
			double baseY = py + 0.3 + frac(Math.sin(seed * 2.3) * 4000) * 3.5;
			double orbit = t * (0.3 + frac(Math.sin(seed * 3.1) * 4000) * 0.3) + seed;
			double ox = Math.cos(orbit) * 1.2, oz = Math.sin(orbit * 0.8) * 1.2;
			double x = cx + ox, y = baseY + Math.sin(t * 0.8 + seed) * 0.4, z = cz + oz;
			double heading = orbit + Math.PI / 2;
			int c = World3D.fade(color.rgb(220, (float) (i * 0.1)), 1f);
			PlayerAura.wing(pose, buf, x, y, z, heading, size.value, Math.sin(t * 9 + seed) * 0.5 + 0.5, c);
		}
	}

	private static double frac(double v) { return v - Math.floor(v); }
}
