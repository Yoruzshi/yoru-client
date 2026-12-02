package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/** Streamer-safe toggle: hides your own name (tab list, Info Bar) and your coordinates while it's on. */
public class AntiLeak extends Module {
	public static AntiLeak INSTANCE;

	public AntiLeak() {
		super("Anti Leak", "Hides your name and coordinates everywhere on screen, for streaming.", Category.HUD, false);
		INSTANCE = this;
	}

	/** Masks the local player's own tab-list name; leaves everyone else alone. */
	public Component name(PlayerInfo info, Component name) {
		if (!isEnabled() || mc.player == null || !info.getProfile().id().equals(mc.player.getUUID())) return name;
		return Component.literal("You");
	}
}
