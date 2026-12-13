package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.renderer.texture.TextureResources;

public class MainMenu extends Module {
	public static MainMenu INSTANCE;
	private static final String[] BUILT_IN_BG = {"Night Sky", "Sakura", "Aurora", "Ocean Moon", "Mist",
			"Photo 1", "Photo 2", "Photo 3", "Photo 4", "Video 1"};

	public final Setting.Mode intro = add(new Setting.Mode("Intro", 4, "Loading fade", "Sakura bloom", "Crimson Eye", "None", "Hologram"));
	public final Setting.Mode background = add(new Setting.Mode("Background", 1, BUILT_IN_BG));
	public final Setting.Bool parallax = add(new Setting.Bool("Parallax", true));
	public final Setting.Bool particles = add(new Setting.Bool("Particles", true));
	public final Setting.Bool charRight = add(new Setting.Bool("Character on right", true));

	private int scan;

	public MainMenu() {
		super("Main Menu", "Yoru's title screen: our loading screen fading into the menu, your character on the right, animated backgrounds you pick from the bottom-left corner, and your skins one click away.", Category.CLIENT, true);
		INSTANCE = this;
		refreshAnimeBackgrounds();
	}

	@Override
	public void onTick() {
		if (scan++ % 100 == 0) refreshAnimeBackgrounds();
	}

	/** One extra background option per uploaded pack that ships its own anime title panorama - on top of our own built-in looks, not instead of them. */
	private void refreshAnimeBackgrounds() {
		String rel = "assets/minecraft/textures/gui/title/background/panorama_overlay.png";
		List<String> opts = new ArrayList<>(List.of(BUILT_IN_BG));
		for (var p : PvpPacks.packs()) if (PvpPacks.has(p, rel)) opts.add("Anime: " + p.getFileName());
		background.setModes(opts.toArray(String[]::new));
	}

	private static final Map<String, TextureResources> ANIME_TEX = new HashMap<>();
	private static final Map<String, int[]> ANIME_SIZE = new HashMap<>();

	/** Lazily decodes a pack's own panorama_overlay.png and uploads it as a background texture. Cached after first use. */
	public static TextureResources animeTexture(String packFileName) {
		if (ANIME_TEX.containsKey(packFileName)) return ANIME_TEX.get(packFileName);
		TextureResources t = null;
		try {
			byte[] bytes = PvpPacks.readAsset(PvpPacks.packsDir().resolve(packFileName),
					"assets/minecraft/textures/gui/title/background/panorama_overlay.png");
			if (bytes != null) {
				NativeImage img = NativeImage.read(bytes);
				ANIME_SIZE.put(packFileName, new int[]{img.getWidth(), img.getHeight()});
				// linear filter: this background gets panned/zoomed, nearest-neighbor shimmers badly during that.
				var sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR);
				t = TextureResources.from2dImage(() -> "yoru anime bg", img, sampler);
			}
		} catch (Exception ignored) {}
		ANIME_TEX.put(packFileName, t);
		return t;
	}

	public static int[] animeSize(String packFileName) { return ANIME_SIZE.getOrDefault(packFileName, new int[]{16, 9}); }
}
