package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Shrinks your held sword so it reads like a small blade in hand, for a clearer view in a fight. Your own design, not a reskin. */
public class Knives extends Module {
	public static Knives INSTANCE;
	private final Setting.Num scale = add(new Setting.Num("Scale", 60, 30, 100, 5));
	private final Setting.Bool lower = add(new Setting.Bool("Lower in view", true));

	public Knives() {
		super("Knives", "Shrinks your held sword to a compact blade so it blocks less of your view in combat. Doesn't touch the PvP Packs texture.", Category.VISUALS, false);
		INSTANCE = this;
	}

	public boolean applies(ItemStack st) {
		if (!isEnabled() || st.isEmpty()) return false;
		return BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().endsWith("_sword");
	}

	public float scale() { return scale.f() / 100f; }
	public boolean lower() { return lower.value; }
}
