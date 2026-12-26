package dev.yoru.client.modules;

import java.util.HashMap;
import java.util.Map;

import dev.yoru.client.gui.bg.BgTextures;
import dev.yoru.client.gui.bg.Canvas;
import dev.yoru.client.gui.bg.CapePainter;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;

/** HD capes painted by the client. Shown on your own player only (other players see your normal cape). */
public class Capes extends Module {
	public static Capes INSTANCE;
	public final Setting.Mode design = add(new Setting.Mode("Cape", 0, CapePainter.NAMES).tiles(this::preview));
	public final Setting.Bool hide = add(new Setting.Bool("No cape at all", false));
	public final Setting.Bool elytra = add(new Setting.Bool("On elytra too", true));

	public Capes() {
		super("Capes", "HD capes painted by Hoshi: Hoshi night, Sakura, Aurora, Ember, Galaxy, Ocean and Frost. Visible to you on your own player.", Category.COSMETICS, false);
		INSTANCE = this;
	}

	private static boolean ready() {
		return BgTextures.ready("capes", () -> {
			Map<String, Canvas> m = new HashMap<>();
			for (int i = 0; i < CapePainter.NAMES.length; i++) m.put("c" + i, CapePainter.paint(i));
			return m;
		});
	}

	/** Swaps the cape (and elytra) of a skin when the module is on and the textures are uploaded. */
	public PlayerSkin apply(PlayerSkin skin) {
		if (!isEnabled() || skin == null) return skin;
		if (hide.value) return new PlayerSkin(skin.body(), null, elytra.value ? null : skin.elytra(), skin.model(), skin.secure()); // hides your real Mojang cape too
		if (!ready()) return skin;
		var id = BgTextures.id("capes", "c" + design.index);
		ClientAsset.Texture tex = new ClientAsset.ResourceTexture(id, id);
		return new PlayerSkin(skin.body(), tex, elytra.value ? tex : skin.elytra(), skin.model(), skin.secure());
	}

	private void preview(GuiGraphicsExtractor g, int i, int cx, int cy, boolean selected) {
		if (!ready()) return;
		// the outer face: 10x16 units at (1,1) of the 64x32 layout
		int s = BgTextures.size("capes", "c" + i)[0] / 64;
		BgTextures.drawRegion(g, "capes", "c" + i, cx - 6, cy - 11, 12, 20, s, s, 10 * s, 16 * s);
	}
}
