package dev.yoru.client.modules;

import dev.yoru.client.Stats;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shows today's and total playtime plus session count, like the profile screen some other clients have. */
public class PlaytimeHud extends HudModule {
	public PlaytimeHud() { super("Playtime", "Shows today's playtime, total playtime and how many sessions you've had.", Category.HUD, false, 0.01, 0.7); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		String today = "Today " + Stats.fmt(editor && Stats.todayMs == 0 ? 732_000 : Stats.todayMs);
		String total = "Total " + Stats.fmt(editor && Stats.totalMs == 0 ? 9_154_000 : Stats.totalMs);
		String ses = "Sessions " + (editor && Stats.sessions == 0 ? 128 : Stats.sessions);
		w = Math.max(Math.max(Hud.width(today), Hud.width(total)), Hud.width(ses)) + 12;
		h = 34;
		g.fill(0, 0, w, h, 0x90000000);
		g.fill(0, 0, 1, h, HudTheme.INSTANCE.accent(255, 0));
		Hud.text(g, today, 5, 3, 0xFFE8E8E8);
		Hud.text(g, total, 5, 13, 0xFFE8E8E8);
		Hud.text(g, ses, 5, 23, 0xFFE8E8E8);
	}
}
