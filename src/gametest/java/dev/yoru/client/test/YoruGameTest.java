package dev.yoru.client.test;

import dev.yoru.client.gui.ClickGui;
import dev.yoru.client.gui.YoruTitleScreen;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import dev.yoru.client.modules.JumpCircles;
import dev.yoru.client.modules.KillEffects;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.TitleScreen;

/** Smoke test run in CI: boots the real client, opens our screens, turns modules on, saves screenshots. */
public class YoruGameTest implements FabricClientGameTest {
	private static Object g(Object o, String n) throws ReflectiveOperationException {
		var m = o.getClass().getDeclaredMethod(n); m.setAccessible(true); return m.invoke(o);
	}

	private static Module mod(String name) {
		return ModuleManager.MODULES.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
	}

	private static void on(ClientGameTestContext ctx, String... names) {
		ctx.runOnClient(mc -> { for (String n : names) mod(n).setEnabled(true); });
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.waitForScreen(YoruTitleScreen.class);
		ctx.waitTicks(8);
		ctx.takeScreenshot("00_loading_fade");
		ctx.runOnClient(mc -> YoruTitleScreen.skipIntro());
		String[] bgs = {"night", "sakura", "aurora", "ocean", "mist", "cabin"};
		for (int i : new int[] {2, 3, 0, 1, 4, 5}) {
			ctx.runOnClient(mc -> dev.yoru.client.modules.MainMenu.INSTANCE.background.index = i);
			ctx.waitTicks(100); // painted scenes need a moment on first show
			ctx.takeScreenshot("01_title_" + bgs[i]);
		}
		ctx.runOnClient(mc -> ((YoruTitleScreen) mc.gui.screen()).openPicker());
		ctx.waitTicks(5);
		ctx.takeScreenshot("01_title_picker");

		ctx.setScreen(ClickGui::new);
		ctx.waitTicks(20);
		ctx.takeScreenshot("02_menu");
		ctx.setScreen(YoruTitleScreen::new);

		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("/time set day");
			sp.getServer().runCommand("/setblock 0 -60 3 minecraft:oak_log");
			sp.getServer().runCommand("/setblock 2 -60 6 minecraft:chest");
			sp.getServer().runCommand("/fill 4 -60 9 6 -60 10 minecraft:barrel");
			sp.getServer().runCommand("/summon minecraft:zombie 3 -60 8 {NoAI:1b}");
			sp.getServer().runCommand("/summon minecraft:pig -3 -60 7 {NoAI:1b}");
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 0 30");
			ctx.runOnClient(mc -> { // a fake song so the media widget and its lyrics show on Linux CI
				var t = new dev.yoru.client.media.MediaBridge.Track(true, "Midnight Petals", "Yoru Band", "Night", 71000, 214000, System.currentTimeMillis());
				dev.yoru.client.media.MediaBridge.track = t;
				dev.yoru.client.media.Lyrics.update(t);
				dev.yoru.client.media.Lyrics.lines = java.util.List.of(new dev.yoru.client.media.Lyrics.Line(60000, "Under the moon the petals fall"),
						new dev.yoru.client.media.Lyrics.Line(76000, "and the night sings back to me"));
			});
			sp.getServer().runCommand("/give @a minecraft:totem_of_undying 2");
			sp.getServer().runCommand("/give @a minecraft:diamond_sword");
			sp.getServer().runCommand("/give @a minecraft:ender_pearl 16");
			sp.getServer().runCommand("/give @a minecraft:golden_apple 12");
			sp.getServer().runCommand("/give @a minecraft:obsidian 128");
			sp.getServer().runCommand("/give @a minecraft:end_crystal 64");
			for (String it : new String[] {"totem_of_undying 3", "arrow 64", "cooked_beef 32", "experience_bottle 64", "respawn_anchor 16", "glowstone 64", "netherite_pickaxe", "bow"})
				sp.getServer().runCommand("/give @a minecraft:" + it);
			on(ctx, "Keystrokes", "Block Overlay", "Crosshair", "Inventory HUD");
			ctx.waitTicks(30);
			ctx.takeScreenshot("03_ingame_overlay");
			// Block Overlay "Render through blocks": aim at a stone block, with and without it
			sp.getServer().runCommand("/setblock 0 -59 4 minecraft:stone");
			sp.getServer().runCommand("/tp @a 0.5 -59 0.5 0 14");
			ctx.waitTicks(25);
			ctx.runOnClient(mc -> setMode("Block Overlay", "Animation", 0)); // steady fill so shots compare
			ctx.waitTicks(5);
			ctx.takeScreenshot("03_block_normal");
			ctx.runOnClient(mc -> setBool("Block Overlay", "Render through blocks", true));
			ctx.waitTicks(10);
			ctx.takeScreenshot("03_block_through");
			ctx.waitTicks(20);
			ctx.takeScreenshot("03_block_through2");
			ctx.runOnClient(mc -> setBool("Block Overlay", "Render through blocks", false));
			// Clean Water: a pool with gold/diamond on its floor, seen from above, off vs on
			sp.getServer().runCommand("/fill 3 -62 3 8 -61 8 minecraft:water");
			sp.getServer().runCommand("/setblock 5 -63 5 minecraft:gold_block");
			sp.getServer().runCommand("/setblock 4 -63 6 minecraft:diamond_block");
			sp.getServer().runCommand("/setblock 6 -63 4 minecraft:redstone_block");
			sp.getServer().runCommand("/fill 5 -56 1 5 -50 1 minecraft:stone"); // pillar: look down on the pool from above
			sp.getServer().runCommand("/tp @a 5.5 -49 1.5 0 62");
			ctx.runOnClient(mc -> mod("Block Overlay").setEnabled(false));
			sp.getServer().runCommand("/summon minecraft:item 5.5 -59 -1.5 {Item:{id:\"minecraft:diamond_sword\",count:1}}"); // ItemPhysic: should lie flat
			ctx.waitTicks(60);
			ctx.takeScreenshot("03_water_vanilla");
			ctx.runOnClient(mc -> mod("Clean Water").setEnabled(true));
			ctx.waitTicks(80);
			ctx.takeScreenshot("03_water_clean");
			// ItemPhysic: dropped sword lies flat on the ground, seen from close
			sp.getServer().runCommand("/tp @a 5.5 -60 -4.5 0 35");
			ctx.waitTicks(40);
			ctx.takeScreenshot("03_itemphysic");
			ctx.runOnClient(mc -> { mod("Clean Water").setEnabled(false); mod("Block Overlay").setEnabled(true); });
			// ESP overlay: boxes must sit exactly on the blocks, and labels must vanish when you look away
			sp.getServer().runCommand("/setblock -2 -60 6 minecraft:ancient_debris");
			sp.getServer().runCommand("/setblock 3 -60 5 minecraft:spawner");
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 0 25");
			ctx.runOnClient(mc -> { mod("Ancient Debris ESP").setEnabled(true); mod("Spawner Beam").setEnabled(true); });
			ctx.waitTicks(90);
			ctx.takeScreenshot("03c_esp_aligned");
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 180 25");
			ctx.waitTicks(10);
			ctx.takeScreenshot("03c_esp_behind");
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 0 30");
			ctx.runOnClient(mc -> { mod("Ancient Debris ESP").setEnabled(false); mod("Spawner Beam").setEnabled(false); });
			// Auto Crystal / Auto Anchor: a cow stands next to obsidian; the module must place and set off its explosive on its own
			sp.getServer().runCommand("/tp @a 20.5 -60 19.5 0 20");
			sp.getServer().runCommand("/setblock 22 -61 22 minecraft:obsidian");
			sp.getServer().runCommand("/summon minecraft:cow 22.5 -60 23.5 {NoAI:1b,PersistenceRequired:1b}");
			sp.getServer().runCommand("/give @a minecraft:end_crystal 8");
			sp.getServer().runCommand("/effect give @a minecraft:resistance 600 4 true"); // the explosions must not kill the test player
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> { setBool("Auto Crystal", "Mobs (to test it)", true); mod("Auto Crystal").setEnabled(true); });
			ctx.waitTicks(30);
			ctx.takeScreenshot("03d_autocrystal");
			ctx.waitTicks(30);
			ctx.runOnClient(mc -> {
				mod("Auto Crystal").setEnabled(false);
				var cows = mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, mc.player.getBoundingBox().inflate(10), m -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals("cow"));
				var crystals = mc.level.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class, mc.player.getBoundingBox().inflate(10));
				dev.yoru.client.YoruClient.LOG.info("[test] AutoCrystal: cows alive={} crystals left={}", cows.size(), crystals.size());
			});
			sp.getServer().runCommand("/kill @e[type=minecraft:cow]");
			sp.getServer().runCommand("/clear @a");
			sp.getServer().runCommand("/summon minecraft:cow 22.5 -60 23.5 {NoAI:1b,PersistenceRequired:1b}");
			sp.getServer().runCommand("/effect give @a minecraft:resistance 600 4 true");
			sp.getServer().runCommand("/give @a minecraft:respawn_anchor 2");
			sp.getServer().runCommand("/give @a minecraft:glowstone 8");
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> { setBool("Auto Anchor", "Mobs (to test it)", true); mod("Auto Anchor").setEnabled(true); });
			ctx.waitTicks(40);
			ctx.takeScreenshot("03d_autoanchor");
			ctx.runOnClient(mc -> {
				mod("Auto Anchor").setEnabled(false);
				int n = 0;
				for (int dx = -6; dx <= 6; dx++) for (int dy = -3; dy <= 3; dy++) for (int dz = -6; dz <= 6; dz++)
					if (mc.level.getBlockState(new net.minecraft.core.BlockPos(22 + dx, -60 + dy, 23 + dz)).is(net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR)) n++;
				var cows = mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, mc.player.getBoundingBox().inflate(10), m -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals("cow"));
				dev.yoru.client.YoruClient.LOG.info("[test] AutoAnchor: anchors left={} cows alive={}", n, cows.size());
			});
			sp.getServer().runCommand("/clear @a");
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 0 30");
			sp.getServer().runCommand("/effect give @a minecraft:fire_resistance 600 0 true");
			ctx.waitTicks(200); // the anchor test left the player burning
			// Shock Wave: drop from 4 blocks, the landing must throw a ring along the floor
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 0 15");
			ctx.runOnClient(mc -> { mod("Block Overlay").setEnabled(false); mod("Shock Wave").setEnabled(true); setMode("Shock Wave", "When", 2); setMode("Shock Wave", "Style", 2); });
			ctx.waitTicks(20);
			sp.getServer().runCommand("/tp @a 0.5 -56 0.5 0 15");
			ctx.waitTicks(11);
			for (int k = 0; k < 4; k++) { ctx.takeScreenshot("03f_shockwave_" + k); ctx.waitTicks(2); }
			ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] ShockWave waves={}", dev.yoru.client.modules.ShockWave.waves));
			ctx.runOnClient(mc -> mod("Shock Wave").setEnabled(false));
			ctx.runOnClient(mc -> dev.yoru.client.modules.Waypoints.addHere());
			ctx.waitTicks(6);
			ctx.takeScreenshot("03j0_waypoint_toast");
			// Time Changer: force midnight client-side, then noon
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 15 -35");
			ctx.runOnClient(mc -> { mod("Time Changer").setEnabled(true); setMode("Time Changer", "Time", 4); });
			ctx.waitTicks(10);
			ctx.takeScreenshot("03j_time_midnight");
			ctx.runOnClient(mc -> { setMode("Time Changer", "Time", 3); });
			ctx.waitTicks(10);
			ctx.takeScreenshot("03k_time_sunset");
			ctx.runOnClient(mc -> mod("Time Changer").setEnabled(false));
			// Garage: all four cars in third person, then a short drive (log-verified)
			sp.getServer().runCommand("/tp @a 300.5 -60 300.5 0 5"); // away from the leftovers of earlier tests
			ctx.waitTicks(40);
			ctx.runOnClient(mc -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); mod("Garage").setEnabled(true); dev.yoru.client.modules.Garage.showcase = true; });
			ctx.waitTicks(10);
			ctx.takeScreenshot("03m_garage_cars");
			ctx.runOnClient(mc -> { dev.yoru.client.modules.Garage.showcase = false; });
			for (int ci = 0; ci < 8; ci++) {
				final int cii = ci;
				ctx.runOnClient(mc -> dev.yoru.client.modules.Garage.showOnly = cii);
				ctx.waitTicks(3);
				ctx.takeScreenshot("03m_car_" + ci);
			}
			ctx.runOnClient(mc -> dev.yoru.client.modules.Garage.showOnly = -1);
			ctx.runOnClient(mc -> { var gg = dev.yoru.client.modules.Garage.INSTANCE; gg.useKey(); dev.yoru.client.modules.Garage.debugThrottle = 1f; dev.yoru.client.modules.Garage.debugSteer = 0; dev.yoru.client.YoruClient.LOG.info("[test] garage start driving={} pos={},{}", gg.driving(), mc.player.getX(), mc.player.getZ()); });
			ctx.waitTicks(50);
			ctx.runOnClient(mc -> { var gg = dev.yoru.client.modules.Garage.INSTANCE; dev.yoru.client.modules.Garage.debugSteer = 1; dev.yoru.client.YoruClient.LOG.info("[test] garage after 50 ticks driving={} speed={} b/s pos={},{}", gg.driving(), gg.speedBlocksPerSecond(), mc.player.getX(), mc.player.getZ()); });
			ctx.waitTicks(25);
			ctx.takeScreenshot("03n_garage_driving");
			ctx.runOnClient(mc -> { var gg = dev.yoru.client.modules.Garage.INSTANCE; dev.yoru.client.YoruClient.LOG.info("[test] garage after turn speed={} yaw={} pos={},{}", gg.speedBlocksPerSecond(), mc.player.getYRot(), mc.player.getX(), mc.player.getZ()); dev.yoru.client.modules.Garage.debugThrottle = null; gg.useKey(); mod("Garage").setEnabled(false); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
});
			ctx.setScreen(() -> new ClickGui(Category.GARAGE, mod("Garage")));
			ctx.waitTicks(20);
			ctx.takeScreenshot("03o_garage_tiles");
			ctx.setScreen(() -> null);
			// Garage suspension: a stair-like ramp of half-block steps; parked nose-up, parked across it (roll), then driven up it
			var cmd = sp.getServer();
			cmd.runCommand("/fill 347 -60 304 353 -60 304 minecraft:stone_slab[type=bottom]");
			cmd.runCommand("/fill 347 -60 305 353 -60 305 minecraft:stone");
			cmd.runCommand("/fill 347 -60 306 353 -60 306 minecraft:stone");
			cmd.runCommand("/fill 347 -59 306 353 -59 306 minecraft:stone_slab[type=bottom]");
			cmd.runCommand("/fill 347 -60 307 353 -59 314 minecraft:stone");
			cmd.runCommand("/tp @a 347.5 -60 301.5 -36.9 8");
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mod("Garage").setEnabled(true); });
			ctx.waitTicks(4);
			ctx.runOnClient(mc -> dev.yoru.client.modules.Garage.INSTANCE.debugPlace(0, 350.5, 304.8, 0f));
			ctx.waitTicks(45);
			ctx.takeScreenshot("03q_garage_ramp_pitch");
			ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] garage parked on ramp {}", dev.yoru.client.modules.Garage.INSTANCE.debugState()));
			ctx.runOnClient(mc -> dev.yoru.client.modules.Garage.INSTANCE.debugPlace(5, 350.5, 305.5, 90f));
			ctx.waitTicks(45);
			ctx.takeScreenshot("03r_garage_ramp_roll");
			ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] garage parked across ramp {}", dev.yoru.client.modules.Garage.INSTANCE.debugState()));
			ctx.setScreen(() -> null);
			// drive the Hatch up the ramp
			sp.getServer().runCommand("/tp @a 350.5 -60 299.5 0 10");
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> { var gg = dev.yoru.client.modules.Garage.INSTANCE; gg.debugPlace(1, 350.5, 300.5, 0f); });
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> { var gg = dev.yoru.client.modules.Garage.INSTANCE; gg.useKey(); dev.yoru.client.modules.Garage.debugThrottle = 1f; dev.yoru.client.modules.Garage.debugSteer = 0; });
			for (int k = 0; k < 6; k++) {
				ctx.waitTicks(8);
				ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] garage ramp drive {} y={} z={}", dev.yoru.client.modules.Garage.INSTANCE.debugState(), mc.player.getY(), mc.player.getZ()));
				if (k == 2) ctx.takeScreenshot("03s_garage_ramp_drive");
			}
			ctx.runOnClient(mc -> { var gg = dev.yoru.client.modules.Garage.INSTANCE; dev.yoru.client.modules.Garage.debugThrottle = null; gg.useKey(); mod("Garage").setEnabled(false); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); });
			// Swing Styles: first person with a sword, one frame mid-swing per style
			sp.getServer().runCommand("/item replace entity @a weapon.mainhand with minecraft:iron_sword");
			ctx.runOnClient(mc -> mod("Swing Styles").setEnabled(true));
			for (int sw = 0; sw < 7; sw++) {
				final int swi = sw;
				ctx.runOnClient(mc -> { setMode("Swing Styles", "Style", swi); net.minecraft.client.KeyMapping.click(net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)); });
				ctx.waitTicks(3);
				ctx.takeScreenshot("03p_swing_" + sw);
				ctx.waitTicks(10);
			}
			ctx.runOnClient(mc -> mod("Swing Styles").setEnabled(false));
			// toast: a user-made toggle (like the keybind does) pops a capsule on the HUD
			ctx.runOnClient(mc -> mod("Shock Wave").toggle());
			ctx.waitTicks(6);
			ctx.takeScreenshot("03g_toast");
			ctx.runOnClient(mc -> mod("Shock Wave").setEnabled(false));
			ctx.setScreen(() -> new ClickGui(Category.COSMETICS, mod("Jump Circles")));
			ctx.waitTicks(20);
			ctx.takeScreenshot("03h_gui_detail");
			ctx.runOnClient(mc -> ClickGui.shrink = 0.55f);
			ctx.setScreen(() -> new ClickGui(Category.COSMETICS, mod("Jump Circles")));
			ctx.waitTicks(40);
			ctx.takeScreenshot("03h2_gui_decor");
			ctx.waitTicks(60);
			ctx.takeScreenshot("03h3_gui_decor_later");
			ctx.runOnClient(mc -> ClickGui.shrink = 1f);
			ctx.runOnClient(mc -> dev.yoru.client.Config.saveHudLayout("Layout 1"));
			ctx.setScreen(() -> new ClickGui().tab(3));
			ctx.waitTicks(10);
			ctx.takeScreenshot("03i_hud_layouts");
			ctx.runOnClient(mc -> { dev.yoru.client.Config.loadHudLayout("Layout 1"); dev.yoru.client.YoruClient.LOG.info("[test] hud layouts={}", dev.yoru.client.Config.hudLayouts()); dev.yoru.client.Config.deleteHudLayout("Layout 1"); });
			ctx.setScreen(() -> null);
			// physical-pixel rounding only kicks in above GUI scale 1: look at the HUD and the menu at scale 2
			ctx.runOnClient(mc -> { mc.getWindow().setGuiScale(2); });
			ctx.waitTicks(10);
			ctx.takeScreenshot("03b_hud_scale2");
			ctx.setScreen(() -> new ClickGui());
			ctx.waitTicks(20);
			ctx.takeScreenshot("03c_menu_scale2");
			ctx.setScreen(() -> null);
			ctx.runOnClient(mc -> { mc.getWindow().setGuiScale(1); });
			ctx.waitTicks(10);

			on(ctx, "Wings", "Halo", "Cat Ears", "Jump Circles", "Chunk Finder", "Totem Pops", "Fireflies");
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 15 15");
			ctx.waitTicks(30);
			ctx.runOnClient(mc -> {
				JumpCircles.INSTANCE.spawn(mc.player.getX(), mc.player.getY(), mc.player.getZ());
				KillEffects.INSTANCE.play(mc.player.getX() + 2, mc.player.getY(), mc.player.getZ() - 3, 1.8);
			});
			ctx.waitTicks(6);
			ctx.takeScreenshot("04_third_person");
			// first person, effect 3 blocks ahead, vanilla particles wiped so only the 3D geometry is left to look at
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 15 -5");
			ctx.runOnClient(mc -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mod("Kill Effects").setEnabled(true); });
			ctx.waitTicks(10);
			int[][] shots = {{10, 8}, {11, 12}, {12, 8}, {13, 3}};
			for (int[] sh : shots) {
				ctx.runOnClient(mc -> { setMode("Kill Effects", "Effect", sh[0]); KillEffects.INSTANCE.play(mc.player.getX() - 0.8, mc.player.getY(), mc.player.getZ() + 2.9, 1.8); mc.particleEngine.clearParticles(); });
				ctx.waitTicks(sh[1]);
				ctx.runOnClient(mc -> mc.particleEngine.clearParticles());
				ctx.takeScreenshot("04" + (char) ('b' + sh[0] - 10) + "_kill_" + sh[0]);
				ctx.waitTicks(40);
			}
			// the three big scenes, in a clean spot, third person, four frames along each timeline
			sp.getServer().runCommand("/tp @a 500.5 -60 500.5 0 -14");
			ctx.waitTicks(40);
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			int[][] bigShots = {{14, 10, 26, 46, 64}, {15, 6, 24, 48, 64}, {16, 14, 30, 46, 62}};
			for (int[] bs : bigShots) {
				ctx.runOnClient(mc -> { setMode("Kill Effects", "Effect", bs[0]); KillEffects.INSTANCE.play(mc.player.getX() + 2.0, mc.player.getY(), mc.player.getZ() + 6.0, 1.8); });
				int prev = 0;
				for (int f = 1; f <= 4; f++) {
					ctx.waitTicks(bs[f] - prev); prev = bs[f];
					ctx.takeScreenshot("04" + (char) ('f' + bs[0] - 14) + "_big_" + bs[0] + "_" + f);
				}
				ctx.waitTicks(30);
			}
			ctx.runOnClient(mc -> mod("Kill Effects").setEnabled(false));
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

			ctx.setScreen(ClickGui::new);
			ctx.waitTicks(20);
			ctx.takeScreenshot("05_menu_ingame");
			ctx.setScreen(() -> new ClickGui(Category.VISUALS, mod("Block Overlay")));
			ctx.waitTicks(20);
			ctx.takeScreenshot("06_settings_page");
			ctx.setScreen(() -> new ClickGui(Category.CLIENT, mod("FPS Boost")));
			ctx.waitTicks(20);
			ctx.takeScreenshot("06_fps_boost");
			ctx.setScreen(() -> new ClickGui(Category.WORLD, mod("Cycle Trader")));
			ctx.waitTicks(20);
			ctx.takeScreenshot("06_world_traders");
			ctx.setScreen(() -> new ClickGui(Category.HUD, mod("Crosshair")));
			ctx.waitTicks(20);
			ctx.takeScreenshot("06_crosshair_tiles");
			ctx.setScreen(() -> new ClickGui(Category.COMBAT, null));
			ctx.waitTicks(20);
			ctx.takeScreenshot("07_combat");
			ctx.setScreen(() -> new ClickGui().tab(1));
			ctx.waitTicks(30);
			ctx.takeScreenshot("08_skins");
			ctx.runOnClient(mc -> { mod("Cat Ears").setEnabled(false); mod("Horns").setEnabled(true); mod("Wings").settings.stream()
					.filter(st -> st.name.equals("Style")).forEach(st -> ((dev.yoru.client.module.Setting.Mode) st).cycle(1)); });
			ctx.waitTicks(20);
			ctx.takeScreenshot("09_skins_demon");
			ctx.setScreen(() -> null);

			// every wing style from behind
			ctx.runOnClient(mc -> {
				for (String n : new String[] {"Horns", "Halo", "Chunk Finder", "Fireflies", "Keystrokes", "Block Overlay"}) mod(n).setEnabled(false);
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			});
			sp.getServer().runCommand("/tp @a 0.5 -60 0.5 180 10");
			String[] styles = {"Angel", "Bird", "Hummingbird", "Demon", "Dragon", "Butterfly", "Fairy", "Crystal", "Phoenix", "Skeletal"};
			for (int i = 0; i < styles.length; i++) {
				final int idx = i;
				ctx.runOnClient(mc -> {
					dev.yoru.client.modules.Wings w = (dev.yoru.client.modules.Wings) mod("Wings");
					w.settings.stream().filter(st -> st.name.equals("Style")).forEach(st -> ((dev.yoru.client.module.Setting.Mode) st).index = idx);
					w.color.hue = new float[] {0.55f, 0.08f, 0.33f, 0.98f, 0.0f, 0.78f, 0.85f, 0.5f, 0.05f, 0.12f}[idx];
					w.saturation.value = idx == 0 ? 0.15 : 0.8;
					mc.player.setYRot(180); mc.player.setYHeadRot(180); mc.player.setYBodyRot(180);
					mc.player.yBodyRotO = 180; mc.player.yRotO = 180; mc.player.yHeadRotO = 180;
				});
				ctx.waitTicks(10);
				ctx.takeScreenshot("10_wings_" + styles[i].toLowerCase());
			}
			// halos + horns, then hats, seen from the front
			ctx.runOnClient(mc -> { mod("Wings").setEnabled(false); mod("Halo").setEnabled(true); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); });
			String[] halos = {"Classic", "Fire", "Comet", "Spikes", "Gyro"};
			for (int i = 0; i < halos.length; i++) {
				final int idx = i;
				ctx.runOnClient(mc -> setMode("Halo", "Style", idx));
				ctx.waitTicks(8);
				ctx.takeScreenshot("11_halo_" + halos[i].toLowerCase());
			}
			ctx.runOnClient(mc -> { mod("Halo").setEnabled(false); mod("Horns").setEnabled(true); });
			for (int i = 0; i < 4; i++) {
				final int idx = i;
				ctx.runOnClient(mc -> { setMode("Horns", "Style", new int[] {1, 1, 1, 0}[idx]);
					setHue("Horns", "Color", new float[] {0f, 0.78f, 0.6f, 0f}[idx]);
					setHue("Horns", "Flame color", new float[] {0.07f, 0.28f, 0.5f, 0.07f}[idx]); });
				ctx.waitTicks(8);
				ctx.takeScreenshot("11_horns_" + idx);
			}
			ctx.runOnClient(mc -> { mod("Horns").setEnabled(false); mod("Hat").setEnabled(true); });
			String[] hats = {"Top Hat", "Witch", "Party", "Wizard", "Propeller"};
			for (int i = 0; i < hats.length; i++) {
				final int idx = i;
				ctx.runOnClient(mc -> setMode("Hat", "Style", idx));
				ctx.waitTicks(8);
				ctx.takeScreenshot("12_hat_" + hats[i].toLowerCase().replace(' ', '_'));
			}
			// capes from behind (cape textures are painted off-thread, give them a moment)
			ctx.runOnClient(mc -> { mod("Hat").setEnabled(false); mod("Wings").setEnabled(false); mod("Capes").setEnabled(true);
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); });
			for (int i = 0; i < 3; i++) {
				final int idx = new int[] {0, 1, 3}[i];
				ctx.runOnClient(mc -> { setMode("Capes", "Cape", idx);
					mc.player.setYRot(180); mc.player.setYHeadRot(180); mc.player.setYBodyRot(180);
					mc.player.yBodyRotO = 180; mc.player.yRotO = 180; mc.player.yHeadRotO = 180; });
				ctx.waitTicks(i == 0 ? 40 : 8);
				ctx.takeScreenshot("13_cape_" + idx);
			}
			// player aura styles, neon chams and weapon chams from the front
			ctx.runOnClient(mc -> { mod("Capes").setEnabled(false); mod("Player Aura").setEnabled(true); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); });
			String[] auras = {"Realism", "Lightning", "Flame", "Sakura", "Butterfly", "Crypto", "Frost", "Galaxy", "Shadow", "Water"};
			for (int i = 0; i < auras.length; i++) {
				final int idx = i;
				ctx.runOnClient(mc -> setMode("Player Aura", "Style", idx));
				ctx.waitTicks(10);
				ctx.takeScreenshot("14_aura_" + auras[i].toLowerCase());
			}
			sp.getServer().runCommand("/item replace entity @a weapon.mainhand with minecraft:diamond_sword");
			ctx.runOnClient(mc -> { mod("Player Aura").setEnabled(false); mod("Neon Chams").setEnabled(true); mod("Knife").setEnabled(true); });
			ctx.waitTicks(10);
			ctx.takeScreenshot("14_neon_chams");
			ctx.runOnClient(mc -> { mod("Neon Chams").setEnabled(false); mc.options.setCameraType(CameraType.FIRST_PERSON); });
			ctx.waitTicks(10);
			ctx.takeScreenshot("14_weapon_chams");
			ctx.runOnClient(mc -> mod("Knife").setEnabled(false));

			// PvP Packs: pickaxe from another pack (CI copies the mrpack's packs in). Swords are Knife's job now
			// (instant, no reload) - PvP Packs no longer offers a Sword picker, see Knife above.
			ctx.runOnClient(mc -> {
				String src = System.getenv("YORU_PACKS");
				if (src != null) try (var s = java.nio.file.Files.list(java.nio.file.Path.of(src))) {
					java.nio.file.Files.createDirectories(dev.yoru.client.modules.PvpPacks.packsDir());
					for (var f : s.toList()) java.nio.file.Files.copy(f, dev.yoru.client.modules.PvpPacks.packsDir().resolve(f.getFileName().toString()), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				} catch (Exception e) { throw new RuntimeException(e); }
				dev.yoru.client.modules.PvpPacks.INSTANCE.refresh();
				pickMode("PvP Packs", "Pickaxe", "Fresh");
			});
			sp.getServer().runCommand("/item replace entity @a weapon.mainhand with minecraft:netherite_pickaxe");
			ctx.waitTicks(300); // builds the mix and reloads resources
			ctx.takeScreenshot("15_pvp_pickaxe");
			// a plain-texture pack: swapped in place (no reload), so 40 ticks is plenty
			ctx.runOnClient(mc -> pickMode("PvP Packs", "Pickaxe", "BestSaturation"));
			ctx.waitTicks(40);
			ctx.takeScreenshot("15_pvp_pickaxe_inplace");
			// unmistakable proof the atlas write works: a solid magenta pickaxe
			ctx.runOnClient(mc -> {
				try {
					var bi = new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB);
					for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) bi.setRGB(x, y, 0xFFFF00FF);
					var bo = new java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(bi, "png", bo);
					dev.yoru.client.YoruClient.LOG.info("[test] magenta patch ok={}", dev.yoru.client.modules.SpritePatch.item("item/netherite_pickaxe", bo.toByteArray()));
				} catch (Exception e) { throw new RuntimeException(e); }
			});
			ctx.waitTicks(10);
			ctx.takeScreenshot("15_pvp_pickaxe_magenta");
			// same proof for the other in-place sprites, shown as hotbar icons
			sp.getServer().runCommand("/item replace entity @a hotbar.1 with minecraft:totem_of_undying");
			sp.getServer().runCommand("/item replace entity @a hotbar.2 with minecraft:golden_apple");
			sp.getServer().runCommand("/item replace entity @a hotbar.3 with minecraft:ender_pearl");
			ctx.waitTicks(10);
			ctx.takeScreenshot("15_hotbar_before");
			ctx.runOnClient(mc -> {
				try {
					var bi = new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB);
					for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) bi.setRGB(x, y, 0xFFFF00FF);
					var bo = new java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(bi, "png", bo);
					for (String n : new String[]{"totem_of_undying", "golden_apple", "ender_pearl"})
						dev.yoru.client.YoruClient.LOG.info("[test] magenta {} ok={}", n, dev.yoru.client.modules.SpritePatch.item("item/" + n, bo.toByteArray()));
				} catch (Exception e) { throw new RuntimeException(e); }
			});
			ctx.waitTicks(10);
			ctx.takeScreenshot("15_hotbar_magenta");
			ctx.runOnClient(mc -> pickMode("PvP Packs", "Pickaxe", "Vanilla"));
			ctx.waitTicks(40);
			ctx.takeScreenshot("15_pvp_pickaxe_vanilla_again");
			// HUD pack (animated hotbar) on, then off again: the user's game said "reload failed" and the pack stayed
			ctx.runOnClient(mc -> pickMode("PvP Packs", "HUD", "FrostGlass"));
			ctx.waitTicks(300);
			ctx.takeScreenshot("15_hud_frost_on");
			ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] HUD on: packs={}", mc.options.resourcePacks));
			ctx.runOnClient(mc -> pickMode("PvP Packs", "HUD", "Vanilla"));
			ctx.waitTicks(300);
			ctx.takeScreenshot("15_hud_frost_off");
			ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] HUD off: packs={}", mc.options.resourcePacks));
			// knives (3D karambit, CounterCraft model, flat CS sprite) on a plain diamond sword, plus a contact sheet of every thumbnail
			ctx.runOnClient(mc -> {
				try {
					var dirp = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("screenshots");
					java.nio.file.Files.createDirectories(dirp);
					javax.imageio.ImageIO.write(dev.yoru.client.modules.PvpPacks.swordSheet(), "png", dirp.resolve("0090_knives_sheet.png").toFile());
				} catch (Exception e) { dev.yoru.client.YoruClient.LOG.warn("[test] knife sheet failed", e); }
				mc.options.setCameraType(CameraType.FIRST_PERSON);
			});
			sp.getServer().runCommand("/item replace entity @a weapon.mainhand with minecraft:diamond_sword");
			for (String kn : new String[]{"Karambit Doppler Ruby", "Stilletto", "Butterfly Knife Case Hardened"}) {
				ctx.runOnClient(mc -> pickMode("PvP Packs", "Sword", kn));
				ctx.waitTicks(300);
				ctx.takeScreenshot("15_knife_" + kn.replace(' ', '_'));
			}
			// Knives page: karambit equipped + viewed, thumbnails given time to render on the worker thread
			ctx.runOnClient(mc -> {
				var ks = dev.yoru.client.modules.PvpPacks.knives();
				dev.yoru.client.YoruClient.LOG.info("[test] knives page: {} knives, first={}", ks.size(), ks.isEmpty() ? "-" : ks.get(0));
				if (!ks.isEmpty()) dev.yoru.client.modules.PvpPacks.INSTANCE.equipKnife(ks.stream().filter(k -> k.startsWith("Karambit")).findFirst().orElse(ks.get(0)));
			});
			ctx.waitTicks(300); // equipping rebuilds the pack mix and reloads resources, which would close the screen
			ctx.setScreen(() -> new ClickGui().tab(9));
			ctx.waitTicks(80);
			ctx.takeScreenshot("03l_knives_page");
			ctx.setScreen(() -> null);
			ctx.runOnClient(mc -> pickMode("PvP Packs", "Sword", "Vanilla"));
			ctx.waitTicks(300);
			ctx.setScreen(() -> new ClickGui(Category.PACKS, mod("PvP Packs")));
			ctx.waitTicks(20);
			ctx.takeScreenshot("15_pvp_packs_menu_packs");
			ctx.setScreen(() -> null);

			// Menu: 4 columns, real typing into the search box, real key press for a keybind
			ctx.runOnClient(mc -> setMode("Themes", "Module columns", 2));
			ctx.setScreen(() -> new ClickGui(Category.VISUALS, null));
			ctx.waitTicks(15);
			ctx.takeScreenshot("18_menu_4cols");
			ctx.getInput().typeChars("fre");
			ctx.waitTicks(10);
			ctx.takeScreenshot("18_menu_search_typed");
			ctx.setScreen(() -> new ClickGui().tab(8));
			ctx.waitTicks(30);
			ctx.takeScreenshot("18b_hoshi_space");
			ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] Space: sessions={} days={} servers={} today={}ms", dev.yoru.client.Space.SESSIONS.size(), dev.yoru.client.Space.DAYS, dev.yoru.client.Space.SERVERS, dev.yoru.client.Space.dayMs(java.time.LocalDate.now().toEpochDay())));
			ctx.setScreen(() -> new ClickGui().tab(4));
			ctx.waitTicks(15);
			ctx.takeScreenshot("18c_configs");
			ctx.setScreen(() -> new ClickGui(Category.VISUALS, null)); // back to the state the key-capture test below expects
			ctx.waitTicks(10);
			ctx.getInput().typeChars("fre");
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> setMode("Themes", "Module columns", 0));
			// keybind capture: arm the menu's capture for Fullbright, then press a real letter key
			ctx.runOnClient(mc -> {
				try {
					var f = ClickGui.class.getDeclaredField("capturingKeyFor"); f.setAccessible(true);
					f.set(mc.gui.screen(), mod("Fullbright"));
				} catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
			});
			ctx.getInput().pressKey(74);
			ctx.waitTicks(5);
			ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] keybind after pressing J = {} (expected {})", mod("Fullbright").keyBind, 74));
			ctx.runOnClient(mc -> { mod("Fullbright").keyBind = -1; });
			ctx.setScreen(() -> null);

			// Sky picker preview with real anime packs (picked in the model only: the module is off so nothing is applied)
			ctx.runOnClient(mc -> mod("Sky Packs").setEnabled(false));
			for (String sky : new String[]{"Cozy Dusk", "Aurora Night", "Golden Hour"}) {
				ctx.runOnClient(mc -> {
					var sp2 = dev.yoru.client.modules.SkyPacks.INSTANCE; sp2.rescan();
					var pk = sp2.picker();
					for (int i = 0; i < pk.modes.length; i++) if (pk.modes[i].contains(sky)) pk.index = i;
				});
				ctx.setScreen(() -> new ClickGui().tab(7));
				ctx.waitTicks(200); // the big sky image decodes in the background
				ctx.takeScreenshot("15b_sky_preview_" + sky.replace(" ", "_"));
				ctx.setScreen(() -> null);
			}
			// Instant sky (own cube, no reload) looking around, two real packs
			sp.getServer().runCommand("/time set 18000");
			for (String pack : new String[]{"Cozy Dusk", "Black Hole", "Saturn"}) {
				ctx.runOnClient(mc -> {
					var sp2 = dev.yoru.client.modules.SkyPacks.INSTANCE; sp2.rescan();
					var pk = sp2.picker();
					for (int i = 0; i < pk.modes.length; i++) if (pk.modes[i].contains(pack)) pk.index = i;
					mod("Sky Packs").setEnabled(true);
				});
				ctx.waitTicks(200);
				for (int yaw : new int[]{0, 90, 180, 270}) {
					ctx.runOnClient(mc -> { mc.player.setYRot(yaw); mc.player.setYHeadRot(yaw); mc.player.setXRot(-25); });
					ctx.waitTicks(10);
					ctx.takeScreenshot("15c_sky_" + pack.replace(" ", "_") + "_" + yaw);
				}
				ctx.runOnClient(mc -> mc.player.setXRot(-85));
				ctx.waitTicks(10);
				ctx.takeScreenshot("15c_sky_" + pack.replace(" ", "_") + "_up");
				ctx.runOnClient(mc -> { mc.player.setXRot(0); mod("Sky Packs").setEnabled(false); });
				ctx.waitTicks(20);
			}
			// Cozy restyle of the vanilla world / server screens
			ctx.setScreen(dev.yoru.client.gui.YoruPauseScreen::new);
			ctx.waitTicks(20);
			ctx.takeScreenshot("16_pause");
			ctx.setScreen(() -> new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(null));
			ctx.waitTicks(40);
			ctx.takeScreenshot("16_select_world");
			ctx.setScreen(() -> new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(null));
			ctx.waitTicks(40);
			ctx.takeScreenshot("16_multiplayer");
			ctx.setScreen(() -> null);
			// FOV Changer at 140
			ctx.runOnClient(mc -> { mod("FOV Changer").setEnabled(true); mod("FOV Changer").settings.stream().filter(st -> st.name.equals("FOV"))
					.forEach(st -> ((dev.yoru.client.module.Setting.Num) st).set(140)); });
			ctx.waitTicks(10);
			ctx.takeScreenshot("16_fov_140");
			ctx.runOnClient(mc -> mod("FOV Changer").setEnabled(false));

			// Auto Elytra Swap: standing on the ground with an elytra on puts the chestplate back
			sp.getServer().runCommand("/give @a minecraft:diamond_chestplate");
			sp.getServer().runCommand("/item replace entity @a armor.chest with minecraft:elytra");
			ctx.runOnClient(mc -> mod("Auto Elytra Swap").setEnabled(true));
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> dev.yoru.client.YoruClient.LOG.info("[test] chest after landing: {}", mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)));
			ctx.runOnClient(mc -> mod("Auto Elytra Swap").setEnabled(false));

			// PvP Packs: totem + crystal picked from the bundled packs
			ctx.runOnClient(mc -> {
				mod("PvP Packs").settings.stream().filter(st -> st.name.equals("Totem")).forEach(st -> ((dev.yoru.client.module.Setting.Mode) st).cycle(1));
				mod("PvP Packs").settings.stream().filter(st -> st.name.equals("Crystal")).forEach(st -> ((dev.yoru.client.module.Setting.Mode) st).cycle(1));
			});
			ctx.waitTicks(20);
			ctx.takeScreenshot("17_pvp_packs_totem_crystal");
			// Spunky totem (model-only pack) + Akame armor, worn: must not be magenta, armor must change
			ctx.runOnClient(mc -> {
				var m = mod("PvP Packs");
				for (var st : m.settings) if (st instanceof dev.yoru.client.module.Setting.Mode md && (md.name.equals("Totem") || md.name.equals("Armor") || md.name.equals("Obsidian"))) {
					if (md.name.equals("Obsidian") && md.modes.length > 1) md.index = 1; // first pack that carries obsidian
					String want = md.name.equals("Totem") ? "Spunky" : "Akame";
					for (int i = 0; i < md.modes.length; i++) if (!md.name.equals("Obsidian") && md.modes[i].contains(want)) md.index = i;
					dev.yoru.client.YoruClient.LOG.info("[test] {} = {} of {}", md.name, md.modes[md.index], java.util.Arrays.toString(md.modes));
				}
			});
			sp.getServer().runCommand("/item replace entity @a armor.chest with minecraft:diamond_chestplate");
			sp.getServer().runCommand("/item replace entity @a armor.legs with minecraft:diamond_leggings");
			sp.getServer().runCommand("/item replace entity @a weapon.offhand with minecraft:totem_of_undying");
			ctx.waitTicks(300);
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			ctx.waitTicks(10);
			ctx.takeScreenshot("17_spunky_totem_akame_armor");
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			// HD totems: hotbar icon and the pop animation
			for (String tp : new String[] {"Elfaria", "Akame"}) {
				ctx.runOnClient(mc -> pickMode("PvP Packs", "Totem", tp));
				ctx.waitTicks(50);
				ctx.runOnClient(mc -> mc.player.displayItemActivation(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)));
				ctx.waitTicks(14);
				ctx.takeScreenshot("17_totem_pop_" + tp);
				ctx.waitTicks(40);
			}

			// Tab list: bigger, a friend highlighted, nick hider on
			ctx.runOnClient(mc -> {
				mod("Tab List").settings.stream().filter(st -> st.name.equals("Size")).forEach(st -> ((dev.yoru.client.module.Setting.Num) st).set(130));
				mod("Nick Hider").setEnabled(true);
			});
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> dev.yoru.client.modules.Friends.addDirect(mc.player.getGameProfile().name()));
			ctx.waitTicks(5);
			ctx.runOnClient(mc -> mc.gui.hud.getTabList().setVisible(true));
			ctx.waitTicks(10);
			ctx.takeScreenshot("18_tablist_friends_nickhider");
			ctx.runOnClient(mc -> mc.gui.hud.getTabList().setVisible(false));
			ctx.runOnClient(mc -> { mod("Tab List").resetSettings(); mod("Nick Hider").setEnabled(false); });

			// Trajectories: trail behind a flying arrow + exact landing spot marker
			ctx.runOnClient(mc -> mod("Trajectories").setEnabled(true));
			sp.getServer().runCommand("/summon minecraft:arrow 0.5 -58 0.5 {Motion:[0.6,0.2,0.0]}");
			ctx.waitTicks(15);
			ctx.takeScreenshot("20_trajectories");
			ctx.runOnClient(mc -> mod("Trajectories").setEnabled(false));

			ctx.setScreen(() -> new ClickGui(Category.COSMETICS, mod("Capes")));
			ctx.waitTicks(20);
			ctx.takeScreenshot("13_capes_menu");
			ctx.setScreen(() -> new ClickGui().tab(6));
			ctx.waitTicks(20);
			ctx.takeScreenshot("13b_fonts");
			ctx.runOnClient(mc -> { dev.yoru.client.Fonts.select(true, "poppins"); dev.yoru.client.Fonts.select(false, "kanit"); });
			ctx.waitTicks(10);
			ctx.takeScreenshot("13c_fonts_poppins");
			ctx.runOnClient(mc -> { dev.yoru.client.Fonts.select(true, "outfit"); dev.yoru.client.Fonts.select(false, "lilita"); });
			ctx.setScreen(() -> null);
			ctx.takeScreenshot("13d_normal_view");
			ctx.runOnClient(mc -> mod("Stretched Res").setEnabled(true));
			ctx.waitTicks(20);
			ctx.takeScreenshot("13e_stretched_4_3");
			ctx.runOnClient(mc -> {
				try {
					var f = net.minecraft.client.Camera.class.getDeclaredField("projection"); f.setAccessible(true);
					var p = (net.minecraft.client.renderer.Projection) f.get(mc.gameRenderer.mainCamera());
					System.out.println("YORU-ASPECT stretched w=" + p.width() + " h=" + p.height() + " ratio=" + (p.width() / p.height()));
				} catch (Exception e) { System.out.println("YORU-ASPECT failed " + e); }
			});
			ctx.runOnClient(mc -> mod("Stretched Res").setEnabled(false));
			ctx.waitTicks(10);
			// DIAGNOSTIC: does the left "<" of a mode pill really step backwards? Replays mouseClicked's hit-test (last-added area wins).
			ctx.setScreen(() -> new ClickGui(Category.COSMETICS, mod("Wings")));
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> {
				try {
					var gui = mc.gui.screen();
					var fa = ClickGui.class.getDeclaredField("areas"); fa.setAccessible(true);
					var list = (java.util.List<?>) fa.get(gui);
					var eff = (dev.yoru.client.module.Setting.Mode) mod("Wings").settings.stream().filter(st -> st.name.equals("Effect")).findFirst().orElseThrow();
					Object left = null;
					for (Object a : list) {
						var c = a.getClass();
						int x1 = (int) g(a, "x1"), x2 = (int) g(a, "x2"), y1 = (int) g(a, "y1"), y2 = (int) g(a, "y2");
						if (x2 - x1 == 18 && y2 - y1 == 15) { left = a; break; }
					}
					var c = left.getClass();
					int x1 = (int) g(left, "x1"), y1 = (int) g(left, "y1");
					int cx = x1 + 9, cy = y1 + 7;
					Object hit = null; int hi = -1;
					for (int i = list.size() - 1; i >= 0; i--) {
						Object a = list.get(i);
						int ax1 = (int) g(a, "x1"), ax2 = (int) g(a, "x2"), ay1 = (int) g(a, "y1"), ay2 = (int) g(a, "y2");
						if (cx >= ax1 && cx <= ax2 && cy >= ay1 && cy <= ay2) { hit = a; hi = i; break; }
					}
					System.out.println("YORU-DIAG left-zone idx=" + list.indexOf(left) + " hit idx=" + hi + " areas=" + list.size() + " effectBefore=" + eff.index);
					var act = g(hit, "action");
					var run = act.getClass().getDeclaredMethods()[0]; run.setAccessible(true);
					run.invoke(act, 0, (double) cx, (double) cy);
					System.out.println("YORU-DIAG effectAfter=" + eff.index);
				} catch (Throwable t) { System.out.println("YORU-DIAG failed " + t); t.printStackTrace(System.out); }
			});
			ctx.setScreen(() -> null);
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		}
		// Fabric's client gametest runner requires the vanilla TitleScreen sentinel after tests.
		// The actual client still boots into YoruTitleScreen via the screen interception mixin, which would
		// otherwise swap this sentinel back out within a tick or two - so turn that interception off first.
		ctx.runOnClient(mc -> mod("Main Menu").setEnabled(false));
		ctx.setScreen(TitleScreen::new);
		ctx.waitTicks(2);
	}

	private static void setBool(String module, String setting, boolean v) {
		mod(module).settings.stream().filter(st -> st.name.equals(setting)).forEach(st -> ((dev.yoru.client.module.Setting.Bool) st).value = v);
	}

	private static void setMode(String module, String setting, int idx) {
		mod(module).settings.stream().filter(st -> st.name.equals(setting)).forEach(st -> ((dev.yoru.client.module.Setting.Mode) st).index = idx);
	}

	private static void pickMode(String module, String setting, String part) {
		mod(module).settings.stream().filter(st -> st.name.equals(setting)).forEach(st -> {
			var m = (dev.yoru.client.module.Setting.Mode) st;
			for (int i = 0; i < m.modes.length; i++) if (m.modes[i].contains(part)) { m.pick(i); return; }
			dev.yoru.client.YoruClient.LOG.warn("[test] no {} option containing {} in {}", setting, part, java.util.Arrays.toString(m.modes));
		});
	}

	private static void setHue(String module, String setting, float hue) {
		mod(module).settings.stream().filter(st -> st.name.equals(setting)).forEach(st -> ((dev.yoru.client.module.Setting.Color) st).hue = hue);
	}
}
