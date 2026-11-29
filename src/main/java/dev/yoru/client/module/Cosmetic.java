package dev.yoru.client.module;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** A cosmetic drawn on your player model (works in F5, mirrors and the Skins tab preview). */
public abstract class Cosmetic extends Module {
	public enum Part { HEAD, BODY }

	public final Setting.Color color;
	public final Setting.Num saturation = add(new Setting.Num("Saturation", 0.75, 0, 1, 0.05));
	public final Setting.Mode effect = add(new Setting.Mode("Effect", 0, "Steady", "Flow", "Breathe"));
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

	/** Color at a position along the shape (0..1), with effect + opacity applied. */
	protected int col(float along, float alphaMul, float time) {
		float h = color.rainbow ? (System.currentTimeMillis() % 4000L) / 4000f + along * 0.3f : color.hue;
		if (effect.is("Flow")) h += along * 0.15f + time * 0.08f;
		float a = opacity.f() * alphaMul;
		if (effect.is("Breathe")) a *= 0.55f + 0.45f * (float) Math.sin(time * 2.5);
		int rgb = java.awt.Color.HSBtoRGB(h, saturation.f(), 1f) & 0xFFFFFF;
		return ((int) (Math.max(0, Math.min(1, a)) * 255) << 24) | rgb;
	}

	protected static float time(AvatarRenderState s) { return s.ageInTicks / 20f; }
}
