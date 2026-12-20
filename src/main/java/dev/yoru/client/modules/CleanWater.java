package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Clear view: pushes the fog far away, gives the underwater view a clean blue and makes the surface see-through from above (see FogRendererMixin, SodiumFluidMixin). */
public class CleanWater extends Module {
	public static CleanWater INSTANCE;
	public final Setting.Bool waterFog = add(new Setting.Bool("No water fog", true));
	public final Setting.Bool distanceFog = add(new Setting.Bool("No distance fog", true));
	public final Setting.Bool clearColor = add(new Setting.Bool("Clean water color", true));
	public final Setting.Bool clearSurface = add(new Setting.Bool("See-through surface", true));
	public final Setting.Num surfaceOpacity = add(new Setting.Num("Surface opacity", 0.35, 0.05, 1, 0.05));

	private float applied = 1;

	public CleanWater() {
		super("Clean Water", "Crystal-clear water and no fog: see far underwater, across the whole world and through the surface from above.", Category.VISUALS, false);
		INSTANCE = this;
	}

	/** Multiplier on the water surface's alpha: 1 = vanilla. */
	public float surfaceAlpha() { return isEnabled() && clearSurface.value ? (float) surfaceOpacity.value : 1f; }

	@Override
	public void onTick() { remesh(); }

	@Override
	public void onDisable() { remesh(); }

	/** The alpha is baked into the chunk meshes, so they must be rebuilt when it changes. */
	private void remesh() {
		float a = surfaceAlpha();
		if (a == applied || mc.level == null) return;
		applied = a;
		mc.levelRenderer.invalidateCompiledGeometry(mc.level, mc.options, mc.gameRenderer.mainCamera(), mc.getBlockColors());
	}
}
