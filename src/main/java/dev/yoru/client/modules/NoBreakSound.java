package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Silences the sound blocks make when broken (see SoundManagerMixin). */
public class NoBreakSound extends Module {
	public static NoBreakSound INSTANCE;
	public final Setting.Bool placing = add(new Setting.Bool("Also placing", false));

	public NoBreakSound() {
		super("No Break Sound", "Mutes the sound of breaking blocks, optionally placing them too.", Category.WORLD, false);
		INSTANCE = this;
	}
}
