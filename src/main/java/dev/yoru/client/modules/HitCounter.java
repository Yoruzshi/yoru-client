package dev.yoru.client.modules;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.LivingEntity;

/** Counts how many times you've hit your current target in a row. Resets after 3s without hitting it. */
public class HitCounter extends HudModule {
	public static HitCounter INSTANCE;
	private final Setting.Bool reach = add(new Setting.Bool("Show reach", true));
	private int target = -1, hits = 0;
	private double dist;
	private long last = 0;

	public HitCounter() {
		super("Hit Counter", "Counts your hits on the entity you're attacking and shows the reach of the last one.", dev.yoru.client.module.Category.HUD, true, 0.5, 0.12);
		INSTANCE = this;
	}

	/** Called from LivingEntityMixin whenever any entity plays its generic hurt animation. */
	public void onHurt(LivingEntity e) {
		if (!isEnabled() || mc.player == null || mc.crosshairPickEntity != e) return;
		long now = System.currentTimeMillis();
		if (e.getId() != target || now - last > 3000) hits = 0;
		target = e.getId();
		hits++;
		dist = Math.sqrt(e.getBoundingBox().distanceToSqr(mc.player.getEyePosition()));
		last = now;
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		boolean show = editor || (mc.crosshairPickEntity != null && mc.crosshairPickEntity.getId() == target && System.currentTimeMillis() - last < 3000);
		String s = "Hits: " + (editor ? 7 : hits) + (reach.value ? String.format("  |  %.1f m", editor ? 2.9 : dist) : "");
		w = Hud.width(s) + 16;
		h = 16;
		if (!show) { w = 0; h = 0; return; }
		Hud.pill(g, 0, 0, w, h);
		Hud.text(g, s, 8, 4, 0xFFFFFFFF);
	}
}
