package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Repositions, scales and gently sways your first-person held item, like Lunar/Sober's "fancy" viewmodel. */
public class FancyViewModel extends Module {
	public static FancyViewModel INSTANCE;
	private final Setting.Num scale = add(new Setting.Num("Scale", 1, 0.5, 1.5, 0.02));
	private final Setting.Num x = add(new Setting.Num("X offset", 0, -0.5, 0.5, 0.01).resettable());
	private final Setting.Num y = add(new Setting.Num("Y offset", 0, -0.5, 0.5, 0.01).resettable());
	private final Setting.Num z = add(new Setting.Num("Z offset", 0, -0.5, 0.5, 0.01).resettable());
	private final Setting.Bool breathe = add(new Setting.Bool("Breathe", true));
	private final Setting.Num breatheSpeed = add(new Setting.Num("Breathe speed", 1, 0.2, 3, 0.1));
	private final Setting.Num breatheAmount = add(new Setting.Num("Breathe amount", 0.02, 0, 0.08, 0.005));

	public FancyViewModel() {
		super("Fancy View Model", "Moves, scales and gently sways your first-person held item away from the vanilla spot.", Category.VISUALS, false);
		INSTANCE = this;
	}

	/** Applied in PlayerItemInHandLayerMixin right before vanilla renders the held item for your own eye view. */
	public void apply(PoseStack pose) {
		float t = System.currentTimeMillis() / 1000f * breatheSpeed.f();
		double bob = breathe.value ? Math.sin(t) * breatheAmount.value : 0;
		pose.translate(x.value, y.value + bob, z.value);
		pose.scale(scale.f(), scale.f(), scale.f());
	}
}
