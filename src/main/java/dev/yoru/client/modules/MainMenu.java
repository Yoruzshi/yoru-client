package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

public class MainMenu extends Module {
	public static MainMenu INSTANCE;
	public final Setting.Mode intro = add(new Setting.Mode("Intro", 1, "Loading fade", "Sakura bloom", "None"));
	public final Setting.Mode background = add(new Setting.Mode("Background", 10, "Night Sky", "Sakura", "Aurora", "Ocean Moon", "Mist",
			"Photo 1", "Photo 2", "Photo 3", "Photo 4", "Video 1", "Geass Eclipse"));
	public final Setting.Mode characterSide = add(new Setting.Mode("Character side", 0, "Left", "Right"));
	public final Setting.Bool parallax = add(new Setting.Bool("Parallax", true));
	public final Setting.Bool particles = add(new Setting.Bool("Particles", true));

	public MainMenu() {
		super("Main Menu", "Yoru's title screen: our loading screen fading into the menu, your character on the right, animated backgrounds you pick from the bottom-left corner, and your skins one click away.", Category.CLIENT, true);
		INSTANCE = this;
	}
}
