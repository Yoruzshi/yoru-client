package dev.yoru.client.modules;

import dev.yoru.client.mixin.OptionInstanceAccessor;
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

	/** The FOV this module wants applied, for Zoom to build on top of. */
	public float target() { return fov.f(); }

	private int savedFov = 70;
	private double savedScale = 1;
	@Override public void onEnable() { savedFov = mc.options.fov().get(); savedScale = mc.options.fovEffectScale().get(); }
	@Override public void onTick() {
		// writes the real option directly (bypassing the 30-110 slider clamp) so it's the same value GameRenderer builds the frustum from. FOV is an Integer option.
		((OptionInstanceAccessor) (Object) mc.options.fov()).yoru$setValue((int) fov.f());
		mc.options.fovEffectScale().set(steady.value ? 0.0 : savedScale);
	}
	@Override public void onDisable() {
		((OptionInstanceAccessor) (Object) mc.options.fov()).yoru$setValue(savedFov);
		mc.options.fovEffectScale().set(savedScale);
	}
}
