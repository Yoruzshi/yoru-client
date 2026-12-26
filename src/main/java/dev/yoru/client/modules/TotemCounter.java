package dev.yoru.client.modules;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/** Counts totem pops per entity and shows them on the HUD (+ optional chat message). */
public class TotemCounter extends HudModule {
	public static TotemCounter INSTANCE;
	private final Setting.Bool chat = add(new Setting.Bool("Chat message", true));
	private final Setting.Bool self = add(new Setting.Bool("Count yourself", true));
	private final Map<String, Integer> pops = new LinkedHashMap<>();

	public TotemCounter() {
		super("Totem Pops", "Counts every totem that pops, yours and everyone else's, like a scoreboard.", Category.COMBAT, false, 0.01, 0.45);
		INSTANCE = this;
	}

	/** Called from the entity event mixin (event 35 = totem used). */
	public void onPop(LivingEntity e) {
		if (!isEnabled() || (!self.value && e == mc.player)) return;
		String name = e.getName().getString();
		int n = pops.merge(name, 1, Integer::sum);
		if (chat.value && mc.player != null) mc.player.sendSystemMessage(Component.literal("§d[Hoshi] §f" + name + " popped §d" + n + "§f totem" + (n == 1 ? "" : "s")));
	}

	@Override
	public void onTick() {
		if (mc.level == null) pops.clear();
		else if (mc.player != null && mc.player.isDeadOrDying()) pops.remove(mc.player.getName().getString());
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		Map<String, Integer> show = pops.isEmpty() && editor ? Map.of("Player", 2, "Steve", 12) : pops;
		if (show.isEmpty()) { w = 60; h = 14; return; }
		w = 60;
		for (var en : show.entrySet()) w = Math.max(w, Hud.width(en.getKey() + " \u25b7 " + en.getValue()) + 12);
		h = 4 + show.size() * 10;
		g.fill(0, 0, w, h, 0x90000000); // chat-like box
		g.fill(0, 0, 1, h, HudTheme.INSTANCE.accent(255, 0));
		int y = 2;
		for (var en : show.entrySet()) {
			String name = en.getKey(), arrow = " \u25b7 ", n = String.valueOf(en.getValue());
			Hud.text(g, name, 5, y, 0xFFE8E8E8);
			Hud.text(g, arrow, 5 + Hud.width(name), y, 0xFF9A9AA6);
			Hud.text(g, n, 5 + Hud.width(name + arrow), y, en.getValue() >= 10 ? 0xFFFF5A6A : 0xFFFFD84A);
			y += 10;
		}
	}
}
