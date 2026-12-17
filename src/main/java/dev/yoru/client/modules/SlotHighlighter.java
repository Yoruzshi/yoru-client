package dev.yoru.client.modules;

import java.util.Arrays;
import java.util.function.Predicate;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Colours the slot behind items in inventories, chests, shops and the hotbar.
 * The rule list, its order and its colours follow "Highlighter" by TheMasterKitty (MIT licence, see licenses/Highlighter-MIT.txt),
 * re-implemented for 26.4. The first matching rule wins.
 */
public class SlotHighlighter extends Module {
	public static SlotHighlighter INSTANCE;

	private record Rule(String name, int rgb, Predicate<ItemStack> test) {}

	private static final Rule[] RULES = {
		new Rule("Totem (when missing)", 16762880, SlotHighlighter::totemMissing),
		new Rule("Piercing Crossbow", 16711680, s -> ench(s, "piercing")),
		new Rule("Multishot Crossbow", 65280, s -> ench(s, "multishot")),
		new Rule("Breach Mace", 65497, s -> ench(s, "breach")),
		new Rule("Density Mace", 43775, s -> ench(s, "density")),
		new Rule("Silk Touch", 9539985, s -> ench(s, "silk_touch")),
		new Rule("Fortune", 3586605, s -> ench(s, "fortune")),
		new Rule("Totem", 16762880, s -> hasItem(s, Items.TOTEM_OF_UNDYING)),
		new Rule("Elytra", 14408667, s -> hasItem(s, Items.ELYTRA)),
		new Rule("Rocket", 15886649, s -> hasItem(s, Items.FIREWORK_ROCKET)),
		new Rule("Pearl", 1288329, s -> hasItem(s, Items.ENDER_PEARL)),
		new Rule("Gapple", 16236809, s -> hasItem(s, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE)),
		new Rule("XP", 11530858, s -> hasItem(s, Items.EXPERIENCE_BOTTLE)),
		new Rule("Crystal", 15874293, s -> hasItem(s, Items.END_CRYSTAL)),
		new Rule("Obsidian", 2960171, s -> hasItem(s, Items.OBSIDIAN)),
		new Rule("Anchor", 9376741, s -> hasItem(s, Items.RESPAWN_ANCHOR)),
		new Rule("Glowstone", 16768256, s -> hasItem(s, Items.GLOWSTONE)),
		new Rule("Shield", 10481959, s -> hasItem(s, Items.SHIELD)),
		new Rule("Mace", 13237247, s -> hasItem(s, Items.MACE)),
		new Rule("Potion", 9772484, s -> hasItem(s, Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)),
		new Rule("Cobweb", 16119285, s -> hasItem(s, Items.COBWEB)),
		new Rule("Arrow", 14308341, s -> hasItem(s, Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW)),
		new Rule("Rail", 13743718, s -> hasItem(s, Items.RAIL, Items.POWERED_RAIL, Items.ACTIVATOR_RAIL, Items.DETECTOR_RAIL)),
		new Rule("TNT Cart", 14891855, s -> hasItem(s, Items.TNT_MINECART)),
		new Rule("Sword", 13094611, s -> endsAny(s, "_sword")),
		new Rule("Axe", 13979658, s -> endsAny(s, "_axe")),
		new Rule("Pickaxe", 16602722, s -> endsAny(s, "_pickaxe")),
		new Rule("Shulker", 4861834, s -> endsAny(s, "shulker_box")),
		new Rule("Armor", 5832852, s -> endsAny(s, "_helmet", "_chestplate", "_leggings", "_boots"))
	};

	private final Setting.Bool[] on = new Setting.Bool[RULES.length];
	public final Setting.Bool hotbar = add(new Setting.Bool("Hotbar", true));
	private final Setting.Bool potionColor = add(new Setting.Bool("Potion color", true));
	private final Setting.Bool shulkerColor = add(new Setting.Bool("Shulker color", true));
	private final Setting.Num opacity = add(new Setting.Num("Opacity", 1, 0.1, 1, 0.05));

	public SlotHighlighter() {
		super("Slot Highlighter", "Colours the slot behind items by type or enchantment (totems, pearls, crossbows...). Based on Highlighter by TheMasterKitty.", Category.VISUALS, false);
		for (int i = 0; i < RULES.length; i++) on[i] = add(new Setting.Bool(RULES[i].name, true));
		INSTANCE = this;
	}

	/** ARGB for this stack, or 0 if no rule matches. */
	public int colorFor(ItemStack s) {
		if (s.isEmpty()) return 0;
		int rgb = 0;
		for (int i = 0; i < RULES.length && rgb == 0; i++) if (on[i].value && RULES[i].test.test(s)) rgb = RULES[i].rgb;
		var contents = potionColor.value ? s.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS) : null;
		if (contents != null && rgb != 0 && isPotion(s)) rgb = contents.getColor() & 0xFFFFFF;
		if (shulkerColor.value && rgb != 0 && path(s).endsWith("shulker_box")) rgb = shulkerRgb(path(s));
		return rgb == 0 ? 0 : ((int) (opacity.value * 255) << 24) | rgb;
	}

	private static String path(ItemStack s) { return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath(); }
	private static boolean isPotion(ItemStack s) { var i = s.getItem(); return i == Items.POTION || i == Items.SPLASH_POTION || i == Items.LINGERING_POTION; }

	private static boolean hasItem(ItemStack s, Item... items) { return Arrays.asList(items).contains(s.getItem()); }
	private static boolean ench(ItemStack s, String id) {
		return s.getEnchantments().keySet().stream().anyMatch(h -> h.unwrapKey().isPresent() && h.unwrapKey().get().identifier().getPath().equals(id));
	}
	private static boolean endsAny(ItemStack s, String... suffix) { String p = path(s); return Arrays.stream(suffix).anyMatch(p::endsWith); }

	private static boolean totemMissing(ItemStack s) {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (s.getItem() != Items.TOTEM_OF_UNDYING || mc.player == null) return false;
		if (mc.player.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING) return false;
		for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).getItem() == Items.TOTEM_OF_UNDYING) return false;
		return true;
	}

	private static int shulkerRgb(String p) {
		String c = p.contains("_") ? p.substring(0, p.indexOf('_')) : "";
		if (p.startsWith("light_blue")) return 0x3AB3DA; if (p.startsWith("light_gray")) return 0x8E8E86;
		return switch (c) {
			case "white" -> 0xF9FFFE; case "orange" -> 0xF9801D; case "magenta" -> 0xC74EBD; case "yellow" -> 0xFED83D; case "lime" -> 0x80C71F;
			case "pink" -> 0xF38BAA; case "gray" -> 0x474F52; case "cyan" -> 0x169C9C; case "purple" -> 0x8932B8; case "blue" -> 0x3C44AA;
			case "brown" -> 0x835432; case "green" -> 0x5E7C16; case "red" -> 0xB02E26; case "black" -> 0x1D1D21; default -> 4861834;
		};
	}
}
