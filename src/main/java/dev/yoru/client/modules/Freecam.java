package dev.yoru.client.modules;

import java.lang.reflect.Method;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Switch for the Easy Freecam mod (included in the Yoru modpack): turning this on/off does what its toggle key does. */
public class Freecam extends Module {
	private static final String CLS = "dev.elpu7.easyFreecam.client.FreecamController";
	private Method isOn, toggle;
	/** Keeps both hands (and what they hold) on screen while flying; the mod hides them by default. */
	public final Setting.Bool showHands = add(new Setting.Bool("Show hands", true));
	private Boolean savedHand;

	public Freecam() { super("Freecam", "Detach the camera and fly around without moving your player. Uses the Easy Freecam mod from the modpack.", Category.WORLD, false); }

	private boolean bind() {
		if (toggle != null) return true;
		try {
			Class<?> c = Class.forName(CLS);
			isOn = c.getMethod("isEnabled");
			toggle = c.getDeclaredMethod("toggle", net.minecraft.client.Minecraft.class);
			toggle.setAccessible(true); // the mod only exposes toggle through its key, so call the same method the key calls
			return true;
		} catch (Throwable t) { return false; }
	}

	private boolean modOn() throws ReflectiveOperationException { return (boolean) isOn.invoke(null); }

	/** Easy Freecam reads its showHand flag every frame, so setting it in memory is enough (its saved config file is never touched). */
	private void hands(boolean show) {
		try {
			Object cfg = Class.forName(CLS.replace("FreecamController", "EasyFreecamConfigManager")).getMethod("getConfig").invoke(null);
			var f = cfg.getClass().getField("showHand");
			if (savedHand == null) savedHand = f.getBoolean(cfg);
			f.setBoolean(cfg, show);
		} catch (ReflectiveOperationException | RuntimeException e) { /* hands stay hidden, the rest still works */ }
	}

	private void restoreHands() { if (savedHand != null) { hands(savedHand); savedHand = null; } }

	private void flip() {
		try { toggle.invoke(null, mc); } catch (ReflectiveOperationException e) { setEnabled(false); }
	}

	@Override
	public void onEnable() {
		try { if (bind() && !modOn()) { flip(); if (showHands.value) hands(true); } } catch (ReflectiveOperationException e) { setEnabled(false); }
	}

	@Override
	public void onDisable() {
		try { if (bind() && modOn()) flip(); } catch (ReflectiveOperationException ignored) { }
		restoreHands();
	}

	/** Follows the mod when it switches itself off (its own key, death, damage, leaving the world) or when it is missing. */
	@Override
	public void onTick() {
		try { if (!bind() || !modOn()) { setEnabled(false); return; } hands(showHands.value); } catch (ReflectiveOperationException e) { setEnabled(false); }
	}
}
