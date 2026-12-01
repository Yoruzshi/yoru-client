package dev.yoru.client.modules;

import java.util.HexFormat;
import java.util.UUID;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/** Other players' names show as a fake "Playerxxxx" in your tab list and above their heads. Only your screen changes. */
public class NickHider extends Module {
	public static NickHider INSTANCE;
	private static final String[] ADJ = {"Shadow", "Silent", "Crimson", "Frost", "Storm", "Night", "Iron", "Swift", "Rogue", "Ghost"};

	public NickHider() {
		super("Nick Hider", "Replaces other players' names with a random tag, for streaming or just not getting distracted. Only on your screen.", Category.HUD, false);
		INSTANCE = this;
	}

	/** Deterministic fake name from the player's UUID, so it stays the same every time you see them. */
	public Component fake(UUID id) {
		int h = id.hashCode();
		String adj = ADJ[Math.floorMod(h, ADJ.length)];
		String num = HexFormat.of().toHexDigits(h).substring(0, 4);
		return Component.literal(adj + num);
	}

	public Component apply(PlayerInfo info, Component name) {
		if (!isEnabled() || mc.player == null || info.getProfile().getId().equals(mc.player.getUUID())) return name;
		return fake(info.getProfile().getId());
	}
}
