package dev.yoru.client.module;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A HUD element that can be dragged in the HUD editor. Position is stored as screen fraction. */
public abstract class HudModule extends Module {
	public final Setting.Num x, y, scale;
	public int w = 20, h = 10;

	protected HudModule(String name, String description, boolean defaultOn, double defX, double defY) {
		this(name, description, Category.HUD, defaultOn, defX, defY);
	}

	protected HudModule(String name, String description, Category category, boolean defaultOn, double defX, double defY) {
		super(name, description, category, defaultOn);
		x = add(new Setting.Num("X", defX, 0, 1, 0.001));
		y = add(new Setting.Num("Y", defY, 0, 1, 0.001));
		x.hidden = true;
		y.hidden = true;
		scale = add(new Setting.Num("Scale", 1, 0.5, 2, 0.05));
	}

	public int px(int screenW) { return (int) Math.round(x.value * Math.max(1, screenW - w * scale.value)); }
	public int py(int screenH) { return (int) Math.round(y.value * Math.max(1, screenH - h * scale.value)); }

	/** Draw at local origin (0,0); must set w and h. */
	public abstract void draw(GuiGraphicsExtractor g, boolean editor);

	public void extract(GuiGraphicsExtractor g, boolean editor) {
		g.pose().pushMatrix();
		g.pose().translate(px(g.guiWidth()), py(g.guiHeight()));
		g.pose().scale(scale.f());
		draw(g, editor);
		g.pose().popMatrix();
	}
}
