package dev.yoru.client.module;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;

public abstract class Module {
	protected static final Minecraft mc = Minecraft.getInstance();

	public final String name, description;
	public final Category category;
	public final boolean defaultOn;
	public final List<Setting> settings = new ArrayList<>();
	private boolean enabled;
	/** Raw GLFW key code bound to toggle this module in-game, or -1 if unbound. Set from the ClickGui's own bind button. */
	public int keyBind = -1;
	/** Modifier keys that must be held with keyBind: 1 Ctrl, 2 Alt, 4 Shift. */
	public int keyMods = 0;

	public static int modBit(int key) {
		return key == 341 || key == 345 ? 1 : key == 342 || key == 346 ? 2 : key == 340 || key == 344 ? 4 : 0;
	}

	/** Which modifiers are held right now, in the same bits. */
	public static int heldMods() {
		int m = 0;
		for (int k : new int[] {341, 345, 342, 346, 340, 344}) if (com.mojang.blaze3d.platform.InputConstants.isKeyDown(k)) m |= modBit(k);
		return m;
	}

	public static String modsLabel(int mods) {
		return (mods & 1) != 0 ? "Ctrl + " + modsLabel(mods & ~1) : (mods & 2) != 0 ? "Alt + " + modsLabel(mods & ~2) : (mods & 4) != 0 ? "Shift + " + modsLabel(mods & ~4) : "";
	}
	public transient boolean keyWasDown;

	protected Module(String name, String description, Category category, boolean defaultOn) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.defaultOn = defaultOn;
		this.enabled = defaultOn;
	}

	protected <T extends Setting> T add(T s) { settings.add(s); return s; }

	public boolean isEnabled() { return enabled; }

	public void setEnabled(boolean on) {
		if (on == enabled) return;
		enabled = on;
		if (on) onEnable(); else onDisable();
	}

	public void toggle() { setEnabled(!enabled); }

	/** Only allowed in singleplayer (combat / base finding tools). */
	public boolean singleplayerOnly() { return false; }

	/** Puts every setting back to how the client ships it. */
	public void resetSettings() { settings.forEach(Setting::reset); }

	public void onEnable() {}
	public void onDisable() {}
	public void onTick() {}
}
