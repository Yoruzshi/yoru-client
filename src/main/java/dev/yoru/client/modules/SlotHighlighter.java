package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Paints a colour behind chosen items in every inventory / chest / shop slot (see AbstractContainerScreenMixin). */
public class SlotHighlighter extends Module {
	public static SlotHighlighter INSTANCE;
	private final Setting.Bool totems = add(new Setting.Bool("Totems", true));
	private final Setting.Bool crystals = add(new Setting.Bool("End Crystals", false));
	private final Setting.Bool gapples = add(new Setting.Bool("Golden Apples", false));
	private final Setting.Bool pearls = add(new Setting.Bool("Ender Pearls", false));
	private final Setting.Bool potions = add(new Setting.Bool("Potions", false));
	private final Setting.Bool elytra = add(new Setting.Bool("Elytra", false));
	private final Setting.Bool shulkers = add(new Setting.Bool("Shulker Boxes", false));
	private final Setting.Num opacity = add(new Setting.Num("Opacity", 0.6, 0.1, 1, 0.05));

	public SlotHighlighter() {
		super("Slot Highlighter", "Colours the slot behind chosen items (totems, crystals, pearls...) in your inventory, chests and shops.", Category.VISUALS, false);
		INSTANCE = this;
	}

	/** ARGB for this stack, or 0 if it should not be highlighted. */
	public int colorFor(ItemStack s) {
		if (s.isEmpty()) return 0;
		var i = s.getItem();
		int rgb = 0;
		if (totems.value && i == Items.TOTEM_OF_UNDYING) rgb = 0xE53935;
		else if (crystals.value && i == Items.END_CRYSTAL) rgb = 0xEC407A;
		else if (gapples.value && (i == Items.GOLDEN_APPLE || i == Items.ENCHANTED_GOLDEN_APPLE)) rgb = 0xFFC107;
		else if (pearls.value && i == Items.ENDER_PEARL) rgb = 0x26A69A;
		else if (potions.value && (i == Items.POTION || i == Items.SPLASH_POTION || i == Items.LINGERING_POTION)) rgb = 0xAB47BC;
		else if (elytra.value && i == Items.ELYTRA) rgb = 0xB0BEC5;
		else if (shulkers.value && s.is(net.minecraft.tags.ItemTags.SHULKER_BOXES)) rgb = 0x7E57C2;
		return rgb == 0 ? 0 : ((int) (opacity.value * 255) << 24) | rgb;
	}
}
