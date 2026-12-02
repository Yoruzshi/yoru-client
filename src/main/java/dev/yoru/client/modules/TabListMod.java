package dev.yoru.client.modules;

import dev.yoru.client.media.MediaBridge;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.network.chat.Component;

/** Resizes the tab list (Tab key) and can show the shortened or full names, plus the song playing underneath. */
public class TabListMod extends Module {
	public static TabListMod INSTANCE;
	private final Setting.Num size = add(new Setting.Num("Size", 100, 50, 150, 5));
	private final Setting.Bool shorten = add(new Setting.Bool("Shorten names", false));
	private final Setting.Num shortenTo = add(new Setting.Num("Max letters", 10, 3, 16, 1));
	private final Setting.Bool showSong = add(new Setting.Bool("Show song", true));

	public TabListMod() {
		super("Tab List", "Resize the player list (Tab key), shorten long names, and show what's playing under it.", Category.HUD, true);
		INSTANCE = this;
	}

	public float scale() { return size.f() / 100f; }
	public boolean shortenNames() { return shorten.value; }
	public int maxLetters() { return shortenTo.i(); }

	@Override
	public void onTick() {
		if (!showSong.value || !MediaBridge.SUPPORTED) return;
		MediaBridge.start();
		MediaBridge.Track t = MediaBridge.track;
		mc.gui.hud.getTabList().setFooter(t != null && t.title() != null && !t.title().isBlank()
				? Component.literal("♪ " + t.title() + (t.artist() != null && !t.artist().isBlank() ? " - " + t.artist() : ""))
				: Component.empty());
	}

	@Override public void onDisable() { mc.gui.hud.getTabList().setFooter(Component.empty()); }
}
