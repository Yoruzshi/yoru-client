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
			// shortcut: AO is baked into each chunk's mesh at build time, so flipping the option alone doesn't
			// touch already-built chunks - needs a LevelRenderer rebuild call we haven't ground-truthed the name
			// of yet for 26.4 (see the api/ dump), upgrade this once that's confirmed.
		}
		((OptionInstanceAccessor) (Object) mc.options.entityShadows()).yoru$setValue(false);
	}

	@Override
	public void onDisable() {
		if (savedEntity != null) ((OptionInstanceAccessor) (Object) mc.options.entityShadows()).yoru$setValue(savedEntity);
		if (savedAo != null) ((OptionInstanceAccessor) (Object) mc.options.ambientOcclusion()).yoru$setValue(savedAo);
		savedEntity = null; savedAo = null;
	}
}
