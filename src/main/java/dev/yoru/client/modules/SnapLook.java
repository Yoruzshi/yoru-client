package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Snaps your view to straight angles (every 45 degrees, and flat/up/down) when you're close to one, for clean building. */
public class SnapLook extends Module {
	private final Setting.Num step = add(new Setting.Num("Yaw step", 45, 15, 90, 15));
	private final Setting.Num tolerance = add(new Setting.Num("Tolerance", 4, 1, 15, 1));

	public SnapLook() { super("Snap Look", "Snaps your yaw to straight angles and your pitch to flat/up/down when you're close to one.", Category.CLIENT, false); }

	@Override
	public void onTick() {
		if (mc.player == null) return;
		float yaw = mc.player.getYRot();
		float nearestYaw = Math.round(yaw / (float) step.value) * (float) step.value;
		if (Math.abs(wrap(yaw - nearestYaw)) < tolerance.value) mc.player.setYRot(nearestYaw);

		float pitch = mc.player.getXRot();
		float[] flats = {-90, 0, 90};
		for (float f : flats) if (Math.abs(pitch - f) < tolerance.value) { mc.player.setXRot(f); break; }
	}

	private static float wrap(float deg) {
		deg %= 360;
		if (deg > 180) deg -= 360;
		if (deg < -180) deg += 360;
		return deg;
	}
}
