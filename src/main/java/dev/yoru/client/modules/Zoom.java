package dev.yoru.client.modules;

import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/**
 * Hold the zoom key (C by default) to zoom. The zoom divides the field of view inside Camera.calculateFov (CameraMixin),
 * so the world, sky and fog all see the same FOV in the same frame. It used to overwrite the FOV option mid-frame, after
 * the camera had been set up: the sky and the terrain then disagreed by a frame (a doubled horizon) and the whole-degree option stepped.
 */
public class Zoom extends Module {
	public static Zoom INSTANCE;
	private final Setting.Num factor = add(new Setting.Num("Zoom", 4, 1.5, 10, 0.5));
	private final Setting.Num speed = add(new Setting.Num("Smoothness", 12, 2, 30, 1));
	private final Setting.Bool scroll = add(new Setting.Bool("Scroll to zoom", true));
	private final Setting.Bool smooth = add(new Setting.Bool("Smooth camera", false));
	private double zoom = 1, extra = 1;
	private long last = System.nanoTime();
	private boolean wasDown, savedSmooth;

	public Zoom() {
		super("Zoom", "Hold C to zoom in smoothly, like a spyglass. Scroll while zooming to get closer.", Category.VISUALS, true);
		INSTANCE = this;
	}

	public boolean zooming() { return isEnabled() && YoruClient.zoomKey.isDown() && mc.gui.screen() == null; }

	/** FOV divisor for this frame (1 = no zoom); called once per frame from Camera.update, which advances the smoothing. */
	public double divisor() {
		if (!isEnabled()) return 1;
		update();
		return zoom;
	}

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
		zoom = 1;
	}
}
