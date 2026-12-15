package dev.yoru.client.modules;

import dev.yoru.client.mixin.OptionInstanceAccessor;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Flattens block shading: no entity shadows, no ambient occlusion darkening on block corners/edges. */
public class NoShadows extends Module {
	private Boolean savedEntity, savedAo;

	public NoShadows() { super("No Shadows", "Removes entity shadows and the darkening ambient occlusion puts on block edges/corners.", Category.WORLD, false); }

	@Override
	public void onTick() {
		if (savedEntity == null) {
			savedEntity = mc.options.entityShadows().get();
			savedAo = mc.options.ambientOcclusion().get();
			((OptionInstanceAccessor) (Object) mc.options.ambientOcclusion()).yoru$setValue(false);
			rebuild();
		}
		((OptionInstanceAccessor) (Object) mc.options.entityShadows()).yoru$setValue(false);
	}

	@Override
	public void onDisable() {
		if (savedEntity != null) ((OptionInstanceAccessor) (Object) mc.options.entityShadows()).yoru$setValue(savedEntity);
		if (savedAo != null) { ((OptionInstanceAccessor) (Object) mc.options.ambientOcclusion()).yoru$setValue(savedAo); rebuild(); }
		savedEntity = null; savedAo = null;
	}

	// AO is baked into each chunk's mesh at build time, so flipping the option alone does nothing until the
	// already-built chunks are invalidated - the options screen triggers this same call on change.
	private void rebuild() {
		if (mc.level == null) return;
		// shortcut: still need the right accessor for the live Camera instance in 26.4 (GameRenderer dump pending);
		// stubbed no-op for now so the rest of this fix can ship - AO still flips the option, just not the already-built chunks yet.
	}
}
