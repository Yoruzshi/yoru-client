package dev.yoru.client.modules;


import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

public class MainMenu extends Module {
	public static MainMenu INSTANCE;
	// the order is the index the title screen switches on: new scenes go at the end
	private static final String[] BUILT_IN_BG = {"Night Sky", "Sakura", "Aurora", "Ocean Moon", "Mist", "Cozy Cabin"};

	public final Setting.Mode intro = add(new Setting.Mode("Intro", 0, "Starlight", "None"));
	public final Setting.Mode background = add(new Setting.Mode("Background", 5, BUILT_IN_BG));
	public final Setting.Bool parallax = add(new Setting.Bool("Parallax", true));
	public final Setting.Num depth = add(new Setting.Num("Depth", 1.2, 0.5, 1.6, 0.1));
	public final Setting.Bool sway = add(new Setting.Bool("Idle camera sway", true));
	public final Setting.Bool particles = add(new Setting.Bool("Particles", true));
	public final Setting.Bool charRight = add(new Setting.Bool("Character on right", true));

	public MainMenu() {
		super("Main Menu", "Hoshi's title screen: our loading screen fading into the menu, your character on the right, cozy animated backgrounds you pick from the bottom-left corner, and your skins one click away.", Category.CLIENT, true);
		INSTANCE = this;
	}
}
