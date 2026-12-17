package dev.yoru.client.modules;

import dev.yoru.client.mixin.OptionInstanceAccessor;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Flattens block shading: no entity shadows, no ambient occlusion darkening on block corners/edges. */
public class NoShadows extends Module {
	private Boolean savedEntity, savedAo;
	public static NoShadows INSTANCE;
	/** Every block face gets the same brightness (no darker sides/bottoms). */
	public final Setting.Bool flat = add(new Setting.Bool("Flat blocks", true));
	private boolean lastFlat = true;

	public NoShadows() { super("No Shadows", "Removes entity shadows and the darkening ambient occlusion puts on block edges/corners.", Category.WORLD, false); INSTANCE = this; }

	@Override
	public void onTick() {
		if (savedEntity == null) {
			savedEntity = mc.options.entityShadows().get();
			savedAo = mc.options.ambientOcclusion().get();
			((OptionInstanceAccessor) (Object) mc.options.ambientOcclusion()).yoru$setValue(false);
			rebuild();
		}
		((OptionInstanceAccessor) (Object) mc.options.entityShadows()).yoru$setValue(false);
		if (flat.value != lastFlat) { lastFlat = flat.value; rebuild(); }
	}

	@Override
	public void onDisable() {
		if (savedEntity != null) ((OptionInstanceAccessor) (Object) mc.options.entityShadows()).yoru$setValue(savedEntity);
		if (savedAo != null) { ((OptionInstanceAccessor) (Object) mc.options.ambientOcclusion()).yoru$setValue(savedAo); lastFlat = flat.value; rebuild(); }
		savedEntity = null; savedAo = null;
	}

	// AO is baked into each chunk's mesh at build time, so flipping the option alone does nothing until the
	// already-built chunks are invalidated - the options screen triggers this same call on change.
	private void rebuild() {
		if (mc.level == null) return;
		mc.levelRenderer.invalidateCompiledGeometry(mc.level, mc.options, mc.gameRenderer.mainCamera(), mc.getBlockColors());
	}
}
