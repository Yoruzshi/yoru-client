package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.util.Hud;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** A quick strip of the hotbar items around your selected slot whenever you scroll, like Lunar's item scroller. */
public class ItemScroller extends Module {
	public static ItemScroller INSTANCE;
	private long lastScroll;

	public ItemScroller() {
		super("Item Scroller", "Shows a quick strip of nearby hotbar items whenever you scroll your mouse wheel.", Category.CLIENT, false);
		INSTANCE = this;
	}

	public void onScroll(double dy) { if (dy != 0) lastScroll = System.currentTimeMillis(); }

	public void draw(GuiGraphicsExtractor g) {
		if (!isEnabled() || mc.player == null) return;
		long age = System.currentTimeMillis() - lastScroll;
		if (age > 1100) return;
		float alpha = age < 800 ? 1f : 1f - (age - 800) / 300f;
		int a = (int) (alpha * 255);
		int sel = mc.player.getInventory().getSelectedSlot();
		int cell = 46, h = 20, cx = g.guiWidth() / 2, y = g.guiHeight() / 2 - 58;
		int n = 5, x0 = cx - n * cell / 2;
		for (int i = 0; i < n; i++) {
			int slot = ((sel - 2 + i) % 9 + 9) % 9;
			int x = x0 + i * cell;
			boolean center = i == 2;
			Render.round(g, x + 2, y, x + cell - 2, y + h, 4, (a << 24) | (center ? 0x335577 : 0x1A1A24));
			if (center) Render.outline(g, x + 2, y, x + cell - 2, y + h, 4, (a << 24) | 0x66AAFF);
			ItemStack stack = mc.player.getInventory().getItem(slot);
			String label = stack.isEmpty() ? "-" : stack.getHoverName().getString();
			if (label.length() > 7) label = label.substring(0, 6) + "…";
			int tw = Hud.width(label);
			Hud.text(g, label, x + (cell - tw) / 2, y + 6, (a << 24) | 0xFFFFFF);
		}
	}
}
