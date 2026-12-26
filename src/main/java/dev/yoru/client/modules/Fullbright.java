package dev.yoru.client.modules;

import dev.yoru.client.mixin.OptionInstanceAccessor;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

public class Fullbright extends Module {
	private final Setting.Num level = add(new Setting.Num("Brightness", 16, 1, 16, 0.5));
	private Double saved;
	public static Fullbright INSTANCE;
	private boolean swapped;

	/** options.txt is written while gamma is 16 (outside its range), which logs an error and reloads wrong: write the real value instead. */
	private double restore;
	public void beforeSave() {
		double cur = mc.options.gamma().get();
		if (cur <= 1.0) return; // in range: nothing to hide
		restore = cur; swapped = true;
		((OptionInstanceAccessor) (Object) mc.options.gamma()).yoru$setValue(saved != null && saved <= 1.0 ? saved : 0.5);
	}
	public void afterSave() { if (swapped) { swapped = false; ((OptionInstanceAccessor) (Object) mc.options.gamma()).yoru$setValue(restore); } }

	public Fullbright() { super("Fullbright", "Light up caves and nights so you can see everything clearly.", Category.VISUALS, false); INSTANCE = this; }

	@Override
	public void onTick() {
		if (saved == null) saved = mc.options.gamma().get();
		((OptionInstanceAccessor) (Object) mc.options.gamma()).yoru$setValue(level.value);
	}

	@Override
	public void onDisable() {
		if (saved != null) ((OptionInstanceAccessor) (Object) mc.options.gamma()).yoru$setValue(saved);
		saved = null;
	}
}
