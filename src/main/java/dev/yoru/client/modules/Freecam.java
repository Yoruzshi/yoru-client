package dev.yoru.client.modules;

import java.lang.reflect.Method;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;

/** Switch for the Easy Freecam mod (included in the Yoru modpack): turning this on/off does what its toggle key does. */
public class Freecam extends Module {
	private static final String CLS = "dev.elpu7.easyFreecam.client.FreecamController";
	private Method isOn, toggle;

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

	private void flip() {
		try { toggle.invoke(null, mc); } catch (ReflectiveOperationException e) { setEnabled(false); }
	}

	@Override
	public void onEnable() {
		try { if (bind() && !modOn()) flip(); } catch (ReflectiveOperationException e) { setEnabled(false); }
	}

	@Override
	public void onDisable() {
		try { if (bind() && modOn()) flip(); } catch (ReflectiveOperationException ignored) { }
	}

	/** Follows the mod when it switches itself off (its own key, death, damage, leaving the world) or when it is missing. */
	@Override
	public void onTick() {
		try { if (!bind() || !modOn()) setEnabled(false); } catch (ReflectiveOperationException e) { setEnabled(false); }
	}
}
