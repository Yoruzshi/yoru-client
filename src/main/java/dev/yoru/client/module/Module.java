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
	/** Other keys that must be held together with keyBind (a combination like Alt + F3 or A + B). */
	public int[] keyExtra = new int[0];

	private static final int[] MODIFIERS = {340, 341, 342, 344, 345, 346};

	public boolean comboDown() {
		if (!com.mojang.blaze3d.platform.InputConstants.isKeyDown(keyBind)) return false;
		for (int k : keyExtra) if (!com.mojang.blaze3d.platform.InputConstants.isKeyDown(k)) return false;
		// a held Ctrl/Alt/Shift that isn't part of this bind blocks it, so "F3" doesn't fire while you press "Alt + F3"
		outer:
		for (int k : MODIFIERS) {
			if (!com.mojang.blaze3d.platform.InputConstants.isKeyDown(k) || k == keyBind) continue;
			for (int x : keyExtra) if (x == k) continue outer;
			return false;
		}
		return true;
	}

	public static String keyName(int k) {
		try { return com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD.getOrCreate(k).getDisplayName().getString(); }
		catch (Throwable t) { return "key " + k; }
	}

	public String bindLabel() {
		StringBuilder sb = new StringBuilder();
		for (int k : keyExtra) sb.append(keyName(k)).append(" + ");
		return sb.append(keyName(keyBind)).toString();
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

	public void toggle() { setEnabled(!enabled); dev.yoru.client.modules.ModuleToasts.push(this, enabled); dev.yoru.client.Config.save(); } // saved right away so a crash does not lose the switch

	/** Only allowed in singleplayer (combat / base finding tools). */
	public boolean singleplayerOnly() { return false; }

	/** Puts every setting back to how the client ships it. */
	public void resetSettings() { settings.forEach(Setting::reset); }

	public void onEnable() {}
	public void onDisable() {}
	public void onTick() {}
}
