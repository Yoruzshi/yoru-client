package dev.yoru.client.module;

import java.util.List;

import dev.yoru.client.modules.*;

public final class ModuleManager {
	public static final List<Module> MODULES = List.of(
			new Theme(), new HudTheme(), new MainMenu(), new FpsBoost(), new AutoPickup(), new AutoTrader(), new CycleTrader(), new AutoElytra(), new PvpPacks(), new SkyPacks(), new FovChanger(),
			new Zoom(), new Fullbright(), new FancyViewModel(),
			new NoVignette(), new CleanDeepslate(), new FpsPack("Vanilla FPS Pack", "Vanilla crystal-PvP look with lighter particles and GUI textures for more FPS.", "vanilla_cpvp"), new FpsPack("Potato Pack", "Simplified block and entity textures for a big FPS boost (looks flat).", "potato_pack"), new ParticleLimiter(), new LowHealthWarning(), new Hitboxes(), new ItemScroller(), new NoShadows(), new PlayerInfo(), new SlotHighlighter(), new CleanWater(), new NoBreakSound(), new StretchedRes(), new Freecam(), new MotionBlur(), new Saturation(),
			new BlockOverlay(), new JumpCircles(), new Trails(), new HitParticles(), new KillEffects(), new SwingSpeed(), new AncientDebrisESP(), new StorageESP(), new LightESP(), new SpawnerBeam(), new BlockEntityDebug(), new Weather(), new TimeChanger(),
			new Fireflies(), new Butterflies(),
			new Wings(), new Halo(), new ChinaHat(), new Crown(), new Horns(), new Hat(), new Capes(), new ShockWave(), new Garage(), new SwingStyles(), new PlayerAura(), new NeonChams(), new Knife(), new CatEars(), new SkeletonChams(), new Headless(), new KorbloxLegs(),
			new InfoBar(), new ModuleToasts(), new Coords(), new Keystrokes(), new ArmorHud(), new Crosshair(), new InventoryHud(), new TabListMod(), new Friends(), new NickHider(),
			new AntiLeak(), new TntCounter(),
			new KillAura(), new AutoTotem(), new AutoArmor(), new AutoRespawn(), new ToggleSprint(), new ToggleSneak(), new Triggerbot(), new Scaffold(), new AutoCrystal(), new AutoAnchor(), new AnchorMacro(), new SafeAnchor(), new Velocity(), new Panic(), new TotemCounter(), new BaseFinder(), new Trajectories(), new HitCounter(), new Compass(), new Waypoints()
	);

	private ModuleManager() {}

	public static List<Module> in(Category c) {
		return MODULES.stream().filter(m -> m.category == c).toList();
	}

	/** "Vanilla" button: every visual off, settings back to default. */
	public static void vanilla() {
		for (Module m : MODULES) {
			if (m instanceof Theme || m instanceof MainMenu) continue; // the client look stays
			m.settings.forEach(Setting::reset);
			m.setEnabled(false);
		}
	}
}
