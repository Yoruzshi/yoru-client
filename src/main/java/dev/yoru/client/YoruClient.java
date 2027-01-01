package dev.yoru.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import dev.yoru.client.gui.ClickGui;
import dev.yoru.client.gui.YoruTitleScreen;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import dev.yoru.client.modules.Crosshair;
import dev.yoru.client.modules.MainMenu;
import dev.yoru.client.render.CosmeticLayer;
import dev.yoru.client.render.World3D;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;

public class YoruClient implements ClientModInitializer {
	public static final String ID = "yoru";
	public static final Logger LOG = LoggerFactory.getLogger("Yoru");
	public static KeyMapping menuKey, zoomKey, cycleTotemKey, waypointKey, carKey;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.yoru.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, cat));
		zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.yoru.zoom", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, cat));
		// unbound by default (vanilla's own sentinel for "no key assigned" - raw -1 crashed MouseHandler.grabMouse's
		// key-state scan on some drivers when a world loaded), set from Options > Controls > Yoru
		waypointKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.yoru.waypoint", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), cat));
		carKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.yoru.car", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, cat));
		cycleTotemKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.yoru.cycle_totem", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), cat));

		Config.load();
		Fonts.init();
		PackFixer.runAsync();
		Stats.init();
		Space.init();

		ClientTickEvents.END_CLIENT_TICK.register(YoruClient::tick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { Config.save(); Stats.save(); Space.stop(); });
		// also save every 30 s: closing the game from the launcher / a crash skipped the save, so toggles and settings were lost
		int[] autosave = {0};
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (mc.options != null && ++autosave[0] % 600 == 0) Config.save(); });

		HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, Identifier.fromNamespaceAndPath(ID, "hud"), (g) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.gui.screen() instanceof ClickGui) return; // the editor draws them itself
			for (Module m : ModuleManager.MODULES) if (m instanceof HudModule h && h.isEnabled()) { long t0 = Profiler.t(); h.extract(g, false); Profiler.add(m, t0); }
			if (Profiler.on) Profiler.draw(g);
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, Identifier.fromNamespaceAndPath(ID, "esp"), dev.yoru.client.render.Esp2D::drawAll);
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g) -> {
			if (Crosshair.INSTANCE.isEnabled()) Crosshair.INSTANCE.draw(g);
			else vanilla.extractRenderState(g);
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, Identifier.fromNamespaceAndPath(ID, "lowhealth"), (g) -> {
			if (dev.yoru.client.modules.LowHealthWarning.INSTANCE != null) dev.yoru.client.modules.LowHealthWarning.INSTANCE.draw(g);
		});
		World3D.init();
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new CosmeticLayer(avatar));
		});
		LOG.info("Yoru Client loaded");
	}

	private static boolean narratorKilled;
	private static boolean perfDefaultsApplied;

	private static void tick(Minecraft mc) {
		if (!narratorKilled) { // force off, including the first-launch announcement - nobody asked for this
			narratorKilled = true;
			if (mc.options.narrator().get() != net.minecraft.client.NarratorStatus.OFF) {
				mc.options.narrator().set(net.minecraft.client.NarratorStatus.OFF);
				mc.options.save();
			}
		}
		if (!perfDefaultsApplied) { // one-time defaults, only touched once so later manual changes stick
			perfDefaultsApplied = true;
			mc.options.renderDistance().set(8);
			mc.options.simulationDistance().set(6);
			mc.options.guiScale().set(2);
			mc.options.save();
		}
		if (mc.gui.screen() instanceof TitleScreen && MainMenu.INSTANCE.isEnabled()) mc.gui.setScreen(new YoruTitleScreen());
		while (menuKey.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new ClickGui());
		while (waypointKey.consumeClick()) if (mc.gui.screen() == null) dev.yoru.client.modules.Waypoints.addHere();
		while (carKey.consumeClick()) if (mc.gui.screen() == null && dev.yoru.client.modules.Garage.INSTANCE != null) dev.yoru.client.modules.Garage.INSTANCE.useKey();
		while (cycleTotemKey.consumeClick())
			if (dev.yoru.client.modules.PvpPacks.INSTANCE != null) dev.yoru.client.modules.PvpPacks.INSTANCE.cycleTotem();
		Stats.tick();
		Space.tick(mc);
		if (mc.level != null && mc.level.getGameTime() % 1200 == 0) Stats.save(); // every ~60s

		boolean singleplayer = mc.hasSingleplayerServer();
		boolean pollKeys = mc.gui.screen() == null && mc.level != null;
		for (Module m : ModuleManager.MODULES) {
			if (pollKeys && m.keyBind >= 0) {
				boolean down = m.comboDown();
				if (down && !m.keyWasDown) m.toggle();
				m.keyWasDown = down;
			}
			if (!m.isEnabled()) continue;
			if (m.singleplayerOnly() && !singleplayer && mc.level != null) { m.setEnabled(false); continue; }
			long t0 = Profiler.t();
			m.onTick();
			Profiler.add(m, t0);
		}
	}
}
