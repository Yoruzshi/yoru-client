package dev.yoru.client.modules;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Top bar: nick | FPS | server | clock. */
public class InfoBar extends HudModule {
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	private final Setting.Bool nick = add(new Setting.Bool("Nick", true));
	private final Setting.Bool fps = add(new Setting.Bool("FPS", true));
	private final Setting.Bool server = add(new Setting.Bool("Server", true));
	private final Setting.Bool clock = add(new Setting.Bool("Clock", true));

	public InfoBar() { super("Info Bar", "Your nick, FPS, server and clock in one clean bar.", true, 0.5, 0.0); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		StringBuilder sb = new StringBuilder();
		boolean leak = AntiLeak.INSTANCE != null && AntiLeak.INSTANCE.isEnabled();
		if (nick.value) sep(sb).append(leak ? "You" : mc.getUser().getName());
		if (fps.value) sep(sb).append(mc.getFps()).append(" FPS");
		if (server.value) sep(sb).append(leak ? "•••" : mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "Singleplayer");
		if (clock.value) sep(sb).append(LocalTime.now().format(CLOCK));
		String s = sb.length() == 0 ? "Hoshi" : sb.toString();
		w = Hud.width(s) + 16;
		h = 16;
		Hud.pill(g, 0, 0, w, h);
		Hud.text(g, s, 8, 4, 0xFFFFFFFF);
	}

	private static StringBuilder sep(StringBuilder sb) { return sb.length() == 0 ? sb : sb.append("  |  "); }
}
