package dev.yoru.client.modules;

import dev.yoru.client.YoruClient;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/** Hoshi's own character skins (alien, anime girl, brick buddy, cobra). The first-person arm uses the same skin, so your hand is the character's. Visible to you only. */
public class CharacterSkins extends Module {
	public static CharacterSkins INSTANCE;
	private static final String[] FILES = {"alien", "anime_girl", "brick_buddy", "cobra"};
	public final Setting.Mode character = add(new Setting.Mode("Character", 0, "Alien", "Anime Girl", "Brick Buddy", "Cobra").segments());

	public final Setting.Bool parts4d = add(new Setting.Bool("4D parts", true));

	public CharacterSkins() {
		super("Character Skins", "Wear an original Hoshi character: alien, anime girl, brick buddy or cobra. Your body and your first-person hand change instantly. Only you see it.", Category.COSMETICS, false);
		INSTANCE = this;
	}

	/** The extra textured geometry of the chosen character, or null. */
	public dev.yoru.client.render.Model4D model4d() { return parts4d.value ? dev.yoru.client.render.Model4D.load(FILES[character.index]) : null; }

	/** Swaps the body texture of a skin (cape and elytra stay as they are). */
	public PlayerSkin apply(PlayerSkin skin) {
		if (!isEnabled() || skin == null) return skin;
		Identifier id = Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/skins/" + FILES[character.index] + ".png");
		return new PlayerSkin(new ClientAsset.ResourceTexture(id, id), skin.cape(), skin.elytra(), skin.model(), skin.secure());
	}
}
