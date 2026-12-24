package dev.yoru.client.modules;

import java.lang.reflect.Method;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;

/** Switch for the Freecam mod (MinecraftFreecam, MIT, shipped in the Yoru modpack): on/off here = its toggle key. */
public class Freecam extends Module {
	private static final String CLS = "net.xolt.freecam.Freecam";
	private Method isOn, toggle;
	/** Keeps both hands (and what they hold) on screen while flying. */
	public final Setting.Bool showHands = add(new Setting.Bool("Show hands", true));
	private Boolean savedHand;
	/** Who acts when you click while flying: nobody, your body, or the flying camera only. */
	public final Setting.Mode interact = add(new Setting.Mode("Interaction", 2, "Off", "Player", "Freecam only").segments());
	private Boolean savedAllow;
	private Object savedMode;

	public Freecam() {
		super("Freecam", "Detach the camera and fly around without moving your player. Uses the Freecam mod from the modpack.", Category.WORLD, false);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> followMod());
	}

	/** Runs even while this module is off: when the mod is toggled with its own key, show the hands and mirror the state here. */
	private void followMod() {
		try {
			if (!bind()) return;
			if (modOn()) {
				hands(showHands.value);
				interaction(false);
				if (!isEnabled()) setEnabled(true); // onEnable sees the mod already on and does not flip it
			} else if (!isEnabled()) restoreHands();
		} catch (ReflectiveOperationException | RuntimeException ignored) { }
	}

	private boolean bind() {
		if (toggle != null) return true;
		try {
			Class<?> c = Class.forName(CLS);
			isOn = c.getMethod("isEnabled");
			toggle = c.getMethod("toggle");
			return true;
		} catch (Throwable t) { return false; }
	}

	/** True while the Freecam mod has the camera detached (own key or this module). */
	public static boolean detached() {
		try { return (boolean) Class.forName(CLS).getMethod("isEnabled").invoke(null); } catch (Throwable t) { return false; }
	}

	private boolean modOn() throws ReflectiveOperationException { return (boolean) isOn.invoke(null); }

	/** The mod reads its showHand flag every frame, so changing it in memory is enough (its saved config file is never written). */
	private void hands(boolean show) {
		try {
			Object cfg = Class.forName("net.xolt.freecam.config.ModConfig").getMethod("get").invoke(null);
			Object visual = Class.forName("net.xolt.freecam.config.model.ModConfigDTO").getField("visual").get(cfg.getClass().getMethod("getData").invoke(cfg));
			var f = visual.getClass().getField("showHand");
			if (savedHand == null) savedHand = f.getBoolean(visual);
			f.setBoolean(visual, show);
		} catch (ReflectiveOperationException | RuntimeException e) { /* hands stay as the mod has them, the rest still works */ }
	}

	/** Same trick as the hands: the mod reads allowInteract/interactionMode live; its config file is never written. */
	private void interaction(boolean restore) {
		try {
			Object cfg = Class.forName("net.xolt.freecam.config.ModConfig").getMethod("get").invoke(null);
			Object util = Class.forName("net.xolt.freecam.config.model.ModConfigDTO").getField("utility").get(cfg.getClass().getMethod("getData").invoke(cfg));
			var allow = util.getClass().getField("allowInteract");
			var mode = util.getClass().getField("interactionMode");
			if (savedAllow == null) { savedAllow = allow.getBoolean(util); savedMode = mode.get(util); }
			if (restore) { allow.setBoolean(util, savedAllow); mode.set(util, savedMode); savedAllow = null; savedMode = null; return; }
			allow.setBoolean(util, interact.index > 0);
			Class<?> e = mode.getType();
			mode.set(util, Enum.valueOf((Class) e, interact.index == 1 ? "PLAYER" : "CAMERA"));
		} catch (ReflectiveOperationException | RuntimeException e) { /* mod keeps its own interaction setting */ }
	}

	private void restoreHands() { if (savedAllow != null) interaction(true); if (savedHand != null) { boolean b = savedHand; savedHand = null; hands(b); savedHand = null; } }

	private void flip() {
		try { toggle.invoke(null); } catch (ReflectiveOperationException e) { setEnabled(false); }
	}

	@Override
	public void onEnable() {
		try { if (bind() && !modOn()) { flip(); if (showHands.value) hands(true); interaction(false); } } catch (ReflectiveOperationException e) { setEnabled(false); }
	}

	@Override
	public void onDisable() {
		try { if (bind() && modOn()) flip(); } catch (ReflectiveOperationException ignored) { }
		restoreHands();
	}

	/** Follows the mod when it switches itself off (its own key, damage, leaving the world) or when it is missing. */
	@Override
	public void onTick() {
		try { if (!bind() || !modOn()) { setEnabled(false); return; } hands(showHands.value); interaction(false); } catch (ReflectiveOperationException e) { setEnabled(false); }
	}
}
