package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Clear view: pushes the fog far away and gives the underwater view a bright, clean blue (see FogRendererMixin). */
public class CleanWater extends Module {
	public static CleanWater INSTANCE;
	public final Setting.Bool waterFog = add(new Setting.Bool("No water fog", true));
	public final Setting.Bool distanceFog = add(new Setting.Bool("No distance fog", true));
	public final Setting.Bool clearColor = add(new Setting.Bool("Clean water color", true));

	public CleanWater() {
		super("Clean Water", "Crystal-clear water and no fog: see far underwater and across the whole world.", Category.VISUALS, false);
		INSTANCE = this;
	}
}
