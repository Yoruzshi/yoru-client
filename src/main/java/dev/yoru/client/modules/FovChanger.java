package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Sets the field of view past vanilla's 30-110 limits and can turn off the speed / sprint FOV pulse. */
public class FovChanger extends Module {
	public static FovChanger INSTANCE;
	private final Setting.Num fov = add(new Setting.Num("FOV", 100, 30, 150, 1));
	private final Setting.Bool steady = add(new Setting.Bool("No sprint / speed zoom", true));

	public FovChanger() {
		super("FOV Changer", "Pick any field of view from 30 to 150. Optionally stops the FOV from pulsing when you sprint or get Speed.", Category.VISUALS, false);
		INSTANCE = this;
	}

	/** Camera.getFov already holds vanilla FOV x effects; swap the base for ours. */
	public float apply(float vanilla) {
		return vanilla / mc.options.fov().get() * fov.f();
	}

	private double saved = 1;
	@Override public void onEnable() { saved = mc.options.fovEffectScale().get(); }
	@Override public void onTick() { mc.options.fovEffectScale().set(steady.value ? 0.0 : saved); }
	@Override public void onDisable() { mc.options.fovEffectScale().set(saved); }
}
