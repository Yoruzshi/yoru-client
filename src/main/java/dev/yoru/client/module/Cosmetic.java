package dev.yoru.client.module;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** A cosmetic drawn on your player model (works in F5, mirrors and the Skins tab preview). */
public abstract class Cosmetic extends Module {
	public enum Part { HEAD, BODY, LIMBS }

	public final Setting.Color color;
	public final Setting.Num saturation = add(new Setting.Num("Saturation", 0.75, 0, 1, 0.05));
	public final Setting.Mode effect = add(new Setting.Mode("Effect", 0, "Steady", "Flow", "Breathe", "Pulse", "Wave", "Gradient", "Sparkle", "Fade", "Fire", "Ice", "Heartbeat", "Strobe"));
	public final Setting.Num opacity = add(new Setting.Num("Opacity", 0.85, 0.1, 1, 0.05));
	public final Setting.Bool glow = add(new Setting.Bool("Glow", true));

	protected Cosmetic(String name, String description, float hue, float sat) {
		super(name, description, Category.COSMETICS, false);
		color = add(new Setting.Color("Color", hue, false));
		saturation.value = sat;
		settings.remove(color);
		settings.add(0, color);
	}

	public abstract Part part();

	/** Geometry in the part's local space (blocks, y points DOWN, -z is the face). */
	public abstract void geometry(PoseStack.Pose pose, VertexConsumer buf, AvatarRenderState state);

	/** For LIMBS cosmetics: geometry in each model part's space. part: 0 head, 1 body, 2 right arm, 3 left arm, 4 right leg, 5 left leg. */
	public void limbGeometry(int part, PoseStack.Pose pose, VertexConsumer buf, AvatarRenderState state) {}

	/** Color at a position along the shape (0..1), with effect + opacity applied. */
	protected int col(float along, float alphaMul, float time) {
		float h = color.rainbow ? (System.currentTimeMillis() % 4000L) / 4000f + along * 0.3f : color.hue;
		float sat = Math.max(0f, Math.min(1f, color.sat * (saturation.f() / 0.75f))), bri = color.brightness;
		float a = opacity.f() >= 0.99f && alphaMul >= 0.99f ? 1f : opacity.f() * alphaMul; // 100% = fully solid
		switch (effect.get()) {
			case "Flow" -> h += along * 0.15f + time * 0.08f;
			case "Breathe" -> a *= 0.55f + 0.45f * (float) Math.sin(time * 2.5);
			case "Pulse" -> bri = 0.65f + 0.35f * (float) Math.max(0, Math.sin(time * 6));
			case "Wave" -> bri = 0.6f + 0.4f * (float) (Math.sin(time * 4 - along * 8) * 0.5 + 0.5);
			case "Gradient" -> h += along * 0.18f;
			case "Sparkle" -> bri = ((int) (time * 12 + along * 37) % 7 == 0) ? 1f : 0.72f;
			case "Fade" -> a *= 1f - along * 0.7f;
			case "Fire" -> { h = 0.02f + along * 0.1f + (float) Math.sin(time * 8 + along * 5) * 0.015f; sat = 0.95f; }
			case "Ice" -> { h = 0.52f + along * 0.06f; sat = 0.35f + along * 0.3f; }
			case "Heartbeat" -> { float hb = (time * 2.2f) % 1; a *= hb < 0.12f ? 1f : hb < 0.22f ? 0.55f : hb < 0.3f ? 1f : 0.35f; }
			case "Strobe" -> a *= ((int) (time * 10) % 2 == 0) ? 1f : 0.1f;
			default -> {}
		}
		int rgb = java.awt.Color.HSBtoRGB(h, sat, bri) & 0xFFFFFF;
		return ((int) (Math.max(0, Math.min(1, a)) * 255) << 24) | rgb;
	}

	protected static float time(AvatarRenderState s) { return s.ageInTicks / 20f; }
}
