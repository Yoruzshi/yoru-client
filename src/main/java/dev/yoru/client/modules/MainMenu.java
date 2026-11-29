package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

public class MainMenu extends Module {
	public static MainMenu INSTANCE;
	public final Setting.Mode intro = add(new Setting.Mode("Intro", 0, "Press to enter", "Sakura bloom", "Fade", "None"));
	public final Setting.Mode background = add(new Setting.Mode("Background", 1, "Night Sky", "Sakura", "Aurora", "Ocean Moon"));
	public final Setting.Bool parallax = add(new Setting.Bool("Parallax", true));
	public final Setting.Bool particles = add(new Setting.Bool("Particles", true));

	public MainMenu() {
		super("Main Menu", "Yoru's title screen: an intro when the game opens, animated backgrounds you pick from the bottom-left corner, and your skins one click away.", Category.CLIENT, true);
		INSTANCE = this;
	}
}
