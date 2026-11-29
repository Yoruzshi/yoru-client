package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

public class MainMenu extends Module {
	public static MainMenu INSTANCE;
	public final Setting.Bool snow = add(new Setting.Bool("Falling snow", true));
	public final Setting.Bool stars = add(new Setting.Bool("Stars", true));

	public MainMenu() {
		super("Main Menu", "Yoru's title screen, with its animated background and intro.", Category.CLIENT, true);
		INSTANCE = this;
	}
}
