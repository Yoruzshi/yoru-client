package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Replaces the first-person swing with other motions (visual only; pairs with Swing Speed). */
public class SwingStyles extends Module {
	public static SwingStyles INSTANCE;
	private final Setting.Mode style = add(new Setting.Mode("Style", 1, "Vanilla", "Smooth", "Slash", "Stab", "Slam", "Spin", "Flick"));
	private final Setting.Num amount = add(new Setting.Num("Amount", 1, 0.5, 1.5, 0.05));

	public SwingStyles() {
		super("Swing Styles", "Other ways your hand swings: Smooth, Slash, Stab, Slam, Spin or Flick. Visual only, your hits are not affected.", Category.VISUALS, false);
		INSTANCE = this;
	}

	private static void rot(PoseStack pose, org.joml.Quaternionf q) { pose.mulPose(new org.joml.Matrix4f().rotation(q)); }

	/** Applies the chosen swing on top of the item position; false means "let vanilla do it". */
	public boolean apply(PoseStack pose, HumanoidArm arm, float p) {
		if (!isEnabled() || style.index == 0) return false;
		int i = arm == HumanoidArm.RIGHT ? 1 : -1;
		float a = amount.f();
		float q = p * p * (3 - 2 * p); // eased progress
		float f = Mth.sin(p * p * Mth.PI), f1 = Mth.sin(Mth.sqrt(p) * Mth.PI);
		switch (style.get()) {
			case "Smooth" -> {
				float s1 = Mth.sin(q * Mth.PI), s2 = Mth.sin(q * q * Mth.PI);
				rot(pose, Axis.YP.rotationDegrees(i * (45 + s2 * -20 * a)));
				rot(pose, Axis.ZP.rotationDegrees(i * s1 * -20 * a));
				rot(pose, Axis.XP.rotationDegrees(s1 * -80 * a));
				rot(pose, Axis.YP.rotationDegrees(i * -45));
			}
			case "Slash" -> {
				rot(pose, Axis.YP.rotationDegrees(i * (60 + f * -35 * a)));
				rot(pose, Axis.ZP.rotationDegrees(i * f1 * -60 * a));
				rot(pose, Axis.XP.rotationDegrees(f1 * -40 * a));
				rot(pose, Axis.YP.rotationDegrees(i * -60));
			}
			case "Stab" -> {
				pose.translate(i * -0.04 * f1, 0.04 * f1, -0.85 * f1 * a);
				rot(pose, Axis.XP.rotationDegrees(f1 * -12 * a));
			}
			case "Slam" -> {
				pose.translate(0, -0.25 * f1 * a, -0.25 * f1 * a);
				rot(pose, Axis.XP.rotationDegrees(f1 * -100 * a));
			}
			case "Spin" -> {
				pose.translate(0, -0.1 * f1, -0.2 * f1 * a);
				rot(pose, Axis.ZP.rotationDegrees(i * -360 * q * a));
			}
			default -> { // Flick
				rot(pose, Axis.YP.rotationDegrees(i * f1 * 14 * a));
				rot(pose, Axis.ZP.rotationDegrees(i * f1 * -28 * a));
				rot(pose, Axis.XP.rotationDegrees(f1 * -34 * a));
			}
		}
		return true;
	}
}
