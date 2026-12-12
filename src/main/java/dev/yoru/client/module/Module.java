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
