package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.item.PrimedTnt;

/** How many primed TNT entities are around you right now. */
public class TntCounter extends HudModule {
	public TntCounter() { super("TNT Counter", "Counts primed TNT entities loaded nearby.", Category.HUD, false, 0.5, 0.18); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		int count = 0;
		if (mc.level != null) for (var e : mc.level.entitiesForRendering()) if (e instanceof PrimedTnt) count++;
		if (editor) count = 3;
		String s = "TNT: " + count;
		w = Hud.width(s) + 16;
		h = 16;
		if (count == 0 && !editor) { w = 0; h = 0; return; }
		Hud.pill(g, 0, 0, w, h);
		Hud.text(g, s, 8, 4, 0xFFFFFFFF);
	}
}
