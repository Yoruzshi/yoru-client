package dev.yoru.client.gui;

import java.util.Map;

import dev.yoru.client.module.Module;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Little picture for each module card: what the module is about at a glance. */
final class Icons {
	private Icons() {}

	private static final Map<String, Item> ICONS = Map.ofEntries(
			Map.entry("Block Overlay", Items.GRASS_BLOCK), Map.entry("Jump Circles", Items.SLIME_BALL), Map.entry("Trails", Items.BLAZE_POWDER), Map.entry("Ancient Debris ESP", Items.ANCIENT_DEBRIS), Map.entry("Butterflies", Items.FEATHER), Map.entry("Fancy View Model", Items.IRON_SWORD), Map.entry("No Vignette", Items.SPYGLASS), Map.entry("Particle Limiter", Items.GLOWSTONE_DUST), Map.entry("Toggle Keys", Items.LEATHER_BOOTS), Map.entry("Snap Look", Items.COMPASS), Map.entry("Low Health Warning", Items.GOLDEN_APPLE), Map.entry("Hitboxes", Items.ARMOR_STAND),
			Map.entry("Hit Particles", Items.IRON_SWORD), Map.entry("Kill Effects", Items.WITHER_SKELETON_SKULL), Map.entry("Swing Speed", Items.DIAMOND_PICKAXE),
			Map.entry("Fireflies", Items.GLOW_BERRIES), Map.entry("Wings", Items.ELYTRA), Map.entry("Halo", Items.GOLD_NUGGET),
			Map.entry("China Hat", Items.BOWL), Map.entry("Crown", Items.GOLDEN_HELMET), Map.entry("Horns", Items.GOAT_HORN), Map.entry("Hat", Items.LEATHER_HELMET), Map.entry("Capes", Items.ELYTRA), Map.entry("Player Aura", Items.NETHER_STAR), Map.entry("Neon Chams", Items.GLOWSTONE_DUST), Map.entry("Knife", Items.DIAMOND_SWORD), Map.entry("Skeleton", Items.BONE), Map.entry("Headless", Items.CARVED_PUMPKIN), Map.entry("Pointed Legs", Items.STICK),
			Map.entry("Cat Ears", Items.STRING), Map.entry("Info Bar", Items.CLOCK), Map.entry("Coordinates", Items.COMPASS),
			Map.entry("Keystrokes", Items.OAK_BUTTON), Map.entry("Armor HUD", Items.DIAMOND_CHESTPLATE), Map.entry("Crosshair", Items.TARGET), Map.entry("Media", Items.JUKEBOX), Map.entry("Inventory HUD", Items.CHEST),
			Map.entry("Kill Aura", Items.NETHERITE_SWORD), Map.entry("Highlight", Items.GLOWSTONE_DUST), Map.entry("Totem Pops", Items.TOTEM_OF_UNDYING),
			Map.entry("Chunk Finder", Items.CHEST), Map.entry("Clean Water", Items.WATER_BUCKET), Map.entry("Player Info", Items.PLAYER_HEAD), Map.entry("Slot Highlighter", Items.TOTEM_OF_UNDYING), Map.entry("No Break Sound", Items.NOTE_BLOCK), Map.entry("Zoom", Items.SPYGLASS), Map.entry("Auto Elytra Swap", Items.ELYTRA), Map.entry("PvP Packs", Items.NETHERITE_SWORD), Map.entry("Sky Packs", Items.ENDER_EYE), Map.entry("Item Scroller", Items.HOPPER), Map.entry("Glass Floor", Items.GLASS), Map.entry("No Shadows", Items.SUNFLOWER), Map.entry("Motion Blur", Items.SPECTRAL_ARROW), Map.entry("HUD Theme", Items.PAINTING), Map.entry("Saturation", Items.PRISMARINE_CRYSTALS), Map.entry("Low Fire", Items.FIRE_CHARGE), Map.entry("Low Shield", Items.SHIELD), Map.entry("Tab List", Items.PAPER), Map.entry("Friends", Items.TOTEM_OF_UNDYING), Map.entry("Nick Hider", Items.CARVED_PUMPKIN), Map.entry("Trajectories", Items.ARROW), Map.entry("Hit Counter", Items.STICK),
			Map.entry("TNT Counter", Items.TNT), Map.entry("Anti Leak", Items.STRUCTURE_VOID), Map.entry("FOV Changer", Items.ENDER_EYE), Map.entry("FPS Boost", Items.BLAZE_POWDER), Map.entry("Auto Pickup", Items.HOPPER), Map.entry("Auto Trader", Items.EMERALD), Map.entry("Cycle Trader", Items.LECTERN), Map.entry("Fullbright", Items.GLOWSTONE),
			Map.entry("Themes", Items.AMETHYST_SHARD), Map.entry("Main Menu", Items.PAINTING));

	static ItemStack of(Module m) {
		Item i = ICONS.get(m.name);
		// item components only exist once a world is loaded (26.x), so no icons on the title screen
		if (i == null || net.minecraft.client.Minecraft.getInstance().level == null) return ItemStack.EMPTY;
		return new ItemStack(i);
	}
}
