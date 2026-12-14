package dev.yoru.client.modules;

import dev.yoru.client.YoruClient;
import dev.yoru.client.mixin.OptionInstanceAccessor;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

/**
 * Hold the zoom key (C by default) to zoom. Writes mc.options.fov() directly every rendered frame (not every game
 * tick - at 20/sec the fov visibly stepped instead of gliding, which read as "tosco"/clunky): Camera.calculateFov
 * reads that option, not Camera.getFov().
 */
public class Zoom extends Module {
	public static Zoom INSTANCE;
	private final Setting.Num factor = add(new Setting.Num("Zoom", 4, 1.5, 10, 0.5));
	private final Setting.Num speed = add(new Setting.Num("Smoothness", 12, 2, 30, 1));
	private final Setting.Bool scroll = add(new Setting.Bool("Scroll to zoom", true));
	private final Setting.Bool smooth = add(new Setting.Bool("Smooth camera", false));
	private double zoom = 1, extra = 1;
	private int savedBase = 70;
	private long last = System.nanoTime();
	private boolean wasDown, savedSmooth;

	public Zoom() {
		super("Zoom", "Hold C to zoom in smoothly, like a spyglass. Scroll while zooming to get closer.", Category.VISUALS, true);
		INSTANCE = this;
		LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> { if (isEnabled()) update(); });
	}

	public boolean zooming() { return isEnabled() && YoruClient.zoomKey.isDown() && mc.gui.screen() == null; }

	private void update() {
		long now = System.nanoTime();
		double dt = Math.min(0.1, (now - last) / 1e9);
		last = now;
		boolean down = zooming();
		if (down != wasDown) {
			wasDown = down;
			if (down) { savedSmooth = mc.options.smoothCamera; extra = 1; if (smooth.value) mc.options.smoothCamera = true; }
			else mc.options.smoothCamera = savedSmooth;
		}
		double target = down ? factor.value * extra : 1;
		zoom += (target - zoom) * (1 - Math.exp(-speed.value * dt));
		// only refetch the "true" base while settled at zoom 1, so an active zoom never compounds on its own last write
		if (Math.abs(zoom - 1) < 0.01)
			savedBase = FovChanger.INSTANCE != null && FovChanger.INSTANCE.isEnabled() ? (int) FovChanger.INSTANCE.target() : mc.options.fov().get();
		((OptionInstanceAccessor) (Object) mc.options.fov()).yoru$setValue((int) Math.round(savedBase / zoom));
	}

	/** Returns true when the scroll was used for zoom. */
	public boolean scroll(double dy) {
		if (!scroll.value || !zooming() || dy == 0) return false;
		extra = Math.max(0.5, Math.min(5, extra * (dy > 0 ? 1.15 : 1 / 1.15)));
		return true;
	}

	@Override
	public void onDisable() {
		if (wasDown) { mc.options.smoothCamera = savedSmooth; wasDown = false; }
		((OptionInstanceAccessor) (Object) mc.options.fov()).yoru$setValue(savedBase);
		zoom = 1;
	}
}
