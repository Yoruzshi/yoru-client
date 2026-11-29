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
		super("Totem Pops", "Counts popped totems for you and others.", Category.COMBAT, false, 0.01, 0.45);
		INSTANCE = this;
	}

	/** Called from the entity event mixin (event 35 = totem used). */
	public void onPop(LivingEntity e) {
		if (!isEnabled() || (!self.value && e == mc.player)) return;
		String name = e.getName().getString();
		int n = pops.merge(name, 1, Integer::sum);
		if (chat.value && mc.player != null) mc.player.sendSystemMessage(Component.literal("§d[Yoru] §f" + name + " popped §d" + n + "§f totem" + (n == 1 ? "" : "s")));
	}

	@Override
	public void onTick() {
		if (mc.level == null) pops.clear();
		else if (mc.player != null && mc.player.isDeadOrDying()) pops.remove(mc.player.getName().getString());
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		Map<String, Integer> show = pops.isEmpty() && editor ? Map.of("Player", 2) : pops;
		if (show.isEmpty()) { w = 60; h = 16; return; }
		w = 70;
		for (var en : show.entrySet()) w = Math.max(w, Hud.width(en.getKey() + "  " + en.getValue()) + 22);
		h = 16 + show.size() * 11;
		Hud.pill(g, 0, 0, w, h);
		Hud.text(g, "Totem Pops", 8, 4, Theme.INSTANCE.accent(255, 0));
		int y = 16;
		for (var en : show.entrySet()) {
			Hud.text(g, en.getKey(), 8, y, 0xFFFFFFFF);
			String v = String.valueOf(en.getValue());
			Hud.text(g, v, w - 8 - Hud.width(v), y, 0xFFFFD84A);
			y += 11;
		}
	}
}
