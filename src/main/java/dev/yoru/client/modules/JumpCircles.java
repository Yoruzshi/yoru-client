package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;

/** Expanding rings under your feet when you jump and/or land (shockwave). */
public class JumpCircles extends Module implements World3D.Renderer {
	public static JumpCircles INSTANCE;
	private final Setting.Color color = add(new Setting.Color("Color", 0.55f, true));
	private final Setting.Mode trigger = add(new Setting.Mode("Trigger", 0, "Jump", "Land", "Both"));
	private final Setting.Mode style = add(new Setting.Mode("Style", 0, "Ring", "Double", "Filled", "Glow"));
	private final Setting.Num radius = add(new Setting.Num("Radius", 1.2, 0.3, 4, 0.1));
	private final Setting.Num thickness = add(new Setting.Num("Thickness", 0.12, 0.02, 0.6, 0.02));
	private final Setting.Num duration = add(new Setting.Num("Duration", 0.9, 0.2, 3, 0.1));

	private record Circle(double x, double y, double z, long start) {}
	private final List<Circle> circles = new ArrayList<>();
	private boolean wasOnGround = true;

	public JumpCircles() {
		super("Jump Circles", "Every jump leaves a ring of light that grows under your feet and fades away. Land hard and it becomes a shockwave.", Category.VISUALS, false);
		INSTANCE = this;
	}

	public void spawn(double x, double y, double z) {
		if (circles.size() < 16) circles.add(new Circle(x, y + 0.02, z, System.currentTimeMillis()));
	}

	@Override
	public void onTick() {
		if (mc.player == null) return;
		boolean on = mc.player.onGround();
		boolean jump = wasOnGround && !on && mc.player.getDeltaMovement().y > 0.1;
		boolean land = !wasOnGround && on;
		if ((jump && !trigger.is("Land")) || (land && !trigger.is("Jump"))) spawn(mc.player.getX(), mc.player.getY(), mc.player.getZ());
		wasOnGround = on;
		long now = System.currentTimeMillis();
		circles.removeIf(c -> now - c.start > duration.value * 1000);
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		long now = System.currentTimeMillis();
		for (int i = 0; i < circles.size(); i++) {
			Circle c = circles.get(i);
			float p = (float) ((now - c.start) / (duration.value * 1000));
			if (p > 1) continue;
			float ease = 1 - (1 - p) * (1 - p) * (1 - p);
			double r = radius.value * ease, th = thickness.value;
			float alpha = 1 - p;
			int col = World3D.fade(color.rgb(220, i * 0.15f), alpha), clear = col & 0xFFFFFF;
			switch (style.get()) {
				case "Double" -> {
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th), r, 48, col, col);
					double r2 = r * 0.6;
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r2 - th * 0.7), r2, 40, col, col);
				}
				case "Filled" -> Draw3D.ring(pose, buf, c.x, c.y, c.z, 0, r, 48, World3D.fade(col, 0.15f), col);
				case "Glow" -> {
					Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th * 2.5), r, 48, clear, col);
					Draw3D.ring(pose, buf, c.x, c.y, c.z, r, r + th * 1.5, 48, col, clear);
				}
				default -> Draw3D.ring(pose, buf, c.x, c.y, c.z, Math.max(0, r - th), r, 48, col, col);
			}
		}
	}
}
