package dev.yoru.client.modules;

import dev.yoru.client.YoruClient;
import dev.yoru.client.mixin.OptionInstanceAccessor;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Hold the zoom key (C by default) to zoom. */
public class Zoom extends Module {
	private final Setting.Num factor = add(new Setting.Num("Zoom", 4, 1.5, 10, 0.5));
	private final Setting.Bool smooth = add(new Setting.Bool("Smooth camera", true));
	private Integer savedFov;
	private boolean savedSmooth;

	public Zoom() { super("Zoom", "Hold C to zoom in smoothly, like a spyglass. Scroll while zooming to get closer.", Category.VISUALS, true); }

	@Override
	public void onTick() {
		boolean down = YoruClient.zoomKey.isDown() && mc.gui.screen() == null;
		if (down && savedFov == null) {
			savedFov = mc.options.fov().get();
			savedSmooth = mc.options.smoothCamera;
			set(Math.max(1, (int) Math.round(savedFov / factor.value)));
			if (smooth.value) mc.options.smoothCamera = true;
		} else if (!down && savedFov != null) {
			restore();
		}
	}

	private void set(int fov) { ((OptionInstanceAccessor) (Object) mc.options.fov()).yoru$setValue(fov); }

	private void restore() {
		set(savedFov);
		mc.options.smoothCamera = savedSmooth;
		savedFov = null;
	}

	@Override
	public void onDisable() { if (savedFov != null) restore(); }
}
